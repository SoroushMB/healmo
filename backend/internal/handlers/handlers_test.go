package handlers_test

import (
	"bytes"
	"database/sql"
	"encoding/json"
	"io"
	"log/slog"
	"net/http"
	"net/http/httptest"
	"net/smtp"
	"path/filepath"
	"strings"
	"testing"
	"time"

	"healmo-backend/internal/db"
	"healmo-backend/internal/handlers"
	"healmo-backend/internal/mailer"
	"healmo-backend/internal/models"
	"healmo-backend/internal/repository"
)

func setupTestApp(t *testing.T) (http.Handler, *sql.DB) {
	t.Helper()
	return setupTestAppWithMailer(t, nil)
}

func setupTestAppWithMailer(t *testing.T, mail *mailer.Mailer) (http.Handler, *sql.DB) {
	t.Helper()

	dbPath := filepath.Join(t.TempDir(), "healmo-test.db")
	conn, err := db.OpenAndInit(dbPath)
	if err != nil {
		t.Fatalf("open and init test db: %v", err)
	}
	t.Cleanup(func() {
		_ = conn.Close()
	})

	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	repo := repository.New(conn)
	h := handlers.New(repo, mail, logger)
	return h.Routes([]string{"http://localhost:3000", "http://127.0.0.1:3000"}), conn
}

func performRequest(t *testing.T, router http.Handler, method, target string, body any, headers map[string]string, cookies ...*http.Cookie) *httptest.ResponseRecorder {
	t.Helper()

	var bodyReader io.Reader
	if body != nil {
		raw, err := json.Marshal(body)
		if err != nil {
			t.Fatalf("marshal request body: %v", err)
		}
		bodyReader = bytes.NewReader(raw)
	}

	req := httptest.NewRequest(method, target, bodyReader)
	if body != nil {
		req.Header.Set("Content-Type", "application/json")
	}
	for k, v := range headers {
		req.Header.Set(k, v)
	}
	for _, c := range cookies {
		req.AddCookie(c)
	}

	rr := httptest.NewRecorder()
	router.ServeHTTP(rr, req)
	return rr
}

func decodeBody[T any](t *testing.T, rr *httptest.ResponseRecorder) T {
	t.Helper()
	var out T
	if err := json.Unmarshal(rr.Body.Bytes(), &out); err != nil {
		t.Fatalf("decode response JSON (%s): %v", rr.Body.String(), err)
	}
	return out
}

func authenticateViaOTP(t *testing.T, router http.Handler, email string) (models.VerifyOTPResponse, *http.Cookie) {
	t.Helper()

	reqRR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: email,
	}, nil)
	if reqRR.Code != http.StatusOK {
		t.Fatalf("POST /api/auth/request-otp status %d: %s", reqRR.Code, reqRR.Body.String())
	}
	otpResp := decodeBody[models.RequestOTPResponse](t, reqRR)
	if otpResp.DevOTP == "" {
		t.Fatalf("expected non-empty dev_otp in preview mode")
	}

	verRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: email,
		Code:  otpResp.DevOTP,
	}, nil)
	if verRR.Code != http.StatusOK {
		t.Fatalf("POST /api/auth/verify-otp status %d: %s", verRR.Code, verRR.Body.String())
	}

	var sessionCookie *http.Cookie
	for _, c := range verRR.Result().Cookies() {
		if c.Name == handlers.SessionCookieName {
			sessionCookie = c
			break
		}
	}
	if sessionCookie == nil {
		t.Fatalf("expected %s cookie on verify-otp response", handlers.SessionCookieName)
	}

	return decodeBody[models.VerifyOTPResponse](t, verRR), sessionCookie
}

func authHeaders(token string) map[string]string {
	return map[string]string{
		"Authorization": "Bearer " + token,
	}
}

func TestHealthAndCORS(t *testing.T) {
	router, _ := setupTestApp(t)

	rr := performRequest(t, router, http.MethodGet, "/api/health", nil, map[string]string{
		"Origin": "http://localhost:3000",
	})
	if rr.Code != http.StatusOK {
		t.Fatalf("expected status 200, got %d", rr.Code)
	}
	if got := rr.Header().Get("Access-Control-Allow-Origin"); got != "http://localhost:3000" {
		t.Fatalf("expected CORS header http://localhost:3000, got %q", got)
	}
	if got := rr.Header().Get("Access-Control-Allow-Credentials"); got != "true" {
		t.Fatalf("expected Access-Control-Allow-Credentials=true, got %q", got)
	}
	if got := rr.Header().Get("Access-Control-Allow-Headers"); !strings.Contains(got, "Authorization") {
		t.Fatalf("expected Authorization in Access-Control-Allow-Headers, got %q", got)
	}

	resp := decodeBody[models.HealthResponse](t, rr)
	if resp.Status != "ok" || resp.Service != "healmo-backend" {
		t.Fatalf("unexpected health response: %+v", resp)
	}

	preflight := performRequest(t, router, http.MethodOptions, "/api/activities", nil, map[string]string{
		"Origin": "http://127.0.0.1:3000",
	})
	if preflight.Code != http.StatusNoContent {
		t.Fatalf("expected 204 preflight, got %d", preflight.Code)
	}
	if got := preflight.Header().Get("Access-Control-Allow-Origin"); got != "http://127.0.0.1:3000" {
		t.Fatalf("expected CORS header http://127.0.0.1:3000, got %q", got)
	}
	if got := preflight.Header().Get("Access-Control-Allow-Credentials"); got != "true" {
		t.Fatalf("expected preflight Access-Control-Allow-Credentials=true, got %q", got)
	}

	disallowed := performRequest(t, router, http.MethodGet, "/api/health", nil, map[string]string{
		"Origin": "http://evil.example",
	})
	if got := disallowed.Header().Get("Access-Control-Allow-Origin"); got != "" {
		t.Fatalf("expected empty CORS header for disallowed origin, got %q", got)
	}
}

