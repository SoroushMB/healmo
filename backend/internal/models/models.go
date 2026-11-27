package models

const (
	TrainingModeEnduranceGPS        = "endurance_gps"
	TrainingModeHIITTabata          = "hiit_tabata"
	TrainingModeRacketCourt         = "racket_court"
	TrainingModeStrengthHypertrophy = "strength_hypertrophy"
	TrainingModeMobilityRecovery    = "mobility_recovery"
	TrainingModeRehabPhysio         = "rehab_physio"
)

var ValidTrainingModes = []string{
	TrainingModeEnduranceGPS,
	TrainingModeHIITTabata,
	TrainingModeRacketCourt,
	TrainingModeStrengthHypertrophy,
	TrainingModeMobilityRecovery,
	TrainingModeRehabPhysio,
}

func IsValidTrainingMode(mode string) bool {
	for _, m := range ValidTrainingModes {
		if mode == m {
			return true
		}
	}
	return false
}

type User struct {
	ID                  int64          `json:"id"`
	Email               string         `json:"email"`
	FullName            string         `json:"full_name"`
	City                string         `json:"city"`
	Bio                 string         `json:"bio"`
	AvatarURL           string         `json:"avatar_url"`
	BannerURL           string         `json:"banner_url"`
	Role                string         `json:"role"`
	DoctorProfile       *DoctorProfile `json:"doctor_profile,omitempty"`
	OnboardingCompleted bool           `json:"onboarding_completed"`
	SurveyCompleted     bool           `json:"survey_completed"`
	PreferredSports     []string       `json:"preferred_sports"`
	Goal                string         `json:"goal"`
	PreferredTime       string         `json:"preferred_time"`
	LevelLabel          string         `json:"level_label"`
	WeeklyFrequency     int            `json:"weekly_frequency"`
	CreatedAt           string         `json:"created_at,omitempty"`
	UpdatedAt           string         `json:"updated_at,omitempty"`
}

type UserSurvey struct {
	FullName        string   `json:"full_name,omitempty"`
	City            string   `json:"city,omitempty"`
	PreferredSports []string `json:"preferred_sports"`
	FavoriteSports  []string `json:"favorite_sports"`
	Goal            string   `json:"goal"`
	PreferredTime   string   `json:"preferred_time"`
	LevelLabel      string   `json:"level_label"`
	SkillLevel      string   `json:"skill_level"`
	WeeklyFrequency int      `json:"weekly_frequency"`
}

type Offer struct {
	ID                   string `json:"id"`
	Title                string `json:"title"`
	Subtitle             string `json:"subtitle"`
	Description          string `json:"description"`
	Badge                string `json:"badge"`
	BadgeLabel           string `json:"badge_label"`
	DiscountPercent      int    `json:"discount_percent"`
	PromoCode            string `json:"promo_code"`
	Sport                string `json:"sport"`
	TargetType           string `json:"target_type"`
	TargetID             int64  `json:"target_id"`
	TargetName           string `json:"target_name"`
	VenueName            string `json:"venue_name,omitempty"`
	City                 string `json:"city,omitempty"`
	VenueID              *int64 `json:"venue_id,omitempty"`
	ActivityID           *int64 `json:"activity_id,omitempty"`
	OriginalPriceToman   int    `json:"original_price_toman"`
	DiscountedPriceToman int    `json:"discounted_price_toman"`
	DiscountedPriceLabel string `json:"discounted_price_label"`
	PriceLabel           string `json:"price_label"`
	ImageURL             string `json:"image_url"`
	MatchScore           int    `json:"match_score"`
	MatchPercent         int    `json:"match_percent"`
	ValidUntil           string `json:"valid_until,omitempty"`
}

type RequestOTPRequest struct {
	Email string `json:"email"`
}

type RequestOTPResponse struct {
	Message          string `json:"message"`
	Email            string `json:"email"`
	ExpiresInSeconds int    `json:"expires_in_seconds"`
	DeliveryMode     string `json:"delivery_mode"`
	DevOTP           string `json:"dev_otp,omitempty"`
	EmailSubject     string `json:"email_subject"`
	EmailPreviewHTML string `json:"email_preview_html,omitempty"`
}

type VerifyOTPRequest struct {
	Email string `json:"email"`
	Code  string `json:"code"`
}

type VerifyOTPResponse struct {
	Token       string      `json:"token"`
	User        User        `json:"user"`
	IsNewUser   bool        `json:"is_new_user"`
	NeedsSurvey bool        `json:"needs_survey"`
	Survey      *UserSurvey `json:"survey,omitempty"`
	Message     string      `json:"message"`
}

type AuthMeResponse struct {
	Authenticated bool        `json:"authenticated"`
	User          User        `json:"user"`
	NeedsSurvey   bool        `json:"needs_survey"`
	Survey        *UserSurvey `json:"survey,omitempty"`
	UnreadCount   int         `json:"unread_count"`
}

type LogoutResponse struct {
	Message string `json:"message"`
}

