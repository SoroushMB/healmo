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
	"strconv"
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
		{http.MethodGet, "/api/performance/dashboard", nil},
		{http.MethodPut, "/api/health/profile", map[string]any{}},
		{http.MethodPost, "/api/health/daily", map[string]any{}},
		{http.MethodGet, "/api/workouts", nil},
		{http.MethodGet, "/api/workouts/1", nil},
		{http.MethodPost, "/api/workouts", map[string]any{}},
		{http.MethodPost, "/api/workouts/1/kudos", nil},
		{http.MethodPost, "/api/tabata/presets", map[string]any{}},
		{http.MethodPost, "/api/telemetry/sessions/sync", map[string]any{}},
		{http.MethodGet, "/api/telemetry/sessions", nil},
		{http.MethodGet, "/api/doctors", nil},
		{http.MethodPost, "/api/doctors/register", map[string]any{}},
		{http.MethodPost, "/api/injuries/report", map[string]any{}},
		{http.MethodGet, "/api/injuries", nil},
		{http.MethodGet, "/api/doctor/cases", nil},
		{http.MethodPost, "/api/doctor/cases/1/respond", map[string]any{}},
		{http.MethodGet, "/api/gear", nil},
		{http.MethodPost, "/api/gear/orders", map[string]any{}},
		{http.MethodGet, "/api/gear/orders", nil},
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
		CREATE TABLE workout_logs (
			id INTEGER PRIMARY KEY AUTOINCREMENT,
			user_id INTEGER NOT NULL,
			workout_type TEXT NOT NULL DEFAULT 'gps_endurance',
			title TEXT NOT NULL,
			sport TEXT NOT NULL,
			date_label TEXT NOT NULL,
			recorded_at TEXT NOT NULL DEFAULT (datetime('now')),
			duration_sec INTEGER NOT NULL,
			distance_km REAL NOT NULL DEFAULT 0,
			elevation_gain_m INTEGER NOT NULL DEFAULT 0,
			calories_kcal INTEGER NOT NULL DEFAULT 0,
			avg_pace_sec_per_km INTEGER NOT NULL DEFAULT 0,
			avg_hr INTEGER NOT NULL DEFAULT 0,
			max_hr INTEGER NOT NULL DEFAULT 0,
			cadence INTEGER NOT NULL DEFAULT 0,
			rpe INTEGER NOT NULL DEFAULT 6,
			feeling_label TEXT NOT NULL DEFAULT 'پرقدرت',
			gear_name TEXT NOT NULL DEFAULT '',
			segment_name TEXT NOT NULL DEFAULT '',
			tabata_config_json TEXT NOT NULL DEFAULT '{}',
			hr_zones_json TEXT NOT NULL DEFAULT '[]',
			splits_json TEXT NOT NULL DEFAULT '[]',
			route_points_json TEXT NOT NULL DEFAULT '[]',
			kudos_count INTEGER NOT NULL DEFAULT 0,
			kudos_given INTEGER NOT NULL DEFAULT 0,
			notes TEXT NOT NULL DEFAULT ''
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

	var email, role string
	var onboarding int
	var bio string
	if err := conn.QueryRow(`SELECT email, role, onboarding_completed, bio FROM users WHERE id = 1`).Scan(&email, &role, &onboarding, &bio); err != nil {
		t.Fatalf("query upgraded user 1: %v", err)
	}
	if email != "arman@healmo.ir" || role != "athlete" || onboarding != 1 || bio != "بیوگرافی قدیمی" {
		t.Fatalf("unexpected upgraded user 1 values: email=%q role=%q onboarding=%d bio=%q", email, role, onboarding, bio)
	}

	var trainingMode string
	if err := conn.QueryRow(`SELECT training_mode FROM workout_logs WHERE id = 1`).Scan(&trainingMode); err != nil {
		t.Fatalf("query upgraded workout_logs training_mode: %v", err)
	}
	if trainingMode != "endurance_gps" {
		t.Fatalf("expected default training_mode=endurance_gps, got %q", trainingMode)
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

func TestPerformanceDashboardRangesAndStarterData(t *testing.T) {
	router, _ := setupTestApp(t)

	// 1. Seeded user (arman@healmo.ir) has dashboard data across 7d / 30d / 90d.
	armanAuth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	armanHeaders := authHeaders(armanAuth.Token)

	for _, tc := range []struct {
		query      string
		wantRange  string
		wantPoints int
	}{
		{"7d", "7d", 7},
		{"30d", "30d", 30},
		{"90d", "90d", 90},
		{"", "30d", 30},
	} {
		path := "/api/performance/dashboard"
		if tc.query != "" {
			path += "?range=" + tc.query
		}
		rr := performRequest(t, router, http.MethodGet, path, nil, armanHeaders)
		if rr.Code != http.StatusOK {
			t.Fatalf("GET %s status %d: %s", path, rr.Code, rr.Body.String())
		}
		dash := decodeBody[models.PerformanceDashboardResponse](t, rr)
		if dash.Range != tc.wantRange {
			t.Fatalf("GET %s expected range %q, got %q", path, tc.wantRange, dash.Range)
		}
		if len(dash.DailySeries) != tc.wantPoints {
			t.Fatalf("GET %s expected %d daily_series points, got %d", path, tc.wantPoints, len(dash.DailySeries))
		}
		if len(dash.HealthProfile.HRZones) != 5 || dash.HealthProfile.BMI <= 0 || dash.HealthProfile.BMR <= 0 {
			t.Fatalf("GET %s incomplete health profile metrics: %+v", path, dash.HealthProfile)
		}
		if len(dash.TabataPresets) != 4 {
			t.Fatalf("GET %s expected 4 system tabata presets, got %d", path, len(dash.TabataPresets))
		}
		if len(dash.RecentWorkouts) == 0 || len(dash.PersonalRecords) == 0 || len(dash.SportBreakdown) == 0 {
			t.Fatalf("GET %s missing workouts/PRs/breakdown", path)
		}
	}

	badRangeRR := performRequest(t, router, http.MethodGet, "/api/performance/dashboard?range=14d", nil, armanHeaders)
	if badRangeRR.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 for invalid range, got %d", badRangeRR.Code)
	}

	// 2. Newly registered OTP user automatically gets starter performance data.
	newAuth, _ := authenticateViaOTP(t, router, "parisa@example.com")
	newHeaders := authHeaders(newAuth.Token)

	dashRR := performRequest(t, router, http.MethodGet, "/api/performance/dashboard?range=30d", nil, newHeaders)
	if dashRR.Code != http.StatusOK {
		t.Fatalf("new user dashboard status %d: %s", dashRR.Code, dashRR.Body.String())
	}
	newDash := decodeBody[models.PerformanceDashboardResponse](t, dashRR)
	if len(newDash.DailyLogs) != 14 {
		t.Fatalf("expected 14 starter daily logs for new OTP user, got %d", len(newDash.DailyLogs))
	}
	if len(newDash.RecentWorkouts) != 6 {
		t.Fatalf("expected 6 starter workouts for new OTP user, got %d", len(newDash.RecentWorkouts))
	}
	if len(newDash.TabataPresets) != 4 {
		t.Fatalf("expected 4 starter tabata presets for new OTP user, got %d", len(newDash.TabataPresets))
	}

	gpsCount := 0
	for _, w := range newDash.RecentWorkouts {
		if w.WorkoutType == "gps_endurance" {
			gpsCount++
			if len(w.RoutePoints) < 25 || len(w.RoutePoints) > 35 {
				t.Fatalf("expected 25..35 route points for %q, got %d", w.Title, len(w.RoutePoints))
			}
		}
	}
	if gpsCount != 4 {
		t.Fatalf("expected 4 starter GPS workouts for new OTP user, got %d", gpsCount)
	}
}

func TestHealthProfileDailyReadinessAndSurveyBiometrics(t *testing.T) {
	router, _ := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "biometric@example.com")
	headers := authHeaders(auth.Token)

	// 1. Optional biometric fields in SubmitSurvey persist into user_health_profiles.
	age := 30
	height := 168.0
	weight := 62.0
	rhr := 58
	stepsGoal := 12000
	waterGoal := 2800
	surveyRR := performRequest(t, router, http.MethodPost, "/api/auth/survey", models.SubmitSurveyRequest{
		FullName:         "شادی مرادی",
		City:             "تهران، ونک",
		PreferredSports:  []string{"دویدن", "پدل"},
		Goal:             "تندرستی و استقامت",
		PreferredTime:    "صبحگاهی",
		LevelLabel:       "متوسط",
		WeeklyFrequency:  4,
		Age:              &age,
		Gender:           "زن",
		HeightCM:         &height,
		WeightKG:         &weight,
		RestingHR:        &rhr,
		Injuries:         []string{"حساسیت زانوی چپ"},
		DailyStepsGoal:   &stepsGoal,
		DailyWaterGoalML: &waterGoal,
	}, headers)
	if surveyRR.Code != http.StatusOK {
		t.Fatalf("POST /api/auth/survey with biometrics failed (%d): %s", surveyRR.Code, surveyRR.Body.String())
	}

	dashRR := performRequest(t, router, http.MethodGet, "/api/performance/dashboard?range=7d", nil, headers)
	dash := decodeBody[models.PerformanceDashboardResponse](t, dashRR)
	hp := dash.HealthProfile
	if hp.Age != 30 || hp.Gender != "زن" || hp.HeightCM != 168 || hp.WeightKG != 62 || hp.RestingHR != 58 {
		t.Fatalf("survey biometrics not persisted to health profile: %+v", hp)
	}
	if hp.DailyStepsGoal != 12000 || hp.DailyWaterGoalML != 2800 || len(hp.Injuries) != 1 {
		t.Fatalf("survey goals/injuries not persisted: %+v", hp)
	}
	// Tanaka MaxHR for age 30 = round(208 - 0.7*30) = 187.
	if hp.MaxHR != 187 || hp.BMICategory != "نرمال" {
		t.Fatalf("unexpected Tanaka MaxHR or BMI category: max_hr=%d bmi=%.1f (%s)", hp.MaxHR, hp.BMI, hp.BMICategory)
	}
	// Mifflin-St Jeor female: 10*62 + 6.25*168 - 5*30 - 161 = 620 + 1050 - 150 - 161 = 1359.
	if hp.BMR != 1359 {
		t.Fatalf("expected Mifflin-St Jeor BMR=1359, got %d", hp.BMR)
	}

	// 2. PUT /api/health/profile recalculates BMI, BMR, MaxHR (Tanaka when 0), and Karvonen zones.
	newAge := 40
	newWeight := 78.0
	zeroMaxHR := 0
	newDistGoal := 35.0
	putRR := performRequest(t, router, http.MethodPut, "/api/health/profile", models.UpdateHealthProfileRequest{
		Age:                  &newAge,
		WeightKG:             &newWeight,
		MaxHR:                &zeroMaxHR,
		WeeklyDistanceGoalKM: &newDistGoal,
	}, headers)
	if putRR.Code != http.StatusOK {
		t.Fatalf("PUT /api/health/profile failed (%d): %s", putRR.Code, putRR.Body.String())
	}
	putResp := decodeBody[models.UpdateHealthProfileResponse](t, putRR)
	if putResp.HealthProfile.MaxHR != 180 { // 208 - 0.7*40 = 180
		t.Fatalf("expected Tanaka MaxHR=180 for age 40, got %d", putResp.HealthProfile.MaxHR)
	}
	if putResp.HealthProfile.BMICategory != "اضافه‌وزن" {
		t.Fatalf("expected BMI category اضافه‌وزن, got %q (%.1f)", putResp.HealthProfile.BMICategory, putResp.HealthProfile.BMI)
	}
	if len(putResp.HealthProfile.HRZones) != 5 || putResp.HealthProfile.HRZones[0].Label != "ریکاوری" || putResp.HealthProfile.HRZones[4].Label != "حداکثر توان" {
		t.Fatalf("unexpected Karvonen zones: %+v", putResp.HealthProfile.HRZones)
	}

	badAge := 5
	badPutRR := performRequest(t, router, http.MethodPut, "/api/health/profile", models.UpdateHealthProfileRequest{
		Age: &badAge,
	}, headers)
	if badPutRR.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 for invalid age, got %d", badPutRR.Code)
	}

	// 3. POST /api/health/daily computes readiness score, advice, and syncs weight/resting_hr.
	sleepH := 8.5
	sleepQ := 5
	water := 2900
	steps := 12500
	mood := 5
	sore := 1
	stress := 1
	dailyRHR := 56
	dailyWeight := 77.2
	notes := "خواب عالی و ریکاوری کامل"
	dailyRR := performRequest(t, router, http.MethodPost, "/api/health/daily", models.LogDailyHealthRequest{
		LogDate:       time.Now().UTC().Format("2006-01-02"),
		WeightKG:      &dailyWeight,
		SleepHours:    &sleepH,
		SleepQuality:  &sleepQ,
		WaterML:       &water,
		StepsCount:    &steps,
		MoodLevel:     &mood,
		SorenessLevel: &sore,
		StressLevel:   &stress,
		RestingHR:     &dailyRHR,
		Notes:         &notes,
	}, headers)
	if dailyRR.Code != http.StatusOK {
		t.Fatalf("POST /api/health/daily failed (%d): %s", dailyRR.Code, dailyRR.Body.String())
	}
	dailyResp := decodeBody[models.LogDailyHealthResponse](t, dailyRR)
	if dailyResp.DailyLog.ReadinessScore < 95 || dailyResp.DailyLog.ReadinessLabel != "آمادگی عالی" || dailyResp.DailyLog.ReadinessAdvice == "" {
		t.Fatalf("unexpected readiness calculation: %+v", dailyResp.DailyLog)
	}
	if dailyResp.HealthProfile.WeightKG != 77.2 || dailyResp.HealthProfile.RestingHR != 56 {
		t.Fatalf("daily weight/resting_hr not synced to health profile: %+v", dailyResp.HealthProfile)
	}
}