func TestAuthRequiredProtection(t *testing.T) {
	router, _ := setupTestApp(t)

	protected := []struct {
		method string
		path   string
		body   any
	}{
		{http.MethodGet, "/api/auth/me", nil},
		{http.MethodPost, "/api/auth/survey", map[string]any{"preferred_sports": []string{"پدل"}, "goal": "ورزش"}},
		{http.MethodGet, "/api/offers", nil},
		{http.MethodGet, "/api/home", nil},
		{http.MethodGet, "/api/activities", nil},
		{http.MethodPost, "/api/activities", map[string]any{}},
		{http.MethodPost, "/api/activities/1/join", nil},
		{http.MethodGet, "/api/venues", nil},
		{http.MethodGet, "/api/venues/1", nil},
		{http.MethodPost, "/api/bookings", map[string]any{}},
		{http.MethodGet, "/api/clubs", nil},
		{http.MethodPost, "/api/clubs/1/join", nil},
		{http.MethodGet, "/api/standings", nil},
		{http.MethodGet, "/api/notifications", nil},
		{http.MethodPatch, "/api/notifications/1/read", nil},
		{http.MethodPost, "/api/notifications/read-all", nil},
		{http.MethodGet, "/api/profile", nil},
		{http.MethodPatch, "/api/profile", map[string]any{}},
		{http.MethodGet, "/api/badges", nil},
	}

	for _, tc := range protected {
		rr := performRequest(t, router, tc.method, tc.path, tc.body, nil)
		if rr.Code != http.StatusUnauthorized {
			t.Fatalf("%s %s without auth expected 401, got %d (%s)", tc.method, tc.path, rr.Code, rr.Body.String())
		}
		errBody := decodeBody[models.ErrorResponse](t, rr)
		if errBody.Error == "" {
			t.Fatalf("%s %s expected JSON error message", tc.method, tc.path)
		}

		badTokenRR := performRequest(t, router, tc.method, tc.path, tc.body, authHeaders("invalid-token-123"))
		if badTokenRR.Code != http.StatusUnauthorized {
			t.Fatalf("%s %s with bad token expected 401, got %d", tc.method, tc.path, badTokenRR.Code)
		}
	}
}