type SubmitSurveyRequest struct {
	FullName             string   `json:"full_name"`
	City                 string   `json:"city"`
	Role                 string   `json:"role,omitempty"`
	MedicalCouncilCode   string   `json:"medical_council_code,omitempty"`
	Specialty            string   `json:"specialty,omitempty"`
	ClinicName           string   `json:"clinic_name,omitempty"`
	DoctorBio            string   `json:"doctor_bio,omitempty"`
	SupportedSports      []string `json:"supported_sports,omitempty"`
	ConsultationFeeToman *int     `json:"consultation_fee_toman,omitempty"`
	YearsExperience      *int     `json:"years_experience,omitempty"`
	AcceptsEmergency     *bool    `json:"accepts_emergency,omitempty"`
	PreferredSports      []string `json:"preferred_sports"`
	FavoriteSports       []string `json:"favorite_sports"`
	Goal                 string   `json:"goal"`
	PreferredTime        string   `json:"preferred_time"`
	LevelLabel           string   `json:"level_label"`
	SkillLevel           string   `json:"skill_level"`
	WeeklyFrequency      int      `json:"weekly_frequency"`
	Age                  *int     `json:"age,omitempty"`
	Gender               string   `json:"gender,omitempty"`
	HeightCM             *float64 `json:"height_cm,omitempty"`
	WeightKG             *float64 `json:"weight_kg,omitempty"`
	RestingHR            *int     `json:"resting_hr,omitempty"`
	Injuries             []string `json:"injuries,omitempty"`
	DailyStepsGoal       *int     `json:"daily_steps_goal,omitempty"`
	DailyWaterGoalML     *int     `json:"daily_water_goal_ml,omitempty"`
}

type SubmitSurveyResponse struct {
	User    User        `json:"user"`
	Survey  *UserSurvey `json:"survey,omitempty"`
	Offers  []Offer     `json:"offers"`
	Message string      `json:"message"`
}

type OffersResponse struct {
	Offers          []Offer     `json:"offers"`
	Total           int         `json:"total"`
	SurveyCompleted bool        `json:"survey_completed"`
	PreferredSports []string    `json:"preferred_sports"`
	Survey          *UserSurvey `json:"survey,omitempty"`
}

type UserStats struct {
	UserID        int64 `json:"user_id,omitempty"`
	MatchesPlayed int   `json:"matches_played"`
	HoursOnCourt  int   `json:"hours_on_court"`
	OnTimeRate    int   `json:"on_time_rate"`
	NoShowRate    int   `json:"no_show_rate"`
}

type QuickStats struct {
	MatchesPlayed      int `json:"matches_played"`
	HoursOnCourt       int `json:"hours_on_court"`
	OnTimeRate         int `json:"on_time_rate"`
	NoShowRate         int `json:"no_show_rate"`
	UpcomingActivities int `json:"upcoming_activities"`
	AvailableVenues    int `json:"available_venues"`
	ActiveClubs        int `json:"active_clubs"`
}

type Badge struct {
	ID          int64  `json:"id"`
	Slug        string `json:"slug"`
	Title       string `json:"title"`
	Description string `json:"description"`
	IconName    string `json:"icon_name"`
	ColorHex    string `json:"color_hex"`
	Requirement string `json:"requirement"`
	Earned      bool   `json:"earned"`
	EarnedAt    string `json:"earned_at,omitempty"`
}

type Activity struct {
	ID                int64  `json:"id"`
	Title             string `json:"title"`
	Sport             string `json:"sport"`
	DateLabel         string `json:"date_label"`
	TimeLabel         string `json:"time_label"`
	VenueName         string `json:"venue_name"`
	City              string `json:"city"`
	PriceToman        int    `json:"price_toman"`
	PriceLabel        string `json:"price_label"`
	ParticipantsCount int    `json:"participants_count"`
	MaxParticipants   int    `json:"max_participants"`
	LevelLabel        string `json:"level_label"`
	HostUserID        *int64 `json:"host_user_id,omitempty"`
	HostName          string `json:"host_name"`
	ImageURL          string `json:"image_url"`
	Description       string `json:"description"`
	IsFeatured        bool   `json:"is_featured"`
	IsJoined          bool   `json:"is_joined"`
	CreatedAt         string `json:"created_at,omitempty"`
}

type Venue struct {
	ID             int64    `json:"id"`
	Name           string   `json:"name"`
	City           string   `json:"city"`
	Neighborhood   string   `json:"neighborhood"`
	Address        string   `json:"address"`
	DistanceKM     float64  `json:"distance_km"`
	DistanceLabel  string   `json:"distance_label"`
	Rating         float64  `json:"rating"`
	ReviewsCount   int      `json:"reviews_count"`
	PriceFromToman int      `json:"price_from_toman"`
	PriceLabel     string   `json:"price_label"`
	Sports         []string `json:"sports"`
	Facilities     []string `json:"facilities"`
	AvailableSlots []string `json:"available_slots"`
	ImageURL       string   `json:"image_url"`
	IsFeatured     bool     `json:"is_featured"`
	OpenHours      string   `json:"open_hours"`
	Description    string   `json:"description"`
}

type Booking struct {
	ID          int64  `json:"id"`
	UserID      int64  `json:"user_id"`
	VenueID     int64  `json:"venue_id"`
	VenueName   string `json:"venue_name,omitempty"`
	SlotLabel   string `json:"slot_label"`
	BookingDate string `json:"booking_date"`
	PriceToman  int    `json:"price_toman"`
	PriceLabel  string `json:"price_label,omitempty"`
	Status      string `json:"status"`
	Notes       string `json:"notes,omitempty"`
	CreatedAt   string `json:"created_at,omitempty"`
}

