package repository

import (
	"context"
	"crypto/rand"
	"crypto/sha256"
	"crypto/subtle"
	"database/sql"
	"encoding/hex"
	"encoding/json"
	"errors"
	"fmt"
	"math/big"
	"net/mail"
	"sort"
	"strconv"
	"strings"
	"time"

	"healmo-backend/internal/models"
)

const (
	OTPExpiryDuration = 10 * time.Minute
	OTPMaxAttempts    = 5
	SessionDuration   = 30 * 24 * time.Hour

	defaultNewUserName   = "عضو جدید هیلمو"
	defaultNewUserCity   = "تهران، سعادت‌آباد"
	defaultNewUserAvatar = "/images/avatar-user.jpg"
	defaultNewUserBanner = "/images/profile-skyline.svg"
)

// NormalizeAndValidateEmail normalizes case, whitespace, and non-ASCII digits, then validates email syntax.
func NormalizeAndValidateEmail(raw string) (string, error) {
	cleaned := strings.ToLower(strings.TrimSpace(NormalizeDigits(raw)))
	if cleaned == "" || len(cleaned) > 254 {
		return "", fmt.Errorf("%w: نشانی ایمیل معتبر نیست", ErrValidation)
	}
	if strings.ContainsAny(cleaned, " \t\r\n<>") {
		return "", fmt.Errorf("%w: نشانی ایمیل معتبر نیست", ErrValidation)
	}

	addr, err := mail.ParseAddress(cleaned)
	if err != nil || addr.Address != cleaned {
		return "", fmt.Errorf("%w: نشانی ایمیل معتبر نیست", ErrValidation)
	}

	at := strings.LastIndex(cleaned, "@")
	if at <= 0 || at >= len(cleaned)-1 {
		return "", fmt.Errorf("%w: نشانی ایمیل معتبر نیست", ErrValidation)
	}
	domain := cleaned[at+1:]
	if !strings.Contains(domain, ".") {
		return "", fmt.Errorf("%w: نشانی ایمیل معتبر نیست", ErrValidation)
	}
	for _, label := range strings.Split(domain, ".") {
		if label == "" {
			return "", fmt.Errorf("%w: نشانی ایمیل معتبر نیست", ErrValidation)
		}
	}

	return cleaned, nil
}

// GenerateNumericOTP generates a cryptographically random 4-digit OTP code.
func GenerateNumericOTP() (string, error) {
	n, err := rand.Int(rand.Reader, big.NewInt(10000))
	if err != nil {
		return "", fmt.Errorf("generate otp code: %w", err)
	}
	return fmt.Sprintf("%04d", n.Int64()), nil
}

// HashOTP hashes an email + 4-digit OTP pair using SHA-256.
func HashOTP(email, code string) string {
	sum := sha256.Sum256([]byte(strings.ToLower(email) + ":" + code))
	return hex.EncodeToString(sum[:])
}

// GenerateSessionToken returns a cryptographically random 64-char hex session token.
func GenerateSessionToken() (string, error) {
	buf := make([]byte, 32)
	if _, err := rand.Read(buf); err != nil {
		return "", fmt.Errorf("generate session token: %w", err)
	}
	return hex.EncodeToString(buf), nil
}

