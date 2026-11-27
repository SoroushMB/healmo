package handlers

import (
	"context"
	"encoding/json"
	"errors"
	"io"
	"log/slog"
	"net/http"
	"strconv"
	"strings"
	"time"

	"healmo-backend/internal/mailer"
	"healmo-backend/internal/models"
	"healmo-backend/internal/repository"
)

const SessionCookieName = "healmo_session"

type contextKeyUserID struct{}

type Handler struct {
	repo   *repository.Repository
	mailer *mailer.Mailer
	logger *slog.Logger
}

func New(repo *repository.Repository, mail *mailer.Mailer, logger *slog.Logger) *Handler {
	if logger == nil {
		logger = slog.Default()
	}
	if mail == nil {
		mail = mailer.New(mailer.Config{}, logger)
	}
	return &Handler{
		repo:   repo,
		mailer: mail,
		logger: logger,
	}
}

func UserIDFromContext(ctx context.Context) (int64, bool) {
	uid, ok := ctx.Value(contextKeyUserID{}).(int64)
	return uid, ok && uid > 0
}

func (h *Handler) RegisterRoutes(mux *http.ServeMux) {
	// Public authentication and health endpoints
	mux.HandleFunc("GET /api/health", h.Health)
	mux.HandleFunc("POST /api/auth/request-otp", h.RequestOTP)
	mux.HandleFunc("POST /api/auth/verify-otp", h.VerifyOTP)
	mux.HandleFunc("POST /api/auth/logout", h.Logout)

	// Authenticated endpoints
	mux.Handle("GET /api/auth/me", h.RequireAuth(h.AuthMe))
	mux.Handle("POST /api/auth/survey", h.RequireAuth(h.SubmitSurvey))
	mux.Handle("GET /api/offers", h.RequireAuth(h.GetOffers))

	mux.Handle("GET /api/home", h.RequireAuth(h.Home))
	mux.Handle("GET /api/activities", h.RequireAuth(h.ListActivities))
	mux.Handle("POST /api/activities", h.RequireAuth(h.CreateActivity))
	mux.Handle("POST /api/activities/{id}/join", h.RequireAuth(h.ToggleJoinActivity))
	mux.Handle("GET /api/venues", h.RequireAuth(h.ListVenues))
	mux.Handle("GET /api/venues/{id}", h.RequireAuth(h.GetVenue))
	mux.Handle("POST /api/bookings", h.RequireAuth(h.CreateBooking))
	mux.Handle("GET /api/clubs", h.RequireAuth(h.ListClubs))
	mux.Handle("POST /api/clubs/{id}/join", h.RequireAuth(h.ToggleJoinClub))
	mux.Handle("GET /api/standings", h.RequireAuth(h.ListStandings))
	mux.Handle("GET /api/notifications", h.RequireAuth(h.ListNotifications))
	mux.Handle("PATCH /api/notifications/{id}/read", h.RequireAuth(h.MarkNotificationRead))
	mux.Handle("POST /api/notifications/read-all", h.RequireAuth(h.MarkAllNotificationsRead))
	mux.Handle("GET /api/profile", h.RequireAuth(h.GetProfile))
	mux.Handle("PATCH /api/profile", h.RequireAuth(h.UpdateProfile))
	mux.Handle("GET /api/badges", h.RequireAuth(h.ListBadges))

	mux.Handle("GET /api/performance/dashboard", h.RequireAuth(h.GetPerformanceDashboard))
	mux.Handle("PUT /api/health/profile", h.RequireAuth(h.UpdateHealthProfile))
	mux.Handle("POST /api/health/daily", h.RequireAuth(h.LogDailyHealth))
	mux.Handle("GET /api/workouts", h.RequireAuth(h.ListWorkouts))
	mux.Handle("GET /api/workouts/{id}", h.RequireAuth(h.GetWorkout))
	mux.Handle("POST /api/workouts", h.RequireAuth(h.CreateWorkout))
	mux.Handle("POST /api/workouts/{id}/kudos", h.RequireAuth(h.ToggleWorkoutKudos))
	mux.Handle("POST /api/tabata/presets", h.RequireAuth(h.CreateTabataPreset))

	// Clinical telemetry, registered doctors, injury dispatch, and workout gear endpoints
	mux.Handle("POST /api/telemetry/sessions/sync", h.RequireAuth(h.SyncTelemetrySessions))
	mux.Handle("GET /api/telemetry/sessions", h.RequireAuth(h.ListTelemetrySessions))
	mux.Handle("GET /api/doctors", h.RequireAuth(h.ListDoctors))
	mux.Handle("POST /api/doctors/register", h.RequireAuth(h.RegisterDoctor))
	mux.Handle("POST /api/injuries/report", h.RequireAuth(h.CreateInjuryReport))
	mux.Handle("GET /api/injuries", h.RequireAuth(h.ListAthleteInjuries))
	mux.Handle("GET /api/doctor/cases", h.RequireAuth(h.ListDoctorCases))
	mux.Handle("POST /api/doctor/cases/{id}/respond", h.RequireAuth(h.RespondToDoctorCase))
	mux.Handle("GET /api/gear", h.RequireAuth(h.ListWorkoutGear))
	mux.Handle("POST /api/gear/orders", h.RequireAuth(h.CreateGearOrder))
	mux.Handle("GET /api/gear/orders", h.RequireAuth(h.ListGearOrders))
}