type Club struct {
	ID            int64  `json:"id"`
	Name          string `json:"name"`
	Sport         string `json:"sport"`
	City          string `json:"city"`
	Description   string `json:"description"`
	MembersCount  int    `json:"members_count"`
	ScheduleLabel string `json:"schedule_label"`
	LevelLabel    string `json:"level_label"`
	ImageURL      string `json:"image_url"`
	IsJoined      bool   `json:"is_joined"`
}

type Standing struct {
	ID            int64  `json:"id"`
	Rank          int    `json:"rank"`
	UserID        *int64 `json:"user_id,omitempty"`
	PlayerName    string `json:"player_name"`
	City          string `json:"city"`
	Sport         string `json:"sport"`
	MatchesPlayed int    `json:"matches_played"`
	Wins          int    `json:"wins"`
	Points        int    `json:"points"`
	WinRate       int    `json:"win_rate"`
	AvatarURL     string `json:"avatar_url"`
	IsCurrentUser bool   `json:"is_current_user"`
}

type Notification struct {
	ID        int64  `json:"id"`
	UserID    int64  `json:"user_id"`
	Title     string `json:"title"`
	Message   string `json:"message"`
	Type      string `json:"type"`
	TimeLabel string `json:"time_label"`
	IsRead    bool   `json:"is_read"`
	CreatedAt string `json:"created_at,omitempty"`
}

type HealthResponse struct {
	Status  string `json:"status"`
	Service string `json:"service"`
}

type HomeResponse struct {
	User               User       `json:"user"`
	ActiveCity         string     `json:"active_city"`
	UnreadCount        int        `json:"unread_count"`
	FeaturedActivities []Activity `json:"featured_activities"`
	QuickStats         QuickStats `json:"quick_stats"`
	Offers             []Offer    `json:"offers"`
}

type ActivitiesResponse struct {
	Activities []Activity `json:"activities"`
	Total      int        `json:"total"`
}

type CreateActivityRequest struct {
	Title           string `json:"title"`
	Sport           string `json:"sport"`
	DateLabel       string `json:"date_label"`
	TimeLabel       string `json:"time_label"`
	VenueName       string `json:"venue_name"`
	City            string `json:"city"`
	PriceToman      int    `json:"price_toman"`
	MaxParticipants int    `json:"max_participants"`
	LevelLabel      string `json:"level_label"`
	Description     string `json:"description"`
	ImageURL        string `json:"image_url"`
}

type CreateActivityResponse struct {
	Activity Activity `json:"activity"`
	Message  string   `json:"message"`
}

type JoinActivityResponse struct {
	ActivityID        int64    `json:"activity_id"`
	Joined            bool     `json:"joined"`
	ParticipantsCount int      `json:"participants_count"`
	Activity          Activity `json:"activity"`
	Message           string   `json:"message"`
}

type VenuesResponse struct {
	Venues []Venue `json:"venues"`
	Total  int     `json:"total"`
}

type VenueDetailResponse struct {
	Venue           Venue    `json:"venue"`
	BookedSlots     []string `json:"booked_slots"`
	UserBookedSlots []string `json:"user_booked_slots,omitempty"`
}

type CreateBookingRequest struct {
	VenueID     int64  `json:"venue_id"`
	SlotLabel   string `json:"slot_label"`
	BookingDate string `json:"booking_date"`
	Notes       string `json:"notes"`
}

type CreateBookingResponse struct {
	Booking Booking `json:"booking"`
	Message string  `json:"message"`
}

type ClubsResponse struct {
	Clubs []Club `json:"clubs"`
	Total int    `json:"total"`
}

type JoinClubResponse struct {
	Club         Club   `json:"club"`
	Joined       bool   `json:"joined"`
	MembersCount int    `json:"members_count"`
	Message      string `json:"message"`
}

type StandingsResponse struct {
	Standings []Standing `json:"standings"`
	Total     int        `json:"total"`
}

type NotificationsResponse struct {
	Notifications []Notification `json:"notifications"`
	UnreadCount   int            `json:"unread_count"`
	Total         int            `json:"total"`
}

type MarkNotificationReadResponse struct {
	Notification Notification `json:"notification"`
	UnreadCount  int          `json:"unread_count"`
}

type MarkAllReadResponse struct {
	UnreadCount int    `json:"unread_count"`
	Updated     int64  `json:"updated"`
	Message     string `json:"message"`
}

type ProfileResponse struct {
	User   User        `json:"user"`
	Stats  UserStats   `json:"stats"`
	Badges []Badge     `json:"badges"`
	Survey *UserSurvey `json:"survey,omitempty"`
}

type UpdateProfileRequest struct {
	FullName *string `json:"full_name"`
	City     *string `json:"city"`
	Bio      *string `json:"bio"`
}

type UpdateProfileResponse struct {
	User    User   `json:"user"`
	Message string `json:"message"`
}

type BadgesResponse struct {
	Badges      []Badge `json:"badges"`
	EarnedCount int     `json:"earned_count"`
	Total       int     `json:"total"`
}

type ErrorResponse struct {
	Error string `json:"error"`
}

type HRZoneBand struct {
	Zone     string `json:"zone"`
	Label    string `json:"label"`
	MinBPM   int    `json:"min_bpm"`
	MaxBPM   int    `json:"max_bpm"`
	Minutes  int    `json:"minutes"`
	Percent  int    `json:"percent"`
	ColorHex string `json:"color_hex"`
}