// SaveOTPAndOutbox invalidates older unused OTPs for the email, inserts the new OTP hash,
// and logs the rendered HTML email into email_outbox atomically.
func (r *Repository) SaveOTPAndOutbox(
	ctx context.Context,
	email, codeHash, otpPreview, subject, htmlBody, deliveryMode string,
	expiresAt time.Time,
) error {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return fmt.Errorf("begin save otp tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	if _, err := tx.ExecContext(
		ctx,
		`UPDATE otp_codes SET used = 1 WHERE email = ? AND used = 0`,
		email,
	); err != nil {
		return fmt.Errorf("expire previous otp codes: %w", err)
	}

	if _, err := tx.ExecContext(
		ctx,
		`INSERT INTO otp_codes (email, code_hash, expires_at, used, attempts) VALUES (?, ?, ?, 0, 0)`,
		email, codeHash, expiresAt.UTC().Format(time.RFC3339),
	); err != nil {
		return fmt.Errorf("insert otp code: %w", err)
	}

	if _, err := tx.ExecContext(
		ctx,
		`INSERT INTO email_outbox (recipient_email, subject, html_body, otp_preview, delivery_mode) VALUES (?, ?, ?, ?, ?)`,
		email, subject, htmlBody, otpPreview, deliveryMode,
	); err != nil {
		return fmt.Errorf("insert email outbox: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return fmt.Errorf("commit save otp tx: %w", err)
	}
	return nil
}

func (r *Repository) VerifyOTPAndCreateSession(ctx context.Context, rawEmail, rawCode string) (models.VerifyOTPResponse, error) {
	email, err := NormalizeAndValidateEmail(rawEmail)
	if err != nil {
		return models.VerifyOTPResponse{}, err
	}

	code := NormalizeDigits(strings.TrimSpace(rawCode))
	if len(code) != 4 || !isASCIIAllDigits(code) {
		return models.VerifyOTPResponse{}, fmt.Errorf("%w: کد تایید باید ۴ رقم باشد", ErrValidation)
	}

	var otpID int64
	var storedHash, expiresAtRaw string
	var attempts int
	err = r.db.QueryRowContext(
		ctx,
		`SELECT id, code_hash, expires_at, attempts
		 FROM otp_codes
		 WHERE email = ? AND used = 0
		 ORDER BY id DESC
		 LIMIT 1`,
		email,
	).Scan(&otpID, &storedHash, &expiresAtRaw, &attempts)
	if errors.Is(err, sql.ErrNoRows) {
		return models.VerifyOTPResponse{}, ErrOTPInvalid
	}
	if err != nil {
		return models.VerifyOTPResponse{}, fmt.Errorf("lookup otp code: %w", err)
	}

	expiresAt, parseErr := time.Parse(time.RFC3339, expiresAtRaw)
	if parseErr != nil || time.Now().UTC().After(expiresAt) {
		_, _ = r.db.ExecContext(ctx, `UPDATE otp_codes SET used = 1 WHERE id = ?`, otpID)
		return models.VerifyOTPResponse{}, ErrOTPExpired
	}

	if attempts >= OTPMaxAttempts {
		_, _ = r.db.ExecContext(ctx, `UPDATE otp_codes SET used = 1 WHERE id = ?`, otpID)
		return models.VerifyOTPResponse{}, ErrOTPMaxAttempts
	}

	expectedHash := HashOTP(email, code)
	if subtle.ConstantTimeCompare([]byte(expectedHash), []byte(storedHash)) != 1 {
		nextAttempts := attempts + 1
		usedFlag := 0
		if nextAttempts >= OTPMaxAttempts {
			usedFlag = 1
		}
		if _, updErr := r.db.ExecContext(
			ctx,
			`UPDATE otp_codes SET attempts = ?, used = ? WHERE id = ?`,
			nextAttempts, usedFlag, otpID,
		); updErr != nil {
			return models.VerifyOTPResponse{}, fmt.Errorf("update failed otp attempts: %w", updErr)
		}
		if nextAttempts >= OTPMaxAttempts {
			return models.VerifyOTPResponse{}, ErrOTPMaxAttempts
		}
		return models.VerifyOTPResponse{}, ErrOTPInvalid
	}

	token, err := GenerateSessionToken()
	if err != nil {
		return models.VerifyOTPResponse{}, err
	}
	sessionExpiresAt := time.Now().UTC().Add(SessionDuration).Format(time.RFC3339)

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.VerifyOTPResponse{}, fmt.Errorf("begin verify otp tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	markRes, err := tx.ExecContext(
		ctx,
		`UPDATE otp_codes SET used = 1 WHERE id = ? AND used = 0`,
		otpID,
	)
	if err != nil {
		return models.VerifyOTPResponse{}, fmt.Errorf("mark otp used: %w", err)
	}
	if affected, _ := markRes.RowsAffected(); affected == 0 {
		return models.VerifyOTPResponse{}, ErrOTPInvalid
	}

	var userID int64
	isNewUser := false
	err = tx.QueryRowContext(ctx, `SELECT id FROM users WHERE email = ?`, email).Scan(&userID)
	if errors.Is(err, sql.ErrNoRows) {
		isNewUser = true
		insertUserRes, insErr := tx.ExecContext(
			ctx,
			`INSERT INTO users (
				email, full_name, city, bio, avatar_url, banner_url, role,
				onboarding_completed, preferred_sports_json, goal, preferred_time, level_label, weekly_frequency
			) VALUES (?, ?, ?, '', ?, ?, 'athlete', 0, '[]', '', '', '', 2)`,
			email, defaultNewUserName, defaultNewUserCity, defaultNewUserAvatar, defaultNewUserBanner,
		)
		if insErr != nil {
			return models.VerifyOTPResponse{}, fmt.Errorf("create user from otp: %w", insErr)
		}
		userID, err = insertUserRes.LastInsertId()
		if err != nil {
			return models.VerifyOTPResponse{}, fmt.Errorf("read created user id: %w", err)
		}

		if _, err := tx.ExecContext(
			ctx,
			`INSERT INTO user_stats (user_id, matches_played, hours_on_court, on_time_rate, no_show_rate) VALUES (?, 0, 0, 100, 0)`,
			userID,
		); err != nil {
			return models.VerifyOTPResponse{}, fmt.Errorf("create user stats: %w", err)
		}

		welcomeNotifs := []struct {
			title     string
			message   string
			notifType string
		}{
			{
				title:     "خوش‌آمدگویی به هیلمو",
				message:   "حساب کاربری شما با موفقیت ایجاد شد. برای دریافت پیشنهادهای ورزشی، نظرسنجی کوتاه را تکمیل کنید.",
				notifType: "system",
			},
			{
				title:     "پیشنهادهای ویژه در انتظار شماست",
				message:   "پس از انتخاب رشته‌های مورد علاقه، تخفیف‌ها و سانس‌های متناسب با برنامه شما فعال می‌شوند.",
				notifType: "venue",
			},
			{
				title:     "اولین بازی یا رزرو خود را ثبت کنید",
				message:   "از بخش کاوش می‌توانید مجموعه نزدیک محل خودتان را رزرو کنید یا به یک بازی گروهی بپیوندید.",
				notifType: "activity",
			},
		}
		for _, wn := range welcomeNotifs {
			if err := insertNotificationTx(ctx, tx, userID, wn.title, wn.message, wn.notifType); err != nil {
				return models.VerifyOTPResponse{}, err
			}
		}
	} else if err != nil {
		return models.VerifyOTPResponse{}, fmt.Errorf("lookup user by email: %w", err)
	}

	if _, err := tx.ExecContext(
		ctx,
		`INSERT INTO sessions (token, user_id, expires_at) VALUES (?, ?, ?)`,
		token, userID, sessionExpiresAt,
	); err != nil {
		return models.VerifyOTPResponse{}, fmt.Errorf("create session: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return models.VerifyOTPResponse{}, fmt.Errorf("commit verify otp tx: %w", err)
	}

	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.VerifyOTPResponse{}, err
	}

	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.VerifyOTPResponse{}, err
	}

	msg := "ورود شما با موفقیت انجام شد."
	if isNewUser {
		msg = "حساب کاربری شما ایجاد شد. لطفاً نظرسنجی کوتاه ورزشی را تکمیل کنید."
	}

	return models.VerifyOTPResponse{
		Token:       token,
		User:        user,
		IsNewUser:   isNewUser,
		NeedsSurvey: !user.OnboardingCompleted,
		Survey:      buildUserSurvey(user),
		Message:     msg,
	}, nil
}

