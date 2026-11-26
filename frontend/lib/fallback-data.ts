import { ApiError } from "./api";
import { formatToman, normalizePersianText, toEnglishDigits, toPersianDigits } from "./persian";
import type {
  ActivitiesResponse,
  Activity,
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
  CustomizedOffer,
  HomeResponse,
  JoinActivityResponse,
  JoinClubResponse,
  LogoutResponse,
  MarkAllReadResponse,
  MarkNotificationReadResponse,
  Notification,
  NotificationsResponse,
  OffersResponse,
  ProfileResponse,
  RequestOtpRequest,
  RequestOtpResponse,
  Standing,
  StandingsResponse,
  SubmitSurveyRequest,
  SubmitSurveyResponse,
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
  nextActivityId: number;
  nextBookingId: number;
  nextNotificationId: number;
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
    nextActivityId: 7,
    nextBookingId: 2,
    nextNotificationId: 13,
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
      completed_at: "هم‌اکنون",
    };

    store.user.full_name = fullName;
    store.user.city = city;
    store.user.survey_completed = true;
    store.user.bio = `علاقه‌مند به ${survey.favorite_sports.slice(0, 3).join("، ")} • هدف: ${survey.goal}`;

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
};
