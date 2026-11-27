package repository

import (
	"context"
	"database/sql"
	"encoding/json"
	"errors"
	"fmt"
	"math"
	"strconv"
	"strings"
	"time"

	"healmo-backend/internal/models"
)

func upsertDoctorProfileTx(ctx context.Context, tx *sql.Tx, dp models.DoctorProfile) error {
	sports := dp.SupportedSports
	if sports == nil {
		sports = []string{}
	}
	sportsBytes, err := json.Marshal(sports)
	if err != nil {
		return fmt.Errorf("encode doctor supported sports: %w", err)
	}

	avatarURL := strings.TrimSpace(dp.AvatarURL)
	if avatarURL == "" {
		avatarURL = defaultNewUserAvatar
	}
	rating := dp.Rating
	if rating <= 0 {
		rating = 4.9
	}

	if _, err := tx.ExecContext(ctx, `
		INSERT INTO doctor_profiles (
			user_id, medical_council_code, specialty, clinic_name, city, bio,
			supported_sports_json, years_experience, consultation_fee_toman,
			rating, is_verified, accepts_emergency, avatar_url, updated_at
		) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, datetime('now'))
		ON CONFLICT(user_id) DO UPDATE SET
			medical_council_code = excluded.medical_council_code,
			specialty = excluded.specialty,
			clinic_name = excluded.clinic_name,
			city = excluded.city,
			bio = excluded.bio,
			supported_sports_json = excluded.supported_sports_json,
			years_experience = excluded.years_experience,
			consultation_fee_toman = excluded.consultation_fee_toman,
			accepts_emergency = excluded.accepts_emergency,
			avatar_url = excluded.avatar_url,
			updated_at = datetime('now')`,
		dp.UserID, dp.MedicalCouncilCode, dp.Specialty, dp.ClinicName, dp.City, dp.Bio,
		string(sportsBytes), dp.YearsExperience, dp.ConsultationFeeToman,
		rating, boolToInt(dp.IsVerified), boolToInt(dp.AcceptsEmergency), avatarURL,
	); err != nil {
		return fmt.Errorf("upsert doctor profile: %w", err)
	}
	return nil
}

func (r *Repository) getDoctorProfileByUserID(ctx context.Context, userID int64) (models.DoctorProfile, error) {
	row := r.db.QueryRowContext(ctx, `
		SELECT dp.user_id, u.full_name, COALESCE(u.email, ''),
		       dp.medical_council_code, dp.specialty, dp.clinic_name, dp.city, dp.bio,
		       dp.supported_sports_json, dp.years_experience, dp.consultation_fee_toman,
		       dp.rating, dp.is_verified, dp.accepts_emergency, dp.avatar_url, dp.updated_at
		FROM doctor_profiles dp
		JOIN users u ON u.id = dp.user_id
		WHERE dp.user_id = ?`, userID,
	)
	dp, err := scanDoctorProfile(row)
	if errors.Is(err, sql.ErrNoRows) {
		return models.DoctorProfile{}, ErrNotFound
	}
	if err != nil {
		return models.DoctorProfile{}, fmt.Errorf("query doctor profile: %w", err)
	}
	return dp, nil
}

func scanDoctorProfile(s rowScanner) (models.DoctorProfile, error) {
	var dp models.DoctorProfile
	var sportsJSON string
	var verifiedInt, emergencyInt int
	if err := s.Scan(
		&dp.UserID, &dp.FullName, &dp.Email,
		&dp.MedicalCouncilCode, &dp.Specialty, &dp.ClinicName, &dp.City, &dp.Bio,
		&sportsJSON, &dp.YearsExperience, &dp.ConsultationFeeToman,
		&dp.Rating, &verifiedInt, &emergencyInt, &dp.AvatarURL, &dp.UpdatedAt,
	); err != nil {
		return models.DoctorProfile{}, err
	}
	dp.SupportedSports = decodeStringSlice(sportsJSON)
	dp.IsVerified = verifiedInt == 1
	dp.AcceptsEmergency = emergencyInt == 1
	dp.ConsultationFeeLabel = FormatTomanLabel(dp.ConsultationFeeToman, "")
	return dp, nil
}

func (r *Repository) ListDoctors(ctx context.Context, sport, city, specialty string) ([]models.DoctorProfile, error) {
	rows, err := r.db.QueryContext(ctx, `
		SELECT dp.user_id, u.full_name, COALESCE(u.email, ''),
		       dp.medical_council_code, dp.specialty, dp.clinic_name, dp.city, dp.bio,
		       dp.supported_sports_json, dp.years_experience, dp.consultation_fee_toman,
		       dp.rating, dp.is_verified, dp.accepts_emergency, dp.avatar_url, dp.updated_at
		FROM doctor_profiles dp
		JOIN users u ON u.id = dp.user_id
		WHERE u.role = 'doctor'
		ORDER BY dp.is_verified DESC, dp.accepts_emergency DESC, dp.rating DESC, dp.user_id ASC`,
	)
	if err != nil {
		return nil, fmt.Errorf("list doctors: %w", err)
	}
	defer rows.Close()

	normSport := NormalizePersian(sport)
	normCity := NormalizePersian(city)
	normSpec := NormalizePersian(specialty)

	doctors := make([]models.DoctorProfile, 0)
	for rows.Next() {
		dp, err := scanDoctorProfile(rows)
		if err != nil {
			return nil, fmt.Errorf("scan doctor profile: %w", err)
		}
		if !isAllFilter(normSport) {
			matched := strings.Contains(NormalizePersian(dp.Specialty+" "+dp.Bio), normSport)
			if !matched {
				for _, s := range dp.SupportedSports {
					if sportsMatch(s, normSport) {
						matched = true
						break
					}
				}
			}
			if !matched {
				continue
			}
		}
		if !isAllFilter(normCity) {
			cityRoot := extractCityRoot(normCity)
			dpCity := NormalizePersian(dp.City)
			if !strings.Contains(dpCity, normCity) && (cityRoot == "" || !strings.Contains(dpCity, cityRoot)) {
				continue
			}
		}
		if !isAllFilter(normSpec) {
			hay := NormalizePersian(dp.Specialty + " " + dp.Bio + " " + dp.ClinicName)
			if !strings.Contains(hay, normSpec) {
				continue
			}
		}
		doctors = append(doctors, dp)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate doctors: %w", err)
	}
	return doctors, nil
}