func (r *Repository) GetUserIDBySessionToken(ctx context.Context, token string) (int64, error) {
	token = strings.TrimSpace(token)
	if token == "" {
		return 0, ErrUnauthorized
	}

	var userID int64
	var expiresAtRaw string
	err := r.db.QueryRowContext(
		ctx,
		`SELECT s.user_id, s.expires_at
		 FROM sessions s
		 JOIN users u ON u.id = s.user_id
		 WHERE s.token = ?`,
		token,
	).Scan(&userID, &expiresAtRaw)
	if errors.Is(err, sql.ErrNoRows) {
		return 0, ErrUnauthorized
	}
	if err != nil {
		return 0, fmt.Errorf("lookup session: %w", err)
	}

	expiresAt, parseErr := time.Parse(time.RFC3339, expiresAtRaw)
	if parseErr != nil || time.Now().UTC().After(expiresAt) {
		_, _ = r.db.ExecContext(ctx, `DELETE FROM sessions WHERE token = ?`, token)
		return 0, ErrUnauthorized
	}

	return userID, nil
}

func (r *Repository) RevokeSession(ctx context.Context, token string) error {
	token = strings.TrimSpace(token)
	if token == "" {
		return nil
	}
	if _, err := r.db.ExecContext(ctx, `DELETE FROM sessions WHERE token = ?`, token); err != nil {
		return fmt.Errorf("revoke session: %w", err)
	}
	return nil
}

func (r *Repository) GetAuthMe(ctx context.Context, userID int64) (models.AuthMeResponse, error) {
	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.AuthMeResponse{}, err
	}
	unread, err := r.countUnreadNotifications(ctx, userID)
	if err != nil {
		return models.AuthMeResponse{}, err
	}

	return models.AuthMeResponse{
		Authenticated: true,
		User:          user,
		NeedsSurvey:   !user.OnboardingCompleted,
		Survey:        buildUserSurvey(user),
		UnreadCount:   unread,
	}, nil
}