func TestOTPFlowWithPersianDigitsOutboxCookieAndLogout(t *testing.T) {
	router, conn := setupTestApp(t)

	reqRR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "  Arman@Healmo.IR  ",
	}, nil)
	if reqRR.Code != http.StatusOK {
		t.Fatalf("request-otp status %d: %s", reqRR.Code, reqRR.Body.String())
	}
	reqResp := decodeBody[models.RequestOTPResponse](t, reqRR)
	if reqResp.Email != "arman@healmo.ir" {
		t.Fatalf("expected normalized email arman@healmo.ir, got %q", reqResp.Email)
	}
	if reqResp.ExpiresInSeconds != 600 || reqResp.DeliveryMode != mailer.DeliveryModePreview {
		t.Fatalf("unexpected otp metadata: %+v", reqResp)
	}
	if len(reqResp.DevOTP) != 4 || !strings.Contains(reqResp.EmailPreviewHTML, `dir="rtl" lang="fa"`) {
		t.Fatalf("expected 4-digit dev_otp and Persian RTL preview HTML")
	}

	// Verify email_outbox stored the rendered HTML email and otp_preview.
	var outboxCount int
	var outboxPreview, outboxMode string
	if err := conn.QueryRow(
		`SELECT COUNT(*), MAX(otp_preview), MAX(delivery_mode) FROM email_outbox WHERE recipient_email = ?`,
		"arman@healmo.ir",
	).Scan(&outboxCount, &outboxPreview, &outboxMode); err != nil {
		t.Fatalf("query email_outbox: %v", err)
	}
	if outboxCount != 1 || outboxPreview != reqResp.DevOTP || outboxMode != mailer.DeliveryModePreview {
		t.Fatalf("unexpected email_outbox record: count=%d preview=%q mode=%q", outboxCount, outboxPreview, outboxMode)
	}

	// Verify OTP using Persian digits (۰-۹).
	persianOTP := repository.ToPersianDigits(reqResp.DevOTP)
	verRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "arman@healmo.ir",
		Code:  persianOTP,
	}, nil)
	if verRR.Code != http.StatusOK {
		t.Fatalf("verify-otp with Persian digits failed (%d): %s", verRR.Code, verRR.Body.String())
	}
	verResp := decodeBody[models.VerifyOTPResponse](t, verRR)
	if verResp.Token == "" || verResp.User.ID != 1 || verResp.IsNewUser || verResp.NeedsSurvey {
		t.Fatalf("unexpected verify response for seeded user 1: %+v", verResp)
	}

	var sessionCookie *http.Cookie
	for _, c := range verRR.Result().Cookies() {
		if c.Name == handlers.SessionCookieName {
			sessionCookie = c
			break
		}
	}
	if sessionCookie == nil || !sessionCookie.HttpOnly || sessionCookie.Path != "/" || sessionCookie.SameSite != http.SameSiteLaxMode {
		t.Fatalf("unexpected session cookie attributes: %+v", sessionCookie)
	}

	// Cookie auth works on GET /api/auth/me.
	meCookieRR := performRequest(t, router, http.MethodGet, "/api/auth/me", nil, nil, sessionCookie)
	if meCookieRR.Code != http.StatusOK {
		t.Fatalf("GET /api/auth/me with cookie failed (%d): %s", meCookieRR.Code, meCookieRR.Body.String())
	}
	meResp := decodeBody[models.AuthMeResponse](t, meCookieRR)
	if meResp.User.Email != "arman@healmo.ir" || meResp.NeedsSurvey {
		t.Fatalf("unexpected /api/auth/me response: %+v", meResp)
	}

	// Verify Arabic-Indic digits (٠-٩) normalization on a second OTP request.
	req2RR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "arabicdigits@example.com",
	}, nil)
	req2Resp := decodeBody[models.RequestOTPResponse](t, req2RR)
	var arabicCode strings.Builder
	for _, r := range req2Resp.DevOTP {
		arabicCode.WriteRune(rune('٠' + (r - '0')))
	}
	ver2RR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "arabicdigits@example.com",
		Code:  arabicCode.String(),
	}, nil)
	if ver2RR.Code != http.StatusOK {
		t.Fatalf("verify-otp with Arabic-Indic digits failed (%d): %s", ver2RR.Code, ver2RR.Body.String())
	}

	// Logout revokes token and clears cookie.
	logoutRR := performRequest(t, router, http.MethodPost, "/api/auth/logout", nil, authHeaders(verResp.Token))
	if logoutRR.Code != http.StatusOK {
		t.Fatalf("logout failed (%d): %s", logoutRR.Code, logoutRR.Body.String())
	}
	afterLogoutRR := performRequest(t, router, http.MethodGet, "/api/auth/me", nil, authHeaders(verResp.Token))
	if afterLogoutRR.Code != http.StatusUnauthorized {
		t.Fatalf("expected 401 after logout, got %d", afterLogoutRR.Code)
	}
}