func (h *Handler) Routes(allowedOrigins []string) http.Handler {
	mux := http.NewServeMux()
	h.RegisterRoutes(mux)
	return RecoverMiddleware(h.logger, CORSMiddleware(allowedOrigins, mux))
}

func CORSMiddleware(allowedOrigins []string, next http.Handler) http.Handler {
	allowed := make(map[string]struct{}, len(allowedOrigins))
	for _, origin := range allowedOrigins {
		trimmed := strings.TrimSpace(origin)
		if trimmed != "" {
			allowed[trimmed] = struct{}{}
		}
	}

	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		origin := r.Header.Get("Origin")
		if origin != "" {
			if _, ok := allowed[origin]; ok {
				w.Header().Set("Access-Control-Allow-Origin", origin)
				w.Header().Set("Vary", "Origin")
				w.Header().Set("Access-Control-Allow-Methods", "GET, POST, PATCH, PUT, DELETE, OPTIONS")
				w.Header().Set("Access-Control-Allow-Headers", "Content-Type, Authorization, Accept")
				w.Header().Set("Access-Control-Allow-Credentials", "true")
				w.Header().Set("Access-Control-Max-Age", "86400")
			}
		}

		if r.Method == http.MethodOptions {
			w.WriteHeader(http.StatusNoContent)
			return
		}

		next.ServeHTTP(w, r)
	})
}

func RecoverMiddleware(logger *slog.Logger, next http.Handler) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		defer func() {
			if rec := recover(); rec != nil {
				logger.Error("panic recovered", "panic", rec, "method", r.Method, "path", r.URL.Path)
				writeError(w, http.StatusInternalServerError, "خطای داخلی سرور رخ داد.")
			}
		}()
		next.ServeHTTP(w, r)
	})
}

func (h *Handler) RequireAuth(next http.HandlerFunc) http.Handler {
	return http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		token := extractSessionToken(r)
		if token == "" {
			writeError(w, http.StatusUnauthorized, "برای دسترسی به این بخش ابتدا وارد حساب کاربری خود شوید.")
			return
		}

		userID, err := h.repo.GetUserIDBySessionToken(r.Context(), token)
		if err != nil {
			if errors.Is(err, repository.ErrUnauthorized) {
				writeError(w, http.StatusUnauthorized, "نشست کاربری شما منقضی شده یا معتبر نیست. لطفاً دوباره وارد شوید.")
				return
			}
			h.handleRepoError(w, err)
			return
		}

		ctx := context.WithValue(r.Context(), contextKeyUserID{}, userID)
		next.ServeHTTP(w, r.WithContext(ctx))
	})
}

func extractSessionToken(r *http.Request) string {
	authHeader := strings.TrimSpace(r.Header.Get("Authorization"))
	if len(authHeader) > 7 && strings.EqualFold(authHeader[:7], "Bearer ") {
		if token := strings.TrimSpace(authHeader[7:]); token != "" {
			return token
		}
	}
	if cookie, err := r.Cookie(SessionCookieName); err == nil {
		if token := strings.TrimSpace(cookie.Value); token != "" {
			return token
		}
	}
	return ""
}