func TestWorkoutsGPSTabataKudosAndPresets(t *testing.T) {
	router, _ := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	// 1. List and filter workouts.
	listRR := performRequest(t, router, http.MethodGet, "/api/workouts", nil, headers)
	if listRR.Code != http.StatusOK {
		t.Fatalf("GET /api/workouts status %d: %s", listRR.Code, listRR.Body.String())
	}
	listed := decodeBody[models.WorkoutsResponse](t, listRR)
	if listed.Total != 6 {
		t.Fatalf("expected 6 seeded workouts, got %d", listed.Total)
	}

	gpsListRR := performRequest(t, router, http.MethodGet, "/api/workouts?type=gps_endurance", nil, headers)
	gpsListed := decodeBody[models.WorkoutsResponse](t, gpsListRR)
	if gpsListed.Total != 4 {
		t.Fatalf("expected 4 gps_endurance workouts, got %d", gpsListed.Total)
	}

	// 2. Create GPS workout without precomputed calories, hr_zones, or splits -> auto synthesized!
	gpsCreateRR := performRequest(t, router, http.MethodPost, "/api/workouts", models.CreateWorkoutRequest{
		WorkoutType:    "gps_endurance",
		Title:          "دویدن عصرانه بلوار اندرزگو",
		Sport:          "دویدن",
		DurationSec:    1500,
		DistanceKM:     5.0,
		ElevationGainM: 45,
		RPE:            7,
		RoutePoints: []models.RoutePoint{
			{Lat: 35.7981, Lng: 51.4512, Elev: 1620, HR: 148, PaceSec: 300, DistKM: 0},
			{Lat: 35.7995, Lng: 51.4550, Elev: 1645, HR: 158, PaceSec: 295, DistKM: 2.5},
			{Lat: 35.8008, Lng: 51.4590, Elev: 1665, HR: 166, PaceSec: 290, DistKM: 5.0},
		},
	}, headers)
	if gpsCreateRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/workouts (GPS) status %d: %s", gpsCreateRR.Code, gpsCreateRR.Body.String())
	}
	gpsCreated := decodeBody[models.CreateWorkoutResponse](t, gpsCreateRR)
	if gpsCreated.Workout.CaloriesKCAL <= 0 {
		t.Fatalf("expected MET calories > 0, got %d", gpsCreated.Workout.CaloriesKCAL)
	}
	if gpsCreated.Workout.AvgPaceSecPerKM != 300 {
		t.Fatalf("expected computed avg_pace_sec_per_km=300, got %d", gpsCreated.Workout.AvgPaceSecPerKM)
	}
	if len(gpsCreated.Workout.HRZones) != 5 || len(gpsCreated.Workout.Splits) != 5 {
		t.Fatalf("expected 5 synthesized HR zones and 5 km splits, got zones=%d splits=%d", len(gpsCreated.Workout.HRZones), len(gpsCreated.Workout.Splits))
	}

	// 3. Get workout detail.
	detailRR := performRequest(t, router, http.MethodGet, "/api/workouts/"+strconv.FormatInt(gpsCreated.Workout.ID, 10), nil, headers)
	if detailRR.Code != http.StatusOK {
		t.Fatalf("GET /api/workouts/{id} status %d: %s", detailRR.Code, detailRR.Body.String())
	}
	detail := decodeBody[models.WorkoutDetailResponse](t, detailRR)
	if len(detail.Workout.RoutePoints) != 3 {
		t.Fatalf("expected 3 route points on workout detail, got %d", len(detail.Workout.RoutePoints))
	}

	// 4. Create Tabata workout.
	tabataCreateRR := performRequest(t, router, http.MethodPost, "/api/workouts", models.CreateWorkoutRequest{
		WorkoutType: "tabata_hiit",
		Title:       "تاباتای چابکی و انفجار عصرانه",
		Sport:       "HIIT و تاباتا",
		DurationSec: 960,
		RPE:         9,
		TabataConfig: &models.TabataConfig{
			PrepareSec:   10,
			WorkSec:      20,
			RestSec:      10,
			Rounds:       8,
			Cycles:       3,
			CycleRestSec: 60,
			Exercises:    []string{"برپی", "لانج جهشی"},
		},
	}, headers)
	if tabataCreateRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/workouts (Tabata) status %d: %s", tabataCreateRR.Code, tabataCreateRR.Body.String())
	}
	tabataCreated := decodeBody[models.CreateWorkoutResponse](t, tabataCreateRR)
	if tabataCreated.Workout.TabataConfig == nil || len(tabataCreated.Workout.Splits) != 3 {
		t.Fatalf("expected tabata_config and 3 cycle splits, got %+v", tabataCreated.Workout)
	}

	// 5. Toggle kudos on & off.
	kudosPath := "/api/workouts/" + strconv.FormatInt(gpsCreated.Workout.ID, 10) + "/kudos"
	kudosOnRR := performRequest(t, router, http.MethodPost, kudosPath, nil, headers)
	if kudosOnRR.Code != http.StatusOK {
		t.Fatalf("POST kudos on status %d: %s", kudosOnRR.Code, kudosOnRR.Body.String())
	}
	kudosOn := decodeBody[models.ToggleKudosResponse](t, kudosOnRR)
	if !kudosOn.KudosGiven || kudosOn.KudosCount != 1 {
		t.Fatalf("expected kudos_given=true kudos_count=1, got %+v", kudosOn)
	}

	kudosOffRR := performRequest(t, router, http.MethodPost, kudosPath, nil, headers)
	if kudosOffRR.Code != http.StatusOK {
		t.Fatalf("POST kudos off status %d", kudosOffRR.Code)
	}
	kudosOff := decodeBody[models.ToggleKudosResponse](t, kudosOffRR)
	if kudosOff.KudosGiven || kudosOff.KudosCount != 0 {
		t.Fatalf("expected kudos_given=false kudos_count=0, got %+v", kudosOff)
	}

	// 6. Create custom Tabata preset and verify it appears in dashboard presets.
	presetRR := performRequest(t, router, http.MethodPost, "/api/tabata/presets", models.CreateTabataPresetRequest{
		Title:        "تاباتای اختصاصی پدل و چابکی",
		Subtitle:     "۳۰ ثانیه فشار، ۱۵ ثانیه ریکاوری",
		SportFocus:   "پدل",
		PrepareSec:   10,
		WorkSec:      30,
		RestSec:      15,
		Rounds:       6,
		Cycles:       3,
		CycleRestSec: 45,
		Exercises:    []string{"شفل جانبی", "اسپلیت‌استپ"},
	}, headers)
	if presetRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/tabata/presets status %d: %s", presetRR.Code, presetRR.Body.String())
	}
	presetResp := decodeBody[models.CreateTabataPresetResponse](t, presetRR)
	if presetResp.Preset.IsSystem || presetResp.Preset.EstimatedKCAL <= 0 || presetResp.Preset.TotalSec <= 0 {
		t.Fatalf("unexpected created tabata preset: %+v", presetResp.Preset)
	}

	dashRR := performRequest(t, router, http.MethodGet, "/api/performance/dashboard?range=7d", nil, headers)
	dash := decodeBody[models.PerformanceDashboardResponse](t, dashRR)
	if len(dash.TabataPresets) != 5 {
		t.Fatalf("expected 5 tabata presets (4 system + 1 user), got %d", len(dash.TabataPresets))
	}
}