type HealthProfile struct {
	UserID                  int64        `json:"user_id"`
	Age                     int          `json:"age"`
	Gender                  string       `json:"gender"`
	HeightCM                float64      `json:"height_cm"`
	WeightKG                float64      `json:"weight_kg"`
	TargetWeightKG          float64      `json:"target_weight_kg"`
	RestingHR               int          `json:"resting_hr"`
	MaxHR                   int          `json:"max_hr"`
	VO2MaxEst               float64      `json:"vo2max_est"`
	Injuries                []string     `json:"injuries"`
	WeeklyDistanceGoalKM    float64      `json:"weekly_distance_goal_km"`
	WeeklyActiveMinutesGoal int          `json:"weekly_active_minutes_goal"`
	DailyStepsGoal          int          `json:"daily_steps_goal"`
	DailyWaterGoalML        int          `json:"daily_water_goal_ml"`
	BMI                     float64      `json:"bmi"`
	BMICategory             string       `json:"bmi_category"`
	BMR                     int          `json:"bmr"`
	HRZones                 []HRZoneBand `json:"hr_zones"`
	UpdatedAt               string       `json:"updated_at,omitempty"`
}

type DailyHealthLog struct {
	ID              int64   `json:"id"`
	UserID          int64   `json:"user_id"`
	LogDate         string  `json:"log_date"`
	DateLabel       string  `json:"date_label"`
	WeightKG        float64 `json:"weight_kg"`
	SleepHours      float64 `json:"sleep_hours"`
	SleepQuality    int     `json:"sleep_quality"`
	WaterML         int     `json:"water_ml"`
	StepsCount      int     `json:"steps_count"`
	MoodLevel       int     `json:"mood_level"`
	SorenessLevel   int     `json:"soreness_level"`
	StressLevel     int     `json:"stress_level"`
	RestingHR       int     `json:"resting_hr"`
	ReadinessScore  int     `json:"readiness_score"`
	ReadinessLabel  string  `json:"readiness_label"`
	ReadinessAdvice string  `json:"readiness_advice"`
	Notes           string  `json:"notes"`
	CreatedAt       string  `json:"created_at,omitempty"`
}

type RoutePoint struct {
	Lat     float64 `json:"lat"`
	Lng     float64 `json:"lng"`
	Elev    float64 `json:"elev"`
	HR      int     `json:"hr"`
	PaceSec int     `json:"pace_sec"`
	DistKM  float64 `json:"dist_km"`
}

type WorkoutSplit struct {
	SplitIndex   int     `json:"split_index"`
	Label        string  `json:"label"`
	DistanceKM   float64 `json:"distance_km"`
	DurationSec  int     `json:"duration_sec"`
	PaceSecPerKM int     `json:"pace_sec_per_km"`
	AvgHR        int     `json:"avg_hr"`
	ElevDiffM    int     `json:"elev_diff_m"`
}

type TabataConfig struct {
	PresetID     *int64   `json:"preset_id,omitempty"`
	PrepareSec   int      `json:"prepare_sec"`
	WorkSec      int      `json:"work_sec"`
	RestSec      int      `json:"rest_sec"`
	Rounds       int      `json:"rounds"`
	Cycles       int      `json:"cycles"`
	CycleRestSec int      `json:"cycle_rest_sec"`
	Exercises    []string `json:"exercises"`
}

type WorkoutLog struct {
	ID                 int64          `json:"id"`
	UserID             int64          `json:"user_id"`
	WorkoutType        string         `json:"workout_type"`
	TrainingMode       string         `json:"training_mode,omitempty"`
	TelemetrySessionID *int64         `json:"telemetry_session_id,omitempty"`
	Title              string         `json:"title"`
	Sport              string         `json:"sport"`
	DateLabel          string         `json:"date_label"`
	RecordedAt         string         `json:"recorded_at"`
	DurationSec        int            `json:"duration_sec"`
	DistanceKM         float64        `json:"distance_km"`
	ElevationGainM     int            `json:"elevation_gain_m"`
	CaloriesKCAL       int            `json:"calories_kcal"`
	AvgPaceSecPerKM    int            `json:"avg_pace_sec_per_km"`
	AvgHR              int            `json:"avg_hr"`
	MaxHR              int            `json:"max_hr"`
	Cadence            int            `json:"cadence"`
	RPE                int            `json:"rpe"`
	FeelingLabel       string         `json:"feeling_label"`
	GearName           string         `json:"gear_name"`
	SegmentName        string         `json:"segment_name"`
	TabataConfig       *TabataConfig  `json:"tabata_config,omitempty"`
	HRZones            []HRZoneBand   `json:"hr_zones"`
	Splits             []WorkoutSplit `json:"splits"`
	RoutePoints        []RoutePoint   `json:"route_points"`
	KudosCount         int            `json:"kudos_count"`
	KudosGiven         bool           `json:"kudos_given"`
	Notes              string         `json:"notes"`
}