func (r *Repository) SubmitSurvey(ctx context.Context, userID int64, req models.SubmitSurveyRequest) (models.SubmitSurveyResponse, error) {
	rawSports := req.PreferredSports
	if len(rawSports) == 0 && len(req.FavoriteSports) > 0 {
		rawSports = req.FavoriteSports
	}
	sports := normalizeUniqueStrings(rawSports)
	if len(sports) == 0 {
		return models.SubmitSurveyResponse{}, fmt.Errorf("%w: حداقل یک رشته ورزشی مورد علاقه باید انتخاب شود", ErrValidation)
	}

	goal := NormalizePersian(req.Goal)
	if goal == "" {
		return models.SubmitSurveyResponse{}, fmt.Errorf("%w: انتخاب هدف ورزشی الزامی است", ErrValidation)
	}

	preferredTime := NormalizePersian(req.PreferredTime)
	if preferredTime == "" {
		preferredTime = "عصرگاهی"
	}

	levelLabel := NormalizePersian(req.LevelLabel)
	if levelLabel == "" {
		levelLabel = NormalizePersian(req.SkillLevel)
	}
	if levelLabel == "" {
		levelLabel = "همه سطوح"
	}

	weeklyFrequency := req.WeeklyFrequency
	if weeklyFrequency == 0 {
		weeklyFrequency = 2
	}
	if weeklyFrequency < 1 || weeklyFrequency > 14 {
		return models.SubmitSurveyResponse{}, fmt.Errorf("%w: تعداد جلسات هفتگی باید بین ۱ تا ۱۴ باشد", ErrValidation)
	}

	hpReq, hasBiometrics, err := buildSurveyHealthProfileUpdate(req)
	if err != nil {
		return models.SubmitSurveyResponse{}, err
	}

	currentUser, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.SubmitSurveyResponse{}, err
	}

	role := strings.ToLower(strings.TrimSpace(req.Role))
	if role == "" {
		role = currentUser.Role
		if role == "" {
			role = "athlete"
		}
	}
	if role != "athlete" && role != "doctor" {
		return models.SubmitSurveyResponse{}, fmt.Errorf("%w: نقش کاربری باید athlete یا doctor باشد", ErrValidation)
	}

	fullName := NormalizePersian(req.FullName)
	if fullName == "" {
		fullName = currentUser.FullName
	}
	city := NormalizePersian(req.City)
	if city == "" {
		city = currentUser.City
	}

	var doctorUpsert *models.DoctorProfile
	if role == "doctor" {
		code := NormalizePersian(req.MedicalCouncilCode)
		specialty := NormalizePersian(req.Specialty)
		if code == "" {
			return models.SubmitSurveyResponse{}, fmt.Errorf("%w: کد نظام پزشکی برای حساب پزشک الزامی است", ErrValidation)
		}
		if specialty == "" {
			return models.SubmitSurveyResponse{}, fmt.Errorf("%w: تخصص پزشکی برای حساب پزشک الزامی است", ErrValidation)
		}
		clinic := NormalizePersian(req.ClinicName)
		if clinic == "" {
			clinic = "مطب تخصصی " + fullName
		}
		docBio := NormalizePersian(req.DoctorBio)
		if docBio == "" {
			docBio = currentUser.Bio
		}
		docSports := normalizeUniqueStrings(req.SupportedSports)
		if len(docSports) == 0 {
			docSports = sports
		}
		fee := 450000
		if req.ConsultationFeeToman != nil {
			if *req.ConsultationFeeToman < 0 {
				return models.SubmitSurveyResponse{}, fmt.Errorf("%w: تعرفه ویزیت نمی‌تواند منفی باشد", ErrValidation)
			}
			fee = *req.ConsultationFeeToman
		}
		years := 5
		if req.YearsExperience != nil && *req.YearsExperience >= 0 {
			years = *req.YearsExperience
		}
		acceptsEmergency := true
		if req.AcceptsEmergency != nil {
			acceptsEmergency = *req.AcceptsEmergency
		}
		doctorUpsert = &models.DoctorProfile{
			UserID:               userID,
			MedicalCouncilCode:   code,
			Specialty:            specialty,
			ClinicName:           clinic,
			City:                 city,
			Bio:                  docBio,
			SupportedSports:      docSports,
			YearsExperience:      years,
			ConsultationFeeToman: fee,
			Rating:               4.9,
			IsVerified:           true,
			AcceptsEmergency:     acceptsEmergency,
			AvatarURL:            currentUser.AvatarURL,
		}
	}

	sportsBytes, err := json.Marshal(sports)
	if err != nil {
		return models.SubmitSurveyResponse{}, fmt.Errorf("encode preferred sports: %w", err)
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.SubmitSurveyResponse{}, fmt.Errorf("begin survey tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	if _, err := tx.ExecContext(
		ctx,
		`UPDATE users
		 SET full_name = ?, city = ?, role = ?, onboarding_completed = 1,
		     preferred_sports_json = ?, goal = ?, preferred_time = ?,
		     level_label = ?, weekly_frequency = ?, updated_at = datetime('now')
		 WHERE id = ?`,
		fullName, city, role, string(sportsBytes), goal, preferredTime, levelLabel, weeklyFrequency, userID,
	); err != nil {
		return models.SubmitSurveyResponse{}, fmt.Errorf("save user survey: %w", err)
	}

	if doctorUpsert != nil {
		if err := upsertDoctorProfileTx(ctx, tx, *doctorUpsert); err != nil {
			return models.SubmitSurveyResponse{}, err
		}
	}

	notifMsg := fmt.Sprintf(
		"برنامه ورزشی شما بر اساس %s در زمان %s تنظیم شد و پیشنهادهای ویژه در خانه فعال هستند.",
		strings.Join(sports, "، "),
		preferredTime,
	)
	if role == "doctor" {
		notifMsg = fmt.Sprintf("پروفایل پزشکی شما در تخصص %s ثبت شد و در فهرست پزشکان تاییدشده هیلمو فعال گردید.", doctorUpsert.Specialty)
	}
	if err := insertNotificationTx(ctx, tx, userID, "برنامه ورزشی شما آماده شد", notifMsg, "system"); err != nil {
		return models.SubmitSurveyResponse{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.SubmitSurveyResponse{}, fmt.Errorf("commit survey tx: %w", err)
	}

	if hasBiometrics {
		if _, err := r.UpdateHealthProfile(ctx, userID, hpReq); err != nil {
			return models.SubmitSurveyResponse{}, err
		}
	}

	updatedUser, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.SubmitSurveyResponse{}, err
	}

	offersResp, err := r.GetCustomizedOffers(ctx, userID, 6)
	if err != nil {
		return models.SubmitSurveyResponse{}, err
	}

	return models.SubmitSurveyResponse{
		User:    updatedUser,
		Survey:  buildUserSurvey(updatedUser),
		Offers:  offersResp.Offers,
		Message: "نظرسنجی با موفقیت ثبت شد و پیشنهادهای ویژه برای شما آماده شدند.",
	}, nil
}