func (h *Handler) requireUserID(w http.ResponseWriter, r *http.Request) (int64, bool) {
	uid, ok := UserIDFromContext(r.Context())
	if !ok {
		writeError(w, http.StatusUnauthorized, "برای دسترسی به این بخش ابتدا وارد حساب کاربری خود شوید.")
		return 0, false
	}
	return uid, true
}

func (h *Handler) Health(w http.ResponseWriter, _ *http.Request) {
	writeJSON(w, http.StatusOK, models.HealthResponse{
		Status:  "ok",
		Service: "healmo-backend",
	})
}

func (h *Handler) RequestOTP(w http.ResponseWriter, r *http.Request) {
	var req models.RequestOTPRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	email, err := repository.NormalizeAndValidateEmail(req.Email)
	if err != nil {
		writeError(w, http.StatusBadRequest, "لطفاً یک نشانی ایمیل معتبر وارد کنید.")
		return
	}

	otpCode, err := repository.GenerateNumericOTP()
	if err != nil {
		h.logger.Error("failed to generate otp code", "error", err)
		writeError(w, http.StatusInternalServerError, "خطا در تولید کد تایید.")
		return
	}

	sendRes, err := h.mailer.SendOTP(r.Context(), email, otpCode)
	if err != nil {
		h.logger.Error("failed to deliver otp email", "email", email, "error", err)
		writeError(w, http.StatusInternalServerError, "ارسال ایمیل کد تایید ناموفق بود. لطفاً دوباره تلاش کنید.")
		return
	}

	codeHash := repository.HashOTP(email, otpCode)
	otpPreview := ""
	if sendRes.DeliveryMode == mailer.DeliveryModePreview {
		otpPreview = otpCode
	}

	expiresAt := time.Now().UTC().Add(repository.OTPExpiryDuration)
	if err := h.repo.SaveOTPAndOutbox(
		r.Context(),
		email,
		codeHash,
		otpPreview,
		sendRes.Subject,
		sendRes.HTMLBody,
		sendRes.DeliveryMode,
		expiresAt,
	); err != nil {
		h.handleRepoError(w, err)
		return
	}

	resp := models.RequestOTPResponse{
		Message:          "کد تایید به نشانی ایمیل شما ارسال شد.",
		Email:            email,
		ExpiresInSeconds: int(repository.OTPExpiryDuration.Seconds()),
		DeliveryMode:     sendRes.DeliveryMode,
		EmailSubject:     sendRes.Subject,
	}
	if sendRes.DeliveryMode == mailer.DeliveryModePreview {
		resp.Message = "کد تایید ۴ رقمی ایجاد شد و پیش‌نمایش ایمیل آماده است."
		resp.DevOTP = otpCode
		resp.EmailPreviewHTML = sendRes.HTMLBody
	}

	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) VerifyOTP(w http.ResponseWriter, r *http.Request) {
	var req models.VerifyOTPRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	resp, err := h.repo.VerifyOTPAndCreateSession(r.Context(), req.Email, req.Code)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}

	isSecure := r.TLS != nil || strings.EqualFold(r.Header.Get("X-Forwarded-Proto"), "https")
	http.SetCookie(w, &http.Cookie{
		Name:     SessionCookieName,
		Value:    resp.Token,
		Path:     "/",
		MaxAge:   int(repository.SessionDuration.Seconds()),
		Expires:  time.Now().UTC().Add(repository.SessionDuration),
		HttpOnly: true,
		SameSite: http.SameSiteLaxMode,
		Secure:   isSecure,
	})

	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) AuthMe(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	resp, err := h.repo.GetAuthMe(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) Logout(w http.ResponseWriter, r *http.Request) {
	token := extractSessionToken(r)
	if token != "" {
		if err := h.repo.RevokeSession(r.Context(), token); err != nil {
			h.handleRepoError(w, err)
			return
		}
	}

	isSecure := r.TLS != nil || strings.EqualFold(r.Header.Get("X-Forwarded-Proto"), "https")
	http.SetCookie(w, &http.Cookie{
		Name:     SessionCookieName,
		Value:    "",
		Path:     "/",
		MaxAge:   -1,
		Expires:  time.Unix(0, 0).UTC(),
		HttpOnly: true,
		SameSite: http.SameSiteLaxMode,
		Secure:   isSecure,
	})

	writeJSON(w, http.StatusOK, models.LogoutResponse{
		Message: "با موفقیت از حساب کاربری خارج شدید.",
	})
}

func (h *Handler) SubmitSurvey(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.SubmitSurveyRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	resp, err := h.repo.SubmitSurvey(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) GetOffers(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	resp, err := h.repo.GetCustomizedOffers(r.Context(), userID, 6)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) Home(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	city := r.URL.Query().Get("city")
	resp, err := h.repo.GetHome(r.Context(), userID, city)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) ListActivities(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	q := r.URL.Query().Get("q")
	sport := r.URL.Query().Get("sport")
	city := r.URL.Query().Get("city")

	activities, err := h.repo.ListActivities(r.Context(), userID, q, sport, city)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.ActivitiesResponse{
		Activities: activities,
		Total:      len(activities),
	})
}

func (h *Handler) CreateActivity(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.CreateActivityRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	if errMsg := validateCreateActivity(req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	activity, err := h.repo.CreateActivity(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}

	writeJSON(w, http.StatusCreated, models.CreateActivityResponse{
		Activity: activity,
		Message:  "فعالیت با موفقیت ثبت شد.",
	})
}

func (h *Handler) ToggleJoinActivity(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	id, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه فعالیت معتبر نیست.")
		return
	}

	resp, err := h.repo.ToggleJoinActivity(r.Context(), userID, id)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) ListVenues(w http.ResponseWriter, r *http.Request) {
	if _, ok := h.requireUserID(w, r); !ok {
		return
	}

	q := r.URL.Query().Get("q")
	city := r.URL.Query().Get("city")
	sport := r.URL.Query().Get("sport")
	featured := r.URL.Query().Get("featured")
	sortBy := r.URL.Query().Get("sort")

	venues, err := h.repo.ListVenues(r.Context(), q, city, sport, featured, sortBy)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.VenuesResponse{
		Venues: venues,
		Total:  len(venues),
	})
}

