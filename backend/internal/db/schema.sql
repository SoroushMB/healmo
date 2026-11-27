-- Healmo (هیلمو) SQLite Schema
PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY,
    email TEXT UNIQUE,
    full_name TEXT NOT NULL,
    city TEXT NOT NULL,
    bio TEXT NOT NULL DEFAULT '',
    avatar_url TEXT NOT NULL DEFAULT '/images/avatar-user.jpg',
    banner_url TEXT NOT NULL DEFAULT '/images/profile-skyline.svg',
    role TEXT NOT NULL DEFAULT 'athlete' CHECK (role IN ('athlete', 'doctor')),
    onboarding_completed INTEGER NOT NULL DEFAULT 0 CHECK (onboarding_completed IN (0, 1)),
    preferred_sports_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(preferred_sports_json)),
    goal TEXT NOT NULL DEFAULT '',
    preferred_time TEXT NOT NULL DEFAULT '',
    level_label TEXT NOT NULL DEFAULT '',
    weekly_frequency INTEGER NOT NULL DEFAULT 2 CHECK (weekly_frequency >= 0),
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS otp_codes (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    email TEXT NOT NULL,
    code_hash TEXT NOT NULL,
    expires_at TEXT NOT NULL,
    used INTEGER NOT NULL DEFAULT 0 CHECK (used IN (0, 1)),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS sessions (
    token TEXT PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    expires_at TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS email_outbox (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    recipient_email TEXT NOT NULL,
    subject TEXT NOT NULL,
    html_body TEXT NOT NULL,
    otp_preview TEXT NOT NULL DEFAULT '',
    delivery_mode TEXT NOT NULL DEFAULT 'preview',
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS user_stats (
    user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    matches_played INTEGER NOT NULL DEFAULT 0 CHECK (matches_played >= 0),
    hours_on_court INTEGER NOT NULL DEFAULT 0 CHECK (hours_on_court >= 0),
    on_time_rate INTEGER NOT NULL DEFAULT 100 CHECK (on_time_rate >= 0 AND on_time_rate <= 100),
    no_show_rate INTEGER NOT NULL DEFAULT 0 CHECK (no_show_rate >= 0 AND no_show_rate <= 100),
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS badges (
    id INTEGER PRIMARY KEY,
    slug TEXT NOT NULL UNIQUE,
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    icon_name TEXT NOT NULL,
    color_hex TEXT NOT NULL,
    requirement TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS user_badges (
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    badge_id INTEGER NOT NULL REFERENCES badges(id) ON DELETE CASCADE,
    earned_at TEXT NOT NULL DEFAULT (datetime('now')),
    PRIMARY KEY (user_id, badge_id)
);

CREATE TABLE IF NOT EXISTS activities (
    id INTEGER PRIMARY KEY,
    title TEXT NOT NULL,
    sport TEXT NOT NULL,
    date_label TEXT NOT NULL,
    time_label TEXT NOT NULL,
    venue_name TEXT NOT NULL,
    city TEXT NOT NULL,
    price_toman INTEGER NOT NULL DEFAULT 0 CHECK (price_toman >= 0),
    price_label TEXT NOT NULL,
    participants_count INTEGER NOT NULL DEFAULT 1 CHECK (participants_count >= 0),
    max_participants INTEGER NOT NULL CHECK (max_participants >= 1),
    level_label TEXT NOT NULL DEFAULT 'همه سطوح',
    host_user_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    host_name TEXT NOT NULL DEFAULT '',
    image_url TEXT NOT NULL DEFAULT '/images/activity-padel.svg',
    description TEXT NOT NULL DEFAULT '',
    is_featured INTEGER NOT NULL DEFAULT 0 CHECK (is_featured IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS activity_participants (
    activity_id INTEGER NOT NULL REFERENCES activities(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    joined_at TEXT NOT NULL DEFAULT (datetime('now')),
    PRIMARY KEY (activity_id, user_id)
);

CREATE TABLE IF NOT EXISTS venues (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    city TEXT NOT NULL,
    neighborhood TEXT NOT NULL,
    address TEXT NOT NULL,
    distance_km REAL NOT NULL DEFAULT 0 CHECK (distance_km >= 0),
    distance_label TEXT NOT NULL,
    rating REAL NOT NULL DEFAULT 4.5 CHECK (rating >= 0 AND rating <= 5),
    reviews_count INTEGER NOT NULL DEFAULT 0 CHECK (reviews_count >= 0),
    price_from_toman INTEGER NOT NULL DEFAULT 0 CHECK (price_from_toman >= 0),
    price_label TEXT NOT NULL,
    sports_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(sports_json)),
    facilities_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(facilities_json)),
    available_slots_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(available_slots_json)),
    image_url TEXT NOT NULL DEFAULT '/images/venue-center.jpg',
    is_featured INTEGER NOT NULL DEFAULT 0 CHECK (is_featured IN (0, 1)),
    open_hours TEXT NOT NULL DEFAULT '',
    description TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS bookings (
    id INTEGER PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    venue_id INTEGER NOT NULL REFERENCES venues(id) ON DELETE CASCADE,
    slot_label TEXT NOT NULL,
    booking_date TEXT NOT NULL,
    price_toman INTEGER NOT NULL DEFAULT 0 CHECK (price_toman >= 0),
    status TEXT NOT NULL DEFAULT 'confirmed' CHECK (status IN ('confirmed', 'cancelled')),
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS clubs (
    id INTEGER PRIMARY KEY,
    name TEXT NOT NULL,
    sport TEXT NOT NULL,
    city TEXT NOT NULL,
    description TEXT NOT NULL DEFAULT '',
    members_count INTEGER NOT NULL DEFAULT 0 CHECK (members_count >= 0),
    schedule_label TEXT NOT NULL DEFAULT '',
    level_label TEXT NOT NULL DEFAULT 'همه سطوح',
    image_url TEXT NOT NULL DEFAULT '/images/venue-center.jpg',
    is_joined INTEGER NOT NULL DEFAULT 0 CHECK (is_joined IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS club_members (
    club_id INTEGER NOT NULL REFERENCES clubs(id) ON DELETE CASCADE,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    joined_at TEXT NOT NULL DEFAULT (datetime('now')),
    PRIMARY KEY (club_id, user_id)
);

CREATE TABLE IF NOT EXISTS standings (
    id INTEGER PRIMARY KEY,
    rank INTEGER NOT NULL CHECK (rank >= 1),
    user_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    player_name TEXT NOT NULL,
    city TEXT NOT NULL,
    sport TEXT NOT NULL,
    matches_played INTEGER NOT NULL DEFAULT 0 CHECK (matches_played >= 0),
    wins INTEGER NOT NULL DEFAULT 0 CHECK (wins >= 0),
    points INTEGER NOT NULL DEFAULT 0 CHECK (points >= 0),
    win_rate INTEGER NOT NULL DEFAULT 0 CHECK (win_rate >= 0 AND win_rate <= 100),
    avatar_url TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS notifications (
    id INTEGER PRIMARY KEY,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    message TEXT NOT NULL,
    type TEXT NOT NULL DEFAULT 'system',
    time_label TEXT NOT NULL DEFAULT 'هم‌اکنون',
    is_read INTEGER NOT NULL DEFAULT 0 CHECK (is_read IN (0, 1)),
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS user_health_profiles (
    user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    age INTEGER NOT NULL DEFAULT 28,
    gender TEXT NOT NULL DEFAULT 'مرد',
    height_cm REAL NOT NULL DEFAULT 178,
    weight_kg REAL NOT NULL DEFAULT 74.5,
    target_weight_kg REAL NOT NULL DEFAULT 72.0,
    resting_hr INTEGER NOT NULL DEFAULT 62,
    max_hr INTEGER NOT NULL DEFAULT 188,
    vo2max_est REAL NOT NULL DEFAULT 46.5,
    injuries_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(injuries_json)),
    weekly_distance_goal_km REAL NOT NULL DEFAULT 25.0,
    weekly_active_minutes_goal INTEGER NOT NULL DEFAULT 240,
    daily_steps_goal INTEGER NOT NULL DEFAULT 10000,
    daily_water_goal_ml INTEGER NOT NULL DEFAULT 2500,
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS daily_health_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    log_date TEXT NOT NULL,
    date_label TEXT NOT NULL,
    weight_kg REAL NOT NULL DEFAULT 74.5,
    sleep_hours REAL NOT NULL DEFAULT 7.5,
    sleep_quality INTEGER NOT NULL DEFAULT 4 CHECK (sleep_quality BETWEEN 1 AND 5),
    water_ml INTEGER NOT NULL DEFAULT 2000,
    steps_count INTEGER NOT NULL DEFAULT 8000,
    mood_level INTEGER NOT NULL DEFAULT 4 CHECK (mood_level BETWEEN 1 AND 5),
    soreness_level INTEGER NOT NULL DEFAULT 2 CHECK (soreness_level BETWEEN 1 AND 5),
    stress_level INTEGER NOT NULL DEFAULT 2 CHECK (stress_level BETWEEN 1 AND 5),
    resting_hr INTEGER NOT NULL DEFAULT 62,
    readiness_score INTEGER NOT NULL DEFAULT 82 CHECK (readiness_score BETWEEN 0 AND 100),
    notes TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE(user_id, log_date)
);

CREATE TABLE IF NOT EXISTS workout_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    workout_type TEXT NOT NULL DEFAULT 'gps_endurance',
    training_mode TEXT NOT NULL DEFAULT 'endurance_gps',
    telemetry_session_id INTEGER,
    title TEXT NOT NULL,
    sport TEXT NOT NULL,
    date_label TEXT NOT NULL,
    recorded_at TEXT NOT NULL DEFAULT (datetime('now')),
    duration_sec INTEGER NOT NULL CHECK (duration_sec > 0),
    distance_km REAL NOT NULL DEFAULT 0,
    elevation_gain_m INTEGER NOT NULL DEFAULT 0,
    calories_kcal INTEGER NOT NULL DEFAULT 0,
    avg_pace_sec_per_km INTEGER NOT NULL DEFAULT 0,
    avg_hr INTEGER NOT NULL DEFAULT 0,
    max_hr INTEGER NOT NULL DEFAULT 0,
    cadence INTEGER NOT NULL DEFAULT 0,
    rpe INTEGER NOT NULL DEFAULT 6 CHECK (rpe BETWEEN 1 AND 10),
    feeling_label TEXT NOT NULL DEFAULT 'پرقدرت',
    gear_name TEXT NOT NULL DEFAULT '',
    segment_name TEXT NOT NULL DEFAULT '',
    tabata_config_json TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(tabata_config_json)),
    hr_zones_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(hr_zones_json)),
    splits_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(splits_json)),
    route_points_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(route_points_json)),
    kudos_count INTEGER NOT NULL DEFAULT 0,
    kudos_given INTEGER NOT NULL DEFAULT 0 CHECK (kudos_given IN (0, 1)),
    notes TEXT NOT NULL DEFAULT ''
);

CREATE TABLE IF NOT EXISTS tabata_presets (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER REFERENCES users(id) ON DELETE CASCADE,
    title TEXT NOT NULL,
    subtitle TEXT NOT NULL DEFAULT '',
    sport_focus TEXT NOT NULL DEFAULT 'HIIT',
    prepare_sec INTEGER NOT NULL DEFAULT 10,
    work_sec INTEGER NOT NULL DEFAULT 20,
    rest_sec INTEGER NOT NULL DEFAULT 10,
    rounds INTEGER NOT NULL DEFAULT 8,
    cycles INTEGER NOT NULL DEFAULT 3,
    cycle_rest_sec INTEGER NOT NULL DEFAULT 60,
    exercises_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(exercises_json)),
    estimated_kcal INTEGER NOT NULL DEFAULT 180,
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS doctor_profiles (
    user_id INTEGER PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    medical_council_code TEXT NOT NULL,
    specialty TEXT NOT NULL,
    clinic_name TEXT NOT NULL,
    city TEXT NOT NULL,
    bio TEXT NOT NULL DEFAULT '',
    supported_sports_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(supported_sports_json)),
    years_experience INTEGER NOT NULL DEFAULT 5,
    consultation_fee_toman INTEGER NOT NULL DEFAULT 450000,
    rating REAL NOT NULL DEFAULT 4.9,
    is_verified INTEGER NOT NULL DEFAULT 1 CHECK (is_verified IN (0, 1)),
    accepts_emergency INTEGER NOT NULL DEFAULT 1 CHECK (accepts_emergency IN (0, 1)),
    avatar_url TEXT NOT NULL DEFAULT '/images/avatar-user.jpg',
    updated_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS training_telemetry_sessions (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    client_local_id TEXT NOT NULL,
    workout_id INTEGER REFERENCES workout_logs(id) ON DELETE SET NULL,
    training_mode TEXT NOT NULL,
    sport TEXT NOT NULL,
    title TEXT NOT NULL,
    started_at TEXT NOT NULL,
    ended_at TEXT NOT NULL,
    duration_sec INTEGER NOT NULL CHECK (duration_sec > 0),
    sensor_permissions_json TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(sensor_permissions_json)),
    avg_hr INTEGER NOT NULL DEFAULT 0,
    max_hr INTEGER NOT NULL DEFAULT 0,
    est_spo2 REAL NOT NULL DEFAULT 98.0,
    peak_g_force REAL NOT NULL DEFAULT 1.0,
    avg_cadence INTEGER NOT NULL DEFAULT 0,
    steps_count INTEGER NOT NULL DEFAULT 0,
    distance_km REAL NOT NULL DEFAULT 0,
    calories_kcal INTEGER NOT NULL DEFAULT 0,
    strain_score INTEGER NOT NULL DEFAULT 0,
    anomaly_detected INTEGER NOT NULL DEFAULT 0 CHECK (anomaly_detected IN (0, 1)),
    anomaly_summary TEXT NOT NULL DEFAULT '',
    vital_samples_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(vital_samples_json)),
    summary_metrics_json TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(summary_metrics_json)),
    device_source TEXT NOT NULL DEFAULT 'phone_sensors',
    created_at TEXT NOT NULL DEFAULT (datetime('now')),
    UNIQUE(user_id, client_local_id)
);

CREATE TABLE IF NOT EXISTS injury_reports (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    athlete_user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    doctor_user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    telemetry_session_id INTEGER REFERENCES training_telemetry_sessions(id) ON DELETE SET NULL,
    client_local_id TEXT NOT NULL DEFAULT '',
    training_mode TEXT NOT NULL,
    sport TEXT NOT NULL,
    injured_area TEXT NOT NULL,
    severity TEXT NOT NULL CHECK (severity IN ('mild', 'moderate', 'severe')),
    pain_level INTEGER NOT NULL CHECK (pain_level BETWEEN 1 AND 10),
    trigger_type TEXT NOT NULL DEFAULT 'manual' CHECK (trigger_type IN ('manual', 'sensor_impact', 'hr_anomaly')),
    description TEXT NOT NULL DEFAULT '',
    peak_g_force REAL NOT NULL DEFAULT 1.0,
    hr_at_incident INTEGER NOT NULL DEFAULT 0,
    gps_lat REAL NOT NULL DEFAULT 0,
    gps_lng REAL NOT NULL DEFAULT 0,
    attached_telemetry_json TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(attached_telemetry_json)),
    attached_health_snapshot_json TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(attached_health_snapshot_json)),
    status TEXT NOT NULL DEFAULT 'pending_review' CHECK (status IN ('pending_review', 'in_rehab', 'urgent_visit', 'resolved')),
    doctor_diagnosis TEXT NOT NULL DEFAULT '',
    doctor_rehab_plan TEXT NOT NULL DEFAULT '',
    rest_days INTEGER NOT NULL DEFAULT 0,
    safe_max_hr INTEGER NOT NULL DEFAULT 135,
    safe_max_g_force REAL NOT NULL DEFAULT 1.8,
    recommended_gear_ids_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(recommended_gear_ids_json)),
    responded_at TEXT NOT NULL DEFAULT '',
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE TABLE IF NOT EXISTS workout_gear_items (
    id INTEGER PRIMARY KEY,
    slug TEXT NOT NULL UNIQUE,
    name TEXT NOT NULL,
    brand TEXT NOT NULL,
    category TEXT NOT NULL,
    sport TEXT NOT NULL,
    training_modes_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(training_modes_json)),
    injury_tags_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(injury_tags_json)),
    price_toman INTEGER NOT NULL CHECK (price_toman >= 0),
    original_price_toman INTEGER NOT NULL DEFAULT 0,
    price_label TEXT NOT NULL,
    rating REAL NOT NULL DEFAULT 4.8,
    stock_count INTEGER NOT NULL DEFAULT 20,
    badge_label TEXT NOT NULL DEFAULT '',
    why_needed TEXT NOT NULL DEFAULT '',
    features_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(features_json)),
    image_url TEXT NOT NULL DEFAULT '/images/activity-padel.svg'
);