func (r *Repository) GetCustomizedOffers(ctx context.Context, userID int64, limit int) (models.OffersResponse, error) {
	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.OffersResponse{}, err
	}

	venues, err := r.ListVenues(ctx, "", "", "", "", "distance")
	if err != nil {
		return models.OffersResponse{}, err
	}

	activities, err := r.ListActivities(ctx, userID, "", "", "")
	if err != nil {
		return models.OffersResponse{}, err
	}

	offers := make([]models.Offer, 0, len(venues)+len(activities))

	for _, v := range venues {
		offer := scoreVenueOffer(user, v)
		offers = append(offers, offer)
	}

	for _, a := range activities {
		if a.ParticipantsCount >= a.MaxParticipants {
			continue
		}
		offer := scoreActivityOffer(user, a)
		offers = append(offers, offer)
	}

	sort.SliceStable(offers, func(i, j int) bool {
		if offers[i].MatchScore != offers[j].MatchScore {
			return offers[i].MatchScore > offers[j].MatchScore
		}
		if offers[i].DiscountPercent != offers[j].DiscountPercent {
			return offers[i].DiscountPercent > offers[j].DiscountPercent
		}
		if offers[i].TargetType != offers[j].TargetType {
			return offers[i].TargetType == "venue"
		}
		return offers[i].TargetID < offers[j].TargetID
	})

	if limit > 0 && len(offers) > limit {
		offers = offers[:limit]
	}

	sports := user.PreferredSports
	if sports == nil {
		sports = []string{}
	}

	return models.OffersResponse{
		Offers:          offers,
		Total:           len(offers),
		SurveyCompleted: user.OnboardingCompleted,
		PreferredSports: sports,
		Survey:          buildUserSurvey(user),
	}, nil
}