func (r *Repository) RegisterDoctor(ctx context.Context, userID int64, req models.RegisterDoctorRequest) (models.RegisterDoctorResponse, error) {
	currentUser, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.RegisterDoctorResponse{}, err
	}

	code := NormalizePersian(req.MedicalCouncilCode)
	if code == "" {
		return models.RegisterDoctorResponse{}, fmt.Errorf("%w: کد نظام پزشکی الزامی است", ErrValidation)
	}
	specialty := NormalizePersian(req.Specialty)
	if specialty == "" {
		return models.RegisterDoctorResponse{}, fmt.Errorf("%w: تخصص پزشکی الزامی است", ErrValidation)
	}
	clinicName := NormalizePersian(req.ClinicName)
	if clinicName == "" {
		return models.RegisterDoctorResponse{}, fmt.Errorf("%w: نام کلینیک یا مطب الزامی است", ErrValidation)
	}

	fullName := NormalizePersian(req.FullName)
	if fullName == "" {
		fullName = currentUser.FullName
	}
	city := NormalizePersian(req.City)
	if city == "" {
		city = currentUser.City
	}
	bio := NormalizePersian(req.Bio)
	if bio == "" {
		bio = currentUser.Bio
	}
	sports := normalizeUniqueStrings(req.SupportedSports)
	if len(sports) == 0 {
		sports = currentUser.PreferredSports
	}
	if len(sports) == 0 {
		sports = []string{"پدل", "دویدن"}
	}

	yearsExp := req.YearsExperience
	if yearsExp < 0 {
		return models.RegisterDoctorResponse{}, fmt.Errorf("%w: سابقه فعالیت نمی‌تواند منفی باشد", ErrValidation)
	}
	if yearsExp == 0 {
		yearsExp = 5
	}

	fee := req.ConsultationFeeToman
	if fee < 0 {
		return models.RegisterDoctorResponse{}, fmt.Errorf("%w: تعرفه ویزیت نمی‌تواند منفی باشد", ErrValidation)
	}
	if fee == 0 {
		fee = 450000
	}

	acceptsEmergency := true
	if req.AcceptsEmergency != nil {
		acceptsEmergency = *req.AcceptsEmergency
	}
	avatarURL := strings.TrimSpace(req.AvatarURL)
	if avatarURL == "" {
		avatarURL = currentUser.AvatarURL
	}

	dp := models.DoctorProfile{
		UserID:               userID,
		MedicalCouncilCode:   code,
		Specialty:            specialty,
		ClinicName:           clinicName,
		City:                 city,
		Bio:                  bio,
		SupportedSports:      sports,
		YearsExperience:      yearsExp,
		ConsultationFeeToman: fee,
		Rating:               4.9,
		IsVerified:           true,
		AcceptsEmergency:     acceptsEmergency,
		AvatarURL:            avatarURL,
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.RegisterDoctorResponse{}, fmt.Errorf("begin register doctor tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	if _, err := tx.ExecContext(ctx, `
		UPDATE users
		SET full_name = ?, city = ?, role = 'doctor', onboarding_completed = 1, updated_at = datetime('now')
		WHERE id = ?`,
		fullName, city, userID,
	); err != nil {
		return models.RegisterDoctorResponse{}, fmt.Errorf("update user role to doctor: %w", err)
	}

	if err := upsertDoctorProfileTx(ctx, tx, dp); err != nil {
		return models.RegisterDoctorResponse{}, err
	}

	notifMsg := fmt.Sprintf("پروفایل پزشکی شما با کد نظام پزشکی %s در %s ثبت و تایید شد.", code, clinicName)
	if err := insertNotificationTx(ctx, tx, userID, "ثبت‌نام پزشک تایید شد", notifMsg, "system"); err != nil {
		return models.RegisterDoctorResponse{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.RegisterDoctorResponse{}, fmt.Errorf("commit register doctor tx: %w", err)
	}

	updatedUser, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.RegisterDoctorResponse{}, err
	}
	savedProfile, err := r.getDoctorProfileByUserID(ctx, userID)
	if err != nil {
		return models.RegisterDoctorResponse{}, err
	}

	return models.RegisterDoctorResponse{
		User:          updatedUser,
		DoctorProfile: savedProfile,
		Message:       "پروفایل پزشک متخصص با موفقیت ثبت و فعال شد.",
	}, nil
}

func (r *Repository) SyncTelemetrySessions(ctx context.Context, userID int64, inputs []models.SyncTelemetrySessionInput) (models.SyncTelemetryResponse, error) {
	if len(inputs) == 0 {
		return models.SyncTelemetryResponse{}, fmt.Errorf("%w: حداقل یک جلسه تله‌متری برای همگام‌سازی لازم است", ErrValidation)
	}

	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.SyncTelemetryResponse{}, err
	}
	hp, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.SyncTelemetryResponse{}, err
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.SyncTelemetryResponse{}, fmt.Errorf("begin sync telemetry tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	syncedIDs := make([]int64, 0, len(inputs))
	now := time.Now().UTC()

	for _, in := range inputs {
		clientLocalID := strings.TrimSpace(in.ClientLocalID)
		if clientLocalID == "" {
			return models.SyncTelemetryResponse{}, fmt.Errorf("%w: شناسه محلی جلسه (client_local_id) الزامی است", ErrValidation)
		}

		mode := strings.TrimSpace(in.TrainingMode)
		if !models.IsValidTrainingMode(mode) {
			return models.SyncTelemetryResponse{}, fmt.Errorf("%w: حالت تمرینی %q معتبر نیست", ErrValidation, mode)
		}

		sport := NormalizePersian(in.Sport)
		if sport == "" {
			return models.SyncTelemetryResponse{}, fmt.Errorf("%w: نام رشته ورزشی الزامی است", ErrValidation)
		}

		if in.DurationSec <= 0 {
			return models.SyncTelemetryResponse{}, fmt.Errorf("%w: مدت زمان جلسه باید بیشتر از صفر ثانیه باشد", ErrValidation)
		}

		if !in.SensorPermissions.HasAnyPermission() {
			return models.SyncTelemetryResponse{}, fmt.Errorf("%w: تاییدیه دسترسی سنسورها برای همگام‌سازی تله‌متری الزامی است", ErrValidation)
		}

		title := NormalizePersian(in.Title)
		if title == "" {
			title = "تمرین " + sport
		}

		endedAt := strings.TrimSpace(in.EndedAt)
		var endedTime time.Time
		if endedAt == "" {
			endedTime = now
			endedAt = endedTime.Format(time.RFC3339)
		} else {
			parsedEnd, pErr := parseFlexibleTime(endedAt)
			if pErr != nil {
				return models.SyncTelemetryResponse{}, fmt.Errorf("%w: فرمت زمان پایان جلسه معتبر نیست", ErrValidation)
			}
			endedTime = parsedEnd.UTC()
			endedAt = endedTime.Format(time.RFC3339)
		}

		startedAt := strings.TrimSpace(in.StartedAt)
		if startedAt == "" {
			startedAt = endedTime.Add(-time.Duration(in.DurationSec) * time.Second).Format(time.RFC3339)
		} else {
			parsedStart, pErr := parseFlexibleTime(startedAt)
			if pErr != nil {
				return models.SyncTelemetryResponse{}, fmt.Errorf("%w: فرمت زمان شروع جلسه معتبر نیست", ErrValidation)
			}
			startedAt = parsedStart.UTC().Format(time.RFC3339)
		}

		estSpO2 := in.EstSpO2
		if estSpO2 <= 0 {
			estSpO2 = 98.0
		}
		peakGForce := in.PeakGForce
		if peakGForce <= 0 {
			peakGForce = 1.0
		}
		deviceSource := strings.TrimSpace(in.DeviceSource)
		if deviceSource == "" {
			deviceSource = "phone_sensors"
		}
		calories := in.CaloriesKCAL
		if calories <= 0 {
			rpeGuess := clampInt(in.RPE, 1, 10)
			if in.RPE == 0 {
				rpeGuess = 6
			}
			calories = EstimateCaloriesMET(sport, in.DurationSec, hp.WeightKG, rpeGuess)
		}

		permBytes, err := json.Marshal(in.SensorPermissions)
		if err != nil {
			return models.SyncTelemetryResponse{}, fmt.Errorf("encode sensor permissions: %w", err)
		}
		samples := in.VitalSamples
		if samples == nil {
			samples = []models.VitalSample{}
		}
		samplesBytes, err := json.Marshal(samples)
		if err != nil {
			return models.SyncTelemetryResponse{}, fmt.Errorf("encode vital samples: %w", err)
		}
		summary := in.SummaryMetrics
		if summary == nil {
			summary = map[string]any{}
		}
		summaryBytes, err := json.Marshal(summary)
		if err != nil {
			return models.SyncTelemetryResponse{}, fmt.Errorf("encode summary metrics: %w", err)
		}

		var existingWorkoutID sql.NullInt64
		err = tx.QueryRowContext(ctx, `
			SELECT workout_id FROM training_telemetry_sessions
			WHERE user_id = ? AND client_local_id = ?`,
			userID, clientLocalID,
		).Scan(&existingWorkoutID)
		if err != nil && !errors.Is(err, sql.ErrNoRows) {
			return models.SyncTelemetryResponse{}, fmt.Errorf("lookup existing telemetry session: %w", err)
		}

		var workoutIDArg any
		if in.WorkoutID != nil && *in.WorkoutID > 0 {
			workoutIDArg = *in.WorkoutID
		} else if existingWorkoutID.Valid {
			workoutIDArg = existingWorkoutID.Int64
		}

		if _, err := tx.ExecContext(ctx, `
			INSERT INTO training_telemetry_sessions (
				user_id, client_local_id, workout_id, training_mode, sport, title,
				started_at, ended_at, duration_sec, sensor_permissions_json,
				avg_hr, max_hr, est_spo2, peak_g_force, avg_cadence, steps_count,
				distance_km, calories_kcal, strain_score, anomaly_detected, anomaly_summary,
				vital_samples_json, summary_metrics_json, device_source
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON CONFLICT(user_id, client_local_id) DO UPDATE SET
				workout_id = COALESCE(training_telemetry_sessions.workout_id, excluded.workout_id),
				training_mode = excluded.training_mode,
				sport = excluded.sport,
				title = excluded.title,
				started_at = excluded.started_at,
				ended_at = excluded.ended_at,
				duration_sec = excluded.duration_sec,
				sensor_permissions_json = excluded.sensor_permissions_json,
				avg_hr = excluded.avg_hr,
				max_hr = excluded.max_hr,
				est_spo2 = excluded.est_spo2,
				peak_g_force = excluded.peak_g_force,
				avg_cadence = excluded.avg_cadence,
				steps_count = excluded.steps_count,
				distance_km = excluded.distance_km,
				calories_kcal = excluded.calories_kcal,
				strain_score = excluded.strain_score,
				anomaly_detected = excluded.anomaly_detected,
				anomaly_summary = excluded.anomaly_summary,
				vital_samples_json = excluded.vital_samples_json,
				summary_metrics_json = excluded.summary_metrics_json,
				device_source = excluded.device_source`,
			userID, clientLocalID, workoutIDArg, mode, sport, title,
			startedAt, endedAt, in.DurationSec, string(permBytes),
			in.AvgHR, in.MaxHR, estSpO2, peakGForce, in.AvgCadence, in.StepsCount,
			math.Round(in.DistanceKM*100)/100, calories, in.StrainScore,
			boolToInt(in.AnomalyDetected), NormalizePersian(in.AnomalySummary),
			string(samplesBytes), string(summaryBytes), deviceSource,
		); err != nil {
			return models.SyncTelemetryResponse{}, fmt.Errorf("upsert telemetry session %q: %w", clientLocalID, err)
		}

		var sessionID int64
		var currentWorkoutID sql.NullInt64
		if err := tx.QueryRowContext(ctx, `
			SELECT id, workout_id FROM training_telemetry_sessions
			WHERE user_id = ? AND client_local_id = ?`,
			userID, clientLocalID,
		).Scan(&sessionID, &currentWorkoutID); err != nil {
			return models.SyncTelemetryResponse{}, fmt.Errorf("load upserted telemetry session id: %w", err)
		}

		if in.CreateWorkout && !currentWorkoutID.Valid {
			newWorkoutID, err := createWorkoutFromTelemetryTx(ctx, tx, userID, sessionID, hp, in, mode, sport, title, endedTime, calories)
			if err != nil {
				return models.SyncTelemetryResponse{}, err
			}
			if _, err := tx.ExecContext(ctx, `
				UPDATE training_telemetry_sessions SET workout_id = ? WHERE id = ?`,
				newWorkoutID, sessionID,
			); err != nil {
				return models.SyncTelemetryResponse{}, fmt.Errorf("link telemetry session to workout: %w", err)
			}
		}

		syncedIDs = append(syncedIDs, sessionID)
	}

	if err := tx.Commit(); err != nil {
		return models.SyncTelemetryResponse{}, fmt.Errorf("commit sync telemetry tx: %w", err)
	}

	sessions := make([]models.TelemetrySession, 0, len(syncedIDs))
	for _, sid := range syncedIDs {
		sess, err := r.getTelemetrySessionByID(ctx, userID, sid)
		if err != nil {
			return models.SyncTelemetryResponse{}, err
		}
		sessions = append(sessions, sess)
	}

	msg := fmt.Sprintf("%s جلسه تله‌متری با موفقیت همگام‌سازی شد.", ToPersianDigits(strconv.Itoa(len(sessions))))
	return models.SyncTelemetryResponse{
		SyncedCount: len(sessions),
		Sessions:    sessions,
		Message:     msg,
	}, nil
}

func createWorkoutFromTelemetryTx(
	ctx context.Context,
	tx *sql.Tx,
	userID, telemetrySessionID int64,
	hp models.HealthProfile,
	in models.SyncTelemetrySessionInput,
	mode, sport, title string,
	endedTime time.Time,
	calories int,
) (int64, error) {
	workoutType := "gps_endurance"
	switch mode {
	case models.TrainingModeHIITTabata:
		workoutType = "tabata_hiit"
	case models.TrainingModeMobilityRecovery, models.TrainingModeRehabPhysio:
		workoutType = "recovery"
	case models.TrainingModeStrengthHypertrophy:
		workoutType = "studio"
	}

	rpe := clampInt(in.RPE, 1, 10)
	if in.RPE == 0 {
		if in.StrainScore >= 80 {
			rpe = 8
		} else if mode == models.TrainingModeMobilityRecovery || mode == models.TrainingModeRehabPhysio {
			rpe = 4
		} else {
			rpe = 6
		}
	}

	distKM := math.Round(in.DistanceKM*100) / 100
	avgPace := 0
	if distKM > 0 {
		avgPace = int(math.Round(float64(in.DurationSec) / distKM))
	}
	avgHR := in.AvgHR
	if avgHR <= 0 {
		avgHR = hp.RestingHR + int(math.Round(float64(hp.MaxHR-hp.RestingHR)*0.65))
	}
	maxHR := in.MaxHR
	if maxHR <= 0 {
		maxHR = minInt(hp.MaxHR, avgHR+16)
	}

	hrZones := SynthesizeHRZones(hp.RestingHR, hp.MaxHR, in.DurationSec, rpe, workoutType)
	splits := SynthesizeSplits(in.DurationSec, distKM, 0, avgPace, avgHR, nil)
	routePoints := make([]models.RoutePoint, 0)
	for _, s := range in.VitalSamples {
		if s.Lat != 0 && s.Lng != 0 {
			routePoints = append(routePoints, models.RoutePoint{
				Lat: s.Lat,
				Lng: s.Lng,
				HR:  s.HR,
			})
		}
	}

	zonesBytes, _ := json.Marshal(hrZones)
	splitsBytes, _ := json.Marshal(splits)
	routeBytes, _ := json.Marshal(routePoints)

	feeling := "پرقدرت"
	if rpe >= 8 {
		feeling = "پرفشار و انفجاری"
	} else if rpe <= 4 {
		feeling = "آرام و ریکاوری"
	}

	res, err := tx.ExecContext(ctx, `
		INSERT INTO workout_logs (
			user_id, workout_type, training_mode, telemetry_session_id,
			title, sport, date_label, recorded_at,
			duration_sec, distance_km, elevation_gain_m, calories_kcal,
			avg_pace_sec_per_km, avg_hr, max_hr, cadence, rpe,
			feeling_label, gear_name, segment_name,
			tabata_config_json, hr_zones_json, splits_json, route_points_json,
			kudos_count, kudos_given, notes
		) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?, ?, ?, ?, ?, '', '', '{}', ?, ?, ?, 0, 0, ?)`,
		userID, workoutType, mode, telemetrySessionID,
		title, sport, JalaliDateLabel(endedTime), endedTime.Format("2006-01-02 15:04:05"),
		in.DurationSec, distKM, calories,
		avgPace, avgHR, maxHR, in.AvgCadence, rpe,
		feeling, string(zonesBytes), string(splitsBytes), string(routeBytes),
		NormalizePersian(in.Notes),
	)
	if err != nil {
		return 0, fmt.Errorf("create workout from telemetry: %w", err)
	}
	id, err := res.LastInsertId()
	if err != nil {
		return 0, fmt.Errorf("read created workout id: %w", err)
	}
	return id, nil
}

const telemetrySelectColumns = `
	id, user_id, client_local_id, workout_id, training_mode, sport, title,
	started_at, ended_at, duration_sec, sensor_permissions_json,
	avg_hr, max_hr, est_spo2, peak_g_force, avg_cadence, steps_count,
	distance_km, calories_kcal, strain_score, anomaly_detected, anomaly_summary,
	vital_samples_json, summary_metrics_json, device_source, created_at
`

func scanTelemetrySession(s rowScanner) (models.TelemetrySession, error) {
	var ts models.TelemetrySession
	var workoutID sql.NullInt64
	var permJSON, samplesJSON, summaryJSON string
	var anomalyInt int

	if err := s.Scan(
		&ts.ID, &ts.UserID, &ts.ClientLocalID, &workoutID, &ts.TrainingMode, &ts.Sport, &ts.Title,
		&ts.StartedAt, &ts.EndedAt, &ts.DurationSec, &permJSON,
		&ts.AvgHR, &ts.MaxHR, &ts.EstSpO2, &ts.PeakGForce, &ts.AvgCadence, &ts.StepsCount,
		&ts.DistanceKM, &ts.CaloriesKCAL, &ts.StrainScore, &anomalyInt, &ts.AnomalySummary,
		&samplesJSON, &summaryJSON, &ts.DeviceSource, &ts.CreatedAt,
	); err != nil {
		return models.TelemetrySession{}, err
	}

	if workoutID.Valid {
		v := workoutID.Int64
		ts.WorkoutID = &v
	}
	ts.AnomalyDetected = anomalyInt == 1
	_ = json.Unmarshal([]byte(permJSON), &ts.SensorPermissions)
	if err := json.Unmarshal([]byte(samplesJSON), &ts.VitalSamples); err != nil || ts.VitalSamples == nil {
		ts.VitalSamples = []models.VitalSample{}
	}
	if err := json.Unmarshal([]byte(summaryJSON), &ts.SummaryMetrics); err != nil || ts.SummaryMetrics == nil {
		ts.SummaryMetrics = map[string]any{}
	}
	return ts, nil
}

func (r *Repository) getTelemetrySessionByID(ctx context.Context, userID, sessionID int64) (models.TelemetrySession, error) {
	row := r.db.QueryRowContext(ctx,
		`SELECT `+telemetrySelectColumns+` FROM training_telemetry_sessions WHERE id = ? AND user_id = ?`,
		sessionID, userID,
	)
	ts, err := scanTelemetrySession(row)
	if errors.Is(err, sql.ErrNoRows) {
		return models.TelemetrySession{}, ErrNotFound
	}
	if err != nil {
		return models.TelemetrySession{}, fmt.Errorf("load telemetry session: %w", err)
	}
	return ts, nil
}

func (r *Repository) ListTelemetrySessions(ctx context.Context, userID int64, trainingMode string) ([]models.TelemetrySession, error) {
	var sb strings.Builder
	sb.WriteString(`SELECT ` + telemetrySelectColumns + ` FROM training_telemetry_sessions WHERE user_id = ?`)
	args := []any{userID}

	if !isAllFilter(trainingMode) {
		mode := strings.TrimSpace(trainingMode)
		if !models.IsValidTrainingMode(mode) {
			return nil, fmt.Errorf("%w: حالت تمرینی معتبر نیست", ErrValidation)
		}
		sb.WriteString(` AND training_mode = ?`)
		args = append(args, mode)
	}
	sb.WriteString(` ORDER BY created_at DESC, id DESC`)

	rows, err := r.db.QueryContext(ctx, sb.String(), args...)
	if err != nil {
		return nil, fmt.Errorf("list telemetry sessions: %w", err)
	}
	defer rows.Close()

	sessions := make([]models.TelemetrySession, 0)
	for rows.Next() {
		ts, err := scanTelemetrySession(rows)
		if err != nil {
			return nil, fmt.Errorf("scan telemetry session: %w", err)
		}
		sessions = append(sessions, ts)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate telemetry sessions: %w", err)
	}
	return sessions, nil
}

func (r *Repository) CreateInjuryReport(ctx context.Context, athleteUserID int64, req models.CreateInjuryReportRequest) (models.CreateInjuryReportResponse, error) {
	if req.DoctorUserID <= 0 {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: انتخاب پزشک متخصص الزامی است", ErrValidation)
	}

	sport := NormalizePersian(req.Sport)
	if sport == "" {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: نام رشته ورزشی الزامی است", ErrValidation)
	}
	injuredArea := NormalizePersian(req.InjuredArea)
	if injuredArea == "" {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: ناحیه آسیب‌دیده الزامی است", ErrValidation)
	}
	severity := strings.ToLower(strings.TrimSpace(req.Severity))
	if severity != "mild" && severity != "moderate" && severity != "severe" {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: شدت آسیب باید یکی از مقادیر mild، moderate یا severe باشد", ErrValidation)
	}
	if req.PainLevel < 1 || req.PainLevel > 10 {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: میزان درد باید بین ۱ تا ۱۰ باشد", ErrValidation)
	}

	triggerType := strings.ToLower(strings.TrimSpace(req.TriggerType))
	if triggerType == "" {
		triggerType = "manual"
	}
	if triggerType != "manual" && triggerType != "sensor_impact" && triggerType != "hr_anomaly" {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: نوع محرک گزارش معتبر نیست", ErrValidation)
	}

	var docName string
	err := r.db.QueryRowContext(ctx, `
		SELECT u.full_name
		FROM users u
		JOIN doctor_profiles dp ON dp.user_id = u.id
		WHERE u.id = ? AND u.role = 'doctor'`, req.DoctorUserID,
	).Scan(&docName)
	if errors.Is(err, sql.ErrNoRows) {
		return models.CreateInjuryReportResponse{}, ErrNotFound
	}
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("verify assigned doctor: %w", err)
	}

	athlete, err := r.getUserByID(ctx, athleteUserID)
	if err != nil {
		return models.CreateInjuryReportResponse{}, err
	}

	var linkedSession *models.TelemetrySession
	if req.TelemetrySessionID != nil && *req.TelemetrySessionID > 0 {
		ts, err := r.getTelemetrySessionByID(ctx, athleteUserID, *req.TelemetrySessionID)
		if err != nil {
			return models.CreateInjuryReportResponse{}, err
		}
		linkedSession = &ts
	} else {
		var latestID int64
		lErr := r.db.QueryRowContext(ctx, `
			SELECT id FROM training_telemetry_sessions
			WHERE user_id = ?
			ORDER BY created_at DESC, id DESC LIMIT 1`, athleteUserID,
		).Scan(&latestID)
		if lErr == nil {
			if ts, err := r.getTelemetrySessionByID(ctx, athleteUserID, latestID); err == nil {
				linkedSession = &ts
			}
		} else if !errors.Is(lErr, sql.ErrNoRows) {
			return models.CreateInjuryReportResponse{}, fmt.Errorf("lookup latest telemetry session: %w", lErr)
		}
	}

	trainingMode := strings.TrimSpace(req.TrainingMode)
	if trainingMode == "" && linkedSession != nil {
		trainingMode = linkedSession.TrainingMode
	}
	if !models.IsValidTrainingMode(trainingMode) {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("%w: حالت تمرینی معتبر نیست", ErrValidation)
	}

	peakGForce := req.PeakGForce
	hrAtIncident := req.HRAtIncident
	attachedTelemetry := req.AttachedTelemetry
	if attachedTelemetry == nil {
		attachedTelemetry = map[string]any{}
	}
	if linkedSession != nil {
		if peakGForce <= 0 {
			peakGForce = linkedSession.PeakGForce
		}
		if hrAtIncident <= 0 {
			hrAtIncident = linkedSession.MaxHR
			if hrAtIncident <= 0 {
				hrAtIncident = linkedSession.AvgHR
			}
		}
		if len(attachedTelemetry) == 0 {
			attachedTelemetry = map[string]any{
				"session_id":       linkedSession.ID,
				"training_mode":    linkedSession.TrainingMode,
				"sport":            linkedSession.Sport,
				"duration_sec":     linkedSession.DurationSec,
				"avg_hr":           linkedSession.AvgHR,
				"max_hr":           linkedSession.MaxHR,
				"est_spo2":         linkedSession.EstSpO2,
				"peak_g_force":     linkedSession.PeakGForce,
				"strain_score":     linkedSession.StrainScore,
				"anomaly_detected": linkedSession.AnomalyDetected,
				"anomaly_summary":  linkedSession.AnomalySummary,
			}
		}
	}
	if peakGForce <= 0 {
		peakGForce = 1.0
	}

	attachedHealth := req.AttachedHealthSnapshot
	if len(attachedHealth) == 0 {
		attachedHealth = r.buildHealthSnapshot(ctx, athleteUserID)
	}

	matchedGear, err := r.matchRecommendedGear(ctx, injuredArea, trainingMode, sport, 4)
	if err != nil {
		return models.CreateInjuryReportResponse{}, err
	}
	gearIDs := make([]int64, 0, len(matchedGear))
	for _, g := range matchedGear {
		gearIDs = append(gearIDs, g.ID)
	}

	telemetryBytes, err := json.Marshal(attachedTelemetry)
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("encode attached telemetry: %w", err)
	}
	healthBytes, err := json.Marshal(attachedHealth)
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("encode health snapshot: %w", err)
	}
	gearIDsBytes, err := json.Marshal(gearIDs)
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("encode recommended gear ids: %w", err)
	}

	var sessionIDVal any
	if linkedSession != nil {
		sessionIDVal = linkedSession.ID
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("begin create injury tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	res, err := tx.ExecContext(ctx, `
		INSERT INTO injury_reports (
			athlete_user_id, doctor_user_id, telemetry_session_id, client_local_id,
			training_mode, sport, injured_area, severity, pain_level, trigger_type,
			description, peak_g_force, hr_at_incident, gps_lat, gps_lng,
			attached_telemetry_json, attached_health_snapshot_json,
			status, recommended_gear_ids_json
		) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending_review', ?)`,
		athleteUserID, req.DoctorUserID, sessionIDVal, strings.TrimSpace(req.ClientLocalID),
		trainingMode, sport, injuredArea, severity, req.PainLevel, triggerType,
		NormalizePersian(req.Description), peakGForce, hrAtIncident, req.GPSLat, req.GPSLng,
		string(telemetryBytes), string(healthBytes), string(gearIDsBytes),
	)
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("insert injury report: %w", err)
	}

	reportID, err := res.LastInsertId()
	if err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("read injury report id: %w", err)
	}

	athleteMsg := fmt.Sprintf("گزارش آسیب %s به همراه داده‌های تله‌متری برای %s ارسال شد و در صف بررسی قرار گرفت.", injuredArea, docName)
	if err := insertNotificationTx(ctx, tx, athleteUserID, "گزارش آسیب به پزشک ارسال شد", athleteMsg, "clinical"); err != nil {
		return models.CreateInjuryReportResponse{}, err
	}

	doctorMsg := fmt.Sprintf("پرونده آسیب جدید از %s (%s • %s، شدت درد %s از ۱۰) برای بررسی شما ثبت شد.", athlete.FullName, injuredArea, sport, ToPersianDigits(strconv.Itoa(req.PainLevel)))
	if err := insertNotificationTx(ctx, tx, req.DoctorUserID, "پرونده آسیب جدید دریافت شد", doctorMsg, "clinical"); err != nil {
		return models.CreateInjuryReportResponse{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.CreateInjuryReportResponse{}, fmt.Errorf("commit create injury tx: %w", err)
	}

	report, err := r.getInjuryReportByID(ctx, reportID)
	if err != nil {
		return models.CreateInjuryReportResponse{}, err
	}

	return models.CreateInjuryReportResponse{
		InjuryReport:    report,
		RecommendedGear: matchedGear,
		Message:         "گزارش آسیب و داده‌های سنسور با موفقیت برای پزشک متخصص ارسال شد.",
	}, nil
}