CREATE TABLE IF NOT EXISTS gear_orders (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    training_mode TEXT NOT NULL DEFAULT '',
    total_toman INTEGER NOT NULL CHECK (total_toman >= 0),
    total_label TEXT NOT NULL,
    city TEXT NOT NULL,
    shipping_address TEXT NOT NULL,
    notes TEXT NOT NULL DEFAULT '',
    status TEXT NOT NULL DEFAULT 'confirmed',
    items_json TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(items_json)),
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_email
    ON users (email)
    WHERE email IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_otp_codes_email_active
    ON otp_codes (email, used, id DESC);

CREATE INDEX IF NOT EXISTS idx_sessions_user_id
    ON sessions (user_id);

CREATE INDEX IF NOT EXISTS idx_email_outbox_recipient
    ON email_outbox (recipient_email, id DESC);

CREATE UNIQUE INDEX IF NOT EXISTS idx_bookings_unique_active_slot
    ON bookings (venue_id, booking_date, slot_label)
    WHERE status = 'confirmed';

CREATE INDEX IF NOT EXISTS idx_activities_city_sport
    ON activities (city, sport, is_featured);

CREATE INDEX IF NOT EXISTS idx_venues_city_featured
    ON venues (city, is_featured, distance_km);

CREATE INDEX IF NOT EXISTS idx_notifications_user_read
    ON notifications (user_id, is_read, id DESC);

CREATE INDEX IF NOT EXISTS idx_standings_rank
    ON standings (rank ASC, points DESC);

CREATE INDEX IF NOT EXISTS idx_daily_health_logs_user_date
    ON daily_health_logs (user_id, log_date DESC);

CREATE INDEX IF NOT EXISTS idx_workout_logs_user_recorded
    ON workout_logs (user_id, recorded_at DESC);

CREATE INDEX IF NOT EXISTS idx_tabata_presets_user
    ON tabata_presets (user_id, id ASC);

CREATE INDEX IF NOT EXISTS idx_doctor_profiles_city_emergency
    ON doctor_profiles (city, accepts_emergency);

CREATE INDEX IF NOT EXISTS idx_telemetry_sessions_user_created
    ON training_telemetry_sessions (user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_injury_reports_athlete_created
    ON injury_reports (athlete_user_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_injury_reports_doctor_status_created
    ON injury_reports (doctor_user_id, status, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_gear_orders_user_created
    ON gear_orders (user_id, created_at DESC);
