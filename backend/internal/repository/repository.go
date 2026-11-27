package repository

import (
	"context"
	"database/sql"
	"encoding/json"
	"errors"
	"fmt"
	"strconv"
	"strings"

	"healmo-backend/internal/models"
)

var (
	ErrNotFound       = errors.New("resource not found")
	ErrConflict       = errors.New("resource conflict")
	ErrOutOfStock     = errors.New("insufficient gear stock")
	ErrCapacityFull   = errors.New("activity capacity is full")
	ErrValidation     = errors.New("validation error")
	ErrUnauthorized   = errors.New("unauthorized")
	ErrForbidden      = errors.New("forbidden")
	ErrOTPInvalid     = errors.New("invalid otp code")
	ErrOTPExpired     = errors.New("otp code expired")
	ErrOTPMaxAttempts = errors.New("too many otp attempts")
)

type Repository struct {
	db *sql.DB
}

func New(db *sql.DB) *Repository {
	return &Repository{db: db}
}

// NormalizePersian trims whitespace and normalizes Arabic yeh/kaf to standard Persian characters.
func NormalizePersian(s string) string {
	s = strings.TrimSpace(s)
	replacer := strings.NewReplacer(
		"\u064a", "\u06cc", // Arabic ي -> Persian ی
		"\u0643", "\u06a9", // Arabic ك -> Persian ک
	)
	return replacer.Replace(s)
}

// NormalizeDigits converts Persian (۰-۹) and Arabic-Indic (٠-٩) digits to ASCII (0-9).
func NormalizeDigits(s string) string {
	var b strings.Builder
	b.Grow(len(s))
	for _, r := range s {
		switch {
		case r >= '۰' && r <= '۹':
			b.WriteByte(byte('0' + (r - '۰')))
		case r >= '٠' && r <= '٩':
			b.WriteByte(byte('0' + (r - '٠')))
		default:
			b.WriteRune(r)
		}
	}
	return b.String()
}

// ToPersianDigits converts ASCII digits (0-9) inside a string to Persian digits (۰-۹).
func ToPersianDigits(s string) string {
	var b strings.Builder
	b.Grow(len(s) * 2)
	for _, r := range s {
		if r >= '0' && r <= '9' {
			b.WriteRune(rune('۰' + (r - '0')))
		} else {
			b.WriteRune(r)
		}
	}
	return b.String()
}

// FormatTomanLabel formats an integer toman amount using Persian digits and thousands separators.
func FormatTomanLabel(amount int, suffix string) string {
	if amount <= 0 {
		return "رایگان"
	}
	raw := strconv.Itoa(amount)
	n := len(raw)
	var b strings.Builder
	for i := 0; i < n; i++ {
		if i > 0 && (n-i)%3 == 0 {
			b.WriteString("٬")
		}
		b.WriteRune(rune('۰') + rune(raw[i]-'0'))
	}
	b.WriteString(" تومان")
	if suffix != "" {
		b.WriteString(suffix)
	}
	return b.String()
}

func extractCityRoot(city string) string {
	city = NormalizePersian(city)
	for _, sep := range []string{"،", ","} {
		if idx := strings.Index(city, sep); idx > 0 {
			return strings.TrimSpace(city[:idx])
		}
	}
	return city
}

func defaultActivityImage(sport string) string {
	s := NormalizePersian(sport)
	switch {
	case strings.Contains(s, "پدل"), strings.Contains(s, "تنیس"), strings.Contains(s, "بدمینتون"), strings.Contains(s, "اسکواش"):
		return "/images/activity-padel.svg"
	default:
		return "/images/activity-wellness.jpg"
	}
}

func decodeStringSlice(raw string) []string {
	if strings.TrimSpace(raw) == "" {
		return []string{}
	}
	var out []string
	if err := json.Unmarshal([]byte(raw), &out); err != nil || out == nil {
		return []string{}
	}
	return out
}

func isAllFilter(v string) bool {
	v = strings.ToLower(NormalizePersian(v))
	return v == "" || v == "همه" || v == "all"
}

const userSelectColumns = `
	id, COALESCE(email, ''), full_name, city, bio, avatar_url, banner_url,
	COALESCE(role, 'athlete'), onboarding_completed, preferred_sports_json, goal, preferred_time, level_label, weekly_frequency,
	created_at, updated_at
`

func scanUser(s rowScanner) (models.User, error) {
	var u models.User
	var onboardingInt int
	var sportsJSON string

	err := s.Scan(
		&u.ID, &u.Email, &u.FullName, &u.City, &u.Bio, &u.AvatarURL, &u.BannerURL,
		&u.Role, &onboardingInt, &sportsJSON, &u.Goal, &u.PreferredTime, &u.LevelLabel, &u.WeeklyFrequency,
		&u.CreatedAt, &u.UpdatedAt,
	)
	if err != nil {
		return models.User{}, err
	}
	if strings.TrimSpace(u.Role) == "" {
		u.Role = "athlete"
	}
	u.OnboardingCompleted = onboardingInt == 1
	u.SurveyCompleted = u.OnboardingCompleted
	u.PreferredSports = decodeStringSlice(sportsJSON)
	return u, nil
}

func buildUserSurvey(u models.User) *models.UserSurvey {
	if !u.OnboardingCompleted && len(u.PreferredSports) == 0 && u.Goal == "" {
		return nil
	}
	sports := u.PreferredSports
	if sports == nil {
		sports = []string{}
	}
	return &models.UserSurvey{
		FullName:        u.FullName,
		City:            u.City,
		PreferredSports: sports,
		FavoriteSports:  sports,
		Goal:            u.Goal,
		PreferredTime:   u.PreferredTime,
		LevelLabel:      u.LevelLabel,
		SkillLevel:      u.LevelLabel,
		WeeklyFrequency: u.WeeklyFrequency,
	}
}