func (h *Handler) GetVenue(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	id, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه مجموعه معتبر نیست.")
		return
	}

	bookingDate := r.URL.Query().Get("date")
	resp, err := h.repo.GetVenueByID(r.Context(), userID, id, bookingDate)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) CreateBooking(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.CreateBookingRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	if req.VenueID <= 0 {
		writeError(w, http.StatusBadRequest, "شناسه مجموعه ورزشی الزامی است.")
		return
	}
	if strings.TrimSpace(req.SlotLabel) == "" {
		writeError(w, http.StatusBadRequest, "انتخاب بازه زمانی الزامی است.")
		return
	}
	if strings.TrimSpace(req.BookingDate) == "" {
		writeError(w, http.StatusBadRequest, "انتخاب تاریخ رزرو الزامی است.")
		return
	}

	booking, err := h.repo.CreateBooking(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}

	writeJSON(w, http.StatusCreated, models.CreateBookingResponse{
		Booking: booking,
		Message: "رزرو با موفقیت ثبت شد.",
	})
}

func (h *Handler) ListClubs(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	q := r.URL.Query().Get("q")
	sport := r.URL.Query().Get("sport")
	city := r.URL.Query().Get("city")

	clubs, err := h.repo.ListClubs(r.Context(), userID, q, sport, city)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.ClubsResponse{
		Clubs: clubs,
		Total: len(clubs),
	})
}

func (h *Handler) ToggleJoinClub(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	id, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه باشگاه معتبر نیست.")
		return
	}

	resp, err := h.repo.ToggleJoinClub(r.Context(), userID, id)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) ListStandings(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	sport := r.URL.Query().Get("sport")
	standings, err := h.repo.ListStandings(r.Context(), userID, sport)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.StandingsResponse{
		Standings: standings,
		Total:     len(standings),
	})
}

