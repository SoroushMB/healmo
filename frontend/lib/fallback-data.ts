import { ApiError } from "./api";
import {
  calculateKarvonenZones,
  calculateReadiness,
  enrichHealthProfile,
} from "./biometrics";
import {
  buildConsistencyHeatmap,
  buildSeriesForRange,
  INITIAL_DAILY_SERIES_14D,
  INITIAL_HEALTH_PROFILE,
  INITIAL_TABATA_PRESETS,
  INITIAL_TODAY_LOG,
  INITIAL_WORKOUTS,
} from "./performance-seed";
import { formatToman, normalizePersianText, toEnglishDigits, toPersianDigits } from "./persian";
import type {
  ActivitiesResponse,
  Activity,
  ActivitySeriesPoint,
  AuthMeResponse,
  Badge,
  BadgesResponse,
  Booking,
  Club,
  ClubsResponse,
  CreateActivityRequest,
  CreateActivityResponse,
  CreateBookingRequest,
  CreateBookingResponse,
  CreateGearOrderRequest,
  CreateGearOrderResponse,
  CreateInjuryReportRequest,
  CreateInjuryReportResponse,
  CreateTabataPresetRequest,
  CreateTabataPresetResponse,
  CreateWorkoutRequest,
  CreateWorkoutResponse,
  CustomizedOffer,
  DailyHealthLog,
  DoctorCaseRespondRequest,
  DoctorCaseRespondResponse,
  DoctorCasesResponse,
  DoctorProfile,
  DoctorsListResponse,
  GearListResponse,
  GearOrder,
  GearOrderItem,
  GearOrdersResponse,
  HealthProfile,
  HomeResponse,
  InjuryListResponse,
  InjuryReport,
  JoinActivityResponse,
  JoinClubResponse,
  LogDailyHealthRequest,
  LogDailyHealthResponse,
  LogoutResponse,
  MarkAllReadResponse,
  MarkNotificationReadResponse,
  Notification,
  NotificationsResponse,
  OffersResponse,
  PerformanceDashboardResponse,
  PerformanceRange,
  ProfileResponse,
  RegisterDoctorRequest,
  RegisterDoctorResponse,
  RequestOtpRequest,
  RequestOtpResponse,
  SportBreakdownItem,
  Standing,
  StandingsResponse,
  SubmitSurveyRequest,
  SubmitSurveyResponse,
  SyncTelemetryRequest,
  SyncTelemetryResponse,
  TabataPreset,
  TelemetryListResponse,
  TelemetrySession,
  ToggleKudosResponse,
  UpdateHealthProfileRequest,
  UpdateHealthProfileResponse,
  UpdateProfileRequest,
  UpdateProfileResponse,
  User,
  UserStats,
  UserSurvey,
  Venue,
  VenueDetailResponse,
  VenuesResponse,
  VerifyOtpRequest,
  VerifyOtpResponse,
  Workout,
  WorkoutDetailResponse,
  WorkoutGearItem,
  WorkoutsResponse,
} from "./types";

const DEMO_SESSION_KEY = "healmo_demo_session_v1";

interface DemoSessionState {
  email: string;
  token: string;
  needsSurvey: boolean;
  survey: UserSurvey | null;
  userOverrides?: Partial<User>;
}

interface OfflineStore {
  user: User;
  stats: UserStats;
  badges: Badge[];
  activities: Activity[];
  venues: Venue[];
  bookings: Booking[];
  clubs: Club[];
  standings: Standing[];
  notifications: Notification[];
  healthProfile: HealthProfile;
  todayLog: DailyHealthLog;
  series14d: ActivitySeriesPoint[];
  workouts: Workout[];
  tabataPresets: TabataPreset[];
  doctors: DoctorProfile[];
  gearItems: WorkoutGearItem[];
  telemetrySessions: TelemetrySession[];
  injuryReports: InjuryReport[];
  gearOrders: GearOrder[];
  nextActivityId: number;
  nextBookingId: number;
  nextNotificationId: number;
  nextWorkoutId: number;
  nextTabataPresetId: number;
  nextTelemetryId: number;
  nextInjuryId: number;
  nextGearOrderId: number;
  pendingOtp: { email: string; code: string; expiresAt: number } | null;
  registeredEmails: Record<string, UserSurvey>;
}

function readDemoSession(): DemoSessionState | null {
  if (typeof window === "undefined") return null;
  try {
    const raw = window.localStorage.getItem(DEMO_SESSION_KEY);
    if (!raw) return null;
    return JSON.parse(raw) as DemoSessionState;
  } catch {
    return null;
  }
}

function writeDemoSession(session: DemoSessionState | null): void {
  if (typeof window === "undefined") return;
  try {
    if (!session) {
      window.localStorage.removeItem(DEMO_SESSION_KEY);
    } else {
      window.localStorage.setItem(DEMO_SESSION_KEY, JSON.stringify(session));
    }
  } catch {
    // Ignore storage access errors
  }
}

function buildEmailPreviewHtml(email: string, otpCode: string): string {
  const digitBoxes = otpCode
    .split("")
    .map(
      (d) =>
        `<span style="display:inline-block;width:44px;height:52px;line-height:52px;margin:0 4px;border-radius:12px;background:#FFFFFF;border:1px solid #CBD5E1;font-size:24px;font-weight:900;color:#0F172A;text-align:center;">${toPersianDigits(
          d
        )}</span>`
    )
    .join("");
  return `<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<style>
  body { margin: 0; padding: 24px; background: #F1F5F9; font-family: Tahoma, Arial, sans-serif; color: #0F172A; direction: rtl; }
  .card { max-width: 480px; margin: 0 auto; background: #FFFFFF; border-radius: 24px; border: 1px solid #E2E8F0; overflow: hidden; box-shadow: 0 12px 32px rgba(15, 23, 42, 0.08); }
  .top { background: linear-gradient(135deg, #0F172A 0%, #1E293B 100%); padding: 24px 28px; text-align: center; }
  .brand { display: inline-block; background: #FFFFFF; color: #0066FF; font-weight: 900; font-size: 18px; padding: 8px 18px; border-radius: 14px; }
  .subtitle { color: #CBD5E1; font-size: 12px; margin-top: 10px; }
  .body { padding: 28px; text-align: start; line-height: 1.8; }
  .title { font-size: 18px; font-weight: 700; margin: 0 0 8px 0; color: #0F172A; }
  .desc { font-size: 13px; color: #475569; margin: 0 0 20px 0; }
  .otp-box { background: #F8FAFC; border: 2px dashed #84CC16; border-radius: 18px; padding: 18px; text-align: center; margin-bottom: 20px; }
  .otp-label { font-size: 11px; color: #64748B; margin-bottom: 10px; }
  .otp-digits { direction: ltr; display: inline-block; }
  .pill { display: inline-block; background: #ECFCCB; color: #3F6212; font-size: 11px; font-weight: 700; padding: 4px 12px; border-radius: 999px; margin-top: 12px; }
  .footer { background: #F8FAFC; border-top: 1px solid #E2E8F0; padding: 16px 28px; font-size: 11px; color: #64748B; text-align: center; }
</style>
</head>
<body>
  <div class="card">
    <div class="top">
      <div class="brand">HEALMO • هیلمو</div>
      <div class="subtitle">پلتفرم ورزشی، رزرو زمین و باشگاه‌های تندرستی</div>
    </div>
    <div class="body">
      <h1 class="title">کد تایید ورود به حساب هیلمو</h1>
      <p class="desc">سلام! درخواست ورود با ایمیل <bdi dir="ltr"><strong>${email}</strong></bdi> ثبت شد. کد زیر را در صفحه ورود وارد کنید:</p>
      <div class="otp-box">
        <div class="otp-label">کد یک‌بارمصرف تایید (اعتبار: ۱۰ دقیقه)</div>
        <div class="otp-digits">${digitBoxes}</div>
        <div><span class="pill">کد لاتین: ${otpCode}</span></div>
      </div>
      <p class="desc" style="margin-bottom:0;font-size:12px;">اگر این درخواست توسط شما ارسال نشده است، می‌توانید این ایمیل را نادیده بگیرید.</p>
    </div>
    <div class="footer">ارسال خودکار از سامانه امن هیلمو • ورزش مستمر، حالِ بهتر</div>
  </div>
</body>
</html>`;
}

function generateOffersFromSurvey(survey: UserSurvey | null, city: string): CustomizedOffer[] {
  const sports = survey?.favorite_sports?.length ? survey.favorite_sports : ["پدل", "تنیس", "یوگا و تندرستی"];
  const primarySport = sports[0] || "پدل";
  const secondarySport = sports[1] || "یوگا و تندرستی";
  const tertiarySport = sports[2] || "فوتسال";
  const goal = survey?.goal || "تناسب اندام و انرژی روزانه";
  const preferredTime = survey?.preferred_time || "عصرگاهی";
  const skillLevel = survey?.skill_level || "متوسط";
  const activeCity = city || survey?.city || "تهران، سعادت‌آباد";

  const catalog: CustomizedOffer[] = [
    {
      id: "offer-1",
      title: `پکیج ویژه ${primarySport} (${preferredTime})`,
      subtitle: `مناسب سطح ${skillLevel} • ${goal}`,
      description: `رزرو دو سانس ${primarySport} در ${activeCity} با دسترسی به توپ استاندارد و مربی هماهنگ‌کننده هم‌سطح.`,
      sport: primarySport,
      venue_name: "مجموعه پدل و تنیس سعادت‌آباد",
      city: activeCity,
      match_percent: 98,
      discount_percent: 25,
      original_price_toman: 850000,
      discounted_price_toman: 637500,
      price_label: "۶۳۷٬۵۰۰ تومان / سانس",
      promo_code: "HEALMO-MATCH25",
      badge_label: "پیشنهاد اول برای شما",
      image_url:
        primarySport.includes("یوگا") || primarySport.includes("پیلاتس")
          ? "/images/activity-wellness.jpg"
          : "/images/activity-padel.svg",
      valid_until: "تا پایان آذر ۱۴۰۵",
      venue_id: 1,
    },
    {
      id: "offer-2",
      title: `دورهمی و کلاس تخصصی ${secondarySport}`,
      subtitle: `تخفیف عضویت جدید در ${activeCity}`,
      description: `جلسه گروهی هماهنگ با هدف «${goal}» در ساعات ${preferredTime} با اولویت انتخاب هم‌تیمی.`,
      sport: secondarySport,
      venue_name: "استودیو حرکت و تندرستی الهیه",
      city: "تهران، الهیه",
      match_percent: 93,
      discount_percent: 20,
      original_price_toman: 380000,
      discounted_price_toman: 304000,
      price_label: "۳۰۴٬۰۰۰ تومان / جلسه",
      promo_code: "HEALMO-WELL20",
      badge_label: "تطابق بالا با هدف شما",
      image_url:
        secondarySport.includes("پدل") || secondarySport.includes("تنیس")
          ? "/images/venue-stadium.svg"
          : "/images/activity-wellness.jpg",
      valid_until: "اعتبار ۷ روزه",
      venue_id: 5,
    },
    {
      id: "offer-3",
      title: `سانس طلایی ${tertiarySport} و ریکاوری`,
      subtitle: `رزرو سریع مجموعه + نوشیدنی سلامت رایگان`,
      description: `کارت تخفیف اختصاصی برای تکمیل برنامه هفتگی شما در ${preferredTime} با سطح ${skillLevel}.`,
      sport: tertiarySport,
      venue_name: "مرکز ورزشی کاج ونک",
      city: "تهران، ونک",
      match_percent: 89,
      discount_percent: 15,
      original_price_toman: 780000,
      discounted_price_toman: 663000,
      price_label: "۶۶۳٬۰۰۰ تومان / سانس",
      promo_code: "HEALMO-CLUB15",
      badge_label: "ویژه اعضای جدید",
      image_url: "/images/venue-center.jpg",
      valid_until: "تا ۱۵ دی ۱۴۰۵",
      venue_id: 3,
    },
  ];

  return catalog;
}