func (r *Repository) getUserByID(ctx context.Context, userID int64) (models.User, error) {
	query := `SELECT ` + userSelectColumns + ` FROM users WHERE id = ?`
	u, err := scanUser(r.db.QueryRowContext(ctx, query, userID))
	if errors.Is(err, sql.ErrNoRows) {
		return models.User{}, ErrNotFound
	}
	if err != nil {
		return models.User{}, fmt.Errorf("query user: %w", err)
	}
	if u.Role == "doctor" {
		dp, dpErr := r.getDoctorProfileByUserID(ctx, u.ID)
		if dpErr == nil {
			u.DoctorProfile = &dp
		} else if !errors.Is(dpErr, ErrNotFound) {
			return models.User{}, dpErr
		}
	}
	return u, nil
}

func (r *Repository) getUserStats(ctx context.Context, userID int64) (models.UserStats, error) {
	const query = `
		SELECT user_id, matches_played, hours_on_court, on_time_rate, no_show_rate
		FROM user_stats
		WHERE user_id = ?
	`
	var st models.UserStats
	err := r.db.QueryRowContext(ctx, query, userID).Scan(
		&st.UserID, &st.MatchesPlayed, &st.HoursOnCourt, &st.OnTimeRate, &st.NoShowRate,
	)
	if errors.Is(err, sql.ErrNoRows) {
		return models.UserStats{UserID: userID, OnTimeRate: 100}, nil
	}
	if err != nil {
		return models.UserStats{}, fmt.Errorf("query user stats: %w", err)
	}
	return st, nil
}

func (r *Repository) countUnreadNotifications(ctx context.Context, userID int64) (int, error) {
	var count int
	err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0`, userID).Scan(&count)
	if err != nil {
		return 0, fmt.Errorf("count unread notifications: %w", err)
	}
	return count, nil
}

func (r *Repository) GetHome(ctx context.Context, userID int64, city string) (models.HomeResponse, error) {
	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.HomeResponse{}, err
	}

	activeCity := NormalizePersian(city)
	if activeCity == "" {
		activeCity = user.City
	}

	unreadCount, err := r.countUnreadNotifications(ctx, userID)
	if err != nil {
		return models.HomeResponse{}, err
	}

	stats, err := r.getUserStats(ctx, userID)
	if err != nil {
		return models.HomeResponse{}, err
	}

	var upcomingActivities, availableVenues, activeClubs int
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM activities`).Scan(&upcomingActivities); err != nil {
		return models.HomeResponse{}, fmt.Errorf("count activities: %w", err)
	}
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM venues`).Scan(&availableVenues); err != nil {
		return models.HomeResponse{}, fmt.Errorf("count venues: %w", err)
	}
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM clubs`).Scan(&activeClubs); err != nil {
		return models.HomeResponse{}, fmt.Errorf("count clubs: %w", err)
	}

	cityRoot := extractCityRoot(activeCity)
	const featuredQuery = `
		SELECT
			a.id, a.title, a.sport, a.date_label, a.time_label, a.venue_name, a.city,
			a.price_toman, a.price_label, a.participants_count, a.max_participants,
			a.level_label, a.host_user_id, a.host_name, a.image_url, a.description,
			a.is_featured,
			EXISTS(
				SELECT 1 FROM activity_participants ap
				WHERE ap.activity_id = a.id AND ap.user_id = ?
			) AS is_joined,
			a.created_at
		FROM activities a
		WHERE (? = '' OR a.city LIKE '%' || ? || '%')
		ORDER BY
			CASE WHEN a.city = ? THEN 0 ELSE 1 END,
			a.is_featured DESC,
			a.id ASC
		LIMIT 6
	`
	rows, err := r.db.QueryContext(ctx, featuredQuery, userID, cityRoot, cityRoot, activeCity)
	if err != nil {
		return models.HomeResponse{}, fmt.Errorf("query featured activities: %w", err)
	}
	defer rows.Close()

	activities := make([]models.Activity, 0)
	for rows.Next() {
		a, err := scanActivity(rows)
		if err != nil {
			return models.HomeResponse{}, err
		}
		activities = append(activities, a)
	}
	if err := rows.Err(); err != nil {
		return models.HomeResponse{}, fmt.Errorf("iterate featured activities: %w", err)
	}

	offersResp, err := r.GetCustomizedOffers(ctx, userID, 4)
	if err != nil {
		return models.HomeResponse{}, err
	}

	return models.HomeResponse{
		User:               user,
		ActiveCity:         activeCity,
		UnreadCount:        unreadCount,
		FeaturedActivities: activities,
		QuickStats: models.QuickStats{
			MatchesPlayed:      stats.MatchesPlayed,
			HoursOnCourt:       stats.HoursOnCourt,
			OnTimeRate:         stats.OnTimeRate,
			NoShowRate:         stats.NoShowRate,
			UpcomingActivities: upcomingActivities,
			AvailableVenues:    availableVenues,
			ActiveClubs:        activeClubs,
		},
		Offers: offersResp.Offers,
	}, nil
}