func TestOTPSecurityLimitsAndSMTPMode(t *testing.T) {
	// 1. Test invalid email, wrong attempts limit (5), expiration, and reuse.
	router, conn := setupTestApp(t)

	badEmailRR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "not-an-email",
	}, nil)
	if badEmailRR.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 for invalid email, got %d", badEmailRR.Code)
	}

	reqRR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "limit@example.com",
	}, nil)
	reqResp := decodeBody[models.RequestOTPResponse](t, reqRR)

	wrongCode := "0000"
	if reqResp.DevOTP == "0000" {
		wrongCode = "9999"
	}
	for i := 1; i <= 4; i++ {
		rr := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
			Email: "limit@example.com",
			Code:  wrongCode,
		}, nil)
		if rr.Code != http.StatusUnauthorized {
			t.Fatalf("attempt %d expected 401, got %d", i, rr.Code)
		}
	}
	fifthRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "limit@example.com",
		Code:  wrongCode,
	}, nil)
	if fifthRR.Code != http.StatusTooManyRequests {
		t.Fatalf("5th failed attempt expected 429, got %d", fifthRR.Code)
	}
	// Even the valid code must now fail because OTP was locked at 5 attempts.
	afterLockRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "limit@example.com",
		Code:  reqResp.DevOTP,
	}, nil)
	if afterLockRR.Code != http.StatusUnauthorized && afterLockRR.Code != http.StatusTooManyRequests {
		t.Fatalf("expected locked OTP to reject valid code, got %d", afterLockRR.Code)
	}

	// Test expired OTP rejection.
	reqExpRR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "expired@example.com",
	}, nil)
	reqExpResp := decodeBody[models.RequestOTPResponse](t, reqExpRR)
	past := time.Now().UTC().Add(-15 * time.Minute).Format(time.RFC3339)
	if _, err := conn.Exec(`UPDATE otp_codes SET expires_at = ? WHERE email = ? AND used = 0`, past, "expired@example.com"); err != nil {
		t.Fatalf("force expire otp: %v", err)
	}
	expVerRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "expired@example.com",
		Code:  reqExpResp.DevOTP,
	}, nil)
	if expVerRR.Code != http.StatusUnauthorized {
		t.Fatalf("expected 401 for expired otp, got %d", expVerRR.Code)
	}

	// Test reuse rejection.
	reqOnceRR := performRequest(t, router, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "once@example.com",
	}, nil)
	reqOnceResp := decodeBody[models.RequestOTPResponse](t, reqOnceRR)
	okRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "once@example.com",
		Code:  reqOnceResp.DevOTP,
	}, nil)
	if okRR.Code != http.StatusOK {
		t.Fatalf("first verify failed: %d", okRR.Code)
	}
	reuseRR := performRequest(t, router, http.MethodPost, "/api/auth/verify-otp", models.VerifyOTPRequest{
		Email: "once@example.com",
		Code:  reqOnceResp.DevOTP,
	}, nil)
	if reuseRR.Code != http.StatusUnauthorized {
		t.Fatalf("expected 401 when reusing otp, got %d", reuseRR.Code)
	}

	// 2. Test SMTP mode hides dev_otp and email_preview_html.
	smtpLogger := slog.New(slog.NewTextHandler(io.Discard, nil))
	smtpMail := mailer.New(mailer.Config{
		Host: "smtp.healmo.ir",
		Port: "587",
		From: "no-reply@healmo.ir",
	}, smtpLogger)
	var sentCount int
	smtpMail.SetSendMailFunc(func(addr string, a smtp.Auth, from string, to []string, msg []byte) error {
		sentCount++
		return nil
	})
	smtpRouter, smtpConn := setupTestAppWithMailer(t, smtpMail)
	smtpReqRR := performRequest(t, smtpRouter, http.MethodPost, "/api/auth/request-otp", models.RequestOTPRequest{
		Email: "prod@example.com",
	}, nil)
	if smtpReqRR.Code != http.StatusOK {
		t.Fatalf("smtp request-otp failed (%d): %s", smtpReqRR.Code, smtpReqRR.Body.String())
	}
	if sentCount != 1 {
		t.Fatalf("expected 1 SMTP send call, got %d", sentCount)
	}
	smtpResp := decodeBody[models.RequestOTPResponse](t, smtpReqRR)
	if smtpResp.DeliveryMode != mailer.DeliveryModeSMTP {
		t.Fatalf("expected smtp delivery_mode, got %q", smtpResp.DeliveryMode)
	}
	if smtpResp.DevOTP != "" || smtpResp.EmailPreviewHTML != "" {
		t.Fatalf("expected dev_otp and email_preview_html to be omitted in SMTP mode")
	}
	var savedPreview string
	if err := smtpConn.QueryRow(`SELECT otp_preview FROM email_outbox WHERE recipient_email = 'prod@example.com'`).Scan(&savedPreview); err != nil {
		t.Fatalf("query smtp outbox: %v", err)
	}
	if savedPreview != "" {
		t.Fatalf("expected empty otp_preview in SMTP mode, got %q", savedPreview)
	}
}