func (r *Repository) buildHealthSnapshot(ctx context.Context, userID int64) map[string]any {
	snapshot := map[string]any{}
	hp, err := r.loadHealthProfile(ctx, userID)
	if err == nil {
		snapshot["age"] = hp.Age
		snapshot["gender"] = hp.Gender
		snapshot["height_cm"] = hp.HeightCM
		snapshot["weight_kg"] = hp.WeightKG
		snapshot["resting_hr"] = hp.RestingHR
		snapshot["max_hr"] = hp.MaxHR
		snapshot["bmi"] = hp.BMI
		snapshot["injuries"] = hp.Injuries
	}
	var readiness, soreness, restingHR int
	var sleepHours float64
	var logDate string
	err = r.db.QueryRowContext(ctx, `
		SELECT log_date, readiness_score, sleep_hours, soreness_level, resting_hr
		FROM daily_health_logs
		WHERE user_id = ?
		ORDER BY log_date DESC LIMIT 1`, userID,
	).Scan(&logDate, &readiness, &sleepHours, &soreness, &restingHR)
	if err == nil {
		snapshot["latest_log_date"] = logDate
		snapshot["latest_readiness_score"] = readiness
		snapshot["latest_sleep_hours"] = sleepHours
		snapshot["latest_soreness_level"] = soreness
		snapshot["latest_resting_hr"] = restingHR
	}
	return snapshot
}

