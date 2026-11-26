package models

type User struct {
	ID                  int64    `json:"id"`
	Email               string   `json:"email"`
	FullName            string   `json:"full_name"`
	City                string   `json:"city"`
	Bio                 string   `json:"bio"`
	AvatarURL           string   `json:"avatar_url"`
	BannerURL           string   `json:"banner_url"`
	OnboardingCompleted bool     `json:"onboarding_completed"`
	SurveyCompleted     bool     `json:"survey_completed"`
	PreferredSports     []string `json:"preferred_sports"`
	Goal                string   `json:"goal"`
	PreferredTime       string   `json:"preferred_time"`
	LevelLabel          string   `json:"level_label"`
	WeeklyFrequency     int      `json:"weekly_frequency"`
	CreatedAt           string   `json:"created_at,omitempty"`
	UpdatedAt           string   `json:"updated_at,omitempty"`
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
	FullName        string   `json:"full_name"`
	City            string   `json:"city"`
	PreferredSports []string `json:"preferred_sports"`
	FavoriteSports  []string `json:"favorite_sports"`
	Goal            string   `json:"goal"`
	PreferredTime   string   `json:"preferred_time"`
	LevelLabel      string   `json:"level_label"`
	SkillLevel      string   `json:"skill_level"`
	WeeklyFrequency int      `json:"weekly_frequency"`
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