func TestNewUserOnboardingSurveyAndCustomizedOffers(t *testing.T) {
	router, conn := setupTestApp(t)

	auth, _ := authenticateViaOTP(t, router, "negar@example.com")
	if !auth.IsNewUser || !auth.NeedsSurvey {
		t.Fatalf("expected is_new_user=true and needs_survey=true, got %+v", auth)
	}
	if auth.User.FullName != "عضو جدید هیلمو" || auth.User.City != "تهران، سعادت‌آباد" {
		t.Fatalf("unexpected new user defaults: %+v", auth.User)
	}

	// Per-user isolation checks: user 2 gets 3 welcome notifications, 0 earned badges, 0 stats.
	notifsRR := performRequest(t, router, http.MethodGet, "/api/notifications", nil, authHeaders(auth.Token))
	notifs := decodeBody[models.NotificationsResponse](t, notifsRR)
	if notifs.Total != 3 || notifs.UnreadCount != 3 {
		t.Fatalf("expected 3 unread welcome notifications for new user, got total=%d unread=%d", notifs.Total, notifs.UnreadCount)
	}

	badgesRR := performRequest(t, router, http.MethodGet, "/api/badges", nil, authHeaders(auth.Token))
	badges := decodeBody[models.BadgesResponse](t, badgesRR)
	if badges.EarnedCount != 0 {
		t.Fatalf("expected 0 earned badges for new user, got %d", badges.EarnedCount)
	}

	clubsRR := performRequest(t, router, http.MethodGet, "/api/clubs", nil, authHeaders(auth.Token))
	clubs := decodeBody[models.ClubsResponse](t, clubsRR)
	for _, c := range clubs.Clubs {
		if c.IsJoined {
			t.Fatalf("expected new user not joined to club %d", c.ID)
		}
	}

	// Survey validation rejects empty sports or goal.
	badSurveyRR := performRequest(t, router, http.MethodPost, "/api/auth/survey", models.SubmitSurveyRequest{
		FullName: "نگار رضایی",
		City:     "تهران، الهیه",
		Goal:     "تندرستی",
	}, authHeaders(auth.Token))
	if badSurveyRR.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 when preferred_sports empty, got %d", badSurveyRR.Code)
	}

	badGoalRR := performRequest(t, router, http.MethodPost, "/api/auth/survey", models.SubmitSurveyRequest{
		PreferredSports: []string{"یوگا و تندرستی"},
	}, authHeaders(auth.Token))
	if badGoalRR.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 when goal empty, got %d", badGoalRR.Code)
	}

	// Submit valid survey for yoga/pilates in Elahieh morning.
	surveyRR := performRequest(t, router, http.MethodPost, "/api/auth/survey", models.SubmitSurveyRequest{
		FullName:        "نگار رضایی",
		City:            "تهران، الهیه",
		PreferredSports: []string{"یوگا و تندرستی", "پیلاتس"},
		Goal:            "تندرستی، انعطاف و آرامش ذهن",
		PreferredTime:   "صبحگاهی",
		LevelLabel:      "مقدماتی",
		WeeklyFrequency: 4,
	}, authHeaders(auth.Token))
	if surveyRR.Code != http.StatusOK {
		t.Fatalf("POST /api/auth/survey failed (%d): %s", surveyRR.Code, surveyRR.Body.String())
	}
	surveyResp := decodeBody[models.SubmitSurveyResponse](t, surveyRR)
	if !surveyResp.User.OnboardingCompleted || surveyResp.User.FullName != "نگار رضایی" {
		t.Fatalf("expected survey completed and updated name, got %+v", surveyResp.User)
	}
	if len(surveyResp.Offers) == 0 {
		t.Fatal("expected customized offers after submitting survey")
	}

	// GET /api/auth/me now shows needs_survey=false.
	meRR := performRequest(t, router, http.MethodGet, "/api/auth/me", nil, authHeaders(auth.Token))
	meResp := decodeBody[models.AuthMeResponse](t, meRR)
	if meResp.NeedsSurvey || meResp.UnreadCount != 4 {
		t.Fatalf("expected needs_survey=false and unread=4 after survey notification, got %+v", meResp)
	}

	// GET /api/offers ranks Elahieh wellness studio / morning yoga at top.
	offersRR := performRequest(t, router, http.MethodGet, "/api/offers", nil, authHeaders(auth.Token))
	if offersRR.Code != http.StatusOK {
		t.Fatalf("GET /api/offers failed (%d): %s", offersRR.Code, offersRR.Body.String())
	}
	offersResp := decodeBody[models.OffersResponse](t, offersRR)
	if !offersResp.SurveyCompleted || len(offersResp.Offers) == 0 {
		t.Fatalf("expected survey_completed=true and non-empty offers: %+v", offersResp)
	}
	topOffer := offersResp.Offers[0]
	if !strings.Contains(topOffer.Sport, "یوگا") && !strings.Contains(topOffer.Sport, "پیلاتس") {
		t.Fatalf("expected top customized offer to match yoga/pilates, got %+v", topOffer)
	}
	if topOffer.DiscountPercent <= 0 || topOffer.PromoCode == "" || topOffer.DiscountedPriceLabel == "" || topOffer.MatchScore < 80 {
		t.Fatalf("incomplete top offer fields: %+v", topOffer)
	}

	// Home endpoint includes up to 4 customized offers and belongs to user 2.
	homeRR := performRequest(t, router, http.MethodGet, "/api/home", nil, authHeaders(auth.Token))
	homeResp := decodeBody[models.HomeResponse](t, homeRR)
	if homeResp.User.ID != auth.User.ID || len(homeResp.Offers) == 0 || len(homeResp.Offers) > 4 {
		t.Fatalf("unexpected home response for user 2: user=%+v offers=%d", homeResp.User, len(homeResp.Offers))
	}

	// Booking by user 2 records user_id = 2.
	bookRR := performRequest(t, router, http.MethodPost, "/api/bookings", models.CreateBookingRequest{
		VenueID:     5,
		SlotLabel:   "۰۷:۳۰ - ۰۸:۳۰",
		BookingDate: "۱۴۰۵/۰۹/۲۰",
	}, authHeaders(auth.Token))
	if bookRR.Code != http.StatusCreated {
		t.Fatalf("booking by user 2 failed (%d): %s", bookRR.Code, bookRR.Body.String())
	}
	var bookedUserID int64
	if err := conn.QueryRow(`SELECT user_id FROM bookings WHERE venue_id = 5 AND booking_date = '۱۴۰۵/۰۹/۲۰'`).Scan(&bookedUserID); err != nil {
		t.Fatalf("query booking user_id: %v", err)
	}
	if bookedUserID != auth.User.ID {
		t.Fatalf("expected booking user_id=%d, got %d", auth.User.ID, bookedUserID)
	}
}