func scoreVenueOffer(user models.User, v models.Venue) models.Offer {
	score := 42
	matchedSport := ""
	if len(v.Sports) > 0 {
		matchedSport = v.Sports[0]
	}

	sportHit := false
	for _, pref := range user.PreferredSports {
		for _, vs := range v.Sports {
			if sportsMatch(pref, vs) {
				sportHit = true
				matchedSport = vs
				break
			}
		}
		if sportHit {
			break
		}
	}
	if sportHit {
		score += 32
	} else if len(user.PreferredSports) == 0 && v.IsFeatured {
		score += 10
	}

	cityHit := false
	if NormalizePersian(user.City) != "" {
		if NormalizePersian(user.City) == NormalizePersian(v.City) {
			score += 15
			cityHit = true
		} else if extractCityRoot(user.City) != "" && extractCityRoot(user.City) == extractCityRoot(v.City) {
			score += 8
		}
	}

	timeHit := matchesPreferredTimeSlots(user.PreferredTime, v.AvailableSlots)
	if timeHit {
		score += 11
	}

	if matchesGoalForVenue(user.Goal, v) {
		score += 7
	}

	if user.LevelLabel != "" && v.Rating >= 4.7 {
		score += 4
	}
	if v.IsFeatured {
		score += 4
	}
	if v.Rating >= 4.8 {
		score += 3
	}

	score = clampScore(score)
	discountPct := computeDiscountPercent(score, user.WeeklyFrequency)
	discounted := applyDiscountToman(v.PriceFromToman, discountPct)
	priceLabel := FormatTomanLabel(discounted, " / ساعت")

	badge := "پیشنهاد سانس"
	switch {
	case sportHit && cityHit:
		badge = "پیشنهاد طلایی نزدیک شما"
	case sportHit && timeHit:
		badge = "هماهنگ با ساعت دلخواه"
	case sportHit:
		badge = "متناسب با رشته شما"
	case cityHit:
		badge = "نزدیک‌ترین مجموعه"
	case v.Rating >= 4.8:
		badge = "امتیاز برتر کاربران"
	}

	subtitle := buildVenueOfferSubtitle(matchedSport, v.Neighborhood, user.PreferredTime, sportHit, cityHit, timeHit)
	title := fmt.Sprintf("%s٪ تخفیف رزرو %s", ToPersianDigits(strconv.Itoa(discountPct)), v.Name)
	venueID := v.ID

	return models.Offer{
		ID:                   fmt.Sprintf("venue-%d", v.ID),
		Title:                title,
		Subtitle:             subtitle,
		Description:          subtitle,
		Badge:                badge,
		BadgeLabel:           badge,
		DiscountPercent:      discountPct,
		PromoCode:            promoCodeForSport(matchedSport, discountPct),
		Sport:                matchedSport,
		TargetType:           "venue",
		TargetID:             v.ID,
		TargetName:           v.Name,
		VenueName:            v.Name,
		City:                 v.City,
		VenueID:              &venueID,
		OriginalPriceToman:   v.PriceFromToman,
		DiscountedPriceToman: discounted,
		DiscountedPriceLabel: priceLabel,
		PriceLabel:           priceLabel,
		ImageURL:             v.ImageURL,
		MatchScore:           score,
		MatchPercent:         score,
		ValidUntil:           "تا پایان هفته جاری",
	}
}

func scoreActivityOffer(user models.User, a models.Activity) models.Offer {
	score := 40
	sportHit := false
	for _, pref := range user.PreferredSports {
		if sportsMatch(pref, a.Sport) {
			sportHit = true
			break
		}
	}
	if sportHit {
		score += 32
	} else if len(user.PreferredSports) == 0 && a.IsFeatured {
		score += 10
	}

	cityHit := false
	if NormalizePersian(user.City) != "" {
		if NormalizePersian(user.City) == NormalizePersian(a.City) {
			score += 15
			cityHit = true
		} else if extractCityRoot(user.City) != "" && extractCityRoot(user.City) == extractCityRoot(a.City) {
			score += 8
		}
	}

	timeHit := matchesPreferredTimeLabel(user.PreferredTime, a.TimeLabel+" "+a.DateLabel+" "+a.Title)
	if timeHit {
		score += 11
	}

	levelHit := matchesLevelLabel(user.LevelLabel, a.LevelLabel)
	if levelHit {
		score += 8
	}

	if matchesGoalForActivity(user.Goal, a) {
		score += 8
	}

	if a.IsFeatured {
		score += 4
	}

	score = clampScore(score)
	discountPct := computeDiscountPercent(score, user.WeeklyFrequency)
	discounted := applyDiscountToman(a.PriceToman, discountPct)
	priceLabel := FormatTomanLabel(discounted, " / نفر")

	badge := "بازی پیشنهادی"
	switch {
	case sportHit && levelHit:
		badge = "هم‌سطح و هم‌رشته"
	case sportHit && timeHit:
		badge = "تطابق کامل زمان"
	case sportHit:
		badge = "ویژه علاقه‌مندان " + a.Sport
	case cityHit:
		badge = "رویداد نزدیک شما"
	}

	subtitle := buildActivityOfferSubtitle(a, user.PreferredTime, sportHit, timeHit, levelHit)
	title := fmt.Sprintf("%s٪ تخفیف %s", ToPersianDigits(strconv.Itoa(discountPct)), a.Title)
	activityID := a.ID

	return models.Offer{
		ID:                   fmt.Sprintf("activity-%d", a.ID),
		Title:                title,
		Subtitle:             subtitle,
		Description:          subtitle,
		Badge:                badge,
		BadgeLabel:           badge,
		DiscountPercent:      discountPct,
		PromoCode:            promoCodeForSport(a.Sport, discountPct),
		Sport:                a.Sport,
		TargetType:           "activity",
		TargetID:             a.ID,
		TargetName:           a.Title,
		VenueName:            a.VenueName,
		City:                 a.City,
		ActivityID:           &activityID,
		OriginalPriceToman:   a.PriceToman,
		DiscountedPriceToman: discounted,
		DiscountedPriceLabel: priceLabel,
		PriceLabel:           priceLabel,
		ImageURL:             a.ImageURL,
		MatchScore:           score,
		MatchPercent:         score,
		ValidUntil:           a.DateLabel,
	}
}