const injurySelectQuery = `
	SELECT ir.id, ir.athlete_user_id, ath.full_name, COALESCE(ath.email, ''), ath.city,
	       ir.doctor_user_id, doc.full_name, COALESCE(dp.specialty, ''), COALESCE(dp.clinic_name, ''),
	       ir.telemetry_session_id, ir.client_local_id, ir.training_mode, ir.sport,
	       ir.injured_area, ir.severity, ir.pain_level, ir.trigger_type, ir.description,
	       ir.peak_g_force, ir.hr_at_incident, ir.gps_lat, ir.gps_lng,
	       ir.attached_telemetry_json, ir.attached_health_snapshot_json,
	       ir.status, ir.doctor_diagnosis, ir.doctor_rehab_plan, ir.rest_days,
	       ir.safe_max_hr, ir.safe_max_g_force, ir.recommended_gear_ids_json,
	       ir.responded_at, ir.created_at
	FROM injury_reports ir
	JOIN users ath ON ath.id = ir.athlete_user_id
	JOIN users doc ON doc.id = ir.doctor_user_id
	LEFT JOIN doctor_profiles dp ON dp.user_id = ir.doctor_user_id
`

func scanInjuryReport(s rowScanner, gearByID map[int64]models.WorkoutGearItem) (models.InjuryReport, error) {
	var ir models.InjuryReport
	var telemetryID sql.NullInt64
	var telemetryJSON, healthJSON, gearIDsJSON string

	if err := s.Scan(
		&ir.ID, &ir.AthleteUserID, &ir.AthleteName, &ir.AthleteEmail, &ir.AthleteCity,
		&ir.DoctorUserID, &ir.DoctorName, &ir.DoctorSpecialty, &ir.ClinicName,
		&telemetryID, &ir.ClientLocalID, &ir.TrainingMode, &ir.Sport,
		&ir.InjuredArea, &ir.Severity, &ir.PainLevel, &ir.TriggerType, &ir.Description,
		&ir.PeakGForce, &ir.HRAtIncident, &ir.GPSLat, &ir.GPSLng,
		&telemetryJSON, &healthJSON,
		&ir.Status, &ir.DoctorDiagnosis, &ir.DoctorRehabPlan, &ir.RestDays,
		&ir.SafeMaxHR, &ir.SafeMaxGForce, &gearIDsJSON,
		&ir.RespondedAt, &ir.CreatedAt,
	); err != nil {
		return models.InjuryReport{}, err
	}

	if telemetryID.Valid {
		v := telemetryID.Int64
		ir.TelemetrySessionID = &v
	}
	if err := json.Unmarshal([]byte(telemetryJSON), &ir.AttachedTelemetry); err != nil || ir.AttachedTelemetry == nil {
		ir.AttachedTelemetry = map[string]any{}
	}
	if err := json.Unmarshal([]byte(healthJSON), &ir.AttachedHealthSnapshot); err != nil || ir.AttachedHealthSnapshot == nil {
		ir.AttachedHealthSnapshot = map[string]any{}
	}
	if err := json.Unmarshal([]byte(gearIDsJSON), &ir.RecommendedGearIDs); err != nil || ir.RecommendedGearIDs == nil {
		ir.RecommendedGearIDs = []int64{}
	}
	ir.RecommendedGear = make([]models.WorkoutGearItem, 0, len(ir.RecommendedGearIDs))
	for _, gid := range ir.RecommendedGearIDs {
		if item, ok := gearByID[gid]; ok {
			ir.RecommendedGear = append(ir.RecommendedGear, item)
		}
	}
	return ir, nil
}