func TestTelemetrySyncIdempotencyAndListing(t *testing.T) {
	router, conn := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	// 1. Reject sync without any granted sensor permission.
	noPermRR := performRequest(t, router, http.MethodPost, "/api/telemetry/sessions/sync", models.SyncTelemetryRequest{
		Sessions: []models.SyncTelemetrySessionInput{
			{
				ClientLocalID: "local-no-perm-1",
				TrainingMode:  models.TrainingModeRacketCourt,
				Sport:         "پدل",
				Title:         "تله‌متری بدون مجوز",
				DurationSec:   1200,
			},
		},
	}, headers)
	if noPermRR.Code != http.StatusBadRequest {
		t.Fatalf("expected 400 when sensor permissions not granted, got %d: %s", noPermRR.Code, noPermRR.Body.String())
	}

	// 2. Batch sync with create_workout=true.
	batchPayload := models.SyncTelemetryRequest{
		Sessions: []models.SyncTelemetrySessionInput{
			{
				ClientLocalID: "local-batch-racket-1",
				TrainingMode:  models.TrainingModeRacketCourt,
				Sport:         "پدل",
				Title:         "مسابقه پدل عصرگاهی سنسوردار",
				DurationSec:   2400,
				SensorPermissions: models.SensorPermissionsSnapshot{
					Granted:   true,
					Location:  true,
					Motion:    true,
					HeartRate: true,
					Activity:  true,
				},
				AvgHR:           148,
				MaxHR:           174,
				EstSpO2:         97.8,
				PeakGForce:      2.45,
				AvgCadence:      134,
				StepsCount:      3900,
				DistanceKM:      2.3,
				StrainScore:     78,
				AnomalyDetected: true,
				AnomalySummary:  "افزایش شتاب ناگهانی در ضربه بکهند",
				VitalSamples: []models.VitalSample{
					{TimestampSec: 0, HR: 120, SpO2: 98.4, GForce: 1.1, Lat: 35.782, Lng: 51.377},
					{TimestampSec: 1200, HR: 174, SpO2: 97.5, GForce: 2.45, Lat: 35.783, Lng: 51.378},
				},
				SummaryMetrics: map[string]any{"court": "سعادت‌آباد"},
				CreateWorkout:  true,
			},
		},
	}

	syncRR := performRequest(t, router, http.MethodPost, "/api/telemetry/sessions/sync", batchPayload, headers)
	if syncRR.Code != http.StatusOK {
		t.Fatalf("POST /api/telemetry/sessions/sync failed (%d): %s", syncRR.Code, syncRR.Body.String())
	}
	syncResp := decodeBody[models.SyncTelemetryResponse](t, syncRR)
	if syncResp.SyncedCount != 1 || len(syncResp.Sessions) != 1 {
		t.Fatalf("expected 1 synced session, got %+v", syncResp)
	}
	firstSession := syncResp.Sessions[0]
	if firstSession.WorkoutID == nil || *firstSession.WorkoutID <= 0 {
		t.Fatalf("expected linked workout_id when create_workout=true, got %+v", firstSession)
	}
	if firstSession.CaloriesKCAL <= 0 || len(firstSession.VitalSamples) != 2 {
		t.Fatalf("unexpected synced session fields: %+v", firstSession)
	}

	// 3. Re-sync same client_local_id (idempotent update, no duplicate telemetry or workout).
	batchPayload.Sessions[0].MaxHR = 179
	batchPayload.Sessions[0].Title = "مسابقه پدل عصرگاهی سنسوردار (به‌روزشده)"
	resyncRR := performRequest(t, router, http.MethodPost, "/api/telemetry/sessions/sync", batchPayload, headers)
	if resyncRR.Code != http.StatusOK {
		t.Fatalf("re-sync failed (%d): %s", resyncRR.Code, resyncRR.Body.String())
	}
	resyncResp := decodeBody[models.SyncTelemetryResponse](t, resyncRR)
	if resyncResp.Sessions[0].ID != firstSession.ID || *resyncResp.Sessions[0].WorkoutID != *firstSession.WorkoutID {
		t.Fatalf("expected idempotent session ID %d and workout_id %d, got %+v", firstSession.ID, *firstSession.WorkoutID, resyncResp.Sessions[0])
	}
	if resyncResp.Sessions[0].MaxHR != 179 {
		t.Fatalf("expected updated max_hr=179 after idempotent sync, got %d", resyncResp.Sessions[0].MaxHR)
	}

	var telemetryCount int
	if err := conn.QueryRow(`SELECT COUNT(*) FROM training_telemetry_sessions WHERE user_id = 1 AND client_local_id = 'local-batch-racket-1'`).Scan(&telemetryCount); err != nil {
		t.Fatalf("count telemetry rows: %v", err)
	}
	if telemetryCount != 1 {
		t.Fatalf("expected exactly 1 row for client_local_id, got %d", telemetryCount)
	}

	// 4. Single-session direct JSON payload support.
	singleRR := performRequest(t, router, http.MethodPost, "/api/telemetry/sessions/sync", models.SyncTelemetrySessionInput{
		ClientLocalID: "local-single-hiit-1",
		TrainingMode:  models.TrainingModeHIITTabata,
		Sport:         "HIIT و تاباتا",
		Title:         "تاباتای سریع",
		DurationSec:   900,
		SensorPermissions: models.SensorPermissionsSnapshot{
			HeartRate: true,
		},
		AvgHR:       159,
		MaxHR:       181,
		StrainScore: 84,
	}, headers)
	if singleRR.Code != http.StatusOK {
		t.Fatalf("single session sync failed (%d): %s", singleRR.Code, singleRR.Body.String())
	}

	// 5. GET /api/telemetry/sessions with training_mode filter.
	listAllRR := performRequest(t, router, http.MethodGet, "/api/telemetry/sessions", nil, headers)
	if listAllRR.Code != http.StatusOK {
		t.Fatalf("GET /api/telemetry/sessions failed (%d): %s", listAllRR.Code, listAllRR.Body.String())
	}
	listAll := decodeBody[models.TelemetryListResponse](t, listAllRR)
	if listAll.Total != 4 { // 2 seeded + 2 synced
		t.Fatalf("expected 4 telemetry sessions total, got %d", listAll.Total)
	}

	listRacketRR := performRequest(t, router, http.MethodGet, "/api/telemetry/sessions?training_mode=racket_court", nil, headers)
	listRacket := decodeBody[models.TelemetryListResponse](t, listRacketRR)
	if listRacket.Total != 2 { // 1 seeded + 1 synced
		t.Fatalf("expected 2 racket_court telemetry sessions, got %d", listRacket.Total)
	}
}