type TabataPreset struct {
	ID            int64    `json:"id"`
	UserID        *int64   `json:"user_id,omitempty"`
	IsSystem      bool     `json:"is_system"`
	Title         string   `json:"title"`
	Subtitle      string   `json:"subtitle"`
	SportFocus    string   `json:"sport_focus"`
	PrepareSec    int      `json:"prepare_sec"`
	WorkSec       int      `json:"work_sec"`
	RestSec       int      `json:"rest_sec"`
	Rounds        int      `json:"rounds"`
	Cycles        int      `json:"cycles"`
	CycleRestSec  int      `json:"cycle_rest_sec"`
	TotalSec      int      `json:"total_sec"`
	Exercises     []string `json:"exercises"`
	EstimatedKCAL int      `json:"estimated_kcal"`
	CreatedAt     string   `json:"created_at,omitempty"`
}

type DailySeriesPoint struct {
	Date           string  `json:"date"`
	DateLabel      string  `json:"date_label"`
	DistanceKM     float64 `json:"distance_km"`
	ActiveMinutes  int     `json:"active_minutes"`
	CaloriesKCAL   int     `json:"calories_kcal"`
	WorkoutsCount  int     `json:"workouts_count"`
	ReadinessScore int     `json:"readiness_score"`
	SleepHours     float64 `json:"sleep_hours"`
	WaterML        int     `json:"water_ml"`
	StepsCount     int     `json:"steps_count"`
	WeightKG       float64 `json:"weight_kg"`
	RestingHR      int     `json:"resting_hr"`
}

type SportBreakdownItem struct {
	Sport         string  `json:"sport"`
	WorkoutsCount int     `json:"workouts_count"`
	TotalMinutes  int     `json:"total_minutes"`
	DistanceKM    float64 `json:"distance_km"`
	CaloriesKCAL  int     `json:"calories_kcal"`
	Percent       int     `json:"percent"`
	ColorHex      string  `json:"color_hex"`
}

type PersonalRecord struct {
	Key        string `json:"key"`
	Title      string `json:"title"`
	ValueLabel string `json:"value_label"`
	Sport      string `json:"sport"`
	DateLabel  string `json:"date_label"`
	WorkoutID  *int64 `json:"workout_id,omitempty"`
}

type WeeklySummary struct {
	DistanceKM               float64 `json:"distance_km"`
	DistanceGoalKM           float64 `json:"distance_goal_km"`
	DistanceProgressPct      int     `json:"distance_progress_pct"`
	ActiveMinutes            int     `json:"active_minutes"`
	ActiveMinutesGoal        int     `json:"active_minutes_goal"`
	ActiveMinutesProgressPct int     `json:"active_minutes_progress_pct"`
	WorkoutsCount            int     `json:"workouts_count"`
	CaloriesKCAL             int     `json:"calories_kcal"`
	ElevationGainM           int     `json:"elevation_gain_m"`
	AvgReadinessScore        int     `json:"avg_readiness_score"`
	CurrentStreakDays        int     `json:"current_streak_days"`
}

type PerformanceDashboardResponse struct {
	Range           string               `json:"range"`
	HealthProfile   HealthProfile        `json:"health_profile"`
	LatestDailyLog  DailyHealthLog       `json:"latest_daily_log"`
	DailyLogs       []DailyHealthLog     `json:"daily_logs"`
	WeeklySummary   WeeklySummary        `json:"weekly_summary"`
	DailySeries     []DailySeriesPoint   `json:"daily_series"`
	SportBreakdown  []SportBreakdownItem `json:"sport_breakdown"`
	PersonalRecords []PersonalRecord     `json:"personal_records"`
	RecentWorkouts  []WorkoutLog         `json:"recent_workouts"`
	TabataPresets   []TabataPreset       `json:"tabata_presets"`
}

type UpdateHealthProfileRequest struct {
	Age                     *int      `json:"age"`
	Gender                  *string   `json:"gender"`
	HeightCM                *float64  `json:"height_cm"`
	WeightKG                *float64  `json:"weight_kg"`
	TargetWeightKG          *float64  `json:"target_weight_kg"`
	RestingHR               *int      `json:"resting_hr"`
	MaxHR                   *int      `json:"max_hr"`
	VO2MaxEst               *float64  `json:"vo2max_est"`
	Injuries                *[]string `json:"injuries"`
	WeeklyDistanceGoalKM    *float64  `json:"weekly_distance_goal_km"`
	WeeklyActiveMinutesGoal *int      `json:"weekly_active_minutes_goal"`
	DailyStepsGoal          *int      `json:"daily_steps_goal"`
	DailyWaterGoalML        *int      `json:"daily_water_goal_ml"`
}

type UpdateHealthProfileResponse struct {
	HealthProfile HealthProfile `json:"health_profile"`
	Message       string        `json:"message"`
}

type LogDailyHealthRequest struct {
	LogDate       string   `json:"log_date"`
	DateLabel     string   `json:"date_label"`
	WeightKG      *float64 `json:"weight_kg"`
	SleepHours    *float64 `json:"sleep_hours"`
	SleepQuality  *int     `json:"sleep_quality"`
	WaterML       *int     `json:"water_ml"`
	StepsCount    *int     `json:"steps_count"`
	MoodLevel     *int     `json:"mood_level"`
	SorenessLevel *int     `json:"soreness_level"`
	StressLevel   *int     `json:"stress_level"`
	RestingHR     *int     `json:"resting_hr"`
	Notes         *string  `json:"notes"`
}

type LogDailyHealthResponse struct {
	DailyLog      DailyHealthLog `json:"daily_log"`
	HealthProfile HealthProfile  `json:"health_profile"`
	Message       string         `json:"message"`
}