func (r *Repository) ListActivities(ctx context.Context, userID int64, q, sport, city string) ([]models.Activity, error) {
	q = NormalizePersian(q)
	sport = NormalizePersian(sport)
	city = NormalizePersian(city)

	var sb strings.Builder
	sb.WriteString(`
		SELECT
			a.id, a.title, a.sport, a.date_label, a.time_label, a.venue_name, a.city,
			a.price_toman, a.price_label, a.participants_count, a.max_participants,
			a.level_label, a.host_user_id, a.host_name, a.image_url, a.description,
			a.is_featured,
			EXISTS(
				SELECT 1 FROM activity_participants ap
				WHERE ap.activity_id = a.id AND ap.user_id = ?
			) AS is_joined,
			a.created_at
		FROM activities a
		WHERE 1=1
	`)

	args := []any{userID}
	if q != "" {
		like := "%" + q + "%"
		sb.WriteString(` AND (a.title LIKE ? OR a.sport LIKE ? OR a.venue_name LIKE ? OR a.city LIKE ? OR a.description LIKE ?)`)
		args = append(args, like, like, like, like, like)
	}
	if !isAllFilter(sport) {
		sb.WriteString(` AND a.sport LIKE ?`)
		args = append(args, "%"+sport+"%")
	}
	if !isAllFilter(city) {
		sb.WriteString(` AND a.city LIKE ?`)
		args = append(args, "%"+city+"%")
	}

	sb.WriteString(` ORDER BY a.is_featured DESC, a.id DESC`)

	rows, err := r.db.QueryContext(ctx, sb.String(), args...)
	if err != nil {
		return nil, fmt.Errorf("list activities: %w", err)
	}
	defer rows.Close()

	activities := make([]models.Activity, 0)
	for rows.Next() {
		a, err := scanActivity(rows)
		if err != nil {
			return nil, err
		}
		activities = append(activities, a)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate activities: %w", err)
	}
	return activities, nil
}