func TestDoctorsListRegisterAndSurveyDoctor(t *testing.T) {
	router, _ := setupTestApp(t)
	armanAuth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(armanAuth.Token)

	// 1. List all seeded doctors and test filters.
	allDocsRR := performRequest(t, router, http.MethodGet, "/api/doctors", nil, headers)
	if allDocsRR.Code != http.StatusOK {
		t.Fatalf("GET /api/doctors failed (%d): %s", allDocsRR.Code, allDocsRR.Body.String())
	}
	allDocs := decodeBody[models.DoctorsListResponse](t, allDocsRR)
	if allDocs.Total != 4 {
		t.Fatalf("expected 4 seeded doctors, got %d", allDocs.Total)
	}
	for _, doc := range allDocs.Doctors {
		if doc.MedicalCouncilCode == "" || doc.ConsultationFeeLabel == "" || !doc.IsVerified {
			t.Fatalf("incomplete seeded doctor profile: %+v", doc)
		}
	}

	padelDocsRR := performRequest(t, router, http.MethodGet, "/api/doctors?sport=پدل", nil, headers)
	padelDocs := decodeBody[models.DoctorsListResponse](t, padelDocsRR)
	if padelDocs.Total < 2 {
		t.Fatalf("expected at least 2 padel-supporting doctors, got %d", padelDocs.Total)
	}

	karajDocsRR := performRequest(t, router, http.MethodGet, "/api/doctors?city=کرج", nil, headers)
	karajDocs := decodeBody[models.DoctorsListResponse](t, karajDocsRR)
	if karajDocs.Total != 1 || karajDocs.Doctors[0].UserID != 103 {
		t.Fatalf("expected doctor 103 for Karaj filter, got %+v", karajDocs)
	}

	// 2. Register a new user as a doctor via POST /api/doctors/register.
	docAuth, _ := authenticateViaOTP(t, router, "newdoctor@healmo.ir")
	docHeaders := authHeaders(docAuth.Token)

	regRR := performRequest(t, router, http.MethodPost, "/api/doctors/register", models.RegisterDoctorRequest{
		FullName:             "دکتر بهرام بهرامی",
		MedicalCouncilCode:   "IRMC-۸۸۴۱۲",
		Specialty:            "متخصص آسیب‌های ستون فقرات و کمر",
		ClinicName:           "کلینیک ستون فقرات نیاوران",
		City:                 "تهران، نیاوران",
		Bio:                  "درمان غیرجراحی آسیب‌های کمری ورزشکاران",
		SupportedSports:      []string{"بدنسازی", "یوگا و تندرستی"},
		YearsExperience:      12,
		ConsultationFeeToman: 550000,
	}, docHeaders)
	if regRR.Code != http.StatusOK {
		t.Fatalf("POST /api/doctors/register failed (%d): %s", regRR.Code, regRR.Body.String())
	}
	regResp := decodeBody[models.RegisterDoctorResponse](t, regRR)
	if regResp.User.Role != "doctor" || regResp.User.DoctorProfile == nil || regResp.DoctorProfile.MedicalCouncilCode != "IRMC-۸۸۴۱۲" {
		t.Fatalf("unexpected register doctor response: %+v", regResp)
	}

	meRR := performRequest(t, router, http.MethodGet, "/api/auth/me", nil, docHeaders)
	meResp := decodeBody[models.AuthMeResponse](t, meRR)
	if meResp.User.Role != "doctor" || meResp.User.DoctorProfile == nil {
		t.Fatalf("expected doctor_profile attached on /api/auth/me, got %+v", meResp.User)
	}

	// 3. Register a doctor directly through onboarding survey (POST /api/auth/survey with role=doctor).
	surveyDocAuth, _ := authenticateViaOTP(t, router, "surveydoc@healmo.ir")
	fee := 490000
	surveyRR := performRequest(t, router, http.MethodPost, "/api/auth/survey", models.SubmitSurveyRequest{
		FullName:             "دکتر سارا احمدی",
		City:                 "تهران، جردن",
		Role:                 "doctor",
		MedicalCouncilCode:   "IRMC-۹۱۲۳۴",
		Specialty:            "متخصص طب فیزیکی و توان‌بخشی",
		ClinicName:           "مرکز بازتوانی جردن",
		SupportedSports:      []string{"تنیس", "پدل"},
		ConsultationFeeToman: &fee,
		PreferredSports:      []string{"تنیس", "پدل"},
		Goal:                 "بازتوانی و پیشگیری از آسیب",
		PreferredTime:        "عصرگاهی",
		LevelLabel:           "حرفه‌ای",
		WeeklyFrequency:      4,
	}, authHeaders(surveyDocAuth.Token))
	if surveyRR.Code != http.StatusOK {
		t.Fatalf("POST /api/auth/survey doctor failed (%d): %s", surveyRR.Code, surveyRR.Body.String())
	}
	surveyResp := decodeBody[models.SubmitSurveyResponse](t, surveyRR)
	if surveyResp.User.Role != "doctor" || surveyResp.User.DoctorProfile == nil || surveyResp.User.DoctorProfile.ClinicName != "مرکز بازتوانی جردن" {
		t.Fatalf("expected doctor_profile from survey, got %+v", surveyResp.User)
	}

	afterAllDocsRR := performRequest(t, router, http.MethodGet, "/api/doctors", nil, headers)
	afterAllDocs := decodeBody[models.DoctorsListResponse](t, afterAllDocsRR)
	if afterAllDocs.Total != 6 {
		t.Fatalf("expected 6 doctors total after 2 registrations, got %d", afterAllDocs.Total)
	}
}