func TestHomeAndProfileAndBadges(t *testing.T) {
	router, _ := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	rr := performRequest(t, router, http.MethodGet, "/api/home", nil, headers)
	if rr.Code != http.StatusOK {
		t.Fatalf("GET /api/home status %d: %s", rr.Code, rr.Body.String())
	}
	home := decodeBody[models.HomeResponse](t, rr)
	if home.User.FullName != "آرمان کاظمی" || home.User.Email != "arman@healmo.ir" {
		t.Fatalf("unexpected default user: %+v", home.User)
	}
	if home.ActiveCity != "تهران، سعادت‌آباد" {
		t.Fatalf("unexpected active city: %q", home.ActiveCity)
	}
	if home.UnreadCount != 12 {
		t.Fatalf("expected 12 unread notifications, got %d", home.UnreadCount)
	}
	if len(home.FeaturedActivities) == 0 {
		t.Fatal("expected featured activities on home")
	}
	if len(home.Offers) == 0 || len(home.Offers) > 4 {
		t.Fatalf("expected 1..4 offers on home, got %d", len(home.Offers))
	}
	if home.QuickStats.MatchesPlayed != 18 || home.QuickStats.HoursOnCourt != 27 || home.QuickStats.OnTimeRate != 92 || home.QuickStats.NoShowRate != 1 {
		t.Fatalf("unexpected quick stats: %+v", home.QuickStats)
	}

	profileRR := performRequest(t, router, http.MethodGet, "/api/profile", nil, headers)
	if profileRR.Code != http.StatusOK {
		t.Fatalf("GET /api/profile status %d", profileRR.Code)
	}
	profile := decodeBody[models.ProfileResponse](t, profileRR)
	if len(profile.Badges) != 6 {
		t.Fatalf("expected 6 badges, got %d", len(profile.Badges))
	}

	badgesRR := performRequest(t, router, http.MethodGet, "/api/badges", nil, headers)
	if badgesRR.Code != http.StatusOK {
		t.Fatalf("GET /api/badges status %d", badgesRR.Code)
	}
	badges := decodeBody[models.BadgesResponse](t, badgesRR)
	if badges.EarnedCount != 3 || badges.Total != 6 {
		t.Fatalf("expected 3 earned of 6 badges, got %d/%d", badges.EarnedCount, badges.Total)
	}

	newCity := "تهران، شهرک غرب"
	newBio := "هفته‌ای سه جلسه پدل بازی می‌کنم."
	patchRR := performRequest(t, router, http.MethodPatch, "/api/profile", models.UpdateProfileRequest{
		City: &newCity,
		Bio:  &newBio,
	}, headers)
	if patchRR.Code != http.StatusOK {
		t.Fatalf("PATCH /api/profile status %d: %s", patchRR.Code, patchRR.Body.String())
	}
	updated := decodeBody[models.UpdateProfileResponse](t, patchRR)
	if updated.User.City != newCity || updated.User.Bio != newBio {
		t.Fatalf("profile not updated: %+v", updated.User)
	}

	emptyName := "   "
	badPatch := performRequest(t, router, http.MethodPatch, "/api/profile", models.UpdateProfileRequest{
		FullName: &emptyName,
	}, headers)
	if badPatch.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 for empty full_name, got %d", badPatch.Code)
	}
}

func TestActivitiesLifecycle(t *testing.T) {
	router, _ := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	listRR := performRequest(t, router, http.MethodGet, "/api/activities?sport=پدل", nil, headers)
	if listRR.Code != http.StatusOK {
		t.Fatalf("GET /api/activities status %d", listRR.Code)
	}
	listed := decodeBody[models.ActivitiesResponse](t, listRR)
	if listed.Total < 3 {
		t.Fatalf("expected at least 3 padel activities, got %d", listed.Total)
	}

	badCreate := performRequest(t, router, http.MethodPost, "/api/activities", map[string]any{
		"title": "بدون فیلد کافی",
	}, headers)
	if badCreate.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 for incomplete activity payload, got %d", badCreate.Code)
	}

	createRR := performRequest(t, router, http.MethodPost, "/api/activities", models.CreateActivityRequest{
		Title:           "بازی عصرانه پدل جردن",
		Sport:           "پدل",
		DateLabel:       "شنبه ۱۷ آذر",
		TimeLabel:       "۱۷:۳۰ تا ۱۹:۰۰",
		VenueName:       "پدل کلاب جردن",
		City:            "تهران، جردن",
		PriceToman:      260000,
		MaxParticipants: 4,
	}, headers)
	if createRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/activities status %d: %s", createRR.Code, createRR.Body.String())
	}
	created := decodeBody[models.CreateActivityResponse](t, createRR)
	if created.Activity.ParticipantsCount != 1 || !created.Activity.IsJoined {
		t.Fatalf("expected host auto-joined with 1 participant, got %+v", created.Activity)
	}

	joinRR := performRequest(t, router, http.MethodPost, "/api/activities/2/join", nil, headers)
	if joinRR.Code != http.StatusOK {
		t.Fatalf("POST /api/activities/2/join status %d: %s", joinRR.Code, joinRR.Body.String())
	}
	joined := decodeBody[models.JoinActivityResponse](t, joinRR)
	if !joined.Joined || joined.ParticipantsCount != 9 {
		t.Fatalf("expected joined=true and 9 participants, got %+v", joined)
	}

	profileRR := performRequest(t, router, http.MethodGet, "/api/profile", nil, headers)
	profile := decodeBody[models.ProfileResponse](t, profileRR)
	if profile.Stats.MatchesPlayed != 19 || profile.Stats.HoursOnCourt != 28 {
		t.Fatalf("expected incremented user stats (19, 28), got %+v", profile.Stats)
	}

	leaveRR := performRequest(t, router, http.MethodPost, "/api/activities/2/join", nil, headers)
	if leaveRR.Code != http.StatusOK {
		t.Fatalf("leave activity status %d", leaveRR.Code)
	}
	left := decodeBody[models.JoinActivityResponse](t, leaveRR)
	if left.Joined || left.ParticipantsCount != 8 {
		t.Fatalf("expected joined=false and 8 participants, got %+v", left)
	}

	notFoundRR := performRequest(t, router, http.MethodPost, "/api/activities/9999/join", nil, headers)
	if notFoundRR.Code != http.StatusNotFound {
		t.Fatalf("expected 404 for unknown activity, got %d", notFoundRR.Code)
	}
}