func (r *Repository) getInjuryReportByID(ctx context.Context, reportID int64) (models.InjuryReport, error) {
	gearMap, err := r.loadGearMap(ctx)
	if err != nil {
		return models.InjuryReport{}, err
	}
	row := r.db.QueryRowContext(ctx, injurySelectQuery+` WHERE ir.id = ?`, reportID)
	ir, err := scanInjuryReport(row, gearMap)
	if errors.Is(err, sql.ErrNoRows) {
		return models.InjuryReport{}, ErrNotFound
	}
	if err != nil {
		return models.InjuryReport{}, fmt.Errorf("load injury report: %w", err)
	}
	return ir, nil
}

func (r *Repository) ListAthleteInjuries(ctx context.Context, athleteUserID int64) ([]models.InjuryReport, error) {
	gearMap, err := r.loadGearMap(ctx)
	if err != nil {
		return nil, err
	}
	rows, err := r.db.QueryContext(ctx, injurySelectQuery+`
		WHERE ir.athlete_user_id = ?
		ORDER BY ir.created_at DESC, ir.id DESC`, athleteUserID,
	)
	if err != nil {
		return nil, fmt.Errorf("list athlete injuries: %w", err)
	}
	defer rows.Close()

	injuries := make([]models.InjuryReport, 0)
	for rows.Next() {
		ir, err := scanInjuryReport(rows, gearMap)
		if err != nil {
			return nil, fmt.Errorf("scan athlete injury: %w", err)
		}
		injuries = append(injuries, ir)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate athlete injuries: %w", err)
	}
	return injuries, nil
}