type WorkoutsResponse struct {
	Workouts []WorkoutLog `json:"workouts"`
	Total    int          `json:"total"`
}

type WorkoutDetailResponse struct {
	Workout WorkoutLog `json:"workout"`
}

type CreateWorkoutRequest struct {
	WorkoutType        string         `json:"workout_type"`
	TrainingMode       string         `json:"training_mode,omitempty"`
	TelemetrySessionID *int64         `json:"telemetry_session_id,omitempty"`
	Title              string         `json:"title"`
	Sport              string         `json:"sport"`
	DateLabel          string         `json:"date_label"`
	RecordedAt         string         `json:"recorded_at"`
	DurationSec        int            `json:"duration_sec"`
	DistanceKM         float64        `json:"distance_km"`
	ElevationGainM     int            `json:"elevation_gain_m"`
	CaloriesKCAL       int            `json:"calories_kcal"`
	AvgPaceSecPerKM    int            `json:"avg_pace_sec_per_km"`
	AvgHR              int            `json:"avg_hr"`
	MaxHR              int            `json:"max_hr"`
	Cadence            int            `json:"cadence"`
	RPE                int            `json:"rpe"`
	FeelingLabel       string         `json:"feeling_label"`
	GearName           string         `json:"gear_name"`
	SegmentName        string         `json:"segment_name"`
	TabataConfig       *TabataConfig  `json:"tabata_config"`
	HRZones            []HRZoneBand   `json:"hr_zones"`
	Splits             []WorkoutSplit `json:"splits"`
	RoutePoints        []RoutePoint   `json:"route_points"`
	Notes              string         `json:"notes"`
}

type CreateWorkoutResponse struct {
	Workout WorkoutLog `json:"workout"`
	Message string     `json:"message"`
}

type ToggleKudosResponse struct {
	WorkoutID  int64  `json:"workout_id"`
	KudosGiven bool   `json:"kudos_given"`
	KudosCount int    `json:"kudos_count"`
	Message    string `json:"message"`
}

type CreateTabataPresetRequest struct {
	Title         string   `json:"title"`
	Subtitle      string   `json:"subtitle"`
	SportFocus    string   `json:"sport_focus"`
	PrepareSec    int      `json:"prepare_sec"`
	WorkSec       int      `json:"work_sec"`
	RestSec       int      `json:"rest_sec"`
	Rounds        int      `json:"rounds"`
	Cycles        int      `json:"cycles"`
	CycleRestSec  int      `json:"cycle_rest_sec"`
	Exercises     []string `json:"exercises"`
	EstimatedKCAL int      `json:"estimated_kcal"`
}

type CreateTabataPresetResponse struct {
	Preset  TabataPreset `json:"preset"`
	Message string       `json:"message"`
}


type DoctorProfile struct {
	UserID               int64    `json:"user_id"`
	FullName             string   `json:"full_name,omitempty"`
	Email                string   `json:"email,omitempty"`
	MedicalCouncilCode   string   `json:"medical_council_code"`
	Specialty            string   `json:"specialty"`
	ClinicName           string   `json:"clinic_name"`
	City                 string   `json:"city"`
	Bio                  string   `json:"bio"`
	SupportedSports      []string `json:"supported_sports"`
	YearsExperience      int      `json:"years_experience"`
	ConsultationFeeToman int      `json:"consultation_fee_toman"`
	ConsultationFeeLabel string   `json:"consultation_fee_label,omitempty"`
	Rating               float64  `json:"rating"`
	IsVerified           bool     `json:"is_verified"`
	AcceptsEmergency     bool     `json:"accepts_emergency"`
	AvatarURL            string   `json:"avatar_url"`
	UpdatedAt            string   `json:"updated_at,omitempty"`
}

type RegisterDoctorRequest struct {
	FullName             string   `json:"full_name,omitempty"`
	MedicalCouncilCode   string   `json:"medical_council_code"`
	Specialty            string   `json:"specialty"`
	ClinicName           string   `json:"clinic_name"`
	City                 string   `json:"city"`
	Bio                  string   `json:"bio"`
	SupportedSports      []string `json:"supported_sports"`
	YearsExperience      int      `json:"years_experience"`
	ConsultationFeeToman int      `json:"consultation_fee_toman"`
	AcceptsEmergency     *bool    `json:"accepts_emergency,omitempty"`
	AvatarURL            string   `json:"avatar_url,omitempty"`
}

type RegisterDoctorResponse struct {
	User          User          `json:"user"`
	DoctorProfile DoctorProfile `json:"doctor_profile"`
	Message       string        `json:"message"`
}

type DoctorsListResponse struct {
	Doctors []DoctorProfile `json:"doctors"`
	Total   int             `json:"total"`
}

type VitalSample struct {
	TimestampSec int     `json:"timestamp_sec"`
	HR           int     `json:"hr"`
	SpO2         float64 `json:"spo2"`
	GForce       float64 `json:"g_force"`
	Cadence      int     `json:"cadence,omitempty"`
	SpeedKMH     float64 `json:"speed_kmh,omitempty"`
	Lat          float64 `json:"lat,omitempty"`
	Lng          float64 `json:"lng,omitempty"`
}

type SensorPermissionsSnapshot struct {
	Granted   bool `json:"granted,omitempty"`
	Location  bool `json:"location"`
	Motion    bool `json:"motion"`
	HeartRate bool `json:"heart_rate"`
	Activity  bool `json:"activity"`
}