func buildVenueOfferSubtitle(sport, neighborhood, prefTime string, sportHit, cityHit, timeHit bool) string {
	switch {
	case sportHit && cityHit:
		return fmt.Sprintf("سانس %s در محدوده %s با دسترسی سریع و تجهیزات استاندارد", sport, neighborhood)
	case sportHit && timeHit && prefTime != "":
		return fmt.Sprintf("زمان‌های آزاد %s برای %s در %s", prefTime, sport, neighborhood)
	case sportHit:
		return fmt.Sprintf("پیشنهاد ویژه رشته %s در %s با کد تخفیف اختصاصی", sport, neighborhood)
	default:
		return fmt.Sprintf("سانس منتخب در %s با شرایط رزرو فوری", neighborhood)
	}
}

func buildActivityOfferSubtitle(a models.Activity, prefTime string, sportHit, timeHit, levelHit bool) string {
	switch {
	case sportHit && levelHit:
		return fmt.Sprintf("%s • %s در %s (%s)", a.DateLabel, a.TimeLabel, a.VenueName, a.LevelLabel)
	case timeHit && prefTime != "":
		return fmt.Sprintf("هماهنگ با بازه %s • %s در %s", prefTime, a.DateLabel, a.VenueName)
	default:
		return fmt.Sprintf("%s ساعت %s در %s", a.DateLabel, a.TimeLabel, a.VenueName)
	}
}

func sportsMatch(a, b string) bool {
	na := NormalizePersian(a)
	nb := NormalizePersian(b)
	if na == "" || nb == "" {
		return false
	}
	return na == nb || strings.Contains(na, nb) || strings.Contains(nb, na)
}

func matchesPreferredTimeSlots(prefTime string, slots []string) bool {
	if NormalizePersian(prefTime) == "" || len(slots) == 0 {
		return false
	}
	for _, slot := range slots {
		if matchesPreferredTimeLabel(prefTime, slot) {
			return true
		}
	}
	return false
}

func matchesPreferredTimeLabel(prefTime, label string) bool {
	pref := NormalizePersian(prefTime)
	if pref == "" {
		return false
	}
	normLabel := NormalizeDigits(NormalizePersian(label))

	switch {
	case strings.Contains(pref, "صبح"):
		return containsAny(normLabel, "صبح", "06:", "07:", "08:", "09:", "10:", "11:")
	case strings.Contains(pref, "ظهر"), strings.Contains(pref, "بعدازظهر"):
		return containsAny(normLabel, "ظهر", "12:", "13:", "14:", "15:")
	case strings.Contains(pref, "عصر"):
		return containsAny(normLabel, "عصر", "16:", "17:", "18:", "19:")
	case strings.Contains(pref, "شب"):
		return containsAny(normLabel, "شب", "20:", "21:", "22:", "23:")
	case strings.Contains(pref, "آخر هفته"), strings.Contains(pref, "پنج‌شنبه"), strings.Contains(pref, "جمعه"):
		return containsAny(normLabel, "پنج‌شنبه", "جمعه", "آخر هفته")
	case strings.Contains(pref, "منعطف"), strings.Contains(pref, "همه"):
		return true
	default:
		return strings.Contains(normLabel, pref)
	}
}