func TestVenuesAndBookings(t *testing.T) {
	router, _ := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	venuesRR := performRequest(t, router, http.MethodGet, "/api/venues?featured=true&sort=price_asc", nil, headers)
	if venuesRR.Code != http.StatusOK {
		t.Fatalf("GET /api/venues status %d", venuesRR.Code)
	}
	venuesResp := decodeBody[models.VenuesResponse](t, venuesRR)
	if venuesResp.Total < 3 {
		t.Fatalf("expected at least 3 featured venues, got %d", venuesResp.Total)
	}
	for i := 1; i < len(venuesResp.Venues); i++ {
		if venuesResp.Venues[i].PriceFromToman < venuesResp.Venues[i-1].PriceFromToman {
			t.Fatalf("venues not sorted by price_asc: %+v", venuesResp.Venues)
		}
	}

	ratingRR := performRequest(t, router, http.MethodGet, "/api/venues?sort=rating", nil, headers)
	ratingResp := decodeBody[models.VenuesResponse](t, ratingRR)
	if ratingResp.Total != 8 {
		t.Fatalf("expected 8 venues total, got %d", ratingResp.Total)
	}
	if ratingResp.Venues[0].Rating < ratingResp.Venues[1].Rating {
		t.Fatalf("venues not sorted by rating desc")
	}

	detailRR := performRequest(t, router, http.MethodGet, "/api/venues/1", nil, headers)
	if detailRR.Code != http.StatusOK {
		t.Fatalf("GET /api/venues/1 status %d", detailRR.Code)
	}
	detail := decodeBody[models.VenueDetailResponse](t, detailRR)
	if len(detail.Venue.AvailableSlots) == 0 {
		t.Fatal("expected available slots on venue detail")
	}

	bookingReq := models.CreateBookingRequest{
		VenueID:     2,
		SlotLabel:   "۱۹:۰۰ - ۲۰:۳۰",
		BookingDate: "۱۴۰۵/۰۹/۱۵",
		Notes:       "فوتسال دوستانه",
	}
	bookRR := performRequest(t, router, http.MethodPost, "/api/bookings", bookingReq, headers)
	if bookRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/bookings status %d: %s", bookRR.Code, bookRR.Body.String())
	}
	booked := decodeBody[models.CreateBookingResponse](t, bookRR)
	if booked.Booking.Status != "confirmed" || booked.Booking.VenueID != 2 {
		t.Fatalf("unexpected booking response: %+v", booked.Booking)
	}

	conflictRR := performRequest(t, router, http.MethodPost, "/api/bookings", bookingReq, headers)
	if conflictRR.Code != http.StatusConflict {
		t.Fatalf("expected 409 conflict for duplicate booking, got %d", conflictRR.Code)
	}
}