func (h *Handler) ListNotifications(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	unreadOnly := strings.EqualFold(strings.TrimSpace(r.URL.Query().Get("unread_only")), "true")
	resp, err := h.repo.ListNotifications(r.Context(), userID, unreadOnly)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) MarkNotificationRead(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	id, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه اعلان معتبر نیست.")
		return
	}

	resp, err := h.repo.MarkNotificationRead(r.Context(), userID, id)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) MarkAllNotificationsRead(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	resp, err := h.repo.MarkAllNotificationsRead(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) GetProfile(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	resp, err := h.repo.GetProfile(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) UpdateProfile(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.UpdateProfileRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	if req.FullName == nil && req.City == nil && req.Bio == nil {
		writeError(w, http.StatusBadRequest, "حداقل یکی از فیلدهای نام، شهر یا معرفی باید ارسال شود.")
		return
	}
	if req.FullName != nil && strings.TrimSpace(*req.FullName) == "" {
		writeError(w, http.StatusBadRequest, "نام کامل نمی‌تواند خالی باشد.")
		return
	}
	if req.City != nil && strings.TrimSpace(*req.City) == "" {
		writeError(w, http.StatusBadRequest, "شهر نمی‌تواند خالی باشد.")
		return
	}

	user, err := h.repo.UpdateProfile(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}

	writeJSON(w, http.StatusOK, models.UpdateProfileResponse{
		User:    user,
		Message: "پروفایل با موفقیت به‌روزرسانی شد.",
	})
}

func (h *Handler) ListBadges(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	resp, err := h.repo.ListBadges(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) GetPerformanceDashboard(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	rangeParam := r.URL.Query().Get("range")
	resp, err := h.repo.GetPerformanceDashboard(r.Context(), userID, rangeParam)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) UpdateHealthProfile(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.UpdateHealthProfileRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	hp, err := h.repo.UpdateHealthProfile(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.UpdateHealthProfileResponse{
		HealthProfile: hp,
		Message:       "پروفایل سلامت و اهداف بدنی با موفقیت به‌روزرسانی شد.",
	})
}

func (h *Handler) LogDailyHealth(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.LogDailyHealthRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	resp, err := h.repo.LogDailyHealth(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) ListWorkouts(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	sport := r.URL.Query().Get("sport")
	workoutType := r.URL.Query().Get("type")
	q := r.URL.Query().Get("q")

	workouts, err := h.repo.ListWorkouts(r.Context(), userID, sport, workoutType, q)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.WorkoutsResponse{
		Workouts: workouts,
		Total:    len(workouts),
	})
}

func (h *Handler) GetWorkout(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	id, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه تمرین معتبر نیست.")
		return
	}

	workout, err := h.repo.GetWorkoutByID(r.Context(), userID, id)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.WorkoutDetailResponse{
		Workout: workout,
	})
}

func (h *Handler) CreateWorkout(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.CreateWorkoutRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	workout, err := h.repo.CreateWorkout(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusCreated, models.CreateWorkoutResponse{
		Workout: workout,
		Message: "تمرین جدید با تحلیل کامل ثبت شد.",
	})
}

func (h *Handler) ToggleWorkoutKudos(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	id, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه تمرین معتبر نیست.")
		return
	}

	resp, err := h.repo.ToggleWorkoutKudos(r.Context(), userID, id)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) CreateTabataPreset(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.CreateTabataPresetRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	preset, err := h.repo.CreateTabataPreset(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusCreated, models.CreateTabataPresetResponse{
		Preset:  preset,
		Message: "پروتکل تاباتای اختصاصی با موفقیت ذخیره شد.",
	})
}

func (h *Handler) SyncTelemetrySessions(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var raw json.RawMessage
	if errMsg := decodeJSON(w, r, &raw); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	var probe struct {
		Sessions json.RawMessage `json:"sessions"`
	}
	if err := json.Unmarshal(raw, &probe); err != nil {
		writeError(w, http.StatusBadRequest, "فرمت JSON درخواست معتبر نیست.")
		return
	}

	var inputs []models.SyncTelemetrySessionInput
	if len(probe.Sessions) > 0 && string(probe.Sessions) != "null" {
		if err := json.Unmarshal(probe.Sessions, &inputs); err != nil {
			writeError(w, http.StatusBadRequest, "فرمت آرایه جلسات تله‌متری معتبر نیست.")
			return
		}
	} else {
		var single models.SyncTelemetrySessionInput
		if err := json.Unmarshal(raw, &single); err != nil {
			writeError(w, http.StatusBadRequest, "فرمت اطلاعات جلسه تله‌متری معتبر نیست.")
			return
		}
		if strings.TrimSpace(single.ClientLocalID) != "" || strings.TrimSpace(single.Sport) != "" || single.DurationSec > 0 || strings.TrimSpace(single.TrainingMode) != "" {
			inputs = []models.SyncTelemetrySessionInput{single}
		}
	}

	resp, err := h.repo.SyncTelemetrySessions(r.Context(), userID, inputs)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) ListTelemetrySessions(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	trainingMode := r.URL.Query().Get("training_mode")
	sessions, err := h.repo.ListTelemetrySessions(r.Context(), userID, trainingMode)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.TelemetryListResponse{
		Sessions: sessions,
		Total:    len(sessions),
	})
}

