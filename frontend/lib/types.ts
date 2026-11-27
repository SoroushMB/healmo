export type UserRole = "athlete" | "doctor";

export type TrainingModeId =
  | "endurance_gps"
  | "hiit_tabata"
  | "racket_court"
  | "strength_hypertrophy"
  | "mobility_recovery"
  | "rehab_physio";

export interface DoctorProfile {
  user_id: number;
  full_name?: string;
  email?: string;
  medical_council_code: string;
  specialty: string;
  clinic_name: string;
  city: string;
  bio: string;
  supported_sports: string[];
  years_experience: number;
  consultation_fee_toman: number;
  consultation_fee_label?: string;
  rating: number;
  is_verified: boolean;
  accepts_emergency: boolean;
  avatar_url: string;
  updated_at?: string;
}

export interface User {
  id: number;
  email?: string;
  full_name: string;
  city: string;
  bio: string;
  avatar_url: string;
  banner_url: string;
  role?: UserRole | string;
  doctor_profile?: DoctorProfile | null;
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
  age?: number;
  gender?: string;
  height_cm?: number;
  weight_kg?: number;
  resting_hr?: number;
  injuries?: string;
  daily_steps_goal?: number;
  daily_water_goal_ml?: number;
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
  role?: UserRole;
  medical_council_code?: string;
  specialty?: string;
  clinic_name?: string;
  doctor_bio?: string;
  supported_sports?: string[];
  consultation_fee_toman?: number;
  years_experience?: number;
  accepts_emergency?: boolean;
  preferred_sports?: string[];
  favorite_sports: string[];
  goal: string;
  preferred_time: string;
  level_label?: string;
  skill_level: string;
  weekly_frequency?: number;
  age?: number;
  gender?: string;
  height_cm?: number;
  weight_kg?: number;
  resting_hr?: number;
  injuries?: string;
  daily_steps_goal?: number;
  daily_water_goal_ml?: number;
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

export type PerformanceRange = "7d" | "30d" | "90d";

export interface HealthProfile {
  user_id?: number;
  age: number;
  gender: "male" | "female" | "other" | string;
  height_cm: number;
  weight_kg: number;
  target_weight_kg: number;
  resting_hr: number;
  max_hr?: number;
  bmi?: number;
  bmi_category?: string;
  bmr?: number;
  injuries: string;
  daily_steps_goal: number;
  daily_water_goal_ml: number;
  daily_sleep_goal_hours?: number;
  updated_at?: string;
}

export interface HeartRateZone {
  zone: "Z1" | "Z2" | "Z3" | "Z4" | "Z5" | string;
  label: string;
  description?: string;
  min_bpm: number;
  max_bpm: number;
  minutes: number;
  percent: number;
  color_hex: string;
}

export interface UpdateHealthProfileRequest {
  age: number;
  gender: string;
  height_cm: number;
  weight_kg: number;
  target_weight_kg?: number;
  resting_hr: number;
  injuries?: string;
  daily_steps_goal?: number;
  daily_water_goal_ml?: number;
  daily_sleep_goal_hours?: number;
}

export interface UpdateHealthProfileResponse {
  health_profile: HealthProfile;
  hr_zones: HeartRateZone[];
  message: string;
}

export interface DailyHealthLog {
  id?: number;
  date: string;
  date_label?: string;
  sleep_hours: number;
  sleep_quality: number;
  water_ml: number;
  steps_count: number;
  mood: number;
  soreness: number;
  stress: number;
  resting_hr?: number;
  weight_kg?: number;
  readiness_score: number;
  notes?: string;
}

export interface LogDailyHealthRequest {
  date?: string;
  sleep_hours: number;
  sleep_quality: number;
  water_ml: number;
  steps_count: number;
  mood: number;
  soreness: number;
  stress: number;
  resting_hr?: number;
  weight_kg?: number;
  notes?: string;
}

export interface LogDailyHealthResponse {
  today_log: DailyHealthLog;
  readiness_score: number;
  readiness_label: string;
  readiness_advice: string;
  message: string;
}

export interface RoutePoint {
  lat: number;
  lng: number;
  ele?: number;
  hr?: number;
  pace_sec_per_km?: number;
  timestamp_sec?: number;
  km_split?: number;
}

export interface TabataSummary {
  rounds: number;
  cycles: number;
  work_sec: number;
  rest_sec: number;
  preset_name?: string;
}

export interface Workout {
  id: number;
  user_id?: number;
  title: string;
  sport: string;
  workout_type: "outdoor_gps" | "tabata_hiit" | "indoor_session" | string;
  date_label: string;
  start_time_label?: string;
  duration_sec: number;
  distance_km: number;
  elevation_gain_m: number;
  calories: number;
  avg_hr?: number;
  max_hr?: number;
  avg_pace_sec_per_km?: number;
  rpe: number;
  feeling?: string;
  gear?: string;
  notes?: string;
  city?: string;
  route_name?: string;
  route_points: RoutePoint[];
  kudos_count: number;
  has_kudos: boolean;
  training_load?: number;
  tabata_summary?: TabataSummary;
  created_at?: string;
}

export interface CreateWorkoutRequest {
  title: string;
  sport: string;
  workout_type: "outdoor_gps" | "tabata_hiit" | "indoor_session" | string;
  duration_sec: number;
  distance_km: number;
  elevation_gain_m: number;
  calories: number;
  avg_hr?: number;
  max_hr?: number;
  avg_pace_sec_per_km?: number;
  rpe: number;
  feeling?: string;
  gear?: string;
  notes?: string;
  city?: string;
  route_name?: string;
  route_points?: RoutePoint[];
  tabata_summary?: TabataSummary;
}

export interface WorkoutsResponse {
  workouts: Workout[];
  total: number;
}

export interface WorkoutDetailResponse {
  workout: Workout;
}

export interface CreateWorkoutResponse {
  workout: Workout;
  message: string;
}

export interface ToggleKudosResponse {
  workout_id: number;
  kudos_count: number;
  has_kudos: boolean;
  message: string;
}

export interface TabataPreset {
  id: number | string;
  name: string;
  description?: string;
  prepare_sec: number;
  work_sec: number;
  rest_sec: number;
  rounds: number;
  cycles: number;
  cycle_rest_sec: number;
  met_value?: number;
  exercises: string[];
  is_custom?: boolean;
}

export interface CreateTabataPresetRequest {
  name: string;
  description?: string;
  prepare_sec: number;
  work_sec: number;
  rest_sec: number;
  rounds: number;
  cycles: number;
  cycle_rest_sec: number;
  exercises?: string[];
}

export interface CreateTabataPresetResponse {
  preset: TabataPreset;
  message: string;
}

export interface ActivitySeriesPoint {
  date: string;
  label: string;
  distance_km: number;
  calories: number;
  active_minutes: number;
  training_load: number;
  workouts_count: number;
  sleep_hours: number;
  weight_kg: number;
  readiness_score: number;
  water_ml: number;
  steps_count: number;
}

export interface SportBreakdownItem {
  sport: string;
  minutes: number;
  calories: number;
  sessions: number;
  percent: number;
  color_hex: string;
}

export interface ConsistencyDay {
  date: string;
  label: string;
  active_minutes: number;
  intensity: 0 | 1 | 2 | 3 | 4;
}

export interface PerformanceSummary {
  total_distance_km: number;
  total_calories: number;
  total_active_minutes: number;
  total_workouts: number;
  total_elevation_m: number;
  current_streak_days: number;
  weekly_goal_minutes: number;
  weekly_completed_minutes: number;
  avg_readiness: number;
  avg_sleep_hours: number;
}

export interface PerformanceDashboardResponse {
  range: PerformanceRange;
  health_profile: HealthProfile;
  today_log: DailyHealthLog;
  readiness_score: number;
  readiness_label: string;
  readiness_advice: string;
  hr_zones: HeartRateZone[];
  summary: PerformanceSummary;
  series: ActivitySeriesPoint[];
  sport_breakdown: SportBreakdownItem[];
  consistency_heatmap: ConsistencyDay[];
  recent_workouts: Workout[];
  tabata_presets: TabataPreset[];
}

/* -------------------------------------------------------------------------- */
/* Step 2: Sensor-Gated Telemetry, Doctors, Injury Dispatch & Gear Store     */
/* -------------------------------------------------------------------------- */

export interface SensorPermissionsSnapshot {
  granted: boolean;
  location: boolean;
  motion: boolean;
  heart_rate: boolean;
  activity: boolean;
}

export interface VitalSample {
  timestamp_sec: number;
  hr: number;
  spo2: number;
  g_force: number;
  cadence?: number;
  speed_kmh?: number;
  lat?: number;
  lng?: number;
}

export interface TelemetrySession {
  id: number;
  user_id: number;
  client_local_id: string;
  workout_id?: number | null;
  training_mode: TrainingModeId | string;
  sport: string;
  title: string;
  started_at: string;
  ended_at: string;
  duration_sec: number;
  sensor_permissions: SensorPermissionsSnapshot;
  avg_hr: number;
  max_hr: number;
  est_spo2: number;
  peak_g_force: number;
  avg_cadence: number;
  steps_count: number;
  distance_km: number;
  calories_kcal: number;
  strain_score: number;
  anomaly_detected: boolean;
  anomaly_summary: string;
  vital_samples: VitalSample[];
  summary_metrics: Record<string, unknown>;
  device_source: string;
  created_at?: string;
}

export interface SyncTelemetrySessionInput {
  client_local_id: string;
  workout_id?: number | null;
  training_mode: TrainingModeId | string;
  sport: string;
  title: string;
  started_at: string;
  ended_at: string;
  duration_sec: number;
  sensor_permissions: SensorPermissionsSnapshot;
  avg_hr: number;
  max_hr: number;
  est_spo2: number;
  peak_g_force: number;
  avg_cadence: number;
  steps_count: number;
  distance_km: number;
  calories_kcal: number;
  strain_score: number;
  anomaly_detected: boolean;
  anomaly_summary: string;
  vital_samples: VitalSample[];
  summary_metrics: Record<string, unknown>;
  device_source: string;
  create_workout?: boolean;
  rpe?: number;
  notes?: string;
}

export interface SyncTelemetryRequest {
  sessions: SyncTelemetrySessionInput[];
}

export interface SyncTelemetryResponse {
  synced_count: number;
  sessions: TelemetrySession[];
  message: string;
}

export interface TelemetryListResponse {
  sessions: TelemetrySession[];
  total: number;
}

export interface DoctorsListResponse {
  doctors: DoctorProfile[];
  total: number;
}

export interface RegisterDoctorRequest {
  full_name?: string;
  medical_council_code: string;
  specialty: string;
  clinic_name: string;
  city: string;
  bio: string;
  supported_sports: string[];
  years_experience: number;
  consultation_fee_toman: number;
  accepts_emergency?: boolean;
  avatar_url?: string;
}

export interface RegisterDoctorResponse {
  user: User;
  doctor_profile: DoctorProfile;
  message: string;
}

export interface WorkoutGearItem {
  id: number;
  slug: string;
  name: string;
  brand: string;
  category: string;
  sport: string;
  training_modes: string[];
  injury_tags: string[];
  price_toman: number;
  original_price_toman: number;
  price_label: string;
  rating: number;
  stock_count: number;
  badge_label: string;
  why_needed: string;
  features: string[];
  image_url: string;
}

export interface GearListResponse {
  items: WorkoutGearItem[];
  total: number;
}

export interface GearOrderItem {
  gear_id: number;
  quantity: number;
  name?: string;
  unit_price_toman?: number;
  subtotal_toman?: number;
  price_label?: string;
  image_url?: string;
}

export interface CreateGearOrderRequest {
  training_mode?: string;
  city: string;
  shipping_address: string;
  notes?: string;
  items: Array<{ gear_id: number; quantity: number }>;
}

export interface GearOrder {
  id: number;
  user_id: number;
  training_mode: string;
  total_toman: number;
  total_label: string;
  city: string;
  shipping_address: string;
  notes: string;
  status: string;
  items: GearOrderItem[];
  created_at?: string;
}

export interface CreateGearOrderResponse {
  order: GearOrder;
  message: string;
}

export interface GearOrdersResponse {
  orders: GearOrder[];
  total: number;
}

export type InjurySeverity = "mild" | "moderate" | "severe";
export type InjuryTriggerType = "manual" | "sensor_impact" | "hr_anomaly";
export type InjuryCaseStatus =
  | "pending_review"
  | "in_rehab"
  | "urgent_visit"
  | "resolved";

export interface InjuryReport {
  id: number;
  athlete_user_id: number;
  athlete_name?: string;
  athlete_email?: string;
  athlete_city?: string;
  doctor_user_id: number;
  doctor_name?: string;
  doctor_specialty?: string;
  clinic_name?: string;
  telemetry_session_id?: number | null;
  client_local_id?: string;
  training_mode: TrainingModeId | string;
  sport: string;
  injured_area: string;
  severity: InjurySeverity | string;
  pain_level: number;
  trigger_type: InjuryTriggerType | string;
  description: string;
  peak_g_force: number;
  hr_at_incident: number;
  gps_lat: number;
  gps_lng: number;
  attached_telemetry: Record<string, unknown>;
  attached_health_snapshot: Record<string, unknown>;
  status: InjuryCaseStatus | string;
  doctor_diagnosis: string;
  doctor_rehab_plan: string;
  rest_days: number;
  safe_max_hr: number;
  safe_max_g_force: number;
  recommended_gear_ids: number[];
  recommended_gear?: WorkoutGearItem[];
  responded_at?: string;
  created_at?: string;
}

export interface CreateInjuryReportRequest {
  doctor_user_id: number;
  telemetry_session_id?: number | null;
  client_local_id?: string;
  training_mode: TrainingModeId | string;
  sport: string;
  injured_area: string;
  severity: InjurySeverity | string;
  pain_level: number;
  trigger_type?: InjuryTriggerType | string;
  description: string;
  peak_g_force?: number;
  hr_at_incident?: number;
  gps_lat?: number;
  gps_lng?: number;
  attached_telemetry?: Record<string, unknown>;
  attached_health_snapshot?: Record<string, unknown>;
}

export interface CreateInjuryReportResponse {
  injury_report: InjuryReport;
  recommended_gear: WorkoutGearItem[];
  message: string;
}

export interface InjuryListResponse {
  injuries: InjuryReport[];
  total: number;
}

export interface DoctorCasesResponse {
  cases: InjuryReport[];
  total: number;
  is_doctor: boolean;
}

export interface DoctorCaseRespondRequest {
  status: InjuryCaseStatus | string;
  doctor_diagnosis: string;
  doctor_rehab_plan: string;
  rest_days: number;
  safe_max_hr: number;
  safe_max_g_force: number;
  recommended_gear_ids: number[];
}

export interface DoctorCaseRespondResponse {
  case: InjuryReport;
  message: string;
}

export type LocalSyncStatus = "pending_sync" | "synced";

export interface LocalTelemetrySession extends SyncTelemetrySessionInput {
  sync_status: LocalSyncStatus;
  server_id?: number;
  saved_at: string;
}

export interface LocalInjuryReport extends CreateInjuryReportRequest {
  local_id: string;
  sync_status: LocalSyncStatus;
  server_id?: number;
  created_at: string;
}

export interface CartItem {
  gear: WorkoutGearItem;
  quantity: number;
}