func (r *Repository) ListDoctorCases(ctx context.Context, userID int64) (models.DoctorCasesResponse, error) {
	user, err := r.getUserByID(ctx, userID)
	if err != nil {
		return models.DoctorCasesResponse{}, err
	}
	if user.Role != "doctor" {
		return models.DoctorCasesResponse{
			Cases:    []models.InjuryReport{},
			Total:    0,
			IsDoctor: false,
		}, nil
	}

	gearMap, err := r.loadGearMap(ctx)
	if err != nil {
		return models.DoctorCasesResponse{}, err
	}

	rows, err := r.db.QueryContext(ctx, injurySelectQuery+`
		WHERE ir.doctor_user_id = ?
		ORDER BY
			CASE ir.status
				WHEN 'pending_review' THEN 0
				WHEN 'urgent_visit' THEN 1
				WHEN 'in_rehab' THEN 2
				ELSE 3
			END,
			ir.created_at DESC,
			ir.id DESC`, userID,
	)
	if err != nil {
		return models.DoctorCasesResponse{}, fmt.Errorf("list doctor cases: %w", err)
	}
	defer rows.Close()

	cases := make([]models.InjuryReport, 0)
	for rows.Next() {
		ir, err := scanInjuryReport(rows, gearMap)
		if err != nil {
			return models.DoctorCasesResponse{}, fmt.Errorf("scan doctor case: %w", err)
		}
		cases = append(cases, ir)
	}
	if err := rows.Err(); err != nil {
		return models.DoctorCasesResponse{}, fmt.Errorf("iterate doctor cases: %w", err)
	}

	return models.DoctorCasesResponse{
		Cases:    cases,
		Total:    len(cases),
		IsDoctor: true,
	}, nil
}