func TestInjuryReportDispatchAndDoctorResponseFlow(t *testing.T) {
	router, _ := setupTestApp(t)
	athleteAuth, _ := authenticateViaOTP(t, router, "athlete.injury@healmo.ir")
	athleteHeaders := authHeaders(athleteAuth.Token)

	// 1. Athlete syncs a telemetry session with high G-Force impact.
	syncRR := performRequest(t, router, http.MethodPost, "/api/telemetry/sessions/sync", models.SyncTelemetryRequest{
		Sessions: []models.SyncTelemetrySessionInput{
			{
				ClientLocalID: "injury-telemetry-1",
				TrainingMode:  models.TrainingModeRacketCourt,
				Sport:         "پدل",
				Title:         "تله‌متری لحظه آسیب زانو",
				DurationSec:   1500,
				SensorPermissions: models.SensorPermissionsSnapshot{
					Location:  true,
					Motion:    true,
					HeartRate: true,
				},
				AvgHR:           152,
				MaxHR:           176,
				EstSpO2:         97.3,
				PeakGForce:      2.92,
				StrainScore:     81,
				AnomalyDetected: true,
				AnomalySummary:  "شتاب ناگهانی ۲.۹۲G و افزایش ضربان",
			},
		},
	}, athleteHeaders)
	if syncRR.Code != http.StatusOK {
		t.Fatalf("sync telemetry failed (%d): %s", syncRR.Code, syncRR.Body.String())
	}
	syncResp := decodeBody[models.SyncTelemetryResponse](t, syncRR)
	sessionID := syncResp.Sessions[0].ID

	// 2. Athlete submits injury report assigned to seeded doctor 102 (dr.moradi@healmo.ir).
	reportRR := performRequest(t, router, http.MethodPost, "/api/injuries/report", models.CreateInjuryReportRequest{
		DoctorUserID:       102,
		TelemetrySessionID: &sessionID,
		ClientLocalID:      "injury-local-1",
		TrainingMode:       models.TrainingModeRacketCourt,
		Sport:              "پدل",
		InjuredArea:        "زانو و مچ پا",
		Severity:           "moderate",
		PainLevel:          7,
		TriggerType:        "sensor_impact",
		Description:        "درد ناگهانی پس از توقف سریع در کنار تور پدل",
		GPSLat:             35.784,
		GPSLng:             51.375,
	}, athleteHeaders)
	if reportRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/injuries/report failed (%d): %s", reportRR.Code, reportRR.Body.String())
	}
	created := decodeBody[models.CreateInjuryReportResponse](t, reportRR)
	if created.InjuryReport.Status != "pending_review" || created.InjuryReport.PeakGForce != 2.92 || created.InjuryReport.HRAtIncident != 176 {
		t.Fatalf("unexpected injury report telemetry attachment: %+v", created.InjuryReport)
	}
	if len(created.InjuryReport.AttachedHealthSnapshot) == 0 || len(created.RecommendedGear) == 0 {
		t.Fatalf("expected attached health snapshot and recommended gear, got %+v", created)
	}

	// 3. Athlete calling GET /api/doctor/cases gets is_doctor=false.
	nonDocCasesRR := performRequest(t, router, http.MethodGet, "/api/doctor/cases", nil, athleteHeaders)
	if nonDocCasesRR.Code != http.StatusOK {
		t.Fatalf("GET /api/doctor/cases for athlete failed (%d)", nonDocCasesRR.Code)
	}
	nonDocCases := decodeBody[models.DoctorCasesResponse](t, nonDocCasesRR)
	if nonDocCases.IsDoctor || nonDocCases.Total != 0 {
		t.Fatalf("expected is_doctor=false and total=0 for athlete, got %+v", nonDocCases)
	}

	// 4. Another doctor (101) cannot respond to a case assigned to doctor 102 -> 403 Forbidden.
	otherDocAuth, _ := authenticateViaOTP(t, router, "dr.rezayi@healmo.ir")
	forbiddenRR := performRequest(t, router, http.MethodPost, "/api/doctor/cases/"+strconv.FormatInt(created.InjuryReport.ID, 10)+"/respond", models.DoctorCaseRespondRequest{
		Status:          "in_rehab",
		DoctorDiagnosis: "تشخیص غیرمجاز",
		DoctorRehabPlan: "برنامه غیرمجاز",
	}, authHeaders(otherDocAuth.Token))
	if forbiddenRR.Code != http.StatusForbidden {
		t.Fatalf("expected 403 for unassigned doctor responding to case, got %d", forbiddenRR.Code)
	}

	// 5. Assigned doctor (102: dr.moradi@healmo.ir) lists cases and responds.
	docAuth, _ := authenticateViaOTP(t, router, "dr.moradi@healmo.ir")
	docHeaders := authHeaders(docAuth.Token)

	docCasesRR := performRequest(t, router, http.MethodGet, "/api/doctor/cases", nil, docHeaders)
	if docCasesRR.Code != http.StatusOK {
		t.Fatalf("GET /api/doctor/cases for doctor failed (%d): %s", docCasesRR.Code, docCasesRR.Body.String())
	}
	docCases := decodeBody[models.DoctorCasesResponse](t, docCasesRR)
	if !docCases.IsDoctor || docCases.Total < 2 {
		t.Fatalf("expected is_doctor=true and >=2 cases for dr.moradi, got %+v", docCases)
	}
	if docCases.Cases[0].ID != created.InjuryReport.ID {
		t.Fatalf("expected newest pending_review case (%d) first, got %d", created.InjuryReport.ID, docCases.Cases[0].ID)
	}
	if docCases.Cases[0].AthleteEmail != "athlete.injury@healmo.ir" {
		t.Fatalf("expected enriched athlete_email, got %q", docCases.Cases[0].AthleteEmail)
	}

	respondRR := performRequest(t, router, http.MethodPost, "/api/doctor/cases/"+strconv.FormatInt(created.InjuryReport.ID, 10)+"/respond", models.DoctorCaseRespondRequest{
		Status:             "in_rehab",
		DoctorDiagnosis:    "کشیدگی درجه ۱ رباط جانبی زانو و فشار به مچ پا",
		DoctorRehabPlan:    "۷ روز استراحت از ضربات چرخشی، تمرینات بازتوانی ایزومتریک با سقف ضربان ۱۳۰ و سقف شتاب ۱.۶G.",
		RestDays:           7,
		SafeMaxHR:          130,
		SafeMaxGForce:      1.6,
		RecommendedGearIDs: []int64{2, 5},
	}, docHeaders)
	if respondRR.Code != http.StatusOK {
		t.Fatalf("POST /api/doctor/cases/{id}/respond failed (%d): %s", respondRR.Code, respondRR.Body.String())
	}
	responded := decodeBody[models.DoctorCaseRespondResponse](t, respondRR)
	if responded.Case.Status != "in_rehab" || responded.Case.SafeMaxHR != 130 || responded.Case.SafeMaxGForce != 1.6 || len(responded.Case.RecommendedGear) != 2 {
		t.Fatalf("unexpected doctor case response: %+v", responded.Case)
	}

	// 6. Athlete fetches GET /api/injuries and sees doctor diagnosis, safe caps, and gear.
	athleteInjRR := performRequest(t, router, http.MethodGet, "/api/injuries", nil, athleteHeaders)
	if athleteInjRR.Code != http.StatusOK {
		t.Fatalf("GET /api/injuries failed (%d): %s", athleteInjRR.Code, athleteInjRR.Body.String())
	}
	athleteInj := decodeBody[models.InjuryListResponse](t, athleteInjRR)
	if athleteInj.Total != 1 {
		t.Fatalf("expected 1 injury for athlete, got %d", athleteInj.Total)
	}
	got := athleteInj.Injuries[0]
	if got.Status != "in_rehab" || got.SafeMaxHR != 130 || got.SafeMaxGForce != 1.6 || got.DoctorName != "دکتر امیرحسین مرادی" || len(got.RecommendedGear) != 2 {
		t.Fatalf("unexpected athlete injury detail: %+v", got)
	}
}

