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