func (r *Repository) CreateActivity(ctx context.Context, userID int64, req models.CreateActivityRequest) (models.Activity, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.Activity{}, fmt.Errorf("begin create activity tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	var hostName string
	if err := tx.QueryRowContext(ctx, `SELECT full_name FROM users WHERE id = ?`, userID).Scan(&hostName); err != nil {
		if errors.Is(err, sql.ErrNoRows) {
			return models.Activity{}, ErrNotFound
		}
		return models.Activity{}, fmt.Errorf("lookup host user: %w", err)
	}

	title := NormalizePersian(req.Title)
	sport := NormalizePersian(req.Sport)
	dateLabel := NormalizePersian(req.DateLabel)
	timeLabel := NormalizePersian(req.TimeLabel)
	venueName := NormalizePersian(req.VenueName)
	city := NormalizePersian(req.City)
	levelLabel := NormalizePersian(req.LevelLabel)
	if levelLabel == "" {
		levelLabel = "همه سطوح"
	}
	description := NormalizePersian(req.Description)
	imageURL := strings.TrimSpace(req.ImageURL)
	if imageURL == "" {
		imageURL = defaultActivityImage(sport)
	}
	priceLabel := FormatTomanLabel(req.PriceToman, " / نفر")

	const insertActivitySQL = `
		INSERT INTO activities (
			title, sport, date_label, time_label, venue_name, city,
			price_toman, price_label, participants_count, max_participants,
			level_label, host_user_id, host_name, image_url, description, is_featured
		)
		VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, ?, ?, 1)
	`
	res, err := tx.ExecContext(
		ctx, insertActivitySQL,
		title, sport, dateLabel, timeLabel, venueName, city,
		req.PriceToman, priceLabel, req.MaxParticipants,
		levelLabel, userID, hostName, imageURL, description,
	)
	if err != nil {
		return models.Activity{}, fmt.Errorf("insert activity: %w", err)
	}

	activityID, err := res.LastInsertId()
	if err != nil {
		return models.Activity{}, fmt.Errorf("get created activity id: %w", err)
	}

	if _, err := tx.ExecContext(
		ctx,
		`INSERT INTO activity_participants (activity_id, user_id) VALUES (?, ?)`,
		activityID, userID,
	); err != nil {
		return models.Activity{}, fmt.Errorf("insert host participant: %w", err)
	}

	notifMsg := fmt.Sprintf("رویداد «%s» در %s ثبت شد و برای عضویت باز است.", title, venueName)
	if err := insertNotificationTx(ctx, tx, userID, "فعالیت جدید ثبت شد", notifMsg, "activity"); err != nil {
		return models.Activity{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.Activity{}, fmt.Errorf("commit create activity tx: %w", err)
	}

	return r.getActivityByID(ctx, userID, activityID)
}

func (r *Repository) getActivityByID(ctx context.Context, userID, activityID int64) (models.Activity, error) {
	const query = `
		SELECT
			a.id, a.title, a.sport, a.date_label, a.time_label, a.venue_name, a.city,
			a.price_toman, a.price_label, a.participants_count, a.max_participants,
			a.level_label, a.host_user_id, a.host_name, a.image_url, a.description,
			a.is_featured,
			EXISTS(
				SELECT 1 FROM activity_participants ap
				WHERE ap.activity_id = a.id AND ap.user_id = ?
			) AS is_joined,
			a.created_at
		FROM activities a
		WHERE a.id = ?
	`
	row := r.db.QueryRowContext(ctx, query, userID, activityID)
	a, err := scanActivity(row)
	if errors.Is(err, sql.ErrNoRows) {
		return models.Activity{}, ErrNotFound
	}
	if err != nil {
		return models.Activity{}, fmt.Errorf("query activity %d: %w", activityID, err)
	}
	return a, nil
}

func (r *Repository) ToggleJoinActivity(ctx context.Context, userID, activityID int64) (models.JoinActivityResponse, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.JoinActivityResponse{}, fmt.Errorf("begin join activity tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	var title string
	var participantsCount, maxParticipants int
	err = tx.QueryRowContext(
		ctx,
		`SELECT title, participants_count, max_participants FROM activities WHERE id = ?`,
		activityID,
	).Scan(&title, &participantsCount, &maxParticipants)
	if errors.Is(err, sql.ErrNoRows) {
		return models.JoinActivityResponse{}, ErrNotFound
	}
	if err != nil {
		return models.JoinActivityResponse{}, fmt.Errorf("load activity for join: %w", err)
	}

	var exists int
	err = tx.QueryRowContext(
		ctx,
		`SELECT 1 FROM activity_participants WHERE activity_id = ? AND user_id = ?`,
		activityID, userID,
	).Scan(&exists)
	if err != nil && !errors.Is(err, sql.ErrNoRows) {
		return models.JoinActivityResponse{}, fmt.Errorf("check participant membership: %w", err)
	}
	alreadyJoined := err == nil

	var joined bool
	var message string

	if alreadyJoined {
		if _, err := tx.ExecContext(
			ctx,
			`DELETE FROM activity_participants WHERE activity_id = ? AND user_id = ?`,
			activityID, userID,
		); err != nil {
			return models.JoinActivityResponse{}, fmt.Errorf("leave activity: %w", err)
		}
		if _, err := tx.ExecContext(
			ctx,
			`UPDATE activities SET participants_count = MAX(0, participants_count - 1) WHERE id = ?`,
			activityID,
		); err != nil {
			return models.JoinActivityResponse{}, fmt.Errorf("decrement activity participants: %w", err)
		}
		if _, err := tx.ExecContext(
			ctx,
			`UPDATE user_stats SET matches_played = MAX(0, matches_played - 1), hours_on_court = MAX(0, hours_on_court - 1), updated_at = datetime('now') WHERE user_id = ?`,
			userID,
		); err != nil {
			return models.JoinActivityResponse{}, fmt.Errorf("decrement user stats: %w", err)
		}

		notifMsg := fmt.Sprintf("عضویت شما در «%s» لغو شد.", title)
		if err := insertNotificationTx(ctx, tx, userID, "لغو عضویت در فعالیت", notifMsg, "activity"); err != nil {
			return models.JoinActivityResponse{}, err
		}
		joined = false
		message = "عضویت شما در این فعالیت لغو شد."
	} else {
		if participantsCount >= maxParticipants {
			return models.JoinActivityResponse{}, ErrCapacityFull
		}
		if _, err := tx.ExecContext(
			ctx,
			`INSERT INTO activity_participants (activity_id, user_id) VALUES (?, ?)`,
			activityID, userID,
		); err != nil {
			return models.JoinActivityResponse{}, fmt.Errorf("join activity: %w", err)
		}
		if _, err := tx.ExecContext(
			ctx,
			`UPDATE activities SET participants_count = participants_count + 1 WHERE id = ?`,
			activityID,
		); err != nil {
			return models.JoinActivityResponse{}, fmt.Errorf("increment activity participants: %w", err)
		}
		if _, err := tx.ExecContext(
			ctx,
			`INSERT INTO user_stats (user_id, matches_played, hours_on_court, on_time_rate, no_show_rate)
			 VALUES (?, 1, 1, 100, 0)
			 ON CONFLICT(user_id) DO UPDATE SET
			   matches_played = matches_played + 1,
			   hours_on_court = hours_on_court + 1,
			   updated_at = datetime('now')`,
			userID,
		); err != nil {
			return models.JoinActivityResponse{}, fmt.Errorf("increment user stats: %w", err)
		}

		notifMsg := fmt.Sprintf("عضویت شما در «%s» تایید شد.", title)
		if err := insertNotificationTx(ctx, tx, userID, "عضویت در فعالیت", notifMsg, "activity"); err != nil {
			return models.JoinActivityResponse{}, err
		}
		joined = true
		message = "عضویت شما در فعالیت ثبت شد."
	}

	if err := tx.Commit(); err != nil {
		return models.JoinActivityResponse{}, fmt.Errorf("commit join activity tx: %w", err)
	}

	updatedActivity, err := r.getActivityByID(ctx, userID, activityID)
	if err != nil {
		return models.JoinActivityResponse{}, err
	}

	return models.JoinActivityResponse{
		ActivityID:        activityID,
		Joined:            joined,
		ParticipantsCount: updatedActivity.ParticipantsCount,
		Activity:          updatedActivity,
		Message:           message,
	}, nil
}

func (r *Repository) ListVenues(ctx context.Context, q, city, sport, featured, sortBy string) ([]models.Venue, error) {
	q = NormalizePersian(q)
	city = NormalizePersian(city)
	sport = NormalizePersian(sport)
	featured = strings.TrimSpace(strings.ToLower(featured))
	sortBy = strings.TrimSpace(strings.ToLower(sortBy))

	var sb strings.Builder
	sb.WriteString(`
		SELECT
			v.id, v.name, v.city, v.neighborhood, v.address,
			v.distance_km, v.distance_label, v.rating, v.reviews_count,
			v.price_from_toman, v.price_label,
			v.sports_json, v.facilities_json, v.available_slots_json,
			v.image_url, v.is_featured, v.open_hours, v.description
		FROM venues v
		WHERE 1=1
	`)

	var args []any
	if q != "" {
		like := "%" + q + "%"
		sb.WriteString(` AND (v.name LIKE ? OR v.neighborhood LIKE ? OR v.address LIKE ? OR v.city LIKE ? OR v.sports_json LIKE ?)`)
		args = append(args, like, like, like, like, like)
	}
	if !isAllFilter(city) {
		sb.WriteString(` AND v.city LIKE ?`)
		args = append(args, "%"+city+"%")
	}
	if !isAllFilter(sport) {
		sb.WriteString(` AND EXISTS (SELECT 1 FROM json_each(v.sports_json) WHERE json_each.value LIKE ?)`)
		args = append(args, "%"+sport+"%")
	}
	switch featured {
	case "true", "1":
		sb.WriteString(` AND v.is_featured = 1`)
	case "false", "0":
		sb.WriteString(` AND v.is_featured = 0`)
	}

	switch sortBy {
	case "rating":
		sb.WriteString(` ORDER BY v.rating DESC, v.reviews_count DESC, v.id ASC`)
	case "price_asc":
		sb.WriteString(` ORDER BY v.price_from_toman ASC, v.id ASC`)
	case "price_desc":
		sb.WriteString(` ORDER BY v.price_from_toman DESC, v.id ASC`)
	case "", "distance":
		sb.WriteString(` ORDER BY v.distance_km ASC, v.id ASC`)
	default:
		sb.WriteString(` ORDER BY v.distance_km ASC, v.id ASC`)
	}

	rows, err := r.db.QueryContext(ctx, sb.String(), args...)
	if err != nil {
		return nil, fmt.Errorf("list venues: %w", err)
	}
	defer rows.Close()

	venues := make([]models.Venue, 0)
	for rows.Next() {
		v, err := scanVenue(rows)
		if err != nil {
			return nil, err
		}
		venues = append(venues, v)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate venues: %w", err)
	}
	return venues, nil
}

func (r *Repository) GetVenueByID(ctx context.Context, userID, venueID int64, bookingDate string) (models.VenueDetailResponse, error) {
	const query = `
		SELECT
			v.id, v.name, v.city, v.neighborhood, v.address,
			v.distance_km, v.distance_label, v.rating, v.reviews_count,
			v.price_from_toman, v.price_label,
			v.sports_json, v.facilities_json, v.available_slots_json,
			v.image_url, v.is_featured, v.open_hours, v.description
		FROM venues v
		WHERE v.id = ?
	`
	row := r.db.QueryRowContext(ctx, query, venueID)
	v, err := scanVenue(row)
	if errors.Is(err, sql.ErrNoRows) {
		return models.VenueDetailResponse{}, ErrNotFound
	}
	if err != nil {
		return models.VenueDetailResponse{}, fmt.Errorf("query venue %d: %w", venueID, err)
	}

	bookingDate = NormalizePersian(bookingDate)
	bookedSlots, err := r.queryVenueBookedSlots(ctx, venueID, bookingDate, nil)
	if err != nil {
		return models.VenueDetailResponse{}, err
	}
	userBookedSlots, err := r.queryVenueBookedSlots(ctx, venueID, bookingDate, &userID)
	if err != nil {
		return models.VenueDetailResponse{}, err
	}

	return models.VenueDetailResponse{
		Venue:           v,
		BookedSlots:     bookedSlots,
		UserBookedSlots: userBookedSlots,
	}, nil
}

func (r *Repository) queryVenueBookedSlots(ctx context.Context, venueID int64, bookingDate string, userID *int64) ([]string, error) {
	var sb strings.Builder
	sb.WriteString(`SELECT DISTINCT slot_label FROM bookings WHERE venue_id = ? AND status = 'confirmed'`)
	args := []any{venueID}
	if bookingDate != "" {
		sb.WriteString(` AND booking_date = ?`)
		args = append(args, bookingDate)
	}
	if userID != nil {
		sb.WriteString(` AND user_id = ?`)
		args = append(args, *userID)
	}
	sb.WriteString(` ORDER BY id ASC`)

	rows, err := r.db.QueryContext(ctx, sb.String(), args...)
	if err != nil {
		return nil, fmt.Errorf("query booked slots: %w", err)
	}
	defer rows.Close()

	slots := make([]string, 0)
	for rows.Next() {
		var slot string
		if err := rows.Scan(&slot); err != nil {
			return nil, fmt.Errorf("scan booked slot: %w", err)
		}
		slots = append(slots, slot)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate booked slots: %w", err)
	}
	return slots, nil
}

func (r *Repository) CreateBooking(ctx context.Context, userID int64, req models.CreateBookingRequest) (models.Booking, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.Booking{}, fmt.Errorf("begin booking tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	var venueName string
	var priceToman int
	err = tx.QueryRowContext(
		ctx,
		`SELECT name, price_from_toman FROM venues WHERE id = ?`,
		req.VenueID,
	).Scan(&venueName, &priceToman)
	if errors.Is(err, sql.ErrNoRows) {
		return models.Booking{}, ErrNotFound
	}
	if err != nil {
		return models.Booking{}, fmt.Errorf("lookup venue for booking: %w", err)
	}

	slotLabel := NormalizePersian(req.SlotLabel)
	bookingDate := NormalizePersian(req.BookingDate)
	notes := NormalizePersian(req.Notes)

	var existingID int64
	err = tx.QueryRowContext(
		ctx,
		`SELECT id FROM bookings WHERE venue_id = ? AND booking_date = ? AND slot_label = ? AND status = 'confirmed'`,
		req.VenueID, bookingDate, slotLabel,
	).Scan(&existingID)
	if err == nil {
		return models.Booking{}, ErrConflict
	}
	if !errors.Is(err, sql.ErrNoRows) {
		return models.Booking{}, fmt.Errorf("check existing booking: %w", err)
	}

	res, err := tx.ExecContext(
		ctx,
		`INSERT INTO bookings (user_id, venue_id, slot_label, booking_date, price_toman, status, notes) VALUES (?, ?, ?, ?, ?, 'confirmed', ?)`,
		userID, req.VenueID, slotLabel, bookingDate, priceToman, notes,
	)
	if err != nil {
		if strings.Contains(err.Error(), "UNIQUE constraint") {
			return models.Booking{}, ErrConflict
		}
		return models.Booking{}, fmt.Errorf("insert booking: %w", err)
	}

	bookingID, err := res.LastInsertId()
	if err != nil {
		return models.Booking{}, fmt.Errorf("get booking id: %w", err)
	}

	notifMsg := fmt.Sprintf("رزرو شما در «%s» برای تاریخ %s بازه %s ثبت شد.", venueName, bookingDate, slotLabel)
	if err := insertNotificationTx(ctx, tx, userID, "رزرو زمین ثبت شد", notifMsg, "booking"); err != nil {
		return models.Booking{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.Booking{}, fmt.Errorf("commit booking tx: %w", err)
	}

	var b models.Booking
	err = r.db.QueryRowContext(
		ctx,
		`SELECT id, user_id, venue_id, slot_label, booking_date, price_toman, status, notes, created_at FROM bookings WHERE id = ?`,
		bookingID,
	).Scan(&b.ID, &b.UserID, &b.VenueID, &b.SlotLabel, &b.BookingDate, &b.PriceToman, &b.Status, &b.Notes, &b.CreatedAt)
	if err != nil {
		return models.Booking{}, fmt.Errorf("reload created booking: %w", err)
	}
	b.VenueName = venueName
	b.PriceLabel = FormatTomanLabel(b.PriceToman, "")
	return b, nil
}

func (r *Repository) ListClubs(ctx context.Context, userID int64, q, sport, city string) ([]models.Club, error) {
	q = NormalizePersian(q)
	sport = NormalizePersian(sport)
	city = NormalizePersian(city)

	var sb strings.Builder
	sb.WriteString(`
		SELECT
			c.id, c.name, c.sport, c.city, c.description, c.members_count,
			c.schedule_label, c.level_label, c.image_url,
			EXISTS(
				SELECT 1 FROM club_members cm
				WHERE cm.club_id = c.id AND cm.user_id = ?
			) AS is_joined
		FROM clubs c
		WHERE 1=1
	`)

	args := []any{userID}
	if q != "" {
		like := "%" + q + "%"
		sb.WriteString(` AND (c.name LIKE ? OR c.sport LIKE ? OR c.city LIKE ? OR c.description LIKE ?)`)
		args = append(args, like, like, like, like)
	}
	if !isAllFilter(sport) {
		sb.WriteString(` AND c.sport LIKE ?`)
		args = append(args, "%"+sport+"%")
	}
	if !isAllFilter(city) {
		sb.WriteString(` AND c.city LIKE ?`)
		args = append(args, "%"+city+"%")
	}

	sb.WriteString(` ORDER BY is_joined DESC, c.members_count DESC, c.id ASC`)

	rows, err := r.db.QueryContext(ctx, sb.String(), args...)
	if err != nil {
		return nil, fmt.Errorf("list clubs: %w", err)
	}
	defer rows.Close()

	clubs := make([]models.Club, 0)
	for rows.Next() {
		var c models.Club
		var joinedInt int
		if err := rows.Scan(
			&c.ID, &c.Name, &c.Sport, &c.City, &c.Description,
			&c.MembersCount, &c.ScheduleLabel, &c.LevelLabel, &c.ImageURL, &joinedInt,
		); err != nil {
			return nil, fmt.Errorf("scan club: %w", err)
		}
		c.IsJoined = joinedInt == 1
		clubs = append(clubs, c)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate clubs: %w", err)
	}
	return clubs, nil
}

func (r *Repository) ToggleJoinClub(ctx context.Context, userID, clubID int64) (models.JoinClubResponse, error) {
	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.JoinClubResponse{}, fmt.Errorf("begin join club tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	var c models.Club
	err = tx.QueryRowContext(
		ctx,
		`SELECT id, name, sport, city, description, members_count, schedule_label, level_label, image_url FROM clubs WHERE id = ?`,
		clubID,
	).Scan(
		&c.ID, &c.Name, &c.Sport, &c.City, &c.Description,
		&c.MembersCount, &c.ScheduleLabel, &c.LevelLabel, &c.ImageURL,
	)
	if errors.Is(err, sql.ErrNoRows) {
		return models.JoinClubResponse{}, ErrNotFound
	}
	if err != nil {
		return models.JoinClubResponse{}, fmt.Errorf("load club: %w", err)
	}

	var exists int
	err = tx.QueryRowContext(
		ctx,
		`SELECT 1 FROM club_members WHERE club_id = ? AND user_id = ?`,
		clubID, userID,
	).Scan(&exists)
	if err != nil && !errors.Is(err, sql.ErrNoRows) {
		return models.JoinClubResponse{}, fmt.Errorf("check club membership: %w", err)
	}
	alreadyJoined := err == nil

	var message string
	if alreadyJoined {
		if _, err := tx.ExecContext(
			ctx,
			`DELETE FROM club_members WHERE club_id = ? AND user_id = ?`,
			clubID, userID,
		); err != nil {
			return models.JoinClubResponse{}, fmt.Errorf("leave club member: %w", err)
		}
		c.IsJoined = false
		if c.MembersCount > 0 {
			c.MembersCount--
		}
		if _, err := tx.ExecContext(
			ctx,
			`UPDATE clubs SET members_count = MAX(0, members_count - 1) WHERE id = ?`,
			clubID,
		); err != nil {
			return models.JoinClubResponse{}, fmt.Errorf("leave club: %w", err)
		}
		message = "عضویت شما در باشگاه لغو شد."
	} else {
		if _, err := tx.ExecContext(
			ctx,
			`INSERT INTO club_members (club_id, user_id) VALUES (?, ?)`,
			clubID, userID,
		); err != nil {
			return models.JoinClubResponse{}, fmt.Errorf("insert club member: %w", err)
		}
		c.IsJoined = true
		c.MembersCount++
		if _, err := tx.ExecContext(
			ctx,
			`UPDATE clubs SET members_count = members_count + 1 WHERE id = ?`,
			clubID,
		); err != nil {
			return models.JoinClubResponse{}, fmt.Errorf("join club: %w", err)
		}
		message = "عضویت شما در باشگاه ثبت شد."
	}

	if err := tx.Commit(); err != nil {
		return models.JoinClubResponse{}, fmt.Errorf("commit join club tx: %w", err)
	}

	return models.JoinClubResponse{
		Club:         c,
		Joined:       c.IsJoined,
		MembersCount: c.MembersCount,
		Message:      message,
	}, nil
}

func (r *Repository) ListStandings(ctx context.Context, userID int64, sport string) ([]models.Standing, error) {
	sport = NormalizePersian(sport)

	var sb strings.Builder
	sb.WriteString(`
		SELECT id, rank, user_id, player_name, city, sport, matches_played, wins, points, win_rate, avatar_url
		FROM standings
		WHERE 1=1
	`)
	var args []any
	if !isAllFilter(sport) {
		sb.WriteString(` AND sport LIKE ?`)
		args = append(args, "%"+sport+"%")
	}
	sb.WriteString(` ORDER BY rank ASC, points DESC, id ASC`)

	rows, err := r.db.QueryContext(ctx, sb.String(), args...)
	if err != nil {
		return nil, fmt.Errorf("list standings: %w", err)
	}
	defer rows.Close()

	standings := make([]models.Standing, 0)
	for rows.Next() {
		var s models.Standing
		var uid sql.NullInt64
		if err := rows.Scan(
			&s.ID, &s.Rank, &uid, &s.PlayerName, &s.City, &s.Sport,
			&s.MatchesPlayed, &s.Wins, &s.Points, &s.WinRate, &s.AvatarURL,
		); err != nil {
			return nil, fmt.Errorf("scan standing: %w", err)
		}
		if uid.Valid {
			val := uid.Int64
			s.UserID = &val
			s.IsCurrentUser = val == userID
		}
		standings = append(standings, s)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate standings: %w", err)
	}
	return standings, nil
}

func (r *Repository) ListNotifications(ctx context.Context, userID int64, unreadOnly bool) (models.NotificationsResponse, error) {
	unreadCount, err := r.countUnreadNotifications(ctx, userID)
	if err != nil {
		return models.NotificationsResponse{}, err
	}

	var sb strings.Builder
	sb.WriteString(`
		SELECT id, user_id, title, message, type, time_label, is_read, created_at
		FROM notifications
		WHERE user_id = ?
	`)
	if unreadOnly {
		sb.WriteString(` AND is_read = 0`)
	}
	sb.WriteString(` ORDER BY is_read ASC, id DESC`)

	rows, err := r.db.QueryContext(ctx, sb.String(), userID)
	if err != nil {
		return models.NotificationsResponse{}, fmt.Errorf("list notifications: %w", err)
	}
	defer rows.Close()

	notifs := make([]models.Notification, 0)
	for rows.Next() {
		var n models.Notification
		var isReadInt int
		if err := rows.Scan(
			&n.ID, &n.UserID, &n.Title, &n.Message, &n.Type, &n.TimeLabel, &isReadInt, &n.CreatedAt,
		); err != nil {
			return models.NotificationsResponse{}, fmt.Errorf("scan notification: %w", err)
		}
		n.IsRead = isReadInt == 1
		notifs = append(notifs, n)
	}
	if err := rows.Err(); err != nil {
		return models.NotificationsResponse{}, fmt.Errorf("iterate notifications: %w", err)
	}

	return models.NotificationsResponse{
		Notifications: notifs,
		UnreadCount:   unreadCount,
		Total:         len(notifs),
	}, nil
}

func (r *Repository) MarkNotificationRead(ctx context.Context, userID, notifID int64) (models.MarkNotificationReadResponse, error) {
	res, err := r.db.ExecContext(
		ctx,
		`UPDATE notifications SET is_read = 1 WHERE id = ? AND user_id = ?`,
		notifID, userID,
	)
	if err != nil {
		return models.MarkNotificationReadResponse{}, fmt.Errorf("mark notification read: %w", err)
	}
	affected, err := res.RowsAffected()
	if err != nil {
		return models.MarkNotificationReadResponse{}, fmt.Errorf("check affected notifications: %w", err)
	}
	if affected == 0 {
		return models.MarkNotificationReadResponse{}, ErrNotFound
	}

	var n models.Notification
	var isReadInt int
	err = r.db.QueryRowContext(
		ctx,
		`SELECT id, user_id, title, message, type, time_label, is_read, created_at FROM notifications WHERE id = ? AND user_id = ?`,
		notifID, userID,
	).Scan(&n.ID, &n.UserID, &n.Title, &n.Message, &n.Type, &n.TimeLabel, &isReadInt, &n.CreatedAt)
	if err != nil {
		return models.MarkNotificationReadResponse{}, fmt.Errorf("reload notification: %w", err)
	}
	n.IsRead = isReadInt == 1

	unreadCount, err := r.countUnreadNotifications(ctx, userID)
	if err != nil {
		return models.MarkNotificationReadResponse{}, err
	}

	return models.MarkNotificationReadResponse{
		Notification: n,
		UnreadCount:  unreadCount,
	}, nil
}

func (r *Repository) MarkAllNotificationsRead(ctx context.Context, userID int64) (models.MarkAllReadResponse, error) {
	res, err := r.db.ExecContext(
		ctx,
		`UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0`,
		userID,
	)
	if err != nil {
		return models.MarkAllReadResponse{}, fmt.Errorf("mark all notifications read: %w", err)
	}
	updated, err := res.RowsAffected()
	if err != nil {
		return models.MarkAllReadResponse{}, fmt.Errorf("count updated notifications: %w", err)
	}

	return models.MarkAllReadResponse{
		UnreadCount: 0,
		Updated:     updated,
		Message:     "همه اعلان‌ها خوانده شد.",
	}, nil
}

func (r *Repository) GetProfile(ctx context.Context, userID int64) (models.ProfileResponse, error) {
	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.ProfileResponse{}, err
	}
	stats, err := r.getUserStats(ctx, userID)
	if err != nil {
		return models.ProfileResponse{}, err
	}
	badgesResp, err := r.ListBadges(ctx, userID)
	if err != nil {
		return models.ProfileResponse{}, err
	}

	return models.ProfileResponse{
		User:   user,
		Stats:  stats,
		Badges: badgesResp.Badges,
		Survey: buildUserSurvey(user),
	}, nil
}

func (r *Repository) UpdateProfile(ctx context.Context, userID int64, req models.UpdateProfileRequest) (models.User, error) {
	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.User{}, err
	}

	if req.FullName != nil {
		name := NormalizePersian(*req.FullName)
		if name == "" {
			return models.User{}, fmt.Errorf("%w: نام کامل نمی‌تواند خالی باشد", ErrValidation)
		}
		user.FullName = name
	}
	if req.City != nil {
		city := NormalizePersian(*req.City)
		if city == "" {
			return models.User{}, fmt.Errorf("%w: شهر نمی‌تواند خالی باشد", ErrValidation)
		}
		user.City = city
	}
	if req.Bio != nil {
		user.Bio = NormalizePersian(*req.Bio)
	}

	if _, err := r.db.ExecContext(
		ctx,
		`UPDATE users SET full_name = ?, city = ?, bio = ?, updated_at = datetime('now') WHERE id = ?`,
		user.FullName, user.City, user.Bio, userID,
	); err != nil {
		return models.User{}, fmt.Errorf("update profile: %w", err)
	}

	return r.getUserByID(ctx, userID)
}

func (r *Repository) ListBadges(ctx context.Context, userID int64) (models.BadgesResponse, error) {
	const query = `
		SELECT b.id, b.slug, b.title, b.description, b.icon_name, b.color_hex, b.requirement, ub.earned_at
		FROM badges b
		LEFT JOIN user_badges ub ON ub.badge_id = b.id AND ub.user_id = ?
		ORDER BY CASE WHEN ub.earned_at IS NOT NULL THEN 0 ELSE 1 END, b.id ASC
	`
	rows, err := r.db.QueryContext(ctx, query, userID)
	if err != nil {
		return models.BadgesResponse{}, fmt.Errorf("list badges: %w", err)
	}
	defer rows.Close()

	badges := make([]models.Badge, 0)
	earnedCount := 0
	for rows.Next() {
		var b models.Badge
		var earnedAt sql.NullString
		if err := rows.Scan(
			&b.ID, &b.Slug, &b.Title, &b.Description, &b.IconName, &b.ColorHex, &b.Requirement, &earnedAt,
		); err != nil {
			return models.BadgesResponse{}, fmt.Errorf("scan badge: %w", err)
		}
		if earnedAt.Valid {
			b.Earned = true
			b.EarnedAt = earnedAt.String
			earnedCount++
		}
		badges = append(badges, b)
	}
	if err := rows.Err(); err != nil {
		return models.BadgesResponse{}, fmt.Errorf("iterate badges: %w", err)
	}

	return models.BadgesResponse{
		Badges:      badges,
		EarnedCount: earnedCount,
		Total:       len(badges),
	}, nil
}

func insertNotificationTx(ctx context.Context, tx *sql.Tx, userID int64, title, message, notifType string) error {
	_, err := tx.ExecContext(
		ctx,
		`INSERT INTO notifications (user_id, title, message, type, time_label, is_read) VALUES (?, ?, ?, ?, 'هم‌اکنون', 0)`,
		userID, title, message, notifType,
	)
	if err != nil {
		return fmt.Errorf("insert notification: %w", err)
	}
	return nil
}

type rowScanner interface {
	Scan(dest ...any) error
}

func scanActivity(s rowScanner) (models.Activity, error) {
	var a models.Activity
	var hostUID sql.NullInt64
	var isFeaturedInt, isJoinedInt int

	if err := s.Scan(
		&a.ID, &a.Title, &a.Sport, &a.DateLabel, &a.TimeLabel, &a.VenueName, &a.City,
		&a.PriceToman, &a.PriceLabel, &a.ParticipantsCount, &a.MaxParticipants,
		&a.LevelLabel, &hostUID, &a.HostName, &a.ImageURL, &a.Description,
		&isFeaturedInt, &isJoinedInt, &a.CreatedAt,
	); err != nil {
		return models.Activity{}, err
	}
	if hostUID.Valid {
		val := hostUID.Int64
		a.HostUserID = &val
	}
	a.IsFeatured = isFeaturedInt == 1
	a.IsJoined = isJoinedInt == 1
	return a, nil
}

func scanVenue(s rowScanner) (models.Venue, error) {
	var v models.Venue
	var sportsJSON, facilitiesJSON, slotsJSON string
	var isFeaturedInt int

	if err := s.Scan(
		&v.ID, &v.Name, &v.City, &v.Neighborhood, &v.Address,
		&v.DistanceKM, &v.DistanceLabel, &v.Rating, &v.ReviewsCount,
		&v.PriceFromToman, &v.PriceLabel,
		&sportsJSON, &facilitiesJSON, &slotsJSON,
		&v.ImageURL, &isFeaturedInt, &v.OpenHours, &v.Description,
	); err != nil {
		return models.Venue{}, err
	}
	v.Sports = decodeStringSlice(sportsJSON)
	v.Facilities = decodeStringSlice(facilitiesJSON)
	v.AvailableSlots = decodeStringSlice(slotsJSON)
	v.IsFeatured = isFeaturedInt == 1
	return v, nil
}