func (r *Repository) RespondToDoctorCase(ctx context.Context, callerUserID, caseID int64, req models.DoctorCaseRespondRequest) (models.InjuryReport, error) {
	caller, err := r.getUserByID(ctx, callerUserID)
	if err != nil {
		return models.InjuryReport{}, err
	}
	if caller.Role != "doctor" {
		return models.InjuryReport{}, ErrForbidden
	}

	existing, err := r.getInjuryReportByID(ctx, caseID)
	if err != nil {
		return models.InjuryReport{}, err
	}
	if existing.DoctorUserID != callerUserID {
		return models.InjuryReport{}, ErrForbidden
	}

	status := strings.ToLower(strings.TrimSpace(req.Status))
	if status == "" {
		status = "in_rehab"
	}
	if status != "pending_review" && status != "in_rehab" && status != "urgent_visit" && status != "resolved" {
		return models.InjuryReport{}, fmt.Errorf("%w: وضعیت پرونده معتبر نیست", ErrValidation)
	}

	diagnosis := NormalizePersian(req.DoctorDiagnosis)
	if diagnosis == "" {
		return models.InjuryReport{}, fmt.Errorf("%w: تشخیص پزشک الزامی است", ErrValidation)
	}
	rehabPlan := NormalizePersian(req.DoctorRehabPlan)
	if rehabPlan == "" {
		return models.InjuryReport{}, fmt.Errorf("%w: برنامه بازتوانی الزامی است", ErrValidation)
	}
	if req.RestDays < 0 || req.RestDays > 365 {
		return models.InjuryReport{}, fmt.Errorf("%w: تعداد روز استراحت باید بین ۰ تا ۳۶۵ باشد", ErrValidation)
	}

	safeMaxHR := req.SafeMaxHR
	if safeMaxHR == 0 {
		safeMaxHR = existing.SafeMaxHR
		if safeMaxHR <= 0 {
			safeMaxHR = 135
		}
	} else if safeMaxHR < 70 || safeMaxHR > 220 {
		return models.InjuryReport{}, fmt.Errorf("%w: سقف مجاز ضربان قلب باید بین ۷۰ تا ۲۲۰ باشد", ErrValidation)
	}

	safeMaxG := req.SafeMaxGForce
	if safeMaxG == 0 {
		safeMaxG = existing.SafeMaxGForce
		if safeMaxG <= 0 {
			safeMaxG = 1.8
		}
	} else if safeMaxG < 0.5 || safeMaxG > 10.0 {
		return models.InjuryReport{}, fmt.Errorf("%w: سقف مجاز شتاب G-Force باید بین ۰.۵ تا ۱۰ باشد", ErrValidation)
	}

	gearMap, err := r.loadGearMap(ctx)
	if err != nil {
		return models.InjuryReport{}, err
	}

	gearIDs := existing.RecommendedGearIDs
	if req.RecommendedGearIDs != nil {
		seen := make(map[int64]struct{}, len(req.RecommendedGearIDs))
		cleaned := make([]int64, 0, len(req.RecommendedGearIDs))
		for _, gid := range req.RecommendedGearIDs {
			if _, ok := gearMap[gid]; !ok {
				return models.InjuryReport{}, fmt.Errorf("%w: تجهیز پیشنهادی با شناسه %d یافت نشد", ErrValidation, gid)
			}
			if _, dup := seen[gid]; !dup {
				seen[gid] = struct{}{}
				cleaned = append(cleaned, gid)
			}
		}
		gearIDs = cleaned
	}
	gearIDsBytes, err := json.Marshal(gearIDs)
	if err != nil {
		return models.InjuryReport{}, fmt.Errorf("encode gear ids: %w", err)
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.InjuryReport{}, fmt.Errorf("begin respond doctor case tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	if _, err := tx.ExecContext(ctx, `
		UPDATE injury_reports
		SET status = ?, doctor_diagnosis = ?, doctor_rehab_plan = ?,
		    rest_days = ?, safe_max_hr = ?, safe_max_g_force = ?,
		    recommended_gear_ids_json = ?, responded_at = datetime('now')
		WHERE id = ? AND doctor_user_id = ?`,
		status, diagnosis, rehabPlan,
		req.RestDays, safeMaxHR, safeMaxG,
		string(gearIDsBytes), caseID, callerUserID,
	); err != nil {
		return models.InjuryReport{}, fmt.Errorf("update doctor case response: %w", err)
	}

	notifMsg := fmt.Sprintf(
		"پاسخ %s برای آسیب %s ثبت شد: سقف ضربان %s و سقف شتاب %sG.",
		caller.FullName,
		existing.InjuredArea,
		ToPersianDigits(strconv.Itoa(safeMaxHR)),
		ToPersianDigits(strings.TrimRight(strings.TrimRight(fmt.Sprintf("%.1f", safeMaxG), "0"), ".")),
	)
	if err := insertNotificationTx(ctx, tx, existing.AthleteUserID, "پاسخ پزشک و برنامه بازتوانی آماده شد", notifMsg, "clinical"); err != nil {
		return models.InjuryReport{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.InjuryReport{}, fmt.Errorf("commit respond doctor case tx: %w", err)
	}

	return r.getInjuryReportByID(ctx, caseID)
}

func (r *Repository) loadGearMap(ctx context.Context) (map[int64]models.WorkoutGearItem, error) {
	items, err := r.ListWorkoutGear(ctx, "", "", "", "")
	if err != nil {
		return nil, err
	}
	out := make(map[int64]models.WorkoutGearItem, len(items))
	for _, it := range items {
		out[it.ID] = it
	}
	return out, nil
}

func (r *Repository) matchRecommendedGear(ctx context.Context, injuredArea, trainingMode, sport string, limit int) ([]models.WorkoutGearItem, error) {
	items, err := r.ListWorkoutGear(ctx, "", "", "", "")
	if err != nil {
		return nil, err
	}
	normArea := NormalizePersian(injuredArea)
	normSport := NormalizePersian(sport)

	type scored struct {
		item  models.WorkoutGearItem
		score int
	}
	ranked := make([]scored, 0, len(items))
	for _, it := range items {
		sc := 0
		for _, tag := range it.InjuryTags {
			nt := NormalizePersian(tag)
			if nt != "" && (strings.Contains(normArea, nt) || strings.Contains(nt, normArea)) {
				sc += 5
			}
		}
		for _, m := range it.TrainingModes {
			if m == trainingMode {
				sc += 3
			}
		}
		if normSport != "" && sportsMatch(it.Sport, normSport) {
			sc += 2
		}
		if sc > 0 {
			ranked = append(ranked, scored{item: it, score: sc})
		}
	}
	// Simple insertion sort descending by score, preserving id order on ties.
	for i := 1; i < len(ranked); i++ {
		cur := ranked[i]
		j := i - 1
		for j >= 0 && ranked[j].score < cur.score {
			ranked[j+1] = ranked[j]
			j--
		}
		ranked[j+1] = cur
	}
	if limit > 0 && len(ranked) > limit {
		ranked = ranked[:limit]
	}
	out := make([]models.WorkoutGearItem, 0, len(ranked))
	for _, rItem := range ranked {
		out = append(out, rItem.item)
	}
	return out, nil
}

func scanWorkoutGearItem(s rowScanner) (models.WorkoutGearItem, error) {
	var g models.WorkoutGearItem
	var modesJSON, tagsJSON, featuresJSON string
	if err := s.Scan(
		&g.ID, &g.Slug, &g.Name, &g.Brand, &g.Category, &g.Sport,
		&modesJSON, &tagsJSON, &g.PriceToman, &g.OriginalPriceToman, &g.PriceLabel,
		&g.Rating, &g.StockCount, &g.BadgeLabel, &g.WhyNeeded, &featuresJSON, &g.ImageURL,
	); err != nil {
		return models.WorkoutGearItem{}, err
	}
	g.TrainingModes = decodeStringSlice(modesJSON)
	g.InjuryTags = decodeStringSlice(tagsJSON)
	g.Features = decodeStringSlice(featuresJSON)
	return g, nil
}

func (r *Repository) ListWorkoutGear(ctx context.Context, trainingMode, sport, injuryTag, q string) ([]models.WorkoutGearItem, error) {
	rows, err := r.db.QueryContext(ctx, `
		SELECT id, slug, name, brand, category, sport,
		       training_modes_json, injury_tags_json, price_toman, original_price_toman, price_label,
		       rating, stock_count, badge_label, why_needed, features_json, image_url
		FROM workout_gear_items
		ORDER BY id ASC`,
	)
	if err != nil {
		return nil, fmt.Errorf("list workout gear: %w", err)
	}
	defer rows.Close()

	normMode := strings.TrimSpace(trainingMode)
	if !isAllFilter(normMode) && !models.IsValidTrainingMode(normMode) {
		return nil, fmt.Errorf("%w: حالت تمرینی معتبر نیست", ErrValidation)
	}
	normSport := NormalizePersian(sport)
	normTag := NormalizePersian(injuryTag)
	normQ := strings.ToLower(NormalizePersian(q))

	items := make([]models.WorkoutGearItem, 0)
	for rows.Next() {
		g, err := scanWorkoutGearItem(rows)
		if err != nil {
			return nil, fmt.Errorf("scan workout gear: %w", err)
		}
		if !isAllFilter(normMode) {
			modeHit := false
			for _, m := range g.TrainingModes {
				if m == normMode {
					modeHit = true
					break
				}
			}
			if !modeHit {
				continue
			}
		}
		if !isAllFilter(normSport) && !sportsMatch(g.Sport, normSport) && !strings.Contains(NormalizePersian(g.Sport), "همه") {
			continue
		}
		if !isAllFilter(normTag) {
			tagHit := false
			for _, t := range g.InjuryTags {
				nt := NormalizePersian(t)
				if nt == normTag || strings.Contains(nt, normTag) || strings.Contains(normTag, nt) {
					tagHit = true
					break
				}
			}
			if !tagHit {
				continue
			}
		}
		if normQ != "" {
			hay := strings.ToLower(NormalizePersian(g.Name + " " + g.Brand + " " + g.Category + " " + g.Sport + " " + g.WhyNeeded + " " + strings.Join(g.InjuryTags, " ")))
			if !strings.Contains(hay, normQ) {
				continue
			}
		}
		items = append(items, g)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate workout gear: %w", err)
	}
	return items, nil
}

func (r *Repository) CreateGearOrder(ctx context.Context, userID int64, req models.CreateGearOrderRequest) (models.CreateGearOrderResponse, error) {
	city := NormalizePersian(req.City)
	if city == "" {
		return models.CreateGearOrderResponse{}, fmt.Errorf("%w: شهر مقصد الزامی است", ErrValidation)
	}
	address := NormalizePersian(req.ShippingAddress)
	if address == "" {
		return models.CreateGearOrderResponse{}, fmt.Errorf("%w: نشانی تحویل سفارش الزامی است", ErrValidation)
	}
	if len(req.Items) == 0 {
		return models.CreateGearOrderResponse{}, fmt.Errorf("%w: سبد سفارش تجهیزات نباید خالی باشد", ErrValidation)
	}

	trainingMode := strings.TrimSpace(req.TrainingMode)
	if trainingMode != "" && !models.IsValidTrainingMode(trainingMode) {
		return models.CreateGearOrderResponse{}, fmt.Errorf("%w: حالت تمرینی معتبر نیست", ErrValidation)
	}

	// Merge duplicate gear_ids while preserving request order.
	mergedOrder := make([]int64, 0, len(req.Items))
	qtyByID := make(map[int64]int, len(req.Items))
	for _, it := range req.Items {
		if it.GearID <= 0 || it.Quantity <= 0 {
			return models.CreateGearOrderResponse{}, fmt.Errorf("%w: شناسه تجهیز و تعداد باید بزرگ‌تر از صفر باشند", ErrValidation)
		}
		if _, exists := qtyByID[it.GearID]; !exists {
			mergedOrder = append(mergedOrder, it.GearID)
		}
		qtyByID[it.GearID] += it.Quantity
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.CreateGearOrderResponse{}, fmt.Errorf("begin create gear order tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	resolvedItems := make([]models.GearOrderItem, 0, len(mergedOrder))
	totalToman := 0

	for _, gid := range mergedOrder {
		qty := qtyByID[gid]
		var name, imageURL string
		var priceToman, stockCount int
		err := tx.QueryRowContext(ctx, `
			SELECT name, price_toman, stock_count, image_url
			FROM workout_gear_items
			WHERE id = ?`, gid,
		).Scan(&name, &priceToman, &stockCount, &imageURL)
		if errors.Is(err, sql.ErrNoRows) {
			return models.CreateGearOrderResponse{}, ErrNotFound
		}
		if err != nil {
			return models.CreateGearOrderResponse{}, fmt.Errorf("load gear item %d: %w", gid, err)
		}
		if stockCount < qty {
			return models.CreateGearOrderResponse{}, ErrOutOfStock
		}

		if _, err := tx.ExecContext(ctx, `
			UPDATE workout_gear_items
			SET stock_count = stock_count - ?
			WHERE id = ?`, qty, gid,
		); err != nil {
			return models.CreateGearOrderResponse{}, fmt.Errorf("decrement gear stock %d: %w", gid, err)
		}

		subtotal := priceToman * qty
		totalToman += subtotal
		resolvedItems = append(resolvedItems, models.GearOrderItem{
			GearID:         gid,
			Quantity:       qty,
			Name:           name,
			UnitPriceToman: priceToman,
			SubtotalToman:  subtotal,
			PriceLabel:     FormatTomanLabel(subtotal, ""),
			ImageURL:       imageURL,
		})
	}

	totalLabel := FormatTomanLabel(totalToman, "")
	itemsBytes, err := json.Marshal(resolvedItems)
	if err != nil {
		return models.CreateGearOrderResponse{}, fmt.Errorf("encode order items: %w", err)
	}

	res, err := tx.ExecContext(ctx, `
		INSERT INTO gear_orders (
			user_id, training_mode, total_toman, total_label,
			city, shipping_address, notes, status, items_json
		) VALUES (?, ?, ?, ?, ?, ?, ?, 'confirmed', ?)`,
		userID, trainingMode, totalToman, totalLabel,
		city, address, NormalizePersian(req.Notes), string(itemsBytes),
	)
	if err != nil {
		return models.CreateGearOrderResponse{}, fmt.Errorf("insert gear order: %w", err)
	}
	orderID, err := res.LastInsertId()
	if err != nil {
		return models.CreateGearOrderResponse{}, fmt.Errorf("read gear order id: %w", err)
	}

	notifMsg := fmt.Sprintf("سفارش تجهیزات ورزشی شما به مبلغ %s ثبت شد و در حال آماده‌سازی است.", totalLabel)
	if err := insertNotificationTx(ctx, tx, userID, "سفارش تجهیزات تایید شد", notifMsg, "gear"); err != nil {
		return models.CreateGearOrderResponse{}, err
	}

	if err := tx.Commit(); err != nil {
		return models.CreateGearOrderResponse{}, fmt.Errorf("commit gear order tx: %w", err)
	}

	order, err := r.getGearOrderByID(ctx, userID, orderID)
	if err != nil {
		return models.CreateGearOrderResponse{}, err
	}

	return models.CreateGearOrderResponse{
		Order:   order,
		Message: "سفارش تجهیزات ورزشی شما با موفقیت ثبت شد.",
	}, nil
}

func scanGearOrder(s rowScanner) (models.GearOrder, error) {
	var o models.GearOrder
	var itemsJSON string
	if err := s.Scan(
		&o.ID, &o.UserID, &o.TrainingMode, &o.TotalToman, &o.TotalLabel,
		&o.City, &o.ShippingAddress, &o.Notes, &o.Status, &itemsJSON, &o.CreatedAt,
	); err != nil {
		return models.GearOrder{}, err
	}
	if err := json.Unmarshal([]byte(itemsJSON), &o.Items); err != nil || o.Items == nil {
		o.Items = []models.GearOrderItem{}
	}
	return o, nil
}

func (r *Repository) getGearOrderByID(ctx context.Context, userID, orderID int64) (models.GearOrder, error) {
	row := r.db.QueryRowContext(ctx, `
		SELECT id, user_id, training_mode, total_toman, total_label,
		       city, shipping_address, notes, status, items_json, created_at
		FROM gear_orders
		WHERE id = ? AND user_id = ?`, orderID, userID,
	)
	o, err := scanGearOrder(row)
	if errors.Is(err, sql.ErrNoRows) {
		return models.GearOrder{}, ErrNotFound
	}
	if err != nil {
		return models.GearOrder{}, fmt.Errorf("load gear order: %w", err)
	}
	return o, nil
}

func (r *Repository) ListGearOrders(ctx context.Context, userID int64) ([]models.GearOrder, error) {
	rows, err := r.db.QueryContext(ctx, `
		SELECT id, user_id, training_mode, total_toman, total_label,
		       city, shipping_address, notes, status, items_json, created_at
		FROM gear_orders
		WHERE user_id = ?
		ORDER BY created_at DESC, id DESC`, userID,
	)
	if err != nil {
		return nil, fmt.Errorf("list gear orders: %w", err)
	}
	defer rows.Close()

	orders := make([]models.GearOrder, 0)
	for rows.Next() {
		o, err := scanGearOrder(rows)
		if err != nil {
			return nil, fmt.Errorf("scan gear order: %w", err)
		}
		orders = append(orders, o)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate gear orders: %w", err)
	}
	return orders, nil
}

func boolToInt(b bool) int {
	if b {
		return 1
	}
	return 0
}