func (h *Handler) ListDoctors(w http.ResponseWriter, r *http.Request) {
	if _, ok := h.requireUserID(w, r); !ok {
		return
	}

	sport := r.URL.Query().Get("sport")
	city := r.URL.Query().Get("city")
	specialty := r.URL.Query().Get("specialty")

	doctors, err := h.repo.ListDoctors(r.Context(), sport, city, specialty)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.DoctorsListResponse{
		Doctors: doctors,
		Total:   len(doctors),
	})
}

func (h *Handler) RegisterDoctor(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.RegisterDoctorRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	resp, err := h.repo.RegisterDoctor(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) CreateInjuryReport(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.CreateInjuryReportRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	resp, err := h.repo.CreateInjuryReport(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusCreated, resp)
}

func (h *Handler) ListAthleteInjuries(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	injuries, err := h.repo.ListAthleteInjuries(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.InjuryListResponse{
		Injuries: injuries,
		Total:    len(injuries),
	})
}

func (h *Handler) ListDoctorCases(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	resp, err := h.repo.ListDoctorCases(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, resp)
}

func (h *Handler) RespondToDoctorCase(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	caseID, err := parseIDParam(r, "id")
	if err != nil {
		writeError(w, http.StatusBadRequest, "شناسه پرونده آسیب معتبر نیست.")
		return
	}

	var req models.DoctorCaseRespondRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	updated, err := h.repo.RespondToDoctorCase(r.Context(), userID, caseID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.DoctorCaseRespondResponse{
		Case:    updated,
		Message: "تشخیص پزشکی و برنامه بازتوانی با موفقیت ثبت و برای ورزشکار ارسال شد.",
	})
}

func (h *Handler) ListWorkoutGear(w http.ResponseWriter, r *http.Request) {
	if _, ok := h.requireUserID(w, r); !ok {
		return
	}

	trainingMode := r.URL.Query().Get("training_mode")
	sport := r.URL.Query().Get("sport")
	injuryTag := r.URL.Query().Get("injury_tag")
	q := r.URL.Query().Get("q")

	items, err := h.repo.ListWorkoutGear(r.Context(), trainingMode, sport, injuryTag, q)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.GearListResponse{
		Items: items,
		Total: len(items),
	})
}

func (h *Handler) CreateGearOrder(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	var req models.CreateGearOrderRequest
	if errMsg := decodeJSON(w, r, &req); errMsg != "" {
		writeError(w, http.StatusBadRequest, errMsg)
		return
	}

	resp, err := h.repo.CreateGearOrder(r.Context(), userID, req)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusCreated, resp)
}

func (h *Handler) ListGearOrders(w http.ResponseWriter, r *http.Request) {
	userID, ok := h.requireUserID(w, r)
	if !ok {
		return
	}

	orders, err := h.repo.ListGearOrders(r.Context(), userID)
	if err != nil {
		h.handleRepoError(w, err)
		return
	}
	writeJSON(w, http.StatusOK, models.GearOrdersResponse{
		Orders: orders,
		Total:  len(orders),
	})
}

func validateCreateActivity(req models.CreateActivityRequest) string {
	switch {
	case strings.TrimSpace(req.Title) == "":
		return "عنوان فعالیت الزامی است."
	case strings.TrimSpace(req.Sport) == "":
		return "نوع ورزش الزامی است."
	case strings.TrimSpace(req.DateLabel) == "":
		return "تاریخ برگزاری الزامی است."
	case strings.TrimSpace(req.TimeLabel) == "":
		return "ساعت برگزاری الزامی است."
	case strings.TrimSpace(req.VenueName) == "":
		return "نام مجموعه یا محل برگزاری الزامی است."
	case strings.TrimSpace(req.City) == "":
		return "نام شهر یا محله الزامی است."
	case req.PriceToman < 0:
		return "مبلغ نمی‌تواند منفی باشد."
	case req.MaxParticipants < 1 || req.MaxParticipants > 200:
		return "حداکثر ظرفیت شرکت‌کنندگان باید بین ۱ تا ۲۰۰ نفر باشد."
	default:
		return ""
	}
}

