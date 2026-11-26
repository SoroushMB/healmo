export interface User {
  id: number;
  email?: string;
  full_name: string;
  city: string;
  bio: string;
  avatar_url: string;
  banner_url: string;
  onboarding_completed?: boolean;
  survey_completed?: boolean;
  preferred_sports?: string[];
  goal?: string;
  preferred_time?: string;
  level_label?: string;
  weekly_frequency?: number;
  created_at?: string;
  updated_at?: string;
}

export interface UserSurvey {
  full_name?: string;
  city?: string;
  preferred_sports?: string[];
  favorite_sports: string[];
  goal: string;
  preferred_time: string;
  level_label?: string;
  skill_level: string;
  weekly_frequency?: number;
  completed_at?: string;
}

export interface CustomizedOffer {
  id: number | string;
  title: string;
  subtitle?: string;
  description: string;
  sport: string;
  venue_name?: string;
  target_type?: string;
  target_id?: number;
  target_name?: string;
  city?: string;
  match_score?: number;
  match_percent: number;
  discount_percent: number;
  original_price_toman: number;
  discounted_price_toman: number;
  discounted_price_label?: string;
  price_label?: string;
  promo_code: string;
  badge?: string;
  badge_label?: string;
  image_url?: string;
  valid_until?: string;
  venue_id?: number | null;
  activity_id?: number | null;
}

export interface RequestOtpRequest {
  email: string;
}

export interface RequestOtpResponse {
  message: string;
  email?: string;
  expires_in_seconds?: number;
  delivery_mode?: string;
  dev_otp?: string;
  otp?: string;
  email_subject?: string;
  email_preview_html?: string;
  preview_html?: string;
}

export interface VerifyOtpRequest {
  email: string;
  code: string;
}

export interface VerifyOtpResponse {
  token?: string;
  access_token?: string;
  user: User;
  is_new_user?: boolean;
  needs_survey: boolean;
  survey?: UserSurvey | null;
  message?: string;
}

export interface AuthMeResponse {
  authenticated?: boolean;
  user: User;
  needs_survey: boolean;
  survey?: UserSurvey | null;
  unread_count?: number;
}

export interface LogoutResponse {
  message?: string;
}

export interface SubmitSurveyRequest {
  full_name: string;
  city: string;
  preferred_sports?: string[];
  favorite_sports: string[];
  goal: string;
  preferred_time: string;
  level_label?: string;
  skill_level: string;
  weekly_frequency?: number;
}

export interface SubmitSurveyResponse {
  user: User;
  survey?: UserSurvey | null;
  offers?: CustomizedOffer[];
  message?: string;
}

export interface OffersResponse {
  offers: CustomizedOffer[];
  total?: number;
  survey_completed?: boolean;
  preferred_sports?: string[];
  survey?: UserSurvey | null;
}

export interface UserStats {
  user_id?: number;
  matches_played: number;
  hours_on_court: number;
  on_time_rate: number;
  no_show_rate: number;
}

export interface QuickStats {
  matches_played: number;
  hours_on_court: number;
  on_time_rate: number;
  no_show_rate: number;
  upcoming_activities: number;
  available_venues: number;
  active_clubs: number;
}

export interface Badge {
  id: number;
  slug: string;
  title: string;
  description: string;
  icon_name: string;
  color_hex: string;
  requirement: string;
  earned: boolean;
  earned_at?: string;
}

export interface Activity {
  id: number;
  title: string;
  sport: string;
  date_label: string;
  time_label: string;
  venue_name: string;
  city: string;
  price_toman: number;
  price_label: string;
  participants_count: number;
  max_participants: number;
  level_label: string;
  host_user_id?: number | null;
  host_name: string;
  image_url: string;
  description: string;
  is_featured: boolean;
  is_joined: boolean;
  created_at?: string;
}

export interface Venue {
  id: number;
  name: string;
  city: string;
  neighborhood: string;
  address: string;
  distance_km: number;
  distance_label: string;
  rating: number;
  reviews_count: number;
  price_from_toman: number;
  price_label: string;
  sports: string[];
  facilities: string[];
  available_slots: string[];
  image_url: string;
  is_featured: boolean;
  open_hours: string;
  description: string;
}

export interface Booking {
  id: number;
  user_id: number;
  venue_id: number;
  venue_name?: string;
  slot_label: string;
  booking_date: string;
  price_toman: number;
  price_label?: string;
  status: string;
  notes?: string;
  created_at?: string;
}

export interface Club {
  id: number;
  name: string;
  sport: string;
  city: string;
  description: string;
  members_count: number;
  schedule_label: string;
  level_label: string;
  image_url: string;
  is_joined: boolean;
}

export interface Standing {
  id: number;
  rank: number;
  user_id?: number | null;
  player_name: string;
  city: string;
  sport: string;
  matches_played: number;
  wins: number;
  points: number;
  win_rate: number;
  avatar_url: string;
  is_current_user: boolean;
}

export interface Notification {
  id: number;
  user_id: number;
  title: string;
  message: string;
  type: string;
  time_label: string;
  is_read: boolean;
  created_at?: string;
}

export interface HomeResponse {
  user: User;
  active_city: string;
  unread_count: number;
  featured_activities: Activity[];
  quick_stats: QuickStats;
  offers?: CustomizedOffer[];
}

export interface ActivitiesResponse {
  activities: Activity[];
  total: number;
}

export interface CreateActivityRequest {
  title: string;
  sport: string;
  date_label: string;
  time_label: string;
  venue_name: string;
  city: string;
  price_toman: number;
  max_participants: number;
  level_label?: string;
  description?: string;
  image_url?: string;
}

export interface CreateActivityResponse {
  activity: Activity;
  message: string;
}

export interface JoinActivityResponse {
  activity_id: number;
  joined: boolean;
  participants_count: number;
  activity: Activity;
  message: string;
}

export interface VenuesResponse {
  venues: Venue[];
  total: number;
}

export interface VenueDetailResponse {
  venue: Venue;
  booked_slots: string[];
}

export interface CreateBookingRequest {
  venue_id: number;
  slot_label: string;
  booking_date: string;
  notes?: string;
}

export interface CreateBookingResponse {
  booking: Booking;
  message: string;
}

export interface ClubsResponse {
  clubs: Club[];
  total: number;
}

export interface JoinClubResponse {
  club: Club;
  joined: boolean;
  members_count: number;
  message: string;
}

export interface StandingsResponse {
  standings: Standing[];
  total: number;
}

export interface NotificationsResponse {
  notifications: Notification[];
  unread_count: number;
  total: number;
}

export interface MarkNotificationReadResponse {
  notification: Notification;
  unread_count: number;
}

export interface MarkAllReadResponse {
  unread_count: number;
  updated: number;
  message: string;
}

export interface ProfileResponse {
  user: User;
  stats: UserStats;
  badges: Badge[];
  survey?: UserSurvey | null;
}

export interface UpdateProfileRequest {
  full_name?: string;
  city?: string;
  bio?: string;
}

export interface UpdateProfileResponse {
  user: User;
  message: string;
}

export interface BadgesResponse {
  badges: Badge[];
  earned_count: number;
  total: number;
}