function createInitialStore(): OfflineStore {
  return {
    user: {
      id: 1,
      email: "arman@healmo.ir",
      full_name: "آرمان کاظمی",
      city: "تهران، سعادت‌آباد",
      bio: "هفته‌ای دو بار بازی می‌کنم. عاشق پدل دو نفره و تمرینات گروهی در هیلمو.",
      avatar_url: "/images/avatar-user.jpg",
      banner_url: "/images/profile-skyline.svg",
      role: "athlete",
      survey_completed: false,
    },
    stats: {
      user_id: 1,
      matches_played: 18,
      hours_on_court: 27,
      on_time_rate: 92,
      no_show_rate: 1,
    },
    badges: [
      {
        id: 1,
        slug: "streak-3-weeks",
        title: "استمرار ۳ هفته‌ای",
        description: "شرکت در حداقل دو فعالیت ورزشی طی سه هفته پیاپی",
        icon_name: "flame",
        color_hex: "#F97316",
        requirement: "۳ هفته فعالیت مداوم",
        earned: true,
        earned_at: "۱۴۰۵/۰۸/۲۴",
      },
      {
        id: 2,
        slug: "early-bird",
        title: "سحرخیز",
        description: "ثبت پنج حضور در تمرین‌ها و بازی‌های پیش از ساعت ۹ صبح",
        icon_name: "sun",
        color_hex: "#EAB308",
        requirement: "۵ جلسه صبحگاهی",
        earned: true,
        earned_at: "۱۴۰۵/۰۸/۱۰",
      },
      {
        id: 3,
        slug: "zero-no-shows",
        title: "بدون غیبت",
        description: "حضور به‌موقع در ۱۵ رویداد متوالی بدون لغو لحظه‌آخری",
        icon_name: "shield-check",
        color_hex: "#8B5CF6",
        requirement: "۱۵ حضور بدون غیبت",
        earned: true,
        earned_at: "۱۴۰۵/۰۹/۰۱",
      },
      {
        id: 4,
        slug: "padel-regular",
        title: "بازیکن ثابت پدل",
        description: "ثبت ۲۰ مسابقه پدل دونفره در زمین‌های مختلف تهران",
        icon_name: "trophy",
        color_hex: "#A3E635",
        requirement: "۲۰ بازی پدل",
        earned: false,
      },
      {
        id: 5,
        slug: "club-captain",
        title: "پایه باشگاه",
        description: "عضویت فعال در سه باشگاه ورزشی و شرکت در تمرین‌های گروهی",
        icon_name: "users",
        color_hex: "#38BDF8",
        requirement: "عضویت در ۳ باشگاه",
        earned: false,
      },
      {
        id: 6,
        slug: "court-host",
        title: "میزبان فعال",
        description: "میزبانی پنج رویداد ورزشی با امتیاز رضایت بالای ۴.۵",
        icon_name: "sparkles",
        color_hex: "#EC4899",
        requirement: "میزبانی ۵ رویداد",
        earned: false,
      },
    ],
    activities: [
      {
        id: 1,
        title: "بازی دوستانه پدل دونفره",
        sport: "پدل",
        date_label: "دوشنبه ۱۲ آذر",
        time_label: "۱۹:۰۰ تا ۲۰:۳۰",
        venue_name: "مجموعه پدل و تنیس سعادت‌آباد",
        city: "تهران، سعادت‌آباد",
        price_toman: 280000,
        price_label: "۲۸۰٬۰۰۰ تومان / نفر",
        participants_count: 3,
        max_participants: 4,
        level_label: "سطح متوسط",
        host_user_id: 1,
        host_name: "آرمان کاظمی",
        image_url: "/images/activity-padel.svg",
        description: "بازی دو ست کامل پدل در زمین روباز با توپ نو و گرم‌کردن ۱۰ دقیقه‌ای.",
        is_featured: true,
        is_joined: true,
      },
      {
        id: 2,
        title: "تمرین صبحگاهی موبیلیتی و یوگا",
        sport: "یوگا و تندرستی",
        date_label: "سه‌شنبه ۱۳ آذر",
        time_label: "۰۷:۳۰ تا ۰۸:۳۰",
        venue_name: "استودیو تندرستی آرامش شهرک غرب",
        city: "تهران، شهرک غرب",
        price_toman: 190000,
        price_label: "۱۹۰٬۰۰۰ تومان / نفر",
        participants_count: 8,
        max_participants: 12,
        level_label: "همه سطوح",
        host_user_id: null,
        host_name: "سارا شریفی",
        image_url: "/images/activity-wellness.jpg",
        description: "جلسه کششی و تنفسی برای بهبود انعطاف مفاصل پیش از شروع روز کاری.",
        is_featured: true,
        is_joined: false,
      },
      {
        id: 3,
        title: "رقابت سه‌ست پدل عصرگاهی",
        sport: "پدل",
        date_label: "چهارشنبه ۱۴ آذر",
        time_label: "۱۸:۰۰ تا ۱۹:۳۰",
        venue_name: "استادیوم روباز پدل انقلاب",
        city: "تهران، سئول",
        price_toman: 320000,
        price_label: "۳۲۰٬۰۰۰ تومان / نفر",
        participants_count: 2,
        max_participants: 4,
        level_label: "سطح پیشرفته",
        host_user_id: null,
        host_name: "کسری رفیعی",
        image_url: "/images/activity-padel.svg",
        description: "بازی پرسرعت برای بازیکنان مسلط به ضربات شیشه و والی.",
        is_featured: true,
        is_joined: false,
      },
      {
        id: 4,
        title: "فوتسال دوستانه ۶ به ۶",
        sport: "فوتسال",
        date_label: "پنج‌شنبه ۱۵ آذر",
        time_label: "۲۰:۰۰ تا ۲۱:۳۰",
        venue_name: "مجموعه ورزشی ارم نیاوران",
        city: "تهران، نیاوران",
        price_toman: 210000,
        price_label: "۲۱۰٬۰۰۰ تومان / نفر",
        participants_count: 10,
        max_participants: 12,
        level_label: "همه سطوح",
        host_user_id: null,
        host_name: "نیما فرهادی",
        image_url: "/images/activity-wellness.jpg",
        description: "نوبت ۹۰ دقیقه‌ای در سالن سرپوشیده همراه با جلیقه تیمی.",
        is_featured: true,
        is_joined: false,
      },
      {
        id: 5,
        title: "تمرین گروهی پیلاتس و هسته بدن",
        sport: "پیلاتس",
        date_label: "جمعه ۱۶ آذر",
        time_label: "۱۰:۰۰ تا ۱۱:۰۰",
        venue_name: "استودیو حرکت و تندرستی الهیه",
        city: "تهران، الهیه",
        price_toman: 240000,
        price_label: "۲۴۰٬۰۰۰ تومان / نفر",
        participants_count: 6,
        max_participants: 10,
        level_label: "مقدماتی تا متوسط",
        host_user_id: null,
        host_name: "مهسا توکلی",
        image_url: "/images/activity-wellness.jpg",
        description: "تمرین کنترل‌محور روی مت با تمرکز بر ثبات ستون فقرات و تعادل.",
        is_featured: false,
        is_joined: false,
      },
      {
        id: 6,
        title: "مینی‌تورنمنت پدل آخر هفته",
        sport: "پدل",
        date_label: "جمعه ۱۶ آذر",
        time_label: "۱۶:۰۰ تا ۱۸:۰۰",
        venue_name: "پدل کلاب فرمانیه",
        city: "تهران، فرمانیه",
        price_toman: 350000,
        price_label: "۳۵۰٬۰۰۰ تومان / نفر",
        participants_count: 6,
        max_participants: 8,
        level_label: "سطح متوسط",
        host_user_id: null,
        host_name: "پویا زندی",
        image_url: "/images/activity-padel.svg",
        description: "دورهمی چرخشی به سبک آمریکانو با چهار تیم و ثبت امتیاز در جدول.",
        is_featured: true,
        is_joined: false,
      },
    ],
    venues: [
      {
        id: 1,
        name: "مجموعه پدل و تنیس سعادت‌آباد",
        city: "تهران، سعادت‌آباد",
        neighborhood: "سعادت‌آباد",
        address: "بلوار دریا، نبش خیابان مطهری شمالی، پلاک ۱۴",
        distance_km: 1.2,
        distance_label: "۱.۲ کیلومتر",
        rating: 4.8,
        reviews_count: 124,
        price_from_toman: 850000,
        price_label: "شروع از ۸۵۰٬۰۰۰ تومان / ساعت",
        sports: ["پدل", "تنیس"],
        facilities: ["پارکینگ اختصاصی", "رختکن و دوش", "کافه ورزشی", "اجاره راکت"],
        available_slots: ["۰۸:۰۰ - ۰۹:۳۰", "۱۰:۰۰ - ۱۱:۳۰", "۱۶:۰۰ - ۱۷:۳۰", "۱۸:۰۰ - ۱۹:۳۰", "۲۰:۰۰ - ۲۱:۳۰"],
        image_url: "/images/venue-stadium.svg",
        is_featured: true,
        open_hours: "۰۷:۰۰ تا ۲۳:۳۰",
        description: "چهار زمین استاندارد پدل با چمن موندو و نورپردازی بدون سایه.",
      },
      {
        id: 2,
        name: "باشگاه سرپوشیده تندرستی شهرک غرب",
        city: "تهران، شهرک غرب",
        neighborhood: "شهرک غرب",
        address: "بلوار دادمان، خیابان درختی، مجتمع ورزشی میلاد",
        distance_km: 2.4,
        distance_label: "۲.۴ کیلومتر",
        rating: 4.6,
        reviews_count: 89,
        price_from_toman: 420000,
        price_label: "شروع از ۴۲۰٬۰۰۰ تومان / ساعت",
        sports: ["فوتسال", "بسکتبال", "والیبال"],
        facilities: ["کفپوش پارکت", "تهویه مطبوع", "بوفه", "پارکینگ"],
        available_slots: ["۰۹:۰۰ - ۱۰:۳۰", "۱۵:۰۰ - ۱۶:۳۰", "۱۷:۰۰ - ۱۸:۳۰", "۱۹:۰۰ - ۲۰:۳۰", "۲۱:۰۰ - ۲۲:۳۰"],
        image_url: "/images/venue-indoor.svg",
        is_featured: true,
        open_hours: "۰۸:۰۰ تا ۲۳:۰۰",
        description: "سالن چندمنظوره با کفپوش استاندارد و سیستم تهویه تازه.",
      },
      {
        id: 3,
        name: "مرکز ورزشی کاج ونک",
        city: "تهران، ونک",
        neighborhood: "ونک",
        address: "میدان ونک، خیابان ملاصدرا، کوچه پردیس، پلاک ۸",
        distance_km: 4.1,
        distance_label: "۴.۱ کیلومتر",
        rating: 4.7,
        reviews_count: 106,
        price_from_toman: 780000,
        price_label: "شروع از ۷۸۰٬۰۰۰ تومان / ساعت",
        sports: ["پدل", "بدمینتون", "اسکواش"],
        facilities: ["دوش و کمد هوشمند", "فروشگاه تجهیزات", "کافی‌شاپ"],
        available_slots: ["۰۷:۳۰ - ۰۹:۰۰", "۱۲:۰۰ - ۱۳:۳۰", "۱۶:۳۰ - ۱۸:۰۰", "۱۸:۳۰ - ۲۰:۰۰", "۲۰:۳۰ - ۲۲:۰۰"],
        image_url: "/images/venue-center.jpg",
        is_featured: true,
        open_hours: "۰۷:۰۰ تا ۲۳:۰۰",
        description: "مجموعه راکتی سرپوشیده با سه زمین اسکواش و دو زمین پدل سقف‌بلند.",
      },
      {
        id: 4,
        name: "استادیوم روباز پدل انقلاب",
        city: "تهران، سئول",
        neighborhood: "سئول",
        address: "بزرگراه نیایش، خیابان سئول، ورودی جنوبی مجموعه ورزشی",
        distance_km: 3.5,
        distance_label: "۳.۵ کیلومتر",
        rating: 4.9,
        reviews_count: 215,
        price_from_toman: 950000,
        price_label: "شروع از ۹۵۰٬۰۰۰ تومان / ساعت",
        sports: ["پدل", "تنیس", "دوومیدانی"],
        facilities: ["پارکینگ وسیع", "مربی اختصاصی", "کافه فضای باز", "رختکن"],
        available_slots: ["۰۷:۰۰ - ۰۸:۳۰", "۰۹:۰۰ - ۱۰:۳۰", "۱۷:۰۰ - ۱۸:۳۰", "۱۹:۰۰ - ۲۰:۳۰"],
        image_url: "/images/venue-stadium.svg",
        is_featured: true,
        open_hours: "۰۶:۳۰ تا ۲۳:۰۰",
        description: "شش زمین پدل و چهار کورت تنیس خاکی در فضای سبز و آرام.",
      },
      {
        id: 5,
        name: "استودیو حرکت و تندرستی الهیه",
        city: "تهران، الهیه",
        neighborhood: "الهیه",
        address: "خیابان فرشته، پلاک ۲۲، طبقه همکف",
        distance_km: 6.3,
        distance_label: "۶.۳ کیلومتر",
        rating: 4.8,
        reviews_count: 74,
        price_from_toman: 380000,
        price_label: "شروع از ۳۸۰٬۰۰۰ تومان / ساعت",
        sports: ["یوگا و تندرستی", "پیلاتس"],
        facilities: ["مت و تجهیزات کامل", "نوشیدنی سلامت", "فضای ریکاوری"],
        available_slots: ["۰۷:۳۰ - ۰۸:۳۰", "۰۹:۰۰ - ۱۰:۰۰", "۱۷:۰۰ - ۱۸:۰۰", "۱۸:۳۰ - ۱۹:۳۰"],
        image_url: "/images/venue-center.jpg",
        is_featured: false,
        open_hours: "۰۷:۰۰ تا ۲۱:۰۰",
        description: "فضای آرام با نور طبیعی برای کلاس‌های گروهی پیلاتس و یوگا.",
      },
      {
        id: 6,
        name: "مجموعه ورزشی ارم نیاوران",
        city: "تهران، نیاوران",
        neighborhood: "نیاوران",
        address: "خیابان باهنر، کوچه یاس، پلاک ۵",
        distance_km: 8.2,
        distance_label: "۸.۲ کیلومتر",
        rating: 4.4,
        reviews_count: 63,
        price_from_toman: 640000,
        price_label: "شروع از ۶۴۰٬۰۰۰ تومان / ساعت",
        sports: ["فوتسال", "بدمینتون", "والیبال"],
        facilities: ["پارکینگ", "کمد اختصاصی", "آب‌سردکن"],
        available_slots: ["۱۰:۰۰ - ۱۱:۳۰", "۱۶:۰۰ - ۱۷:۳۰", "۱۸:۰۰ - ۱۹:۳۰", "۲۰:۰۰ - ۲۱:۳۰"],
        image_url: "/images/venue-indoor.svg",
        is_featured: false,
        open_hours: "۰۸:۰۰ تا ۲۲:۳۰",
        description: "سالن سرپوشیده مناسب رقابت‌های دوستانه فوتسال و بدمینتون.",
      },
      {
        id: 7,
        name: "پدل کلاب فرمانیه",
        city: "تهران، فرمانیه",
        neighborhood: "فرمانیه",
        address: "بلوار اندرزگو، خیابان لواسانی، پلاک ۴۱",
        distance_km: 7.5,
        distance_label: "۷.۵ کیلومتر",
        rating: 4.7,
        reviews_count: 92,
        price_from_toman: 900000,
        price_label: "شروع از ۹۰۰٬۰۰۰ تومان / ساعت",
        sports: ["پدل"],
        facilities: ["زمین پانوراما", "کافه", "اجاره کفش و راکت", "دوش"],
        available_slots: ["۰۸:۳۰ - ۱۰:۰۰", "۱۵:۰۰ - ۱۶:۳۰", "۱۷:۰۰ - ۱۸:۳۰", "۱۹:۳۰ - ۲۱:۰۰"],
        image_url: "/images/venue-stadium.svg",
        is_featured: false,
        open_hours: "۰۸:۰۰ تا ۲۳:۳۰",
        description: "دو زمین پانورامای مسقف با امکان برگزاری تورنمنت‌های آخر هفته.",
      },
      {
        id: 8,
        name: "خانه ورزش مهرشهر کرج",
        city: "کرج، مهرشهر",
        neighborhood: "مهرشهر",
        address: "بلوار شهرداری، فاز ۲، خیابان ۱۱۵",
        distance_km: 28.5,
        distance_label: "۲۸.۵ کیلومتر",
        rating: 4.5,
        reviews_count: 51,
        price_from_toman: 520000,
        price_label: "شروع از ۵۲۰٬۰۰۰ تومان / ساعت",
        sports: ["پدل", "فوتسال", "بسکتبال"],
        facilities: ["پارکینگ رایگان", "رختکن", "کافه"],
        available_slots: ["۰۹:۰۰ - ۱۰:۳۰", "۱۶:۰۰ - ۱۷:۳۰", "۱۸:۰۰ - ۱۹:۳۰", "۲۰:۰۰ - ۲۱:۳۰"],
        image_url: "/images/venue-center.jpg",
        is_featured: false,
        open_hours: "۰۸:۰۰ تا ۲۲:۳۰",
        description: "مجموعه چندورزشی غرب استان با زمین پدل روباز و سالن سرپوشیده.",
      },
    ],
    bookings: [
      {
        id: 1,
        user_id: 1,
        venue_id: 1,
        venue_name: "مجموعه پدل و تنیس سعادت‌آباد",
        slot_label: "۱۸:۰۰ - ۱۹:۳۰",
        booking_date: "۱۴۰۵/۰۹/۱۲",
        price_toman: 850000,
        price_label: "۸۵۰٬۰۰۰ تومان",
        status: "confirmed",
        notes: "رزرو زمین شماره ۲ با دو عدد راکت امانتی",
      },
    ],
    clubs: [
      {
        id: 1,
        name: "باشگاه پدل غرب تهران",
        sport: "پدل",
        city: "تهران، سعادت‌آباد",
        description: "دورهمی هفتگی بازیکنان پدل در محدوده سعادت‌آباد و شهرک غرب برای بازی‌های دونفره.",
        members_count: 48,
        schedule_label: "دوشنبه‌ها و پنج‌شنبه‌ها • ۱۹:۰۰",
        level_label: "متوسط تا پیشرفته",
        image_url: "/images/activity-padel.svg",
        is_joined: true,
      },
      {
        id: 2,
        name: "گروه دویدن صبحگاهی پارک ملت",
        sport: "دویدن",
        city: "تهران، ولیعصر",
        description: "دوهای سبک ۵ و ۸ کیلومتری پیش از ساعت کاری با گرم‌کردن گروهی.",
        members_count: 94,
        schedule_label: "سه‌شنبه‌ها و جمعه‌ها • ۰۶:۴۵",
        level_label: "همه سطوح",
        image_url: "/images/activity-wellness.jpg",
        is_joined: false,
      },
      {
        id: 3,
        name: "تیم فوتسال پنج‌شنبه‌شب‌ها",
        sport: "فوتسال",
        city: "تهران، نیاوران",
        description: "بازی منظم هفتگی در سالن سرپوشیده با ترکیب متعادل تیم‌ها.",
        members_count: 32,
        schedule_label: "پنج‌شنبه‌ها • ۲۰:۰۰",
        level_label: "سطح متوسط",
        image_url: "/images/venue-indoor.svg",
        is_joined: true,
      },
      {
        id: 4,
        name: "حلقه یوگا و ریکاوری الهیه",
        sport: "یوگا و تندرستی",
        city: "تهران، الهیه",
        description: "جلسات هفتگی تنفس، موبیلیتی و کشش تخصصی برای ورزشکاران راکتی.",
        members_count: 61,
        schedule_label: "شنبه‌ها و سه‌شنبه‌ها • ۰۸:۰۰",
        level_label: "همه سطوح",
        image_url: "/images/venue-center.jpg",
        is_joined: false,
      },
      {
        id: 5,
        name: "کلوپ تنیس و اسکواش ونک",
        sport: "تنیس",
        city: "تهران، ونک",
        description: "جدول چرخشی مسابقات انفرادی و دونفره در زمین‌های مرکز تهران.",
        members_count: 39,
        schedule_label: "چهارشنبه‌ها • ۱۸:۳۰",
        level_label: "مقدماتی تا متوسط",
        image_url: "/images/venue-stadium.svg",
        is_joined: false,
      },
    ],
    standings: [
      { id: 1, rank: 1, user_id: null, player_name: "کسری رفیعی", city: "تهران، ونک", sport: "پدل", matches_played: 24, wins: 20, points: 1420, win_rate: 83, avatar_url: "", is_current_user: false },
      { id: 2, rank: 2, user_id: 1, player_name: "آرمان کاظمی", city: "تهران، سعادت‌آباد", sport: "پدل", matches_played: 18, wins: 15, points: 1280, win_rate: 83, avatar_url: "/images/avatar-user.jpg", is_current_user: true },
      { id: 3, rank: 3, user_id: null, player_name: "سارا شریفی", city: "تهران، شهرک غرب", sport: "پدل", matches_played: 21, wins: 16, points: 1210, win_rate: 76, avatar_url: "", is_current_user: false },
      { id: 4, rank: 4, user_id: null, player_name: "پویا زندی", city: "تهران، فرمانیه", sport: "پدل", matches_played: 19, wins: 14, points: 1150, win_rate: 74, avatar_url: "", is_current_user: false },
      { id: 5, rank: 5, user_id: null, player_name: "نیما فرهادی", city: "تهران، نیاوران", sport: "فوتسال", matches_played: 22, wins: 15, points: 1090, win_rate: 68, avatar_url: "", is_current_user: false },
      { id: 6, rank: 6, user_id: null, player_name: "مهسا توکلی", city: "تهران، الهیه", sport: "تنیس", matches_played: 16, wins: 11, points: 980, win_rate: 69, avatar_url: "", is_current_user: false },
      { id: 7, rank: 7, user_id: null, player_name: "فرهاد کاشانی", city: "تهران، سئول", sport: "پدل", matches_played: 15, wins: 9, points: 860, win_rate: 60, avatar_url: "", is_current_user: false },
      { id: 8, rank: 8, user_id: null, player_name: "رها امیدی", city: "کرج، مهرشهر", sport: "اسکواش", matches_played: 14, wins: 8, points: 790, win_rate: 57, avatar_url: "", is_current_user: false },
    ],
    notifications: [
      { id: 1, user_id: 1, title: "یادآوری بازی پدل امشب", message: "مسابقه «بازی دوستانه پدل دونفره» ساعت ۱۹:۰۰ در مجموعه سعادت‌آباد برگزار می‌شود.", type: "reminder", time_label: "۱۰ دقیقه پیش", is_read: false },
      { id: 2, user_id: 1, title: "تکمیل ظرفیت زمین", message: "نفر سوم به بازی «بازی دوستانه پدل دونفره» پیوست. تنها ۱ جای خالی باقی مانده است.", type: "activity", time_label: "۳۵ دقیقه پیش", is_read: false },
      { id: 3, user_id: 1, title: "نشان جدید باز شد", message: "نشان «بدون غیبت» به‌خاطر ۱۵ حضور به‌موقع به پروفایل شما اضافه شد.", type: "badge", time_label: "۲ ساعت پیش", is_read: false },
      { id: 4, user_id: 1, title: "ارتقای رتبه در جدول", message: "با برد هفته گذشته، به رتبه دوم جدول پدل تهران صعود کردید.", type: "standing", time_label: "۴ ساعت پیش", is_read: false },
      { id: 5, user_id: 1, title: "رویداد جدید نزدیک شما", message: "تمرین صبحگاهی موبیلیتی و یوگا برای سه‌شنبه در شهرک غرب ثبت شد.", type: "activity", time_label: "۶ ساعت پیش", is_read: false },
      { id: 6, user_id: 1, title: "دعوت به باشگاه پدل", message: "دورهمی پنج‌شنبه‌شب باشگاه پدل غرب تهران از ساعت ۱۹:۰۰ باز شد.", type: "club", time_label: "دیروز", is_read: false },
      { id: 7, user_id: 1, title: "تایید نوبت رزرو", message: "سانس ۱۸:۰۰ تا ۱۹:۳۰ در مجموعه پدل و تنیس سعادت‌آباد آماده پذیرش است.", type: "booking", time_label: "دیروز", is_read: false },
      { id: 8, user_id: 1, title: "پیشنهاد هم‌سطح", message: "کسری رفیعی یک بازی سه‌ست پدل در مجموعه انقلاب ایجاد کرده است.", type: "activity", time_label: "۲ روز پیش", is_read: false },
      { id: 9, user_id: 1, title: "گزارش هفتگی فعالیت", message: "این هفته ۴ ساعت و نیم در زمین بودید و رکورد ۱۸ بازی فصل را ثبت کردید.", type: "stats", time_label: "۳ روز پیش", is_read: false },
      { id: 10, user_id: 1, title: "تخفیف ساعت صبحگاهی", message: "سانس‌های ۷ تا ۱۰ صبح استادیوم پدل انقلاب با نرخ ویژه فعال شدند.", type: "venue", time_label: "۴ روز پیش", is_read: false },
      { id: 11, user_id: 1, title: "مینی‌تورنمنت آخر هفته", message: "ثبت‌نام مینی‌تورنمنت آمریکانو در پدل کلاب فرمانیه آغاز شده است.", type: "activity", time_label: "۵ روز پیش", is_read: false },
      { id: 12, user_id: 1, title: "خوش‌آمدگویی به هیلمو", message: "پروفایل ورزشی شما در شهر تهران، سعادت‌آباد آماده هماهنگی بازی‌هاست.", type: "system", time_label: "۱ هفته پیش", is_read: false },
    ],
    healthProfile: enrichHealthProfile({ ...INITIAL_HEALTH_PROFILE }),
    todayLog: {
      ...INITIAL_TODAY_LOG,
      readiness_score: calculateReadiness(INITIAL_TODAY_LOG, INITIAL_HEALTH_PROFILE).score,
    },
    series14d: INITIAL_DAILY_SERIES_14D.map((p) => ({ ...p })),
    workouts: INITIAL_WORKOUTS.map((w) => ({
      ...w,
      route_points: w.route_points.map((pt) => ({ ...pt })),
    })),
    tabataPresets: INITIAL_TABATA_PRESETS.map((p) => ({
      ...p,
      exercises: [...p.exercises],
    })),
    doctors: [
      {
        user_id: 101,
        full_name: "دکتر مریم رضایی",
        email: "dr.rezayi@healmo.ir",
        medical_council_code: "IRMC-۱۴۸۲۰",
        specialty: "متخصص طب ورزشی و آسیب‌های دویدن",
        clinic_name: "کلینیک طب ورزش آفتاب ونک",
        city: "تهران، ونک",
        bio: "ارزیابی بیومکانیک دویدن، پیشگیری از التهاب تاندون آشیل و زانوی دونده با پروتکل بازگشت تدریجی.",
        supported_sports: ["دویدن", "کوهنوردی و تریل", "دوچرخه‌سواری", "فوتسال"],
        years_experience: 11,
        consultation_fee_toman: 480000,
        consultation_fee_label: "۴۸۰٬۰۰۰ تومان",
        rating: 4.9,
        is_verified: true,
        accepts_emergency: true,
        avatar_url: "/images/avatar-user.jpg",
      },
      {
        user_id: 102,
        full_name: "دکتر امیرحسین مرادی",
        email: "dr.moradi@healmo.ir",
        medical_council_code: "IRMC-۱۷۳۹۵",
        specialty: "فوق‌تخصص ارتوپدی شانه و زانو و ورزش‌های راکتی",
        clinic_name: "مرکز ارتوپدی ورزشی پالس سعادت‌آباد",
        city: "تهران، سعادت‌آباد",
        bio: "تشخیص و درمان کشیدگی روتاتور کاف، آرنج تنیس‌بازان، پیچ‌خوردگی مچ پا و آسیب‌های منیسک در پدل و تنیس.",
        supported_sports: ["پدل", "تنیس", "اسکواش", "بدمینتون", "فوتسال"],
        years_experience: 14,
        consultation_fee_toman: 620000,
        consultation_fee_label: "۶۲۰٬۰۰۰ تومان",
        rating: 4.9,
        is_verified: true,
        accepts_emergency: true,
        avatar_url: "/images/avatar-user.jpg",
      },
      {
        user_id: 103,
        full_name: "دکتر نیلوفر کیانی",
        email: "dr.kiani@healmo.ir",
        medical_council_code: "IRMC-۲۱۹۰۴",
        specialty: "دکترای تخصصی فیزیوتراپی و بازتوانی ورزشی",
        clinic_name: "کلینیک توان‌بخشی حرکت‌نو (تهران / کرج)",
        city: "تهران و کرج",
        bio: "طراحی برنامه فیزیوتراپی مرحله‌به‌مرحله برای کمر، زانو و مچ پا همراه با تمرینات موبیلیتی و پایداری مفصل.",
        supported_sports: ["یوگا و تندرستی", "پیلاتس", "بدنسازی", "دویدن", "پدل"],
        years_experience: 9,
        consultation_fee_toman: 420000,
        consultation_fee_label: "۴۲۰٬۰۰۰ تومان",
        rating: 4.8,
        is_verified: true,
        accepts_emergency: true,
        avatar_url: "/images/avatar-user.jpg",
      },
      {
        user_id: 104,
        full_name: "دکتر فریدون صادقی",
        email: "dr.sadeghi@healmo.ir",
        medical_council_code: "IRMC-۱۰۶۵۱",
        specialty: "متخصص قلب و فیزیولوژی ورزش",
        clinic_name: "مرکز سنجش قلب و عملکرد ورزشی الهیه",
        city: "تهران، الهیه",
        bio: "پایش نوسانات ضربان قلب، اکسیژن خون و تعیین سقف مجاز ضربان برای تمرینات HIIT و استقامتی.",
        supported_sports: ["HIIT و تاباتا", "دویدن", "دوچرخه‌سواری", "پدل"],
        years_experience: 16,
        consultation_fee_toman: 590000,
        consultation_fee_label: "۵۹۰٬۰۰۰ تومان",
        rating: 5.0,
        is_verified: true,
        accepts_emergency: true,
        avatar_url: "/images/avatar-user.jpg",
      },
    ],
    gearItems: [
      {
        id: 1,
        slug: "polar-h10-chest-strap",
        name: "سنسور سینه ضربان قلب پولار H10",
        brand: "Polar",
        category: "سنسور و پایش",
        sport: "دویدن و HIIT",
        training_modes: ["endurance_gps", "hiit_tabata", "racket_court"],
        injury_tags: ["پایش ضربان"],
        price_toman: 4850000,
        original_price_toman: 5300000,
        price_label: "۴٬۸۵۰٬۰۰۰ تومان",
        rating: 4.9,
        stock_count: 18,
        badge_label: "پرفروش کلینیکی",
        why_needed: "ثبت دقیق ECG ضربان قلب بدون تاخیر در تمرینات انفجاری تاباتا و کنترل سقف مجاز ضربان پزشک.",
        features: ["دقت ECG با بلوتوث دوگانه", "ضدآب تا ۳۰ متر", "هشدار عبور از سقف ضربان مجاز"],
        image_url: "/images/activity-wellness.jpg",
      },
      {
        id: 2,
        slug: "bauerfeind-malleotrain-ankle",
        name: "مچ‌بند طبی تثبیت‌کننده مچ پا باوئرفیند",
        brand: "Bauerfeind",
        category: "محافظ مفصل",
        sport: "پدل و دویدن",
        training_modes: ["racket_court", "endurance_gps", "rehab_physio"],
        injury_tags: ["مچ پا"],
        price_toman: 2350000,
        original_price_toman: 2650000,
        price_label: "۲٬۳۵۰٬۰۰۰ تومان",
        rating: 4.9,
        stock_count: 14,
        badge_label: "تایید پزشک ارتوپد",
        why_needed: "کاهش ریسک پیچ‌خوردگی مچ پا در تغییر جهت‌های ناگهانی پدل و دویدن روی سطوح ناهموار.",
        features: ["بافت تنفس‌پذیر سه‌بعدی", "پد سیلیکونی ماساژ تاندون", "مناسب استفاده داخل کفش ورزشی"],
        image_url: "/images/activity-padel.svg",
      },
      {
        id: 3,
        slug: "asics-gel-nimbus-26-stability",
        name: "کفش دویدن استقامتی اسیکس ژل‌نیمبوس ۲۶",
        brand: "ASICS",
        category: "کفش تخصصی",
        sport: "دویدن",
        training_modes: ["endurance_gps"],
        injury_tags: ["زانو", "مچ پا"],
        price_toman: 7900000,
        original_price_toman: 8500000,
        price_label: "۷٬۹۰۰٬۰۰۰ تومان",
        rating: 4.8,
        stock_count: 10,
        badge_label: "جذب ضربه حداکثری",
        why_needed: "کاهش نیروی G-Force وارده به زانو و مچ پا در مسافت‌های طولانی آسفالت و پارک.",
        features: ["فوم FF BLAST PLUS ECO", "پاشنه PureGEL جاذب شوک", "کفی تنفس‌پذیر ارتولایت"],
        image_url: "/images/venue-stadium.svg",
      },
      {
        id: 4,
        slug: "babolat-elbow-compression-sleeve",
        name: "آرنج‌بند فشاری ضدلرزش بابولات",
        brand: "Babolat",
        category: "محافظ مفصل",
        sport: "پدل و تنیس",
        training_modes: ["racket_court", "rehab_physio"],
        injury_tags: ["شانه و آرنج"],
        price_toman: 1180000,
        original_price_toman: 1350000,
        price_label: "۱٬۱۸۰٬۰۰۰ تومان",
        rating: 4.7,
        stock_count: 25,
        badge_label: "ویژه ورزش‌های راکتی",
        why_needed: "جذب ارتعاش ضربه راکت پدل و تنیس برای پیشگیری از آرنج تنیس‌بازان و التهاب تاندون ساعد.",
        features: ["فشار مدرج پزشکی", "بافت ضدتعریق", "بدون محدودیت دامنه حرکت"],
        image_url: "/images/activity-padel.svg",
      },
      {
        id: 5,
        slug: "mcdavid-patella-knee-strap",
        name: "زانوبند کشکک و تثبیت رباط مک‌دیوید",
        brand: "McDavid",
        category: "محافظ مفصل",
        sport: "پدل، دویدن و بدنسازی",
        training_modes: ["racket_court", "endurance_gps", "strength_hypertrophy", "rehab_physio"],
        injury_tags: ["زانو"],
        price_toman: 1690000,
        original_price_toman: 1920000,
        price_label: "۱٬۶۹۰٬۰۰۰ تومان",
        rating: 4.8,
        stock_count: 22,
        badge_label: "پیشنهاد بازتوانی",
        why_needed: "توزیع یکنواخت فشار روی تاندون کشکک هنگام اسکوات، لانج جهشی و اسمش‌های پدل.",
        features: ["استرپ دوتایی قابل تنظیم", "نئوپرن حرارتی درمانی", "ثبات جانبی کشکک زانو"],
        image_url: "/images/venue-center.jpg",
      },
      {
        id: 6,
        slug: "reebok-hiit-speed-rope-mat",
        name: "پکیج مت ضدلغزش و طناب سرعتی HIIT",
        brand: "Reebok",
        category: "تجهیزات تمرینی",
        sport: "HIIT و تاباتا",
        training_modes: ["hiit_tabata"],
        injury_tags: ["زانو", "مچ پا"],
        price_toman: 1450000,
        original_price_toman: 1650000,
        price_label: "۱٬۴۵۰٬۰۰۰ تومان",
        rating: 4.7,
        stock_count: 30,
        badge_label: "مناسب تاباتا",
        why_needed: "جذب فشار فرود در برپی و اسکات پرشی روی کف سخت با ضخامت استاندارد ۸ میلی‌متر.",
        features: ["فوم TPE ضدلغزش با چگالی بالا", "بلبرینگ فلزی سریع طناب", "قابل شست‌وشو و سبک"],
        image_url: "/images/venue-indoor.svg",
      },
      {
        id: 7,
        slug: "sbd-neoprene-lifting-belt",
        name: "کمربند بدنسازی و محافظ کمر نئوپرن پاور",
        brand: "SBD",
        category: "محافظ ستون فقرات",
        sport: "بدنسازی",
        training_modes: ["strength_hypertrophy"],
        injury_tags: ["کمر"],
        price_toman: 2890000,
        original_price_toman: 3200000,
        price_label: "۲٬۸۹۰٬۰۰۰ تومان",
        rating: 4.9,
        stock_count: 12,
        badge_label: "حمایت کمری سنگین",
        why_needed: "افزایش فشار داخل شکمی و پایداری مهره‌های کمری در ددلیفت، اسکوات و پرس سرشانه.",
        features: ["عرض یکنواخت ۱۰ سانتی‌متری", "قفل ایمنی سریع", "دوخت سه‌ردیفه صنعتی"],
        image_url: "/images/venue-indoor.svg",
      },
      {
        id: 8,
        slug: "rogue-wrist-wraps-pro",
        name: "مچ‌بند قدرتی و شانه ایمن بدنسازی روگ",
        brand: "Rogue",
        category: "محافظ مفصل",
        sport: "بدنسازی و HIIT",
        training_modes: ["strength_hypertrophy", "hiit_tabata"],
        injury_tags: ["شانه و آرنج"],
        price_toman: 890000,
        original_price_toman: 1050000,
        price_label: "۸۹۰٬۰۰۰ تومان",
        rating: 4.8,
        stock_count: 35,
        badge_label: "حمایت مچ و ساعد",
        why_needed: "تثبیت راستای مچ دست در حرکات پرسی و جلوگیری از انتقال فشار به آرنج و شانه.",
        features: ["الاستیک ترکیبی با استحکام بالا", "حلقه شست تقویت‌شده", "چسب صنعتی بادوام"],
        image_url: "/images/venue-center.jpg",
      },
      {
        id: 9,
        slug: "triggerpoint-grid-foam-roller",
        name: "فوم رولر ریکاوری عضلانی تریگرپوینت",
        brand: "TriggerPoint",
        category: "ریکاوری و موبیلیتی",
        sport: "یوگا و تندرستی",
        training_modes: ["mobility_recovery", "rehab_physio", "endurance_gps"],
        injury_tags: ["کمر", "زانو"],
        price_toman: 1750000,
        original_price_toman: 1980000,
        price_label: "۱٬۷۵۰٬۰۰۰ تومان",
        rating: 4.9,
        stock_count: 24,
        badge_label: "ریکاوری فاسیا",
        why_needed: "آزادسازی گره‌های عضلانی کمر، همسترینگ و باند ایلیوتیبیال پس از تمرینات استقامتی.",
        features: ["الگوی چندسطحی شبه‌انگشت", "هسته توخالی مقاوم تا ۲۲۰ کیلوگرم", "افزایش جریان خون موضعی"],
        image_url: "/images/activity-wellness.jpg",
      },
      {
        id: 10,
        slug: "theraband-clx-rehab-kit",
        name: "ست کش مقاومتی فیزیوتراپی شانه و زانو تراباند",
        brand: "TheraBand",
        category: "تجهیزات بازتوانی",
        sport: "بازتوانی",
        training_modes: ["rehab_physio", "mobility_recovery"],
        injury_tags: ["شانه و آرنج", "زانو", "مچ پا"],
        price_toman: 980000,
        original_price_toman: 1150000,
        price_label: "۹۸۰٬۰۰۰ تومان",
        rating: 4.9,
        stock_count: 40,
        badge_label: "پروتکل کلینیکی",
        why_needed: "ست ۳ سطح مقاومت سبک تا متوسط برای تقویت تدریجی روتاتور کاف، زانو و مچ پا در فاز بازتوانی.",
        features: ["بدون لاتکس و ضدحساسیت", "دارای حلقه‌های شماره‌دار چسبنده", "راهنمای تصویری حرکات فیزیوتراپی"],
        image_url: "/images/activity-wellness.jpg",
      },
      {
        id: 11,
        slug: "garmin-hrm-spo2-band",
        name: "مچ‌بند هوشمند پایش ضربان و اکسیژن خون گارمین فیت",
        brand: "Garmin",
        category: "سنسور و پایش",
        sport: "همه رشته‌ها",
        training_modes: ["endurance_gps", "hiit_tabata", "racket_court", "strength_hypertrophy", "mobility_recovery", "rehab_physio"],
        injury_tags: ["پایش ضربان"],
        price_toman: 5400000,
        original_price_toman: 5950000,
        price_label: "۵٬۴۰۰٬۰۰۰ تومان",
        rating: 4.8,
        stock_count: 15,
        badge_label: "هشدار ناهنجاری زنده",
        why_needed: "پایش پیوسته ضربان قلب، SpO2 و لرزش هشدار در لحظه عبور از آستانه مجاز پزشکی.",
        features: ["سنسور اپتیکال نسل جدید", "تخمین مداوم اکسیژن خون", "باتری ۷ روزه با همگام‌سازی خودکار"],
        image_url: "/images/venue-center.jpg",
      },
      {
        id: 12,
        slug: "babolat-padel-grip-shock-absorber",
        name: "گریپ ضربه‌گیر ضدتورم ساعد و شانه پدل",
        brand: "Babolat",
        category: "تجهیزات راکتی",
        sport: "پدل",
        training_modes: ["racket_court"],
        injury_tags: ["شانه و آرنج"],
        price_toman: 620000,
        original_price_toman: 750000,
        price_label: "۶۲۰٬۰۰۰ تومان",
        rating: 4.7,
        stock_count: 45,
        badge_label: "تجهیز ضروری پدل",
        why_needed: "کاهش انتقال شوک و ارتعاش ضربات پرفشار شیشه و اسمش به آرنج و مفصل شانه.",
        features: ["فوم ژله‌ای ضدلغزش", "جذب رطوبت سریع", "نصب آسان روی دسته انواع راکت پدل"],
        image_url: "/images/activity-padel.svg",
      },
    ],
    telemetrySessions: [
      {
        id: 1,
        user_id: 1,
        client_local_id: "seed-telemetry-run-001",
        workout_id: 1,
        training_mode: "endurance_gps",
        sport: "دویدن",
        title: "تله‌متری تمپو صبحگاهی پارک ملت",
        started_at: new Date(Date.now() - 86400000 - 1860000).toISOString(),
        ended_at: new Date(Date.now() - 86400000).toISOString(),
        duration_sec: 1860,
        sensor_permissions: { granted: true, location: true, motion: true, heart_rate: true, activity: true },
        avg_hr: 156,
        max_hr: 175,
        est_spo2: 98.2,
        peak_g_force: 1.65,
        avg_cadence: 174,
        steps_count: 5400,
        distance_km: 6.4,
        calories_kcal: 495,
        strain_score: 76,
        anomaly_detected: false,
        anomaly_summary: "",
        vital_samples: [
          { timestamp_sec: 0, hr: 124, spo2: 98.5, g_force: 1.1, cadence: 166, speed_kmh: 10.8, lat: 35.78175, lng: 51.413588 },
          { timestamp_sec: 600, hr: 155, spo2: 98.2, g_force: 1.5, cadence: 174, speed_kmh: 12.3, lat: 35.785611, lng: 51.412292 },
          { timestamp_sec: 1200, hr: 166, spo2: 98.0, g_force: 1.65, cadence: 176, speed_kmh: 12.6, lat: 35.781278, lng: 51.408726 },
          { timestamp_sec: 1860, hr: 158, spo2: 98.1, g_force: 1.35, cadence: 172, speed_kmh: 12.0, lat: 35.78175, lng: 51.413588 },
        ],
        summary_metrics: { avg_pace_sec_per_km: 290, elevation_gain_m: 68, hr_zone_peak: "Z4" },
        device_source: "phone_sensors",
      },
      {
        id: 2,
        user_id: 1,
        client_local_id: "seed-telemetry-padel-002",
        workout_id: 6,
        training_mode: "racket_court",
        sport: "پدل",
        title: "تله‌متری مسابقه پدل و اسمش سعادت‌آباد",
        started_at: new Date(Date.now() - 7 * 86400000 - 3600000).toISOString(),
        ended_at: new Date(Date.now() - 7 * 86400000).toISOString(),
        duration_sec: 3600,
        sensor_permissions: { granted: true, location: true, motion: true, heart_rate: true, activity: true },
        avg_hr: 146,
        max_hr: 172,
        est_spo2: 97.6,
        peak_g_force: 2.74,
        avg_cadence: 132,
        steps_count: 4820,
        distance_km: 2.6,
        calories_kcal: 540,
        strain_score: 82,
        anomaly_detected: true,
        anomaly_summary: "ثبت شتاب ناگهانی ۲.۷۴G در تغییر جهت جانبی و فشار به زانو/مچ پا",
        vital_samples: [
          { timestamp_sec: 0, hr: 118, spo2: 98.4, g_force: 1.2, cadence: 110, speed_kmh: 4.5, lat: 35.78285, lng: 51.37736 },
          { timestamp_sec: 1500, hr: 154, spo2: 97.8, g_force: 2.1, cadence: 136, speed_kmh: 7.8, lat: 35.783448, lng: 51.377161 },
          { timestamp_sec: 2420, hr: 172, spo2: 97.4, g_force: 2.74, cadence: 144, speed_kmh: 9.4, lat: 35.78409, lng: 51.375851 },
          { timestamp_sec: 3600, hr: 134, spo2: 97.9, g_force: 1.15, cadence: 104, speed_kmh: 3.2, lat: 35.78285, lng: 51.37736 },
        ],
        summary_metrics: { lateral_bursts: 28, impact_events: 1, court_surface: "چمن مصنوعی پدل" },
        device_source: "phone_sensors",
      },
    ],
    injuryReports: [
      {
        id: 1,
        athlete_user_id: 1,
        athlete_name: "آرمان کاظمی",
        athlete_email: "arman@healmo.ir",
        athlete_city: "تهران، سعادت‌آباد",
        doctor_user_id: 102,
        doctor_name: "دکتر امیرحسین مرادی",
        doctor_specialty: "فوق‌تخصص ارتوپدی شانه و زانو و ورزش‌های راکتی",
        clinic_name: "مرکز ارتوپدی ورزشی پالس سعادت‌آباد",
        telemetry_session_id: 2,
        client_local_id: "seed-injury-padel-001",
        training_mode: "racket_court",
        sport: "پدل",
        injured_area: "زانو و مچ پا",
        severity: "moderate",
        pain_level: 5,
        trigger_type: "sensor_impact",
        description: "هنگام اسپرینت جانبی برای توپ شیشه، ضربه ۲.۷۴G و درد خفیف در قسمت خارجی زانو و مچ پای راست احساس شد.",
        peak_g_force: 2.74,
        hr_at_incident: 172,
        gps_lat: 35.78409,
        gps_lng: 51.375851,
        attached_telemetry: {
          session_id: 2,
          training_mode: "racket_court",
          avg_hr: 146,
          max_hr: 172,
          est_spo2: 97.6,
          peak_g_force: 2.74,
          duration_sec: 3600,
          vital_samples: [
            { timestamp_sec: 0, hr: 118, spo2: 98.4, g_force: 1.2 },
            { timestamp_sec: 1500, hr: 154, spo2: 97.8, g_force: 2.1 },
            { timestamp_sec: 2420, hr: 172, spo2: 97.4, g_force: 2.74 },
            { timestamp_sec: 3600, hr: 134, spo2: 97.9, g_force: 1.15 },
          ],
        },
        attached_health_snapshot: {
          age: 28,
          weight_kg: 74.5,
          resting_hr: 61,
          max_hr: 188,
          latest_readiness_score: 84,
        },
        status: "in_rehab",
        doctor_diagnosis: "کشیدگی خفیف رباط جانبی مچ پا همراه با التهاب تاندون کشکک زانو در اثر تغییر جهت پرشتاب",
        doctor_rehab_plan: "۵ روز استراحت نسبی از پرش و اسپرینت، یخ‌درمانی ۱۵ دقیقه‌ای روزی ۲ بار، تمرین ایزومتریک عضله چهارسر ران با زانوبند و بازگشت کنترل‌شده در حالت بازتوانی با سقف ضربان ۱۳۵.",
        rest_days: 5,
        safe_max_hr: 135,
        safe_max_g_force: 1.8,
        recommended_gear_ids: [2, 5],
        responded_at: "۲ روز پیش",
        created_at: "۳ روز پیش",
      },
    ],
    gearOrders: [],
    nextActivityId: 7,
    nextBookingId: 2,
    nextNotificationId: 13,
    nextWorkoutId: 106,
    nextTabataPresetId: 1,
    nextTelemetryId: 3,
    nextInjuryId: 2,
    nextGearOrderId: 1,
    pendingOtp: null,
    registeredEmails: {},
  };
}