func TestWorkoutGearFilteringAndOrderStockDecrement(t *testing.T) {
	router, _ := setupTestApp(t)
	auth, _ := authenticateViaOTP(t, router, "arman@healmo.ir")
	headers := authHeaders(auth.Token)

	// 1. List all gear and filter by training_mode=racket_court.
	allGearRR := performRequest(t, router, http.MethodGet, "/api/gear", nil, headers)
	if allGearRR.Code != http.StatusOK {
		t.Fatalf("GET /api/gear failed (%d): %s", allGearRR.Code, allGearRR.Body.String())
	}
	allGear := decodeBody[models.GearListResponse](t, allGearRR)
	if allGear.Total != 12 {
		t.Fatalf("expected 12 curated gear items, got %d", allGear.Total)
	}

	racketGearRR := performRequest(t, router, http.MethodGet, "/api/gear?training_mode=racket_court", nil, headers)
	if racketGearRR.Code != http.StatusOK {
		t.Fatalf("GET /api/gear?training_mode=racket_court failed (%d)", racketGearRR.Code)
	}
	racketGear := decodeBody[models.GearListResponse](t, racketGearRR)
	if racketGear.Total < 5 {
		t.Fatalf("expected >=5 racket_court gear items, got %d", racketGear.Total)
	}
	for _, g := range racketGear.Items {
		hasMode := false
		for _, m := range g.TrainingModes {
			if m == models.TrainingModeRacketCourt {
				hasMode = true
				break
			}
		}
		if !hasMode {
			t.Fatalf("gear %d (%s) missing racket_court training_mode", g.ID, g.Name)
		}
	}

	// Filter by injury_tag and search query q.
	kneeGearRR := performRequest(t, router, http.MethodGet, "/api/gear?injury_tag=زانو&q=مک‌دیوید", nil, headers)
	kneeGear := decodeBody[models.GearListResponse](t, kneeGearRR)
	if kneeGear.Total != 1 || kneeGear.Items[0].ID != 5 {
		t.Fatalf("expected gear ID 5 for knee McDavid filter, got %+v", kneeGear)
	}
	initialStock := kneeGear.Items[0].StockCount

	// 2. Place an order for 2 units of gear ID 5 and 1 unit of gear ID 2.
	orderRR := performRequest(t, router, http.MethodPost, "/api/gear/orders", models.CreateGearOrderRequest{
		TrainingMode:    models.TrainingModeRacketCourt,
		City:            "تهران، سعادت‌آباد",
		ShippingAddress: "بلوار دریا، پلاک ۲۴، واحد ۳",
		Notes:           "ارسال عصرگاهی",
		Items: []models.GearOrderItem{
			{GearID: 5, Quantity: 2},
			{GearID: 2, Quantity: 1},
		},
	}, headers)
	if orderRR.Code != http.StatusCreated {
		t.Fatalf("POST /api/gear/orders failed (%d): %s", orderRR.Code, orderRR.Body.String())
	}
	orderResp := decodeBody[models.CreateGearOrderResponse](t, orderRR)
	expectedTotal := 2*1690000 + 2350000
	if orderResp.Order.TotalToman != expectedTotal || orderResp.Order.Status != "confirmed" || orderResp.Order.TotalLabel == "" {
		t.Fatalf("unexpected gear order totals/status: %+v", orderResp.Order)
	}

	// Verify stock decremented.
	afterGearRR := performRequest(t, router, http.MethodGet, "/api/gear?injury_tag=زانو&q=مک‌دیوید", nil, headers)
	afterGear := decodeBody[models.GearListResponse](t, afterGearRR)
	if afterGear.Items[0].StockCount != initialStock-2 {
		t.Fatalf("expected stock count %d after order, got %d", initialStock-2, afterGear.Items[0].StockCount)
	}

	// 3. Ordering more than stock returns 409 Conflict.
	overOrderRR := performRequest(t, router, http.MethodPost, "/api/gear/orders", models.CreateGearOrderRequest{
		City:            "تهران",
		ShippingAddress: "خیابان ولیعصر",
		Items: []models.GearOrderItem{
			{GearID: 5, Quantity: 999},
		},
	}, headers)
	if overOrderRR.Code != http.StatusConflict {
		t.Fatalf("expected 409 conflict when ordering beyond stock, got %d", overOrderRR.Code)
	}

	// 4. GET /api/gear/orders lists the order.
	ordersListRR := performRequest(t, router, http.MethodGet, "/api/gear/orders", nil, headers)
	if ordersListRR.Code != http.StatusOK {
		t.Fatalf("GET /api/gear/orders failed (%d)", ordersListRR.Code)
	}
	ordersList := decodeBody[models.GearOrdersResponse](t, ordersListRR)
	if ordersList.Total != 1 || ordersList.Orders[0].ID != orderResp.Order.ID {
		t.Fatalf("unexpected orders list: %+v", ordersList)
	}
}
