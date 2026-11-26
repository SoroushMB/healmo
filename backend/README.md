# Healmo (هیلمو) Backend

سرویس بک‌اند پلتفرم ورزشی و سلامت **هیلمو (Healmo)** نوشته‌شده با **Go** (`net/http` استاندارد) و **SQLite** (`modernc.org/sqlite`).

## ساختار پروژه

```text
backend/
├── cmd/server/main.go               # نقطه ورود سرور HTTP و graceful shutdown
├── internal/
│   ├── db/
│   │   ├── schema.sql               # ساختار جدول‌های SQLite + ایندکس‌ها
│   │   ├── seed.sql                 # داده‌های اولیه فارسی (idempotent)
│   │   └── sqlite.go                # اتصال WAL، مهاجرت ایمن و اجرای embed شده schema/seed
│   ├── mailer/
│   │   ├── mailer.go                # سرویس ارسال ایمیل SMTP و قالب HTML راست‌چین فارسی
│   │   └── mailer_test.go           # تست‌های قالب ایمیل و حالت SMTP/Preview
│   ├── models/models.go             # مدل‌ها و ساختارهای Request/Response JSON
│   ├── repository/
│   │   ├── repository.go            # کوئری‌های پارامتری و تفکیک‌شده بر اساس کاربر
│   │   └── auth_offers.go           # احراز هویت OTP، نظرسنجی و موتور پیشنهادهای شخصی‌سازی‌شده
│   └── handlers/
│       ├── handlers.go              # هندلرهای REST، میدل‌ور احراز هویت و CORS
│       └── handlers_test.go         # تست‌های واحد با httptest و SQLite
├── data/healmo.db                   # دیتابیس SQLite آماده با داده‌های اولیه
├── .env.example
├── Dockerfile
└── Makefile
```

## متغیرهای محیطی

| متغیر | مقدار پیش‌فرض | توضیح |
|---|---|---|
| `PORT` | `8080` | پورت سرویس HTTP |
| `DB_PATH` | `./data/healmo.db` | مسیر فایل دیتابیس SQLite |
| `CORS_ORIGINS` | `http://localhost:3000,http://127.0.0.1:3000` | مبداهای مجاز CORS |
| `SMTP_HOST` | خالی (حالت پیش‌نمایش محلی) | نشانی سرور SMTP برای ارسال واقعی ایمیل کد تایید |
| `SMTP_PORT` | `587` | پورت سرور SMTP |
| `SMTP_USER` | خالی | نام کاربری SMTP |
| `SMTP_PASS` | خالی | گذرواژه SMTP |
| `SMTP_FROM` | `no-reply@healmo.ir` | نشانی فرستنده ایمیل |

## اجرا و تست

```bash
# دریافت وابستگی‌ها و اجرای سرور
go mod tidy
go run ./cmd/server

# اجرای تست‌های واحد
go test -v ./...

# ساخت باینری سرور
go build -o bin/healmo-server ./cmd/server

# مقداردهی و بررسی دستی دیتابیس با sqlite3
make db-init
make db-verify
```

## فهرست Endpointها

### عمومی (بدون نیاز به نشست)
- `GET /api/health` — وضعیت سلامت سرویس
- `POST /api/auth/request-otp` — ارسال یا پیش‌نمایش کد تایید ۴ رقمی به ایمیل
- `POST /api/auth/verify-otp` — تایید کد (با پشتیبانی ارقام فارسی/عربی/لاتین)، ایجاد کاربر جدید در صورت نیاز و صدور توکن و کوکی نشست
- `POST /api/auth/logout` — ابطال توکن و پاک‌سازی کوکی نشست

### نیازمند احراز هویت (`Authorization: Bearer <token>` یا کوکی `healmo_session`)
- `GET /api/auth/me` — اطلاعات کاربر احراز هویت‌شده و وضعیت نیاز به نظرسنجی
- `POST /api/auth/survey` — ثبت نظرسنجی ورزشی پس از ورود و فعال‌سازی پیشنهادهای ویژه
- `GET /api/offers` — پیشنهادهای ورزشی شخصی‌سازی‌شده بر اساس علایق، شهر، زمان و هدف کاربر
- `GET /api/home?city=...` — خلاصه پروفایل، شهر فعال، تعداد اعلان‌های خوانده‌نشده، فعالیت‌های ویژه، آمار سریع و ۴ پیشنهاد برتر
- `GET /api/activities?q=...&sport=...&city=...` — فهرست فعالیت‌ها با جست‌وجو و فیلتر
- `POST /api/activities` — ثبت فعالیت جدید + ایجاد اعلان
- `POST /api/activities/{id}/join` — عضویت یا لغو عضویت در فعالیت + به‌روزرسانی آمار و اعلان
- `GET /api/venues?q=...&city=...&sport=...&featured=...&sort=...` — فهرست مجموعه‌های ورزشی با مرتب‌سازی (`distance`, `rating`, `price_asc`, `price_desc`)
- `GET /api/venues/{id}` — جزئیات مجموعه و بازه‌های زمانی
- `POST /api/bookings` — ثبت رزرو سانس مجموعه ورزشی + جلوگیری از تداخل + ایجاد اعلان
- `GET /api/clubs` — فهرست باشگاه‌ها با وضعیت عضویت کاربر
- `POST /api/clubs/{id}/join` — عضویت یا خروج از باشگاه
- `GET /api/standings` — جدول رده‌بندی ورزشکاران
- `GET /api/notifications` — فهرست اعلان‌های کاربر و تعداد خوانده‌نشده
- `PATCH /api/notifications/{id}/read` — خوانده‌شدن یک اعلان
- `POST /api/notifications/read-all` — خوانده‌شدن همه اعلان‌های کاربر
- `GET /api/profile` — پروفایل کاربر، آمار فصل، نظرسنجی و نشان‌ها
- `PATCH /api/profile` — ویرایش نام، شهر و معرفی
- `GET /api/badges` — فهرست همه نشان‌ها همراه با وضعیت کسب کاربر