func parseIDParam(r *http.Request, key string) (int64, error) {
	raw := strings.TrimSpace(r.PathValue(key))
	id, err := strconv.ParseInt(raw, 10, 64)
	if err != nil || id <= 0 {
		return 0, errors.New("invalid id")
	}
	return id, nil
}

func decodeJSON(w http.ResponseWriter, r *http.Request, dst any) string {
	if r.Body == nil {
		return "بدنه درخواست نباید خالی باشد."
	}
	limited := http.MaxBytesReader(w, r.Body, 1<<20)
	dec := json.NewDecoder(limited)
	if err := dec.Decode(dst); err != nil {
		if errors.Is(err, io.EOF) {
			return "بدنه درخواست نباید خالی باشد."
		}
		return "فرمت JSON درخواست معتبر نیست."
	}
	var extra any
	if err := dec.Decode(&extra); err != io.EOF {
		return "بدنه درخواست فقط باید شامل یک آبجکت JSON باشد."
	}
	return ""
}

func (h *Handler) handleRepoError(w http.ResponseWriter, err error) {
	switch {
	case errors.Is(err, repository.ErrUnauthorized):
		writeError(w, http.StatusUnauthorized, "نشست کاربری شما معتبر نیست. لطفاً دوباره وارد شوید.")
	case errors.Is(err, repository.ErrForbidden):
		writeError(w, http.StatusForbidden, "شما دسترسی لازم برای انجام این عملیات پزشکی را ندارید.")
	case errors.Is(err, repository.ErrOTPInvalid):
		writeError(w, http.StatusUnauthorized, "کد تایید نادرست یا نامعتبر است.")
	case errors.Is(err, repository.ErrOTPExpired):
		writeError(w, http.StatusUnauthorized, "کد تایید منقضی شده است. لطفاً کد جدید دریافت کنید.")
	case errors.Is(err, repository.ErrOTPMaxAttempts):
		writeError(w, http.StatusTooManyRequests, "تعداد تلاش‌های ناموفق بیش از حد مجاز است. لطفاً کد جدید دریافت کنید.")
	case errors.Is(err, repository.ErrNotFound):
		writeError(w, http.StatusNotFound, "مورد درخواستی یافت نشد.")
	case errors.Is(err, repository.ErrOutOfStock):
		writeError(w, http.StatusConflict, "موجودی این تجهیز در انبار کافی نیست.")
	case errors.Is(err, repository.ErrConflict):
		writeError(w, http.StatusConflict, "این بازه زمانی در تاریخ انتخاب‌شده قبلاً رزرو شده است.")
	case errors.Is(err, repository.ErrCapacityFull):
		writeError(w, http.StatusConflict, "ظرفیت این فعالیت تکمیل شده است.")
	case errors.Is(err, repository.ErrValidation):
		msg := strings.TrimSpace(strings.TrimPrefix(err.Error(), repository.ErrValidation.Error()+":"))
		if msg == "" || msg == repository.ErrValidation.Error() {
			msg = "اطلاعات ارسال‌شده معتبر نیست."
		} else if !strings.HasSuffix(msg, ".") {
			msg += "."
		}
		writeError(w, http.StatusBadRequest, msg)
	default:
		h.logger.Error("repository error", "error", err)
		writeError(w, http.StatusInternalServerError, "خطای داخلی سرور رخ داد.")
	}
}

func writeError(w http.ResponseWriter, status int, msg string) {
	writeJSON(w, status, models.ErrorResponse{Error: msg})
}

func writeJSON(w http.ResponseWriter, status int, payload any) {
	w.Header().Set("Content-Type", "application/json; charset=utf-8")
	w.WriteHeader(status)
	_ = json.NewEncoder(w).Encode(payload)
}