func (s SensorPermissionsSnapshot) HasAnyPermission() bool {
	return s.Granted || s.Location || s.Motion || s.HeartRate || s.Activity
}

type TelemetrySession struct {
	ID                int64                     `json:"id"`
	UserID            int64                     `json:"user_id"`
	ClientLocalID     string                    `json:"client_local_id"`
	WorkoutID         *int64                    `json:"workout_id,omitempty"`
	TrainingMode      string                    `json:"training_mode"`
	Sport             string                    `json:"sport"`
	Title             string                    `json:"title"`
	StartedAt         string                    `json:"started_at"`
	EndedAt           string                    `json:"ended_at"`
	DurationSec       int                       `json:"duration_sec"`
	SensorPermissions SensorPermissionsSnapshot `json:"sensor_permissions"`
	AvgHR             int                       `json:"avg_hr"`
	MaxHR             int                       `json:"max_hr"`
	EstSpO2           float64                   `json:"est_spo2"`
	PeakGForce        float64                   `json:"peak_g_force"`
	AvgCadence        int                       `json:"avg_cadence"`
	StepsCount        int                       `json:"steps_count"`
	DistanceKM        float64                   `json:"distance_km"`
	CaloriesKCAL      int                       `json:"calories_kcal"`
	StrainScore       int                       `json:"strain_score"`
	AnomalyDetected   bool                      `json:"anomaly_detected"`
	AnomalySummary    string                    `json:"anomaly_summary"`
	VitalSamples      []VitalSample             `json:"vital_samples"`
	SummaryMetrics    map[string]any            `json:"summary_metrics"`
	DeviceSource      string                    `json:"device_source"`
	CreatedAt         string                    `json:"created_at,omitempty"`
}

type SyncTelemetrySessionInput struct {
	ClientLocalID     string                    `json:"client_local_id"`
	WorkoutID         *int64                    `json:"workout_id,omitempty"`
	TrainingMode      string                    `json:"training_mode"`
	Sport             string                    `json:"sport"`
	Title             string                    `json:"title"`
	StartedAt         string                    `json:"started_at"`
	EndedAt           string                    `json:"ended_at"`
	DurationSec       int                       `json:"duration_sec"`
	SensorPermissions SensorPermissionsSnapshot `json:"sensor_permissions"`
	AvgHR             int                       `json:"avg_hr"`
	MaxHR             int                       `json:"max_hr"`
	EstSpO2           float64                   `json:"est_spo2"`
	PeakGForce        float64                   `json:"peak_g_force"`
	AvgCadence        int                       `json:"avg_cadence"`
	StepsCount        int                       `json:"steps_count"`
	DistanceKM        float64                   `json:"distance_km"`
	CaloriesKCAL      int                       `json:"calories_kcal"`
	StrainScore       int                       `json:"strain_score"`
	AnomalyDetected   bool                      `json:"anomaly_detected"`
	AnomalySummary    string                    `json:"anomaly_summary"`
	VitalSamples      []VitalSample             `json:"vital_samples"`
	SummaryMetrics    map[string]any            `json:"summary_metrics"`
	DeviceSource      string                    `json:"device_source"`
	CreateWorkout     bool                      `json:"create_workout,omitempty"`
	RPE               int                       `json:"rpe,omitempty"`
	Notes             string                    `json:"notes,omitempty"`
}

type SyncTelemetryRequest struct {
	Sessions []SyncTelemetrySessionInput `json:"sessions"`
}

type SyncTelemetryResponse struct {
	SyncedCount int                `json:"synced_count"`
	Sessions    []TelemetrySession `json:"sessions"`
	Message     string             `json:"message"`
}

type TelemetryListResponse struct {
	Sessions []TelemetrySession `json:"sessions"`
	Total    int                `json:"total"`
}

type WorkoutGearItem struct {
	ID                 int64    `json:"id"`
	Slug               string   `json:"slug"`
	Name               string   `json:"name"`
	Brand              string   `json:"brand"`
	Category           string   `json:"category"`
	Sport              string   `json:"sport"`
	TrainingModes      []string `json:"training_modes"`
	InjuryTags         []string `json:"injury_tags"`
	PriceToman         int      `json:"price_toman"`
	OriginalPriceToman int      `json:"original_price_toman"`
	PriceLabel         string   `json:"price_label"`
	Rating             float64  `json:"rating"`
	StockCount         int      `json:"stock_count"`
	BadgeLabel         string   `json:"badge_label"`
	WhyNeeded          string   `json:"why_needed"`
	Features           []string `json:"features"`
	ImageURL           string   `json:"image_url"`
}

type GearListResponse struct {
	Items []WorkoutGearItem `json:"items"`
	Total int               `json:"total"`
}

type GearOrderItem struct {
	GearID         int64  `json:"gear_id"`
	Quantity       int    `json:"quantity"`
	Name           string `json:"name,omitempty"`
	UnitPriceToman int    `json:"unit_price_toman,omitempty"`
	SubtotalToman  int    `json:"subtotal_toman,omitempty"`
	PriceLabel     string `json:"price_label,omitempty"`
	ImageURL       string `json:"image_url,omitempty"`
}

type CreateGearOrderRequest struct {
	TrainingMode    string          `json:"training_mode,omitempty"`
	City            string          `json:"city"`
	ShippingAddress string          `json:"shipping_address"`
	Notes           string          `json:"notes,omitempty"`
	Items           []GearOrderItem `json:"items"`
}