const store: OfflineStore = createInitialStore();

function hydrateStoreUserFromSession(): DemoSessionState | null {
  const session = readDemoSession();
  if (!session) return null;
  store.user.email = session.email;
  store.user.survey_completed = !session.needsSurvey;
  if (session.userOverrides) {
    Object.assign(store.user, session.userOverrides);
  }
  return session;
}

function isAll(v?: string): boolean {
  const n = normalizePersianText(v || "").toLowerCase();
  return !n || n === "همه" || n === "همه شهرها" || n === "all";
}

function cityRoot(city: string): string {
  const n = normalizePersianText(city);
  const idx = n.indexOf("،") > 0 ? n.indexOf("،") : n.indexOf(",");
  return idx > 0 ? n.slice(0, idx).trim() : n;
}

function unreadCount(): number {
  return store.notifications.filter((n) => !n.is_read).length;
}

function pushNotification(title: string, message: string, type: string) {
  store.notifications.unshift({
    id: store.nextNotificationId++,
    user_id: 1,
    title,
    message,
    type,
    time_label: "هم‌اکنون",
    is_read: false,
  });
}

export const fallbackApi = {
  requestOtp(req: RequestOtpRequest): RequestOtpResponse {
    const email = (req.email || "").trim().toLowerCase();
    if (!email || !email.includes("@")) {
      throw new ApiError("لطفاً یک نشانی ایمیل معتبر وارد کنید.", 400);
    }
    const code = "4829";
    store.pendingOtp = {
      email,
      code,
      expiresAt: Date.now() + 10 * 60 * 1000,
    };

    return {
      message: "کد تایید ۴ رقمی در حالت پیش‌نمایش ساخته شد.",
      email,
      expires_in_seconds: 60,
      dev_otp: code,
      email_preview_html: buildEmailPreviewHtml(email, code),
    };
  },

  verifyOtp(req: VerifyOtpRequest): VerifyOtpResponse {
    const email = (req.email || "").trim().toLowerCase();
    const code = toEnglishDigits((req.code || "").trim());

    if (!email || code.length !== 4) {
      throw new ApiError("کد تایید ۴ رقمی را به صورت کامل وارد کنید.", 400);
    }

    if (
      !store.pendingOtp ||
      store.pendingOtp.email !== email ||
      store.pendingOtp.code !== code
    ) {
      throw new ApiError("کد تایید واردشده نادرست یا منقضی شده است.", 401);
    }

    const existingSurvey = store.registeredEmails[email] || null;
    const isExisting = Boolean(existingSurvey);
    const token = `demo_${btoa(email).replace(/[^a-zA-Z0-9]/g, "")}_${Date.now()}`;

    store.user.email = email;
    store.user.survey_completed = isExisting;
    if (!isExisting) {
      store.user.full_name = "کاربر هیلمو";
    }

    const session: DemoSessionState = {
      email,
      token,
      needsSurvey: !isExisting,
      survey: existingSurvey,
      userOverrides: {
        full_name: store.user.full_name,
        city: store.user.city,
        bio: store.user.bio,
      },
    };
    writeDemoSession(session);
    store.pendingOtp = null;

    return {
      token,
      user: { ...store.user },
      needs_survey: !isExisting,
      survey: existingSurvey,
      message: isExisting ? "خوش برگشتید!" : "ورود با موفقیت انجام شد.",
    };
  },

  getMe(): AuthMeResponse {
    const session = hydrateStoreUserFromSession();
    if (!session) {
      throw new ApiError("برای ادامه لازم است وارد حساب کاربری شوید.", 401);
    }

    return {
      authenticated: true,
      user: { ...store.user },
      needs_survey: session.needsSurvey,
      survey: session.survey,
      unread_count: unreadCount(),
    };
  },

  logout(): LogoutResponse {
    writeDemoSession(null);
    return { message: "با موفقیت از حساب کاربری خارج شدید." };
  },

  submitSurvey(req: SubmitSurveyRequest): SubmitSurveyResponse {
    const session = hydrateStoreUserFromSession();
    const fullName = normalizePersianText(req.full_name || "");
    const city = normalizePersianText(req.city || "");

    if (!fullName) {
      throw new ApiError("لطفاً نام و نام خانوادگی خود را وارد کنید.", 400);
    }
    if (!city) {
      throw new ApiError("انتخاب شهر و محله الزامی است.", 400);
    }
    if (!req.favorite_sports || req.favorite_sports.length === 0) {
      throw new ApiError("حداقل یک ورزش مورد علاقه انتخاب کنید.", 400);
    }

    const survey: UserSurvey = {
      full_name: fullName,
      city,
      favorite_sports: req.favorite_sports.map((s) => normalizePersianText(s)),
      goal: normalizePersianText(req.goal || "تناسب اندام و انرژی روزانه"),
      preferred_time: normalizePersianText(req.preferred_time || "عصرگاهی"),
      skill_level: normalizePersianText(req.skill_level || "متوسط"),
      age: req.age,
      gender: req.gender,
      height_cm: req.height_cm,
      weight_kg: req.weight_kg,
      resting_hr: req.resting_hr,
      injuries: req.injuries ? normalizePersianText(req.injuries) : undefined,
      daily_steps_goal: req.daily_steps_goal,
      daily_water_goal_ml: req.daily_water_goal_ml,
      completed_at: "هم‌اکنون",
    };

    if (
      req.age ||
      req.gender ||
      req.height_cm ||
      req.weight_kg ||
      req.resting_hr ||
      req.injuries ||
      req.daily_steps_goal ||
      req.daily_water_goal_ml
    ) {
      store.healthProfile = enrichHealthProfile({
        ...store.healthProfile,
        age: req.age ?? store.healthProfile.age,
        gender: req.gender ?? store.healthProfile.gender,
        height_cm: req.height_cm ?? store.healthProfile.height_cm,
        weight_kg: req.weight_kg ?? store.healthProfile.weight_kg,
        resting_hr: req.resting_hr ?? store.healthProfile.resting_hr,
        injuries: req.injuries ? normalizePersianText(req.injuries) : store.healthProfile.injuries,
        daily_steps_goal: req.daily_steps_goal ?? store.healthProfile.daily_steps_goal,
        daily_water_goal_ml: req.daily_water_goal_ml ?? store.healthProfile.daily_water_goal_ml,
      });
    }

    store.user.full_name = fullName;
    store.user.city = city;
    store.user.survey_completed = true;
    store.user.bio = `علاقه‌مند به ${survey.favorite_sports.slice(0, 3).join("، ")} • هدف: ${survey.goal}`;

    if (req.role === "doctor" && req.medical_council_code?.trim()) {
      const dp: DoctorProfile = {
        user_id: store.user.id,
        full_name: fullName,
        email: store.user.email,
        medical_council_code: normalizePersianText(req.medical_council_code),
        specialty: normalizePersianText(req.specialty || "متخصص طب ورزشی"),
        clinic_name: normalizePersianText(req.clinic_name || "کلینیک ورزشی هیلمو"),
        city,
        bio: normalizePersianText(req.doctor_bio || store.user.bio),
        supported_sports: req.supported_sports?.length
          ? req.supported_sports.map((s) => normalizePersianText(s))
          : survey.favorite_sports,
        years_experience: req.years_experience ?? 5,
        consultation_fee_toman: req.consultation_fee_toman ?? 480000,
        consultation_fee_label: formatToman(req.consultation_fee_toman ?? 480000),
        rating: 4.9,
        is_verified: true,
        accepts_emergency: req.accepts_emergency ?? true,
        avatar_url: store.user.avatar_url,
      };
      store.user.role = "doctor";
      store.user.doctor_profile = dp;
      const existingIdx = store.doctors.findIndex((d) => d.user_id === dp.user_id);
      if (existingIdx >= 0) {
        store.doctors[existingIdx] = dp;
      } else {
        store.doctors.unshift(dp);
      }
    } else {
      store.user.role = "athlete";
    }

    const emailKey = (session?.email || store.user.email || "demo@healmo.ir").toLowerCase();
    store.registeredEmails[emailKey] = survey;

    if (session) {
      writeDemoSession({
        ...session,
        needsSurvey: false,
        survey,
        userOverrides: {
          full_name: store.user.full_name,
          city: store.user.city,
          bio: store.user.bio,
          role: store.user.role,
          doctor_profile: store.user.doctor_profile,
        },
      });
    }

    const offers = generateOffersFromSurvey(survey, city);
    pushNotification(
      "پیشنهادهای اختصاصی شما آماده شد",
      `بر اساس علاقه شما به ${survey.favorite_sports[0]} در ${city}، سه پیشنهاد ویژه فعال شد.`,
      "stats"
    );

    return {
      user: { ...store.user },
      survey,
      offers,
      message: "ترجیحات ورزشی شما ذخیره شد و پیشنهادهای اختصاصی آماده است.",
    };
  },

  getOffers(): OffersResponse {
    const session = hydrateStoreUserFromSession();
    const survey = session?.survey || null;
    const offers = generateOffersFromSurvey(survey, store.user.city);
    return {
      offers,
      total: offers.length,
      survey,
    };
  },

  getHome(city?: string): HomeResponse {
    hydrateStoreUserFromSession();
    const activeCity = isAll(city)
      ? store.user.city
      : normalizePersianText(city || "") || store.user.city;
    const root = cityRoot(activeCity);
    const featured = [...store.activities]
      .filter((a) => !root || a.city.includes(root))
      .sort((a, b) => {
        if (a.city === activeCity && b.city !== activeCity) return -1;
        if (b.city === activeCity && a.city !== activeCity) return 1;
        if (a.is_featured !== b.is_featured) return a.is_featured ? -1 : 1;
        return a.id - b.id;
      })
      .slice(0, 6);

    return {
      user: { ...store.user },
      active_city: activeCity,
      unread_count: unreadCount(),
      featured_activities: featured.map((a) => ({ ...a })),
      quick_stats: {
        ...store.stats,
        upcoming_activities: store.activities.length,
        available_venues: store.venues.length,
        active_clubs: store.clubs.length,
      },
    };
  },

  getActivities(params?: { q?: string; sport?: string; city?: string }): ActivitiesResponse {
    const q = normalizePersianText(params?.q || "");
    const sport = normalizePersianText(params?.sport || "");
    const city = normalizePersianText(params?.city || "");

    const items = store.activities
      .filter((a) => {
        if (q) {
          const hay = `${a.title} ${a.sport} ${a.venue_name} ${a.city} ${a.description}`;
          if (!hay.includes(q)) return false;
        }
        if (!isAll(sport) && !a.sport.includes(sport)) return false;
        if (!isAll(city) && !a.city.includes(city)) return false;
        return true;
      })
      .sort((a, b) => {
        if (a.is_featured !== b.is_featured) return a.is_featured ? -1 : 1;
        return b.id - a.id;
      })
      .map((a) => ({ ...a }));

    return { activities: items, total: items.length };
  },

  createActivity(req: CreateActivityRequest): CreateActivityResponse {
    const sport = normalizePersianText(req.sport);
    const title = normalizePersianText(req.title);
    const venueName = normalizePersianText(req.venue_name);
    const imageUrl =
      req.image_url?.trim() ||
      (sport.includes("پدل") || sport.includes("تنیس") || sport.includes("بدمینتون") || sport.includes("اسکواش")
        ? "/images/activity-padel.svg"
        : "/images/activity-wellness.jpg");

    const activity: Activity = {
      id: store.nextActivityId++,
      title,
      sport,
      date_label: normalizePersianText(req.date_label),
      time_label: normalizePersianText(req.time_label),
      venue_name: venueName,
      city: normalizePersianText(req.city),
      price_toman: req.price_toman,
      price_label: formatToman(req.price_toman, " / نفر"),
      participants_count: 1,
      max_participants: req.max_participants,
      level_label: normalizePersianText(req.level_label || "") || "همه سطوح",
      host_user_id: 1,
      host_name: store.user.full_name,
      image_url: imageUrl,
      description: normalizePersianText(req.description || ""),
      is_featured: true,
      is_joined: true,
    };

    store.activities.unshift(activity);
    pushNotification(
      "فعالیت جدید ثبت شد",
      `رویداد «${title}» در ${venueName} ثبت شد و برای عضویت باز است.`,
      "activity"
    );

    return {
      activity: { ...activity },
      message: "فعالیت در حالت پیش‌نمایش ثبت شد.",
    };
  },

  toggleJoinActivity(id: number): JoinActivityResponse {
    const activity = store.activities.find((a) => a.id === id);
    if (!activity) {
      throw new ApiError("فعالیت موردنظر یافت نشد.", 404);
    }

    if (activity.is_joined) {
      activity.is_joined = false;
      activity.participants_count = Math.max(0, activity.participants_count - 1);
      store.stats.matches_played = Math.max(0, store.stats.matches_played - 1);
      store.stats.hours_on_court = Math.max(0, store.stats.hours_on_court - 1);
      pushNotification("لغو عضویت در فعالیت", `عضویت شما در «${activity.title}» لغو شد.`, "activity");
      return {
        activity_id: id,
        joined: false,
        participants_count: activity.participants_count,
        activity: { ...activity },
        message: "عضویت شما در این فعالیت لغو شد.",
      };
    }

    if (activity.participants_count >= activity.max_participants) {
      throw new ApiError("ظرفیت این فعالیت تکمیل شده است.", 409);
    }

    activity.is_joined = true;
    activity.participants_count += 1;
    store.stats.matches_played += 1;
    store.stats.hours_on_court += 1;
    pushNotification("عضویت در فعالیت", `عضویت شما در «${activity.title}» تایید شد.`, "activity");

    return {
      activity_id: id,
      joined: true,
      participants_count: activity.participants_count,
      activity: { ...activity },
      message: "عضویت شما در فعالیت ثبت شد.",
    };
  },

  getVenues(params?: {
    q?: string;
    city?: string;
    sport?: string;
    featured?: string;
    sort?: string;
  }): VenuesResponse {
    const q = normalizePersianText(params?.q || "");
    const city = normalizePersianText(params?.city || "");
    const sport = normalizePersianText(params?.sport || "");
    const featured = (params?.featured || "").trim().toLowerCase();
    const sortBy = (params?.sort || "distance").trim().toLowerCase();

    const filtered = store.venues.filter((v) => {
      if (q) {
        const hay = `${v.name} ${v.neighborhood} ${v.address} ${v.city} ${v.sports.join(" ")}`;
        if (!hay.includes(q)) return false;
      }
      if (!isAll(city) && !v.city.includes(city)) return false;
      if (!isAll(sport) && !v.sports.some((s) => s.includes(sport))) return false;
      if (featured === "true" || featured === "1") {
        if (!v.is_featured) return false;
      } else if (featured === "false" || featured === "0") {
        if (v.is_featured) return false;
      }
      return true;
    });

    filtered.sort((a, b) => {
      if (sortBy === "rating") {
        if (b.rating !== a.rating) return b.rating - a.rating;
        return b.reviews_count - a.reviews_count;
      }
      if (sortBy === "price_asc") return a.price_from_toman - b.price_from_toman;
      if (sortBy === "price_desc") return b.price_from_toman - a.price_from_toman;
      return a.distance_km - b.distance_km;
    });

    return { venues: filtered.map((v) => ({ ...v })), total: filtered.length };
  },

  getVenueById(id: number, date?: string): VenueDetailResponse {
    const venue = store.venues.find((v) => v.id === id);
    if (!venue) {
      throw new ApiError("مجموعه موردنظر یافت نشد.", 404);
    }
    const normalizedDate = normalizePersianText(date || "");
    const bookedSlots = Array.from(
      new Set(
        store.bookings
          .filter(
            (b) =>
              b.venue_id === id &&
              b.status === "confirmed" &&
              (!normalizedDate || b.booking_date === normalizedDate)
          )
          .map((b) => b.slot_label)
      )
    );

    return {
      venue: { ...venue },
      booked_slots: bookedSlots,
    };
  },

  createBooking(req: CreateBookingRequest): CreateBookingResponse {
    const venue = store.venues.find((v) => v.id === req.venue_id);
    if (!venue) {
      throw new ApiError("مجموعه ورزشی یافت نشد.", 404);
    }
    const slotLabel = normalizePersianText(req.slot_label);
    const bookingDate = normalizePersianText(req.booking_date);
    const duplicate = store.bookings.some(
      (b) =>
        b.venue_id === req.venue_id &&
        b.booking_date === bookingDate &&
        b.slot_label === slotLabel &&
        b.status === "confirmed"
    );
    if (duplicate) {
      throw new ApiError("این بازه زمانی در تاریخ انتخاب‌شده قبلاً رزرو شده است.", 409);
    }

    const booking: Booking = {
      id: store.nextBookingId++,
      user_id: 1,
      venue_id: venue.id,
      venue_name: venue.name,
      slot_label: slotLabel,
      booking_date: bookingDate,
      price_toman: venue.price_from_toman,
      price_label: formatToman(venue.price_from_toman),
      status: "confirmed",
      notes: normalizePersianText(req.notes || ""),
    };
    store.bookings.push(booking);
    pushNotification(
      "رزرو زمین ثبت شد",
      `رزرو شما در «${venue.name}» برای تاریخ ${bookingDate} بازه ${slotLabel} ثبت شد.`,
      "booking"
    );

    return {
      booking,
      message: "رزرو با موفقیت ثبت شد.",
    };
  },

  getClubs(params?: { q?: string; sport?: string; city?: string }): ClubsResponse {
    const q = normalizePersianText(params?.q || "");
    const sport = normalizePersianText(params?.sport || "");
    const city = normalizePersianText(params?.city || "");

    const items = store.clubs
      .filter((c) => {
        if (q) {
          const hay = `${c.name} ${c.sport} ${c.city} ${c.description}`;
          if (!hay.includes(q)) return false;
        }
        if (!isAll(sport) && !c.sport.includes(sport)) return false;
        if (!isAll(city) && !c.city.includes(city)) return false;
        return true;
      })
      .sort((a, b) => {
        if (a.is_joined !== b.is_joined) return a.is_joined ? -1 : 1;
        return b.members_count - a.members_count;
      })
      .map((c) => ({ ...c }));

    return { clubs: items, total: items.length };
  },

  toggleJoinClub(id: number): JoinClubResponse {
    const club = store.clubs.find((c) => c.id === id);
    if (!club) {
      throw new ApiError("باشگاه موردنظر یافت نشد.", 404);
    }
    if (club.is_joined) {
      club.is_joined = false;
      club.members_count = Math.max(0, club.members_count - 1);
      return {
        club: { ...club },
        joined: false,
        members_count: club.members_count,
        message: "عضویت شما در باشگاه لغو شد.",
      };
    }
    club.is_joined = true;
    club.members_count += 1;
    return {
      club: { ...club },
      joined: true,
      members_count: club.members_count,
      message: "عضویت شما در باشگاه ثبت شد.",
    };
  },

  getStandings(sport?: string): StandingsResponse {
    const s = normalizePersianText(sport || "");
    const items = store.standings
      .filter((item) => isAll(s) || item.sport.includes(s))
      .sort((a, b) => a.rank - b.rank)
      .map((item) => ({ ...item }));
    return { standings: items, total: items.length };
  },

  getNotifications(unreadOnly?: boolean): NotificationsResponse {
    const list = store.notifications
      .filter((n) => !unreadOnly || !n.is_read)
      .sort((a, b) => {
        if (a.is_read !== b.is_read) return a.is_read ? 1 : -1;
        return b.id - a.id;
      })
      .map((n) => ({ ...n }));

    return {
      notifications: list,
      unread_count: unreadCount(),
      total: list.length,
    };
  },

  markNotificationRead(id: number): MarkNotificationReadResponse {
    const notif = store.notifications.find((n) => n.id === id);
    if (!notif) {
      throw new ApiError("اعلان موردنظر یافت نشد.", 404);
    }
    notif.is_read = true;
    return {
      notification: { ...notif },
      unread_count: unreadCount(),
    };
  },

  markAllNotificationsRead(): MarkAllReadResponse {
    let updated = 0;
    for (const notif of store.notifications) {
      if (!notif.is_read) {
        notif.is_read = true;
        updated += 1;
      }
    }
    return {
      unread_count: 0,
      updated,
      message: "همه اعلان‌ها خوانده شد.",
    };
  },

  getProfile(): ProfileResponse {
    const session = hydrateStoreUserFromSession();
    return {
      user: { ...store.user },
      stats: { ...store.stats },
      badges: store.badges.map((b) => ({ ...b })),
      survey: session?.survey || null,
    };
  },

  updateProfile(req: UpdateProfileRequest): UpdateProfileResponse {
    const session = hydrateStoreUserFromSession();
    if (req.full_name !== undefined) {
      const name = normalizePersianText(req.full_name);
      if (!name) throw new ApiError("نام کامل نمی‌تواند خالی باشد.", 400);
      store.user.full_name = name;
    }
    if (req.city !== undefined) {
      const city = normalizePersianText(req.city);
      if (!city) throw new ApiError("شهر نمی‌تواند خالی باشد.", 400);
      store.user.city = city;
    }
    if (req.bio !== undefined) {
      store.user.bio = normalizePersianText(req.bio);
    }

    if (session) {
      writeDemoSession({
        ...session,
        userOverrides: {
          full_name: store.user.full_name,
          city: store.user.city,
          bio: store.user.bio,
        },
      });
    }

    return {
      user: { ...store.user },
      message: "پروفایل با موفقیت به‌روزرسانی شد.",
    };
  },

  getBadges(): BadgesResponse {
    const badges = store.badges.map((b) => ({ ...b }));
    return {
      badges,
      earned_count: badges.filter((b) => b.earned).length,
      total: badges.length,
    };
  },

  getPerformanceDashboard(range: PerformanceRange = "7d"): PerformanceDashboardResponse {
    hydrateStoreUserFromSession();
    const safeRange: PerformanceRange =
      range === "30d" || range === "90d" ? range : "7d";
    const series = buildSeriesForRange(store.series14d, safeRange);
    const readiness = calculateReadiness(store.todayLog, store.healthProfile);
    const todayLog: DailyHealthLog = {
      ...store.todayLog,
      readiness_score: readiness.score,
    };

    const totalDistance = Number(
      series.reduce((sum, p) => sum + p.distance_km, 0).toFixed(1)
    );
    const totalCalories = Math.round(
      series.reduce((sum, p) => sum + p.calories, 0)
    );
    const totalMinutes = Math.round(
      series.reduce((sum, p) => sum + p.active_minutes, 0)
    );
    const totalWorkouts = series.reduce((sum, p) => sum + p.workouts_count, 0);
    const totalElevation = store.workouts.reduce(
      (sum, w) => sum + w.elevation_gain_m,
      0
    );
    const avgReadiness = Math.round(
      series.reduce((sum, p) => sum + p.readiness_score, 0) / Math.max(1, series.length)
    );
    const avgSleep = Number(
      (
        series.reduce((sum, p) => sum + p.sleep_hours, 0) /
        Math.max(1, series.length)
      ).toFixed(1)
    );
    const weeklyCompleted = store.series14d
      .slice(-7)
      .reduce((sum, p) => sum + p.active_minutes, 0);

    // Aggregate sport breakdown from workouts + baseline court sessions
    const sportMap = new Map<string, { minutes: number; calories: number; sessions: number; color: string }>();
    const palette = ["#C7F636", "#0066FF", "#22C55E", "#F59E0B", "#A855F7"];
    const baseSports: Array<{ sport: string; min: number; cal: number; sess: number }> = [
      { sport: "پدل", min: 135, cal: 680, sess: 2 },
      { sport: "دویدن", min: 83, cal: 1115, sess: 3 },
      { sport: "تناسب اندام و HIIT", min: 45, cal: 345, sess: 2 },
      { sport: "دوچرخه‌سواری", min: 38, cal: 284, sess: 1 },
    ];
    baseSports.forEach((b, idx) => {
      sportMap.set(b.sport, {
        minutes: b.min,
        calories: b.cal,
        sessions: b.sess,
        color: palette[idx % palette.length],
      });
    });
    for (const w of store.workouts) {
      if (w.id >= 106) {
        const prev = sportMap.get(w.sport) || {
          minutes: 0,
          calories: 0,
          sessions: 0,
          color: palette[sportMap.size % palette.length],
        };
        sportMap.set(w.sport, {
          ...prev,
          minutes: prev.minutes + Math.max(1, Math.round(w.duration_sec / 60)),
          calories: prev.calories + w.calories,
          sessions: prev.sessions + 1,
        });
      }
    }
    const totalSportMin = Math.max(
      1,
      Array.from(sportMap.values()).reduce((s, v) => s + v.minutes, 0)
    );
    const sportBreakdown: SportBreakdownItem[] = Array.from(sportMap.entries()).map(
      ([sport, v]) => ({
        sport,
        minutes: v.minutes,
        calories: v.calories,
        sessions: v.sessions,
        percent: Math.round((v.minutes / totalSportMin) * 100),
        color_hex: v.color,
      })
    );

    const series30 = buildSeriesForRange(store.series14d, "30d");
    const heatmap = buildConsistencyHeatmap(series30);
    const hrZones = calculateKarvonenZones(
      store.healthProfile.age,
      store.healthProfile.resting_hr
    );

    return {
      range: safeRange,
      health_profile: enrichHealthProfile(store.healthProfile),
      today_log: todayLog,
      readiness_score: readiness.score,
      readiness_label: readiness.label,
      readiness_advice: readiness.advice,
      hr_zones: hrZones,
      summary: {
        total_distance_km: totalDistance,
        total_calories: totalCalories,
        total_active_minutes: totalMinutes,
        total_workouts: Math.max(totalWorkouts, store.workouts.length),
        total_elevation_m: totalElevation,
        current_streak_days: 6,
        weekly_goal_minutes: 300,
        weekly_completed_minutes: weeklyCompleted,
        avg_readiness: avgReadiness,
        avg_sleep_hours: avgSleep,
      },
      series,
      sport_breakdown: sportBreakdown,
      consistency_heatmap: heatmap,
      recent_workouts: store.workouts.map((w) => ({
        ...w,
        route_points: w.route_points.map((pt) => ({ ...pt })),
      })),
      tabata_presets: store.tabataPresets.map((p) => ({
        ...p,
        exercises: [...p.exercises],
      })),
    };
  },

  updateHealthProfile(req: UpdateHealthProfileRequest): UpdateHealthProfileResponse {
    hydrateStoreUserFromSession();
    if (req.age < 12 || req.age > 95) {
      throw new ApiError("سن باید بین ۱۲ تا ۹۵ سال باشد.", 400);
    }
    if (req.height_cm < 110 || req.height_cm > 235) {
      throw new ApiError("قد باید بین ۱۱۰ تا ۲۳۵ سانتی‌متر باشد.", 400);
    }
    if (req.weight_kg < 30 || req.weight_kg > 220) {
      throw new ApiError("وزن باید بین ۳۰ تا ۲۲۰ کیلوگرم باشد.", 400);
    }
    if (req.resting_hr < 35 || req.resting_hr > 120) {
      throw new ApiError("ضربان قلب استراحت باید بین ۳۵ تا ۱۲۰ باشد.", 400);
    }

    store.healthProfile = enrichHealthProfile({
      ...store.healthProfile,
      age: Math.round(req.age),
      gender: req.gender || store.healthProfile.gender,
      height_cm: Number(req.height_cm),
      weight_kg: Number(req.weight_kg),
      target_weight_kg: req.target_weight_kg
        ? Number(req.target_weight_kg)
        : store.healthProfile.target_weight_kg,
      resting_hr: Math.round(req.resting_hr),
      injuries:
        req.injuries !== undefined
          ? normalizePersianText(req.injuries)
          : store.healthProfile.injuries,
      daily_steps_goal: req.daily_steps_goal ?? store.healthProfile.daily_steps_goal,
      daily_water_goal_ml:
        req.daily_water_goal_ml ?? store.healthProfile.daily_water_goal_ml,
      daily_sleep_goal_hours:
        req.daily_sleep_goal_hours ?? store.healthProfile.daily_sleep_goal_hours,
      updated_at: "هم‌اکنون",
    });

    const todayIdx = store.series14d.length - 1;
    if (todayIdx >= 0) {
      store.series14d[todayIdx].weight_kg = store.healthProfile.weight_kg;
    }

    const hrZones = calculateKarvonenZones(
      store.healthProfile.age,
      store.healthProfile.resting_hr
    );

    return {
      health_profile: { ...store.healthProfile },
      hr_zones: hrZones,
      message: "پروفایل بدنی و ۵ ناحیه ضربان قلب کاروونن به‌روزرسانی شد.",
    };
  },

  logDailyHealth(req: LogDailyHealthRequest): LogDailyHealthResponse {
    hydrateStoreUserFromSession();
    const updatedLog: DailyHealthLog = {
      ...store.todayLog,
      date: req.date || store.todayLog.date,
      sleep_hours: Math.max(0, Math.min(16, Number(req.sleep_hours))),
      sleep_quality: Math.max(1, Math.min(5, Math.round(req.sleep_quality))),
      water_ml: Math.max(0, Math.min(8000, Math.round(req.water_ml))),
      steps_count: Math.max(0, Math.min(60000, Math.round(req.steps_count))),
      mood: Math.max(1, Math.min(5, Math.round(req.mood))),
      soreness: Math.max(1, Math.min(5, Math.round(req.soreness))),
      stress: Math.max(1, Math.min(5, Math.round(req.stress))),
      resting_hr: req.resting_hr ?? store.todayLog.resting_hr,
      weight_kg: req.weight_kg ?? store.todayLog.weight_kg,
      notes: req.notes !== undefined ? normalizePersianText(req.notes) : store.todayLog.notes,
      readiness_score: 0,
    };

    const readiness = calculateReadiness(updatedLog, store.healthProfile);
    updatedLog.readiness_score = readiness.score;
    store.todayLog = updatedLog;

    if (req.weight_kg) {
      store.healthProfile = enrichHealthProfile({
        ...store.healthProfile,
        weight_kg: req.weight_kg,
      });
    }
    if (req.resting_hr) {
      store.healthProfile = enrichHealthProfile({
        ...store.healthProfile,
        resting_hr: req.resting_hr,
      });
    }

    const lastPoint = store.series14d[store.series14d.length - 1];
    if (lastPoint) {
      lastPoint.sleep_hours = updatedLog.sleep_hours;
      lastPoint.water_ml = updatedLog.water_ml;
      lastPoint.steps_count = updatedLog.steps_count;
      lastPoint.readiness_score = readiness.score;
      if (updatedLog.weight_kg) {
        lastPoint.weight_kg = updatedLog.weight_kg;
      }
    }

    return {
      today_log: { ...updatedLog },
      readiness_score: readiness.score,
      readiness_label: readiness.label,
      readiness_advice: readiness.advice,
      message: "چک‌این روزانه سلامت ثبت و شاخص آمادگی محاسبه شد.",
    };
  },

  getWorkouts(): WorkoutsResponse {
    hydrateStoreUserFromSession();
    return {
      workouts: store.workouts.map((w) => ({
        ...w,
        route_points: w.route_points.map((pt) => ({ ...pt })),
      })),
      total: store.workouts.length,
    };
  },

  getWorkoutById(id: number): WorkoutDetailResponse {
    const workout = store.workouts.find((w) => w.id === id);
    if (!workout) {
      throw new ApiError("تمرین موردنظر یافت نشد.", 404);
    }
    return {
      workout: {
        ...workout,
        route_points: workout.route_points.map((pt) => ({ ...pt })),
      },
    };
  },

  createWorkout(req: CreateWorkoutRequest): CreateWorkoutResponse {
    hydrateStoreUserFromSession();
    const title = normalizePersianText(req.title || "").trim();
    if (!title) {
      throw new ApiError("لطفاً عنوان تمرین را وارد کنید.", 400);
    }
    const durationSec = Math.max(10, Math.round(req.duration_sec));
    const distanceKm = Number(Math.max(0, req.distance_km).toFixed(2));
    const avgPace =
      req.avg_pace_sec_per_km ??
      (distanceKm > 0.05 ? Math.round(durationSec / distanceKm) : undefined);
    const activeMinutes = Math.max(1, Math.round(durationSec / 60));
    const trainingLoad = Math.round(activeMinutes * (Math.max(1, Math.min(10, req.rpe)) / 6) * 1.4);

    const workout: Workout = {
      id: store.nextWorkoutId++,
      user_id: store.user.id,
      title,
      sport: normalizePersianText(req.sport || "دویدن"),
      workout_type: req.workout_type || "outdoor_gps",
      date_label: "امروز • هم‌اکنون",
      start_time_label: "هم‌اکنون",
      duration_sec: durationSec,
      distance_km: distanceKm,
      elevation_gain_m: Math.round(Math.max(0, req.elevation_gain_m || 0)),
      calories: Math.round(Math.max(5, req.calories || activeMinutes * 8)),
      avg_hr: req.avg_hr ?? 148,
      max_hr: req.max_hr ?? 172,
      avg_pace_sec_per_km: avgPace,
      rpe: Math.max(1, Math.min(10, Math.round(req.rpe || 7))),
      feeling: req.feeling ? normalizePersianText(req.feeling) : "عالی",
      gear: req.gear ? normalizePersianText(req.gear) : undefined,
      notes: req.notes ? normalizePersianText(req.notes) : undefined,
      city: req.city ? normalizePersianText(req.city) : store.user.city,
      route_name: req.route_name ? normalizePersianText(req.route_name) : undefined,
      route_points: (req.route_points || []).map((pt) => ({ ...pt })),
      kudos_count: 1,
      has_kudos: true,
      training_load: trainingLoad,
      tabata_summary: req.tabata_summary,
      created_at: "هم‌اکنون",
    };

    store.workouts.unshift(workout);
    const lastPoint = store.series14d[store.series14d.length - 1];
    if (lastPoint) {
      lastPoint.distance_km = Number((lastPoint.distance_km + distanceKm).toFixed(1));
      lastPoint.calories += workout.calories;
      lastPoint.active_minutes += activeMinutes;
      lastPoint.training_load += trainingLoad;
      lastPoint.workouts_count += 1;
    }

    store.stats.matches_played += 1;
    store.stats.hours_on_court += Math.max(1, Math.round(durationSec / 3600));

    pushNotification(
      "تمرین جدید در کارنامه ثبت شد",
      `تمرین «${title}» (${toPersianDigits(workout.calories)} کیلوکالری) به پروفایل عملکرد شما اضافه شد.`,
      "stats"
    );

    return {
      workout: {
        ...workout,
        route_points: workout.route_points.map((pt) => ({ ...pt })),
      },
      message: "تمرین با موفقیت در کارنامه ورزشی شما ثبت شد.",
    };
  },

  toggleWorkoutKudos(id: number): ToggleKudosResponse {
    const workout = store.workouts.find((w) => w.id === id);
    if (!workout) {
      throw new ApiError("تمرین موردنظر یافت نشد.", 404);
    }
    if (workout.has_kudos) {
      workout.has_kudos = false;
      workout.kudos_count = Math.max(0, workout.kudos_count - 1);
      return {
        workout_id: id,
        kudos_count: workout.kudos_count,
        has_kudos: false,
        message: "تشویق (کودوس) برداشته شد.",
      };
    }
    workout.has_kudos = true;
    workout.kudos_count += 1;
    return {
      workout_id: id,
      kudos_count: workout.kudos_count,
      has_kudos: true,
      message: "تشویق شما برای این تمرین ثبت شد!",
    };
  },

  createTabataPreset(req: CreateTabataPresetRequest): CreateTabataPresetResponse {
    const name = normalizePersianText(req.name || "").trim();
    if (!name) {
      throw new ApiError("نام برنامه تاباتا نمی‌تواند خالی باشد.", 400);
    }
    const preset: TabataPreset = {
      id: `custom-${store.nextTabataPresetId++}`,
      name,
      description: req.description
        ? normalizePersianText(req.description)
        : "برنامه تناوبی اختصاصی ساخته‌شده توسط شما",
      prepare_sec: Math.max(3, Math.round(req.prepare_sec || 10)),
      work_sec: Math.max(5, Math.round(req.work_sec || 20)),
      rest_sec: Math.max(3, Math.round(req.rest_sec || 10)),
      rounds: Math.max(1, Math.round(req.rounds || 8)),
      cycles: Math.max(1, Math.round(req.cycles || 1)),
      cycle_rest_sec: Math.max(5, Math.round(req.cycle_rest_sec || 45)),
      met_value: 9.2,
      exercises:
        req.exercises && req.exercises.length > 0
          ? req.exercises.map((e) => normalizePersianText(e))
          : ["حرکت تناوبی ۱", "حرکت تناوبی ۲", "حرکت تناوبی ۳", "حرکت تناوبی ۴"],
      is_custom: true,
    };
    store.tabataPresets.unshift(preset);
    return {
      preset: { ...preset, exercises: [...preset.exercises] },
      message: `برنامه «${name}» به فهرست تاباتای شما اضافه شد.`,
    };
  },

  syncTelemetrySessions(req: SyncTelemetryRequest): SyncTelemetryResponse {
    hydrateStoreUserFromSession();
    const inputs = req.sessions || [];
    if (inputs.length === 0) {
      throw new ApiError("حداقل یک جلسه تله‌متری برای همگام‌سازی لازم است.", 400);
    }

    const synced: TelemetrySession[] = [];
    for (const item of inputs) {
      const perms = item.sensor_permissions;
      if (
        !perms ||
        (!perms.granted && !perms.location && !perms.motion && !perms.heart_rate && !perms.activity)
      ) {
        throw new ApiError("تاییدیه دسترسی حسگرها برای همگام‌سازی الزامی است.", 400);
      }

      const existing = store.telemetrySessions.find(
        (s) => s.client_local_id === item.client_local_id
      );
      if (existing) {
        synced.push({ ...existing });
        continue;
      }

      const created: TelemetrySession = {
        id: store.nextTelemetryId++,
        user_id: store.user.id,
        client_local_id: item.client_local_id,
        workout_id: item.workout_id ?? null,
        training_mode: item.training_mode,
        sport: normalizePersianText(item.sport || "تمرین"),
        title: normalizePersianText(item.title || "جلسه پایش زنده"),
        started_at: item.started_at,
        ended_at: item.ended_at,
        duration_sec: Math.max(1, Math.round(item.duration_sec)),
        sensor_permissions: { ...perms },
        avg_hr: Math.round(item.avg_hr),
        max_hr: Math.round(item.max_hr),
        est_spo2: Number(item.est_spo2),
        peak_g_force: Number(item.peak_g_force),
        avg_cadence: Math.round(item.avg_cadence),
        steps_count: Math.round(item.steps_count),
        distance_km: Number(item.distance_km),
        calories_kcal: Math.round(item.calories_kcal),
        strain_score: Math.round(item.strain_score),
        anomaly_detected: Boolean(item.anomaly_detected),
        anomaly_summary: normalizePersianText(item.anomaly_summary || ""),
        vital_samples: (item.vital_samples || []).map((v) => ({ ...v })),
        summary_metrics: { ...(item.summary_metrics || {}) },
        device_source: item.device_source || "phone_sensors",
        created_at: "هم‌اکنون",
      };
      store.telemetrySessions.unshift(created);
      synced.push({ ...created });

      if (item.create_workout) {
        store.workouts.unshift({
          id: store.nextWorkoutId++,
          user_id: store.user.id,
          title: created.title,
          sport: created.sport,
          workout_type: created.training_mode === "hiit_tabata" ? "tabata_hiit" : "outdoor_gps",
          date_label: "امروز • هم‌اکنون",
          start_time_label: "هم‌اکنون",
          duration_sec: created.duration_sec,
          distance_km: created.distance_km,
          elevation_gain_m: 0,
          calories: created.calories_kcal,
          avg_hr: created.avg_hr,
          max_hr: created.max_hr,
          rpe: item.rpe ?? 7,
          notes: item.notes ? normalizePersianText(item.notes) : undefined,
          city: store.user.city,
          route_points: [],
          kudos_count: 1,
          has_kudos: true,
          training_load: created.strain_score,
          created_at: "هم‌اکنون",
        });
      }
    }

    return {
      synced_count: synced.length,
      sessions: synced,
      message: `${toPersianDigits(synced.length)} جلسه تله‌متری با موفقیت در ابر همگام‌سازی شد.`,
    };
  },

  getTelemetrySessions(trainingMode?: string): TelemetryListResponse {
    hydrateStoreUserFromSession();
    const list = trainingMode
      ? store.telemetrySessions.filter((s) => s.training_mode === trainingMode)
      : store.telemetrySessions;
    return {
      sessions: list.map((s) => ({
        ...s,
        vital_samples: s.vital_samples.map((v) => ({ ...v })),
      })),
      total: list.length,
    };
  },

  getDoctors(params?: {
    sport?: string;
    city?: string;
    specialty?: string;
  }): DoctorsListResponse {
    const sport = normalizePersianText(params?.sport || "");
    const city = normalizePersianText(params?.city || "");
    const specialty = normalizePersianText(params?.specialty || "");

    const filtered = store.doctors.filter((doc) => {
      if (!isAll(sport)) {
        const matchSport =
          doc.supported_sports.some((s) => normalizePersianText(s).includes(sport)) ||
          normalizePersianText(doc.specialty + " " + doc.bio).includes(sport);
        if (!matchSport) return false;
      }
      if (!isAll(city)) {
        const root = cityRoot(city);
        if (
          !normalizePersianText(doc.city).includes(city) &&
          (!root || !normalizePersianText(doc.city).includes(root))
        ) {
          return false;
        }
      }
      if (!isAll(specialty)) {
        const hay = normalizePersianText(`${doc.specialty} ${doc.bio} ${doc.clinic_name}`);
        if (!hay.includes(specialty)) return false;
      }
      return true;
    });

    return {
      doctors: filtered.map((d) => ({ ...d, supported_sports: [...d.supported_sports] })),
      total: filtered.length,
    };
  },

  registerDoctor(req: RegisterDoctorRequest): RegisterDoctorResponse {
    const session = hydrateStoreUserFromSession();
    const code = normalizePersianText(req.medical_council_code || "");
    const specialty = normalizePersianText(req.specialty || "");
    const clinicName = normalizePersianText(req.clinic_name || "");
    if (!code) throw new ApiError("کد نظام پزشکی الزامی است.", 400);
    if (!specialty) throw new ApiError("تخصص پزشکی الزامی است.", 400);
    if (!clinicName) throw new ApiError("نام کلینیک یا مطب الزامی است.", 400);

    const fullName = normalizePersianText(req.full_name || "") || store.user.full_name;
    const city = normalizePersianText(req.city || "") || store.user.city;
    const fee = Math.max(0, Math.round(req.consultation_fee_toman || 450000));

    const dp: DoctorProfile = {
      user_id: store.user.id,
      full_name: fullName,
      email: store.user.email,
      medical_council_code: code,
      specialty,
      clinic_name: clinicName,
      city,
      bio: normalizePersianText(req.bio || store.user.bio),
      supported_sports: req.supported_sports?.length
        ? req.supported_sports.map((s) => normalizePersianText(s))
        : ["پدل", "دویدن"],
      years_experience: Math.max(0, Math.round(req.years_experience || 5)),
      consultation_fee_toman: fee,
      consultation_fee_label: formatToman(fee),
      rating: 4.9,
      is_verified: true,
      accepts_emergency: req.accepts_emergency ?? true,
      avatar_url: req.avatar_url || store.user.avatar_url,
      updated_at: "هم‌اکنون",
    };

    store.user.full_name = fullName;
    store.user.city = city;
    store.user.role = "doctor";
    store.user.doctor_profile = dp;

    const idx = store.doctors.findIndex((d) => d.user_id === dp.user_id);
    if (idx >= 0) {
      store.doctors[idx] = dp;
    } else {
      store.doctors.unshift(dp);
    }

    if (session) {
      writeDemoSession({
        ...session,
        userOverrides: {
          ...session.userOverrides,
          full_name: store.user.full_name,
          city: store.user.city,
          role: "doctor",
          doctor_profile: dp,
        },
      });
    }

    pushNotification(
      "ثبت‌نام پزشک تایید شد",
      `پروفایل پزشکی شما با کد نظام پزشکی ${code} در ${clinicName} ثبت و فعال شد.`,
      "system"
    );

    return {
      user: { ...store.user },
      doctor_profile: { ...dp },
      message: "پروفایل پزشک متخصص با موفقیت ثبت و فعال شد.",
    };
  },

  reportInjury(req: CreateInjuryReportRequest): CreateInjuryReportResponse {
    hydrateStoreUserFromSession();
    const doc =
      store.doctors.find((d) => d.user_id === req.doctor_user_id) ||
      store.doctors[0];
    if (!doc) {
      throw new ApiError("پزشک انتخاب‌شده یافت نشد.", 404);
    }
    const area = normalizePersianText(req.injured_area || "");
    if (!area) {
      throw new ApiError("ناحیه آسیب‌دیده الزامی است.", 400);
    }

    const matchingGear = store.gearItems.filter(
      (g) =>
        g.injury_tags.some((t) => area.includes(t) || t.includes(area)) ||
        g.training_modes.includes(req.training_mode)
    ).slice(0, 3);

    const report: InjuryReport = {
      id: store.nextInjuryId++,
      athlete_user_id: store.user.id,
      athlete_name: store.user.full_name,
      athlete_email: store.user.email,
      athlete_city: store.user.city,
      doctor_user_id: doc.user_id,
      doctor_name: doc.full_name,
      doctor_specialty: doc.specialty,
      clinic_name: doc.clinic_name,
      telemetry_session_id: req.telemetry_session_id ?? null,
      client_local_id: req.client_local_id,
      training_mode: req.training_mode,
      sport: normalizePersianText(req.sport || "تمرین"),
      injured_area: area,
      severity: req.severity || "moderate",
      pain_level: Math.max(1, Math.min(10, Math.round(req.pain_level || 5))),
      trigger_type: req.trigger_type || "manual",
      description: normalizePersianText(req.description || ""),
      peak_g_force: req.peak_g_force ?? 1.4,
      hr_at_incident: req.hr_at_incident ?? 148,
      gps_lat: req.gps_lat ?? 35.78285,
      gps_lng: req.gps_lng ?? 51.37736,
      attached_telemetry: req.attached_telemetry || {},
      attached_health_snapshot: req.attached_health_snapshot || {
        age: store.healthProfile.age,
        weight_kg: store.healthProfile.weight_kg,
        resting_hr: store.healthProfile.resting_hr,
        max_hr: store.healthProfile.max_hr,
        latest_readiness_score: store.todayLog.readiness_score,
      },
      status: "pending_review",
      doctor_diagnosis: "",
      doctor_rehab_plan: "",
      rest_days: 0,
      safe_max_hr: 140,
      safe_max_g_force: 1.8,
      recommended_gear_ids: matchingGear.map((g) => g.id),
      recommended_gear: matchingGear,
      created_at: "هم‌اکنون",
    };

    store.injuryReports.unshift(report);
    pushNotification(
      "گزارش آسیب‌دیدگی ارسال شد",
      `پرونده آسیب «${area}» برای ${doc.full_name || "پزشک ورزشی"} ثبت و ارسال شد.`,
      "system"
    );

    return {
      injury_report: report,
      recommended_gear: matchingGear,
      message: `گزارش آسیب‌دیدگی با داده‌های حسگر برای ${doc.full_name || "پزشک"} ارسال شد.`,
    };
  },

  getInjuries(): InjuryListResponse {
    hydrateStoreUserFromSession();
    const list = store.injuryReports.map((rep) => ({
      ...rep,
      recommended_gear:
        rep.recommended_gear ||
        store.gearItems.filter((g) => rep.recommended_gear_ids.includes(g.id)),
    }));
    return {
      injuries: list,
      total: list.length,
    };
  },

  getDoctorCases(): DoctorCasesResponse {
    hydrateStoreUserFromSession();
    const isDoc = store.user.role === "doctor";
    const cases = isDoc
      ? store.injuryReports.map((rep) => ({
          ...rep,
          recommended_gear:
            rep.recommended_gear ||
            store.gearItems.filter((g) => rep.recommended_gear_ids.includes(g.id)),
        }))
      : [];
    return {
      cases,
      total: cases.length,
      is_doctor: isDoc,
    };
  },

  respondToDoctorCase(
    id: number,
    req: DoctorCaseRespondRequest
  ): DoctorCaseRespondResponse {
    hydrateStoreUserFromSession();
    if (store.user.role !== "doctor") {
      throw new ApiError("شما دسترسی لازم برای انجام این عملیات پزشکی را ندارید.", 403);
    }
    const idx = store.injuryReports.findIndex((r) => r.id === id);
    if (idx < 0) {
      throw new ApiError("پرونده آسیب یافت نشد.", 404);
    }

    const gear = store.gearItems.filter((g) =>
      (req.recommended_gear_ids || []).includes(g.id)
    );

    const updated: InjuryReport = {
      ...store.injuryReports[idx],
      status: req.status || "in_rehab",
      doctor_diagnosis: normalizePersianText(req.doctor_diagnosis || ""),
      doctor_rehab_plan: normalizePersianText(req.doctor_rehab_plan || ""),
      rest_days: Math.max(0, Math.round(req.rest_days || 0)),
      safe_max_hr: Math.max(90, Math.round(req.safe_max_hr || 135)),
      safe_max_g_force: Number(Math.max(1.0, req.safe_max_g_force || 1.8).toFixed(2)),
      recommended_gear_ids: req.recommended_gear_ids || [],
      recommended_gear: gear,
      responded_at: "هم‌اکنون",
    };
    store.injuryReports[idx] = updated;

    return {
      case: updated,
      message: "تشخیص پزشکی و برنامه بازتوانی با موفقیت ثبت و برای ورزشکار ارسال شد.",
    };
  },

  getGear(params?: {
    training_mode?: string;
    sport?: string;
    injury_tag?: string;
    q?: string;
  }): GearListResponse {
    const mode = (params?.training_mode || "").trim();
    const sport = normalizePersianText(params?.sport || "");
    const injuryTag = normalizePersianText(params?.injury_tag || "");
    const q = normalizePersianText(params?.q || "").toLowerCase();

    const items = store.gearItems.filter((item) => {
      if (mode && !item.training_modes.includes(mode)) return false;
      if (!isAll(sport)) {
        if (
          !normalizePersianText(item.sport).includes(sport) &&
          !normalizePersianText(item.sport).includes("همه")
        ) {
          return false;
        }
      }
      if (!isAll(injuryTag)) {
        if (
          !item.injury_tags.some((t) =>
            normalizePersianText(t).includes(injuryTag)
          )
        ) {
          return false;
        }
      }
      if (q) {
        const hay = normalizePersianText(
          `${item.name} ${item.brand} ${item.category} ${item.why_needed} ${item.sport}`
        ).toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    return {
      items: items.map((g) => ({
        ...g,
        training_modes: [...g.training_modes],
        injury_tags: [...g.injury_tags],
        features: [...g.features],
      })),
      total: items.length,
    };
  },

  createGearOrder(req: CreateGearOrderRequest): CreateGearOrderResponse {
    hydrateStoreUserFromSession();
    if (!req.items || req.items.length === 0) {
      throw new ApiError("سبد خرید تجهیزات خالی است.", 400);
    }
    if (!req.shipping_address?.trim()) {
      throw new ApiError("نشانی ارسال سفارش الزامی است.", 400);
    }

    let total = 0;
    const orderItems: GearOrderItem[] = [];
    for (const line of req.items) {
      const gear = store.gearItems.find((g) => g.id === line.gear_id);
      if (!gear) continue;
      const qty = Math.max(1, Math.round(line.quantity));
      const subtotal = gear.price_toman * qty;
      total += subtotal;
      orderItems.push({
        gear_id: gear.id,
        quantity: qty,
        name: gear.name,
        unit_price_toman: gear.price_toman,
        subtotal_toman: subtotal,
        price_label: formatToman(subtotal),
        image_url: gear.image_url,
      });
    }

    const order: GearOrder = {
      id: store.nextGearOrderId++,
      user_id: store.user.id,
      training_mode: req.training_mode || "",
      total_toman: total,
      total_label: formatToman(total),
      city: normalizePersianText(req.city || store.user.city),
      shipping_address: normalizePersianText(req.shipping_address),
      notes: normalizePersianText(req.notes || ""),
      status: "registered",
      items: orderItems,
      created_at: "هم‌اکنون",
    };
    store.gearOrders.unshift(order);

    return {
      order,
      message: "سفارش تجهیزات ورزشی شما با موفقیت ثبت شد.",
    };
  },

  getGearOrders(): GearOrdersResponse {
    hydrateStoreUserFromSession();
    return {
      orders: store.gearOrders.map((o) => ({ ...o, items: [...o.items] })),
      total: store.gearOrders.length,
    };
  },
};