func TestClubsStandingsAndNotifications(t *testing.T) {
	router, conn := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	clubsRR := performRequest(t, router, http.MethodGet, "/api/clubs", nil, headers)
	if clubsRR.Code != http.StatusOK {
		t.Fatalf("GET /api/clubs status %d", clubsRR.Code)
	}
	clubs := decodeBody[models.ClubsResponse](t, clubsRR)
	if clubs.Total != 5 {
		t.Fatalf("expected 5 clubs, got %d", clubs.Total)
	}

	joinClubRR := performRequest(t, router, http.MethodPost, "/api/clubs/2/join", nil, headers)
	if joinClubRR.Code != http.StatusOK {
		t.Fatalf("POST /api/clubs/2/join status %d", joinClubRR.Code)
	}
	joinedClub := decodeBody[models.JoinClubResponse](t, joinClubRR)
	if !joinedClub.Joined || joinedClub.MembersCount != 95 {
		t.Fatalf("expected club 2 joined with 95 members, got %+v", joinedClub)
	}

	standingsRR := performRequest(t, router, http.MethodGet, "/api/standings", nil, headers)
	if standingsRR.Code != http.StatusOK {
		t.Fatalf("GET /api/standings status %d", standingsRR.Code)
	}
	standings := decodeBody[models.StandingsResponse](t, standingsRR)
	if standings.Total != 8 {
		t.Fatalf("expected 8 standings entries, got %d", standings.Total)
	}

	notifRR := performRequest(t, router, http.MethodGet, "/api/notifications", nil, headers)
	notifs := decodeBody[models.NotificationsResponse](t, notifRR)
	if notifs.UnreadCount != 12 {
		t.Fatalf("expected 12 unread notifications initially, got %d", notifs.UnreadCount)
	}

	readOneRR := performRequest(t, router, http.MethodPatch, "/api/notifications/1/read", nil, headers)
	if readOneRR.Code != http.StatusOK {
		t.Fatalf("PATCH /api/notifications/1/read status %d", readOneRR.Code)
	}
	readOne := decodeBody[models.MarkNotificationReadResponse](t, readOneRR)
	if !readOne.Notification.IsRead || readOne.UnreadCount != 11 {
		t.Fatalf("expected unread_count=11 after reading 1, got %+v", readOne)
	}

	// Re-running MigrateAndSeed must preserve user state and not duplicate rows.
	if err := db.MigrateAndSeed(conn); err != nil {
		t.Fatalf("idempotent re-seed failed: %v", err)
	}
	afterReseedRR := performRequest(t, router, http.MethodGet, "/api/notifications", nil, headers)
	afterReseed := decodeBody[models.NotificationsResponse](t, afterReseedRR)
	if afterReseed.UnreadCount != 11 || afterReseed.Total != 12 {
		t.Fatalf("expected unread=11 total=12 after re-seed, got unread=%d total=%d", afterReseed.UnreadCount, afterReseed.Total)
	}

	readAllRR := performRequest(t, router, http.MethodPost, "/api/notifications/read-all", nil, headers)
	if readAllRR.Code != http.StatusOK {
		t.Fatalf("POST /api/notifications/read-all status %d", readAllRR.Code)
	}
	readAll := decodeBody[models.MarkAllReadResponse](t, readAllRR)
	if readAll.UnreadCount != 0 || readAll.Updated != 11 {
		t.Fatalf("expected unread=0 updated=11, got %+v", readAll)
	}
}

func TestLegacySchemaMigration(t *testing.T) {
	dbPath := filepath.Join(t.TempDir(), "legacy.db")
	legacyConn, err := sql.Open("sqlite", dbPath)
	if err != nil {
		t.Fatalf("open legacy db: %v", err)
	}
	_, err = legacyConn.Exec(`
		CREATE TABLE users (
			id INTEGER PRIMARY KEY,
			full_name TEXT NOT NULL,
			city TEXT NOT NULL,
			bio TEXT NOT NULL DEFAULT '',
			avatar_url TEXT NOT NULL DEFAULT '/images/avatar-user.jpg',
			banner_url TEXT NOT NULL DEFAULT '/images/profile-skyline.svg',
			created_at TEXT NOT NULL DEFAULT (datetime('now')),
			updated_at TEXT NOT NULL DEFAULT (datetime('now'))
		);
		INSERT INTO users (id, full_name, city, bio) VALUES (1, 'آرمان کاظمی', 'تهران، سعادت‌آباد', 'بیوگرافی قدیمی');
	`)
	if err != nil {
		_ = legacyConn.Close()
		t.Fatalf("create legacy users table: %v", err)
	}
	_ = legacyConn.Close()

	conn, err := db.OpenAndInit(dbPath)
	if err != nil {
		t.Fatalf("upgrade legacy db via OpenAndInit: %v", err)
	}
	defer func() { _ = conn.Close() }()

	var email string
	var onboarding int
	var bio string
	if err := conn.QueryRow(`SELECT email, onboarding_completed, bio FROM users WHERE id = 1`).Scan(&email, &onboarding, &bio); err != nil {
		t.Fatalf("query upgraded user 1: %v", err)
	}
	if email != "arman@healmo.ir" || onboarding != 1 || bio != "بیوگرافی قدیمی" {
		t.Fatalf("unexpected upgraded user 1 values: email=%q onboarding=%d bio=%q", email, onboarding, bio)
	}
}

func TestInMemoryDBInit(t *testing.T) {
	conn, err := db.OpenAndInit(":memory:")
	if err != nil {
		t.Fatalf("open in-memory db: %v", err)
	}
	defer func() { _ = conn.Close() }()

	var count int
	if err := conn.QueryRow(`SELECT COUNT(*) FROM venues`).Scan(&count); err != nil {
		t.Fatalf("count venues in memory db: %v", err)
	}
	if count != 8 {
		t.Fatalf("expected 8 seeded venues in memory db, got %d", count)
	}
}