type GearOrder struct {
	ID              int64           `json:"id"`
	UserID          int64           `json:"user_id"`
	TrainingMode    string          `json:"training_mode"`
	TotalToman      int             `json:"total_toman"`
	TotalLabel      string          `json:"total_label"`
	City            string          `json:"city"`
	ShippingAddress string          `json:"shipping_address"`
	Notes           string          `json:"notes"`
	Status          string          `json:"status"`
	Items           []GearOrderItem `json:"items"`
	CreatedAt       string          `json:"created_at,omitempty"`
}

type CreateGearOrderResponse struct {
	Order   GearOrder `json:"order"`
	Message string    `json:"message"`
}

type GearOrdersResponse struct {
	Orders []GearOrder `json:"orders"`
	Total  int         `json:"total"`
}

type InjuryReport struct {
	ID                     int64             `json:"id"`
	AthleteUserID          int64             `json:"athlete_user_id"`
	AthleteName            string            `json:"athlete_name,omitempty"`
	AthleteEmail           string            `json:"athlete_email,omitempty"`
	AthleteCity            string            `json:"athlete_city,omitempty"`
	DoctorUserID           int64             `json:"doctor_user_id"`
	DoctorName             string            `json:"doctor_name,omitempty"`
	DoctorSpecialty        string            `json:"doctor_specialty,omitempty"`
	ClinicName             string            `json:"clinic_name,omitempty"`
	TelemetrySessionID     *int64            `json:"telemetry_session_id,omitempty"`
	ClientLocalID          string            `json:"client_local_id,omitempty"`
	TrainingMode           string            `json:"training_mode"`
	Sport                  string            `json:"sport"`
	InjuredArea            string            `json:"injured_area"`
	Severity               string            `json:"severity"`
	PainLevel              int               `json:"pain_level"`
	TriggerType            string            `json:"trigger_type"`
	Description            string            `json:"description"`
	PeakGForce             float64           `json:"peak_g_force"`
	HRAtIncident           int               `json:"hr_at_incident"`
	GPSLat                 float64           `json:"gps_lat"`
	GPSLng                 float64           `json:"gps_lng"`
	AttachedTelemetry      map[string]any    `json:"attached_telemetry"`
	AttachedHealthSnapshot map[string]any    `json:"attached_health_snapshot"`
	Status                 string            `json:"status"`
	DoctorDiagnosis        string            `json:"doctor_diagnosis"`
	DoctorRehabPlan        string            `json:"doctor_rehab_plan"`
	RestDays               int               `json:"rest_days"`
	SafeMaxHR              int               `json:"safe_max_hr"`
	SafeMaxGForce          float64           `json:"safe_max_g_force"`
	RecommendedGearIDs     []int64           `json:"recommended_gear_ids"`
	RecommendedGear        []WorkoutGearItem `json:"recommended_gear,omitempty"`
	RespondedAt            string            `json:"responded_at,omitempty"`
	CreatedAt              string            `json:"created_at,omitempty"`
}

type CreateInjuryReportRequest struct {
	DoctorUserID           int64          `json:"doctor_user_id"`
	TelemetrySessionID     *int64         `json:"telemetry_session_id,omitempty"`
	ClientLocalID          string         `json:"client_local_id,omitempty"`
	TrainingMode           string         `json:"training_mode"`
	Sport                  string         `json:"sport"`
	InjuredArea            string         `json:"injured_area"`
	Severity               string         `json:"severity"`
	PainLevel              int            `json:"pain_level"`
	TriggerType            string         `json:"trigger_type,omitempty"`
	Description            string         `json:"description"`
	PeakGForce             float64        `json:"peak_g_force,omitempty"`
	HRAtIncident           int            `json:"hr_at_incident,omitempty"`
	GPSLat                 float64        `json:"gps_lat,omitempty"`
	GPSLng                 float64        `json:"gps_lng,omitempty"`
	AttachedTelemetry      map[string]any `json:"attached_telemetry,omitempty"`
	AttachedHealthSnapshot map[string]any `json:"attached_health_snapshot,omitempty"`
}

type CreateInjuryReportResponse struct {
	InjuryReport    InjuryReport      `json:"injury_report"`
	RecommendedGear []WorkoutGearItem `json:"recommended_gear"`
	Message         string            `json:"message"`
}

type InjuryListResponse struct {
	Injuries []InjuryReport `json:"injuries"`
	Total    int            `json:"total"`
}

type DoctorCasesResponse struct {
	Cases    []InjuryReport `json:"cases"`
	Total    int            `json:"total"`
	IsDoctor bool           `json:"is_doctor"`
}

type DoctorCaseRespondRequest struct {
	Status             string  `json:"status"`
	DoctorDiagnosis    string  `json:"doctor_diagnosis"`
	DoctorRehabPlan    string  `json:"doctor_rehab_plan"`
	RestDays           int     `json:"rest_days"`
	SafeMaxHR          int     `json:"safe_max_hr"`
	SafeMaxGForce      float64 `json:"safe_max_g_force"`
	RecommendedGearIDs []int64 `json:"recommended_gear_ids"`
}

type DoctorCaseRespondResponse struct {
	Case    InjuryReport `json:"case"`
	Message string       `json:"message"`
}
