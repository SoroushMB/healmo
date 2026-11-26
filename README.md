# healmo

**Healmo (هیلمو)** is a Persian-first (RTL) sports, wellness, and venue-booking platform across **Go + SQLite**, **Next.js (Web)**, and **Native Android (Jetpack Compose + Rust JNI)**.

Cloned and adapted from [`assets/base idea/Layout.png`](assets/base%20idea/Layout.png), the product features full Persian RTL layout, **Peyda** typography across 9 font weights, **Light Mode default** with an instant **Dark Mode toggle**, a forced single-page **4-digit Email OTP** onboarding gate with an **RTL Persian HTML email template**, and a post-OTP sports survey driving personalized offers.

---

## Key Features

- **Design System & Typography**: Adapted from [`assets/base idea/Layout.png`](assets/base%20idea/Layout.png) with [`Full-Logo.png`](assets/base%20idea/Full-Logo.png) and [`Small-Logo.png`](assets/base%20idea/Small-Logo.png), Cobalt (`#0066FF`) & Neon Lime (`#C7F636`) accents, **Light Mode default** (`#F6F8FB` / `#FFFFFF`), and persistent **Dark Mode toggle**.
- **Persian RTL & Peyda Font**: Full `dir="rtl"` (`fa`) layout backed by local **Peyda** font files (`Thin` 100 to `Black` 900) in both Web (`WOFF2`) and Android (`TTF`), with Persian digit (`۰-۹`) and Toman currency formatting.
- **Forced Single-Page 4-Digit Email OTP**: Unauthenticated visitors are gated to the unified auth screen (`/auth` on Web, `AuthAndSurveyScreen` on Android):
  - Enter email -> `POST /api/auth/request-otp`
  - Enter 4-digit verification code (supports Persian `۰-۹`, Arabic `٠-٩`, and Latin `0-9` digits) -> `POST /api/auth/verify-otp`
  - Includes a responsive **RTL Persian HTML email template** in [`backend/internal/mailer/mailer.go`](backend/internal/mailer/mailer.go) supporting live SMTP delivery or automatic local **Preview Mode** (returning the rendered HTML email preview when `SMTP_HOST` is unset).
- **Post-OTP Sports Survey & Customized Offers**: Newly verified users complete a quick sports onboarding survey (`POST /api/auth/survey`: display name, city, favorite sports, goal, preferred time, skill level, and weekly frequency) to unlock scored recommendations (`GET /api/offers` and `GET /api/home`).
- **End-to-End Platform Flows**: Home feed (`خانه`), Explore & Venue Booking (`کاوش و رزرو`), Player Standings (`رده‌بندی`), Clubs (`باشگاه‌ها`), Notifications (`اعلان‌ها`), Profile & Badges (`پروفایل`), Host Activity modal, and City Picker.

---

## Architecture

```text
Healmo/
├── assets/                   # Reference layout, brand logos, and Peyda WOFF2 fonts
├── backend/                  # Go 1.22+ REST API + pure-Go SQLite (modernc.org/sqlite)
│   ├── cmd/server/           # HTTP server entrypoint & graceful shutdown
│   ├── internal/db/          # Embedded schema.sql, idempotent seed.sql, WAL auto-init
│   ├── internal/mailer/      # RTL Persian HTML OTP email template & SMTP/Preview delivery
│   ├── internal/repository/  # Parameterized SQL queries, OTP auth, survey & offer scoring
│   └── internal/handlers/    # Go 1.22 net/http handlers, Bearer/cookie auth & CORS
├── frontend/                 # Next.js 15 App Router + React 19 + Tailwind CSS (Bun)
│   ├── app/                  # /auth, /, /explore, /standings, /clubs, /notifications, /profile
│   ├── components/           # AppShell (Desktop sidebar + Mobile BottomNav), AuthExperience, sheets
│   └── lib/                  # API client, offline preview fallback, Persian helpers & types
└── android/                  # Native Android Jetpack Compose + Material 3 + Rust JNI
    ├── app/                  # Kotlin UI, ViewModel, OkHttp API client, Peyda fonts & drawables
    └── rust-core/            # Rust crate `healmo_core` (JNI digits, Toman, OTP, email, offer scoring)
```

---

## Run Guide

### 1. Backend (`backend/` — Go 1.22+ + SQLite)

The backend uses standard library `net/http` and `modernc.org/sqlite`. **`go run ./cmd/server` automatically creates `backend/data/healmo.db`, enables WAL mode, applies the embedded schema/migrations, and seeds initial Persian data on startup** (so `backend/data/*.db*` is intentionally gitignored).

```bash
cd backend

# Optional: inspect or copy environment variables (runs in local Email Preview Mode by default)
cp .env.example .env

# Download dependencies and start the API server on :8080 (auto-initializes SQLite)
go mod tidy
go run ./cmd/server
```

Run backend unit tests or build a binary:

```bash
cd backend
go test -v ./...
# or: make test
# or: make build   # outputs backend/bin/healmo-server
```

Key environment variables (see [`backend/.env.example`](backend/.env.example)):

| Variable | Default | Description |
|---|---|---|
| `PORT` | `8080` | HTTP listen port |
| `DB_PATH` | `./data/healmo.db` | SQLite database path (auto-created & seeded on boot) |
| `CORS_ORIGINS` | `http://localhost:3000,http://127.0.0.1:3000` | Allowed CORS origins |
| `SMTP_HOST` | *(empty — Preview Mode)* | SMTP server host for sending live OTP emails |
| `SMTP_PORT` | `587` | SMTP server port |
| `SMTP_USER` / `SMTP_PASS` | *(empty)* | SMTP credentials |
| `SMTP_FROM` | `no-reply@healmo.ir` | Sender address |

---

### 2. Frontend (`frontend/` — Next.js App Router + Bun)

Responsive across **Desktop** (persistent right-hand RTL sidebar + top bar) and **Mobile** (floating bottom navigation bar). [`frontend/next.config.mjs`](frontend/next.config.mjs) automatically proxies `/api/:path*` to `BACKEND_INTERNAL_URL` (default `http://127.0.0.1:8080`).

```bash
cd frontend

# Install dependencies with Bun
bun install

# Start the development server on http://localhost:3000
bun run dev
```

Verification & production commands:

```bash
cd frontend
bun run typecheck
bun run lint
bun run build
```

> If the Go backend is not running, the frontend gracefully falls back to a local interactive preview store (`frontend/lib/fallback-data.ts`).

---

### 3. Android (`android/` — Jetpack Compose + Rust JNI `healmo_core`)

Native Android app (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`) built with Jetpack Compose, Material 3, OkHttp, and a Rust JNI core (`android/rust-core`, crate `healmo_core`). Prebuilt `libhealmo_core.so` binaries for `arm64-v8a` and `x86_64` are bundled in `android/app/src/main/jniLibs/`, and the app has been **tested on Pixel 7**.

Make sure `android/local.properties` points to your local Android SDK (`sdk.dir=...`). To connect a USB-attached **Pixel 7** or Android Emulator to your local Go backend (`http://127.0.0.1:8080`):

```bash
# Forward device/emulator port 8080 to the host Go backend
adb reverse tcp:8080 tcp:8080

cd android
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew installDebug
```

Optional — run Rust JNI unit tests (`healmo_core`):

```bash
cd android/rust-core
cargo test
```

> When the local backend is unreachable, the Android app falls back cleanly to `OfflinePreviewStore` while keeping full RTL UI, Peyda typography, Light/Dark theme switching, and Rust JNI formatting active.

---

## Contributor

- **travis-garcon** (`myformsbox@gmail.com`)