func matchesLevelLabel(userLevel, targetLevel string) bool {
	ul := NormalizePersian(userLevel)
	tl := NormalizePersian(targetLevel)
	if ul == "" || tl == "" {
		return false
	}
	if strings.Contains(tl, "همه") {
		return true
	}
	return strings.Contains(tl, ul) || strings.Contains(ul, tl)
}

func matchesGoalForVenue(goal string, v models.Venue) bool {
	g := NormalizePersian(goal)
	if g == "" {
		return false
	}
	joinedSports := NormalizePersian(strings.Join(v.Sports, " "))
	switch {
	case containsAny(g, "رقابت", "مسابقه", "تورنمنت", "حرفه‌ای"):
		return v.Rating >= 4.7 || containsAny(joinedSports, "پدل", "تنیس", "اسکواش")
	case containsAny(g, "تندرستی", "سلامت", "انعطاف", "ریکاوری", "آرامش", "تناسب"):
		return containsAny(joinedSports, "یوگا", "پیلاتس", "دوومیدانی", "پدل")
	case containsAny(g, "گروهی", "دوستانه", "نشاط", "سرگرمی"):
		return containsAny(joinedSports, "پدل", "فوتسال", "والیبال", "بسکتبال")
	default:
		return v.IsFeatured
	}
}

func matchesGoalForActivity(goal string, a models.Activity) bool {
	g := NormalizePersian(goal)
	if g == "" {
		return false
	}
	hay := NormalizePersian(a.Title + " " + a.Sport + " " + a.Description)
	switch {
	case containsAny(g, "رقابت", "مسابقه", "تورنمنت", "حرفه‌ای"):
		return containsAny(hay, "رقابت", "تورنمنت", "آمریکانو", "سه‌ست", "پیشرفته")
	case containsAny(g, "تندرستی", "سلامت", "انعطاف", "ریکاوری", "آرامش", "تناسب"):
		return containsAny(hay, "یوگا", "پیلاتس", "موبیلیتی", "کششی", "تنفسی")
	case containsAny(g, "گروهی", "دوستانه", "نشاط", "سرگرمی"):
		return a.MaxParticipants >= 4 || containsAny(hay, "دوستانه", "گروهی", "دورهمی")
	default:
		return a.IsFeatured
	}
}

func containsAny(s string, needles ...string) bool {
	for _, n := range needles {
		if strings.Contains(s, n) {
			return true
		}
	}
	return false
}

func clampScore(score int) int {
	if score < 50 {
		return 50
	}
	if score > 99 {
		return 99
	}
	return score
}

func computeDiscountPercent(matchScore, weeklyFreq int) int {
	switch {
	case matchScore >= 92 && weeklyFreq >= 3:
		return 30
	case matchScore >= 88:
		return 25
	case matchScore >= 76:
		return 20
	case matchScore >= 64:
		return 15
	default:
		return 10
	}
}

func applyDiscountToman(original, discountPct int) int {
	if original <= 0 {
		return 0
	}
	discounted := original * (100 - discountPct) / 100
	if discounted >= 10000 {
		discounted = ((discounted + 500) / 1000) * 1000
	}
	return discounted
}

func promoCodeForSport(sport string, discountPct int) string {
	s := NormalizePersian(sport)
	prefix := "SPORT"
	switch {
	case strings.Contains(s, "پدل"):
		prefix = "PADEL"
	case strings.Contains(s, "فوتسال"):
		prefix = "FUTSAL"
	case strings.Contains(s, "تنیس"):
		prefix = "TENNIS"
	case strings.Contains(s, "یوگا"):
		prefix = "YOGA"
	case strings.Contains(s, "پیلاتس"):
		prefix = "PILATES"
	case strings.Contains(s, "بدمینتون"):
		prefix = "BADM"
	case strings.Contains(s, "اسکواش"):
		prefix = "SQUASH"
	case strings.Contains(s, "بسکتبال"):
		prefix = "BASKET"
	case strings.Contains(s, "والیبال"):
		prefix = "VOLLEY"
	case strings.Contains(s, "دو"):
		prefix = "RUN"
	}
	return fmt.Sprintf("HLM-%s%d", prefix, discountPct)
}

func normalizeUniqueStrings(items []string) []string {
	seen := make(map[string]struct{}, len(items))
	out := make([]string, 0, len(items))
	for _, item := range items {
		norm := NormalizePersian(item)
		if norm == "" {
			continue
		}
		if _, exists := seen[norm]; exists {
			continue
		}
		seen[norm] = struct{}{}
		out = append(out, norm)
	}
	return out
}

func isASCIIAllDigits(s string) bool {
	if s == "" {
		return false
	}
	for i := 0; i < len(s); i++ {
		if s[i] < '0' || s[i] > '9' {
			return false
		}
	}
	return true
}
