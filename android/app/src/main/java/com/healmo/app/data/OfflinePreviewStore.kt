package com.healmo.app.data

import com.healmo.app.rust.HealmoRustBridge
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class OfflinePreviewStore {
    private var currentEmail: String = ""
    private var lastGeneratedOtp: String = "4826"
    private var sessionToken: String? = null
    private var surveyCompleted: Boolean = false
    private var currentSurvey: UserSurvey? = null

    private var user = User(
        id = 1L,
        email = "",
        fullName = "آرمان کاظمی",
        city = "تهران، سعادت‌آباد",
        bio = "هفته‌ای دو بار بازی می‌کنم. عاشق پدل دو نفره و تمرینات گروهی در هیلمو.",
        avatarUrl = "/images/avatar-user.jpg",
        bannerUrl = "/images/profile-skyline.svg",
        onboardingCompleted = false,
        surveyCompleted = false,
    )

    private var stats = UserStats(
        userId = 1L,
        matchesPlayed = 18,
        hoursOnCourt = 27,
        onTimeRate = 92,
        noShowRate = 1,
    )

    private val badges = mutableListOf(
        Badge(1, "streak-3-weeks", "استمرار ۳ هفته‌ای", "شرکت در حداقل دو فعالیت ورزشی طی سه هفته پیاپی", "flame", "#F97316", "۳ هفته فعالیت مداوم", true, "۱۴۰۵/۰۸/۲۴"),
        Badge(2, "early-bird", "سحرخیز", "ثبت پنج حضور در تمرین‌ها و بازی‌های پیش از ساعت ۹ صبح", "sun", "#EAB308", "۵ جلسه صبحگاهی", true, "۱۴۰۵/۰۸/۱۰"),
        Badge(3, "zero-no-shows", "بدون غیبت", "حضور به‌موقع در ۱۵ رویداد متوالی بدون لغو لحظه‌آخری", "shield-check", "#8B5CF6", "۱۵ حضور بدون غیبت", true, "۱۴۰۵/۰۹/۰۱"),
        Badge(4, "padel-regular", "بازیکن ثابت پدل", "ثبت ۲۰ مسابقه پدل دونفره در زمین‌های مختلف تهران", "trophy", "#A3E635", "۲۰ بازی پدل", false, null),
        Badge(5, "club-captain", "پایه باشگاه", "عضویت فعال در سه باشگاه ورزشی و شرکت در تمرین‌های گروهی", "users", "#38BDF8", "عضویت در ۳ باشگاه", false, null),
        Badge(6, "court-host", "میزبان فعال", "میزبانی پنج رویداد ورزشی با امتیاز رضایت بالای ۴.۵", "sparkles", "#EC4899", "میزبانی ۵ رویداد", false, null),
    )

    private val activities = mutableListOf(
        Activity(1, "بازی دوستانه پدل دونفره", "پدل", "دوشنبه ۱۲ آذر", "۱۹:۰۰ تا ۲۰:۳۰", "مجموعه پدل و تنیس سعادت‌آباد", "تهران، سعادت‌آباد", 280000, "۲۸۰٬۰۰۰ تومان / نفر", 3, 4, "سطح متوسط", 1L, "آرمان کاظمی", "/images/activity-padel.svg", "بازی دو ست کامل پدل در زمین روباز با توپ نو و گرم‌کردن ۱۰ دقیقه‌ای.", true, true),
        Activity(2, "تمرین صبحگاهی موبیلیتی و یوگا", "یوگا و تندرستی", "سه‌شنبه ۱۳ آذر", "۰۷:۳۰ تا ۰۸:۳۰", "استودیو تندرستی آرامش شهرک غرب", "تهران، شهرک غرب", 190000, "۱۹۰٬۰۰۰ تومان / نفر", 8, 12, "همه سطوح", null, "سارا شریفی", "/images/activity-wellness.jpg", "جلسه کششی و تنفسی برای بهبود انعطاف مفاصل پیش از شروع روز کاری.", true, false),
        Activity(3, "رقابت سه‌ست پدل عصرگاهی", "پدل", "چهارشنبه ۱۴ آذر", "۱۸:۰۰ تا ۱۹:۳۰", "استادیوم روباز پدل انقلاب", "تهران، سئول", 320000, "۳۲۰٬۰۰۰ تومان / نفر", 2, 4, "سطح پیشرفته", null, "کسری رفیعی", "/images/activity-padel.svg", "بازی پرسرعت برای بازیکنان مسلط به ضربات شیشه و والی.", true, false),
        Activity(4, "فوتسال دوستانه ۶ به ۶", "فوتسال", "پنج‌شنبه ۱۵ آذر", "۲۰:۰۰ تا ۲۱:۳۰", "مجموعه ورزشی ارم نیاوران", "تهران، نیاوران", 210000, "۲۱۰٬۰۰۰ تومان / نفر", 10, 12, "همه سطوح", null, "نیما فرهادی", "/images/activity-wellness.jpg", "نوبت ۹۰ دقیقه‌ای در سالن سرپوشیده همراه با جلیقه تیمی.", true, false),
        Activity(5, "تمرین گروهی پیلاتس و هسته بدن", "پیلاتس", "جمعه ۱۶ آذر", "۱۰:۰۰ تا ۱۱:۰۰", "استودیو حرکت و تندرستی الهیه", "تهران، الهیه", 240000, "۲۴۰٬۰۰۰ تومان / نفر", 6, 10, "مقدماتی تا متوسط", null, "مهسا توکلی", "/images/activity-wellness.jpg", "تمرین کنترل‌محور روی مت با تمرکز بر ثبات ستون فقرات و تعادل.", false, false),
        Activity(6, "مینی‌تورنمنت پدل آخر هفته", "پدل", "جمعه ۱۶ آذر", "۱۶:۰۰ تا ۱۸:۰۰", "پدل کلاب فرمانیه", "تهران، فرمانیه", 350000, "۳۵۰٬۰۰۰ تومان / نفر", 6, 8, "سطح متوسط", null, "پویا زندی", "/images/activity-padel.svg", "دورهمی چرخشی به سبک آمریکانو با چهار تیم و ثبت امتیاز در جدول.", true, false),
    )

    private val venues = mutableListOf(
        Venue(1, "مجموعه پدل و تنیس سعادت‌آباد", "تهران، سعادت‌آباد", "سعادت‌آباد", "بلوار دریا، نبش خیابان مطهری شمالی، پلاک ۱۴", 1.2, "۱.۲ کیلومتر", 4.8, 124, 850000, "شروع از ۸۵۰٬۰۰۰ تومان / ساعت", listOf("پدل", "تنیس"), listOf("پارکینگ اختصاصی", "رختکن و دوش", "کافه ورزشی", "اجاره راکت"), listOf("۰۸:۰۰ - ۰۹:۳۰", "۱۰:۰۰ - ۱۱:۳۰", "۱۶:۰۰ - ۱۷:۳۰", "۱۸:۰۰ - ۱۹:۳۰", "۲۰:۰۰ - ۲۱:۳۰"), "/images/venue-stadium.svg", true, "۰۷:۰۰ تا ۲۳:۳۰", "چهار زمین استاندارد پدل با چمن موندو و نورپردازی بدون سایه."),
        Venue(2, "باشگاه سرپوشیده تندرستی شهرک غرب", "تهران، شهرک غرب", "شهرک غرب", "بلوار دادمان، خیابان درختی، مجتمع ورزشی میلاد", 2.4, "۲.۴ کیلومتر", 4.6, 89, 420000, "شروع از ۴۲۰٬۰۰۰ تومان / ساعت", listOf("فوتسال", "بسکتبال", "والیبال"), listOf("کفپوش پارکت", "تهویه مطبوع", "بوفه", "پارکینگ"), listOf("۰۹:۰۰ - ۱۰:۳۰", "۱۵:۰۰ - ۱۶:۳۰", "۱۷:۰۰ - ۱۸:۳۰", "۱۹:۰۰ - ۲۰:۳۰", "۲۱:۰۰ - ۲۲:۳۰"), "/images/venue-indoor.svg", true, "۰۸:۰۰ تا ۲۳:۰۰", "سالن چندمنظوره با کفپوش استاندارد و سیستم تهویه تازه."),
        Venue(3, "مرکز ورزشی کاج ونک", "تهران، ونک", "ونک", "میدان ونک، خیابان ملاصدرا، کوچه پردیس، پلاک ۸", 4.1, "۴.۱ کیلومتر", 4.7, 106, 780000, "شروع از ۷۸۰٬۰۰۰ تومان / ساعت", listOf("پدل", "بدمینتون", "اسکواش"), listOf("دوش و کمد هوشمند", "فروشگاه تجهیزات", "کافی‌شاپ"), listOf("۰۷:۳۰ - ۰۹:۰۰", "۱۲:۰۰ - ۱۳:۳۰", "۱۶:۳۰ - ۱۸:۰۰", "۱۸:۳۰ - ۲۰:۰۰", "۲۰:۳۰ - ۲۲:۰۰"), "/images/venue-center.jpg", true, "۰۷:۰۰ تا ۲۳:۰۰", "مجموعه راکتی سرپوشیده با سه زمین اسکواش و دو زمین پدل سقف‌بلند."),
        Venue(4, "استادیوم روباز پدل انقلاب", "تهران، سئول", "سئول", "بزرگراه نیایش، خیابان سئول، ورودی جنوبی مجموعه ورزشی", 3.5, "۳.۵ کیلومتر", 4.9, 215, 950000, "شروع از ۹۵۰٬۰۰۰ تومان / ساعت", listOf("پدل", "تنیس", "دوومیدانی"), listOf("پارکینگ وسیع", "مربی اختصاصی", "کافه فضای باز", "رختکن"), listOf("۰۷:۰۰ - ۰۸:۳۰", "۰۹:۰۰ - ۱۰:۳۰", "۱۷:۰۰ - ۱۸:۳۰", "۱۹:۰۰ - ۲۰:۳۰"), "/images/venue-stadium.svg", true, "۰۶:۳۰ تا ۲۳:۰۰", "شش زمین پدل و چهار کورت تنیس خاکی در فضای سبز و آرام."),
        Venue(5, "استودیو حرکت و تندرستی الهیه", "تهران، الهیه", "الهیه", "خیابان فرشته، پلاک ۲۲، طبقه همکف", 6.3, "۶.۳ کیلومتر", 4.8, 74, 380000, "شروع از ۳۸۰٬۰۰۰ تومان / ساعت", listOf("یوگا و تندرستی", "پیلاتس"), listOf("مت و تجهیزات کامل", "نوشیدنی سلامت", "فضای ریکاوری"), listOf("۰۷:۳۰ - ۰۸:۳۰", "۰۹:۰۰ - ۱۰:۰۰", "۱۷:۰۰ - ۱۸:۰۰", "۱۸:۳۰ - ۱۹:۳۰"), "/images/venue-center.jpg", false, "۰۷:۰۰ تا ۲۱:۰۰", "فضای آرام با نور طبیعی برای کلاس‌های گروهی پیلاتس و یوگا."),
        Venue(6, "مجموعه ورزشی ارم نیاوران", "تهران، نیاوران", "نیاوران", "خیابان باهنر، کوچه یاس، پلاک ۵", 8.2, "۸.۲ کیلومتر", 4.4, 63, 640000, "شروع از ۶۴۰٬۰۰۰ تومان / ساعت", listOf("فوتسال", "بدمینتون", "والیبال"), listOf("پارکینگ", "کمد اختصاصی", "آب‌سردکن"), listOf("۱۰:۰۰ - ۱۱:۳۰", "۱۶:۰۰ - ۱۷:۳۰", "۱۸:۰۰ - ۱۹:۳۰", "۲۰:۰۰ - ۲۱:۳۰"), "/images/venue-indoor.svg", false, "۰۸:۰۰ تا ۲۲:۳۰", "سالن سرپوشیده مناسب رقابت‌های دوستانه فوتسال و بدمینتون."),
        Venue(7, "پدل کلاب فرمانیه", "تهران، فرمانیه", "فرمانیه", "بلوار اندرزگو، خیابان لواسانی، پلاک ۴۱", 7.5, "۷.۵ کیلومتر", 4.7, 92, 900000, "شروع از ۹۰۰٬۰۰۰ تومان / ساعت", listOf("پدل"), listOf("زمین پانوراما", "کافه", "اجاره کفش و راکت", "دوش"), listOf("۰۸:۳۰ - ۱۰:۰۰", "۱۵:۰۰ - ۱۶:۳۰", "۱۷:۰۰ - ۱۸:۳۰", "۱۹:۳۰ - ۲۱:۰۰"), "/images/venue-stadium.svg", false, "۰۸:۰۰ تا ۲۳:۳۰", "دو زمین پانورامای مسقف با امکان برگزاری تورنمنت‌های آخر هفته."),
        Venue(8, "خانه ورزش مهرشهر کرج", "کرج، مهرشهر", "مهرشهر", "بلوار شهرداری، فاز ۲، خیابان ۱۱۵", 28.5, "۲۸.۵ کیلومتر", 4.5, 51, 520000, "شروع از ۵۲۰٬۰۰۰ تومان / ساعت", listOf("پدل", "فوتسال", "بسکتبال"), listOf("پارکینگ رایگان", "رختکن", "کافه"), listOf("۰۹:۰۰ - ۱۰:۳۰", "۱۶:۰۰ - ۱۷:۳۰", "۱۸:۰۰ - ۱۹:۳۰", "۲۰:۰۰ - ۲۱:۳۰"), "/images/venue-center.jpg", false, "۰۸:۰۰ تا ۲۲:۳۰", "مجموعه چندورزشی غرب استان با زمین پدل روباز و سالن سرپوشیده."),
    )

    private val bookings = mutableListOf(
        Booking(1, 1L, 1L, "مجموعه پدل و تنیس سعادت‌آباد", "۱۸:۰۰ - ۱۹:۳۰", "۱۴۰۵/۰۹/۱۲", 850000, "۸۵۰٬۰۰۰ تومان", "confirmed", "رزرو زمین شماره ۲ با دو عدد راکت امانتی"),
    )

    private val clubs = mutableListOf(
        Club(1, "باشگاه پدل غرب تهران", "پدل", "تهران، سعادت‌آباد", "دورهمی هفتگی بازیکنان پدل در محدوده سعادت‌آباد و شهرک غرب برای بازی‌های دونفره.", 48, "دوشنبه‌ها و پنج‌شنبه‌ها • ۱۹:۰۰", "متوسط تا پیشرفته", "/images/activity-padel.svg", true),
        Club(2, "گروه دویدن صبحگاهی پارک ملت", "دویدن", "تهران، ولیعصر", "دوهای سبک ۵ و ۸ کیلومتری پیش از ساعت کاری با گرم‌کردن گروهی.", 94, "سه‌شنبه‌ها و جمعه‌ها • ۰۶:۴۵", "همه سطوح", "/images/activity-wellness.jpg", false),
        Club(3, "تیم فوتسال پنج‌شنبه‌شب‌ها", "فوتسال", "تهران، نیاوران", "بازی منظم هفتگی در سالن سرپوشیده با ترکیب متعادل تیم‌ها.", 32, "پنج‌شنبه‌ها • ۲۰:۰۰", "سطح متوسط", "/images/venue-indoor.svg", true),
        Club(4, "حلقه یوگا و ریکاوری الهیه", "یوگا و تندرستی", "تهران، الهیه", "جلسات هفتگی تنفس، موبیلیتی و کشش تخصصی برای ورزشکاران راکتی.", 61, "شنبه‌ها و سه‌شنبه‌ها • ۰۸:۰۰", "همه سطوح", "/images/venue-center.jpg", false),
        Club(5, "کلوپ تنیس و اسکواش ونک", "تنیس", "تهران، ونک", "جدول چرخشی مسابقات انفرادی و دونفره در زمین‌های مرکز تهران.", 39, "چهارشنبه‌ها • ۱۸:۳۰", "مقدماتی تا متوسط", "/images/venue-stadium.svg", false),
    )

    private val standings = mutableListOf(
        Standing(1, 1, null, "کسری رفیعی", "تهران، ونک", "پدل", 24, 20, 1420, 83, "", false),
        Standing(2, 2, 1L, "آرمان کاظمی", "تهران، سعادت‌آباد", "پدل", 18, 15, 1280, 83, "/images/avatar-user.jpg", true),
        Standing(3, 3, null, "سارا شریفی", "تهران، شهرک غرب", "پدل", 21, 16, 1210, 76, "", false),
        Standing(4, 4, null, "پویا زندی", "تهران، فرمانیه", "پدل", 19, 14, 1150, 74, "", false),
        Standing(5, 5, null, "نیما فرهادی", "تهران، نیاوران", "فوتسال", 22, 15, 1090, 68, "", false),
        Standing(6, 6, null, "مهسا توکلی", "تهران، الهیه", "تنیس", 16, 11, 980, 69, "", false),
        Standing(7, 7, null, "فرهاد کاشانی", "تهران، سئول", "پدل", 15, 9, 860, 60, "", false),
        Standing(8, 8, null, "رها امیدی", "کرج، مهرشهر", "اسکواش", 14, 8, 790, 57, "", false),
    )

    private val notifications = mutableListOf(
        AppNotification(1, 1L, "یادآوری بازی پدل امشب", "مسابقه «بازی دوستانه پدل دونفره» ساعت ۱۹:۰۰ در مجموعه سعادت‌آباد برگزار می‌شود.", "reminder", "۱۰ دقیقه پیش", false),
        AppNotification(2, 1L, "تکمیل ظرفیت زمین", "نفر سوم به بازی «بازی دوستانه پدل دونفره» پیوست. تنها ۱ جای خالی باقی مانده است.", "activity", "۳۵ دقیقه پیش", false),
        AppNotification(3, 1L, "نشان جدید باز شد", "نشان «بدون غیبت» به‌خاطر ۱۵ حضور به‌موقع به پروفایل شما اضافه شد.", "badge", "۲ ساعت پیش", false),
        AppNotification(4, 1L, "ارتقای رتبه در جدول", "با برد هفته گذشته، به رتبه دوم جدول پدل تهران صعود کردید.", "standing", "۴ ساعت پیش", false),
        AppNotification(5, 1L, "رویداد جدید نزدیک شما", "تمرین صبحگاهی موبیلیتی و یوگا برای سه‌شنبه در شهرک غرب ثبت شد.", "activity", "۶ ساعت پیش", false),
        AppNotification(6, 1L, "دعوت به باشگاه پدل", "دورهمی پنج‌شنبه‌شب باشگاه پدل غرب تهران از ساعت ۱۹:۰۰ باز شد.", "club", "دیروز", false),
        AppNotification(7, 1L, "تایید نوبت رزرو", "سانس ۱۸:۰۰ تا ۱۹:۳۰ در مجموعه پدل و تنیس سعادت‌آباد آماده پذیرش است.", "booking", "دیروز", false),
        AppNotification(8, 1L, "پیشنهاد هم‌سطح", "کسری رفیعی یک بازی سه‌ست پدل در مجموعه انقلاب ایجاد کرده است.", "activity", "۲ روز پیش", false),
        AppNotification(9, 1L, "گزارش هفتگی فعالیت", "این هفته ۴ ساعت و نیم در زمین بودید و رکورد ۱۸ بازی فصل را ثبت کردید.", "stats", "۳ روز پیش", false),
        AppNotification(10, 1L, "تخفیف ساعت صبحگاهی", "سانس‌های ۷ تا ۱۰ صبح استادیوم پدل انقلاب با نرخ ویژه فعال شدند.", "venue", "۴ روز پیش", false),
        AppNotification(11, 1L, "مینی‌تورنمنت آخر هفته", "ثبت‌نام مینی‌تورنمنت آمریکانو در پدل کلاب فرمانیه آغاز شده است.", "activity", "۵ روز پیش", false),
        AppNotification(12, 1L, "خوش‌آمدگویی به هیلمو", "پروفایل ورزشی شما در شهر تهران، سعادت‌آباد آماده هماهنگی بازی‌هاست.", "system", "۱ هفته پیش", false),
    )

    private var nextActivityId = 7L
    private var nextBookingId = 2L
    private var nextNotificationId = 13L
    private var nextWorkoutId = 4L
    private var nextPresetId = 5L
    private var nextTelemetryId = 3L
    private var nextInjuryId = 2L
    private var nextOrderId = 2L

    private var healthProfile = HealthProfile(
        age = 27,
        gender = "مرد",
        heightCm = 178.0,
        weightKg = 75.0,
        restingHr = 56,
        injuries = "",
        waterGoalMl = 2500,
        stepsGoal = 8500,
    )

    private var dailyHealth = DailyHealthLog(
        date = "۱۴۰۵/۰۹/۱۲",
        sleepHours = 7.8,
        sleepQuality = 4,
        waterMl = 1750,
        waterGoalMl = 2500,
        steps = 7420,
        mood = "پرانرژی",
        soreness = 2,
        stress = 2,
        readinessScore = 86,
    )

    private val defaultSaadatAbadRoute = listOf(
        GpsTrackPoint(35.7782, 51.3742, 1482.0, 5.4, 132, 0),
        GpsTrackPoint(35.7798, 51.3758, 1488.0, 5.1, 141, 180),
        GpsTrackPoint(35.7819, 51.3774, 1497.0, 4.9, 149, 360),
        GpsTrackPoint(35.7841, 51.3792, 1510.0, 4.8, 156, 540),
        GpsTrackPoint(35.7859, 51.3816, 1524.0, 5.0, 161, 720),
        GpsTrackPoint(35.7848, 51.3843, 1516.0, 4.7, 158, 900),
        GpsTrackPoint(35.7824, 51.3831, 1502.0, 4.6, 153, 1080),
        GpsTrackPoint(35.7801, 51.3802, 1491.0, 4.8, 148, 1260),
        GpsTrackPoint(35.7785, 51.3771, 1484.0, 5.0, 142, 1440),
    )

    private val defaultMellatRoute = listOf(
        GpsTrackPoint(35.7765, 51.4090, 1455.0, 5.3, 134, 0),
        GpsTrackPoint(35.7786, 51.4102, 1463.0, 5.0, 144, 210),
        GpsTrackPoint(35.7809, 51.4111, 1474.0, 4.9, 152, 420),
        GpsTrackPoint(35.7824, 51.4094, 1480.0, 4.7, 157, 630),
        GpsTrackPoint(35.7805, 51.4076, 1468.0, 4.8, 151, 840),
        GpsTrackPoint(35.7779, 51.4081, 1458.0, 5.1, 143, 1050),
    )

    private val workouts = mutableListOf(
        WorkoutSession(
            id = 1L,
            title = "دوی صبحگاهی بلوار دریا و شهرک غرب",
            sport = "دویدن",
            durationSec = 1860,
            distanceKm = 6.2,
            caloriesKcal = 452,
            trimpScore = 78,
            rpe = 7,
            avgHr = 151,
            elevationGainM = 64,
            dateLabel = "امروز • ۰۷:۱۵",
            cityArea = "تهران، سعادت‌آباد",
            kudosCount = 14,
            hasKudos = true,
            notes = "ریتم یکنواخت با دو شتاب‌گیری در سربالایی آخر",
            routePoints = defaultSaadatAbadRoute,
        ),
        WorkoutSession(
            id = 2L,
            title = "مسابقه پدل دونفره شبانه",
            sport = "پدل",
            durationSec = 5400,
            distanceKm = 3.8,
            caloriesKcal = 685,
            trimpScore = 112,
            rpe = 8,
            avgHr = 148,
            elevationGainM = 12,
            dateLabel = "دیروز • ۲۰:۰۰",
            cityArea = "تهران، سئول",
            kudosCount = 21,
            hasKudos = false,
            notes = "سه ست رقابتی با رالی‌های سریع کنار شیشه",
            routePoints = defaultMellatRoute,
        ),
        WorkoutSession(
            id = 3L,
            title = "تمرین اینتروال تاباتا چربی‌سوز",
            sport = "تاباتا",
            durationSec = 960,
            distanceKm = 0.0,
            caloriesKcal = 218,
            trimpScore = 54,
            rpe = 9,
            avgHr = 164,
            elevationGainM = 0,
            dateLabel = "۲ روز پیش • ۱۸:۳۰",
            cityArea = "تهران، سعادت‌آباد",
            kudosCount = 9,
            hasKudos = false,
            notes = "۲ ست ۸ راندی ۲۰/۱۰ با تمرکز روی برپی و اسکوات پرشی",
            routePoints = emptyList(),
        ),
    )

    private val tabataPresets = mutableListOf(
        TabataPreset(1L, "تاباتا کلاسیک چربی‌سوز", 20, 10, 8, 1, 60, "تاباتا", false),
        TabataPreset(2L, "HIIT قدرتی راکتی", 30, 15, 6, 2, 60, "پدل", false),
        TabataPreset(3L, "چابکی و سرعت (اسپرینت)", 15, 15, 10, 1, 45, "دویدن", false),
        TabataPreset(4L, "ریکاوری و موبیلیتی", 40, 20, 5, 1, 30, "یوگا و تندرستی", false),
    )

    @Synchronized
    fun requestOtp(email: String): RequestOtpResponse {
        val cleanEmail = email.trim().lowercase()
        if (!HealmoRustBridge.isEmailValid(cleanEmail)) {
            throw HealmoApiException("نشانی ایمیل معتبر نیست.", 400)
        }
        currentEmail = cleanEmail
        lastGeneratedOtp = ((1000..9999).random()).toString()
        val html = buildOfflineOtpEmailHtml(cleanEmail, lastGeneratedOtp)
        return RequestOtpResponse(
            message = "کد تایید ۴ رقمی در حالت پیش‌نمایش ساخته شد.",
            email = cleanEmail,
            expiresInSeconds = 600,
            deliveryMode = "offline-preview",
            devOtp = lastGeneratedOtp,
            emailSubject = "کد ورود به هیلمو: ${HealmoRustBridge.toPersian(lastGeneratedOtp)}",
            emailPreviewHtml = html,
        )
    }

    @Synchronized
    fun verifyOtp(email: String, code: String): VerifyOtpResponse {
        val cleanEmail = email.trim().lowercase()
        val cleanCode = HealmoRustBridge.normalizeOtp(code)
        if (!HealmoRustBridge.isEmailValid(cleanEmail)) {
            throw HealmoApiException("نشانی ایمیل معتبر نیست.", 400)
        }
        if (cleanCode.length != 4) {
            throw HealmoApiException("کد تایید باید ۴ رقم باشد.", 400)
        }
        if (currentEmail.isNotBlank() && cleanEmail == currentEmail && cleanCode != lastGeneratedOtp) {
            throw HealmoApiException("کد تایید واردشده صحیح نیست.", 401)
        }

        currentEmail = cleanEmail
        sessionToken = "offline-token-${System.currentTimeMillis()}"
        user = user.copy(
            email = cleanEmail,
            onboardingCompleted = surveyCompleted,
            surveyCompleted = surveyCompleted,
        )
        return VerifyOtpResponse(
            token = sessionToken!!,
            user = user,
            isNewUser = !surveyCompleted,
            needsSurvey = !surveyCompleted,
            survey = currentSurvey,
            message = "ورود شما با موفقیت تایید شد.",
        )
    }

    @Synchronized
    fun getMe(): AuthMeResponse {
        if (sessionToken == null) {
            throw HealmoApiException("نیاز به ورود به حساب کاربری است.", 401)
        }
        return AuthMeResponse(
            authenticated = true,
            user = user,
            needsSurvey = !surveyCompleted,
            survey = currentSurvey,
            unreadCount = notifications.count { !it.isRead },
        )
    }

    @Synchronized
    fun logout(): LogoutResponse {
        sessionToken = null
        return LogoutResponse(message = "از حساب کاربری خارج شدید.")
    }

    @Synchronized
    fun submitSurvey(req: SubmitSurveyRequest): SubmitSurveyResponse {
        val sports = req.preferredSports.ifEmpty { req.favoriteSports }.ifEmpty { listOf("پدل") }
        val level = req.levelLabel.ifBlank { req.skillLevel }.ifBlank { "متوسط" }
        surveyCompleted = true
        currentSurvey = UserSurvey(
            fullName = req.fullName,
            city = req.city,
            preferredSports = sports,
            favoriteSports = sports,
            goal = req.goal,
            preferredTime = req.preferredTime,
            levelLabel = level,
            skillLevel = level,
            weeklyFrequency = req.weeklyFrequency,
        )
        val roleClean = if (req.role?.trim()?.lowercase() == "doctor") "doctor" else "athlete"
        var docProfile = user.doctorProfile
        if (roleClean == "doctor" && !req.medicalCouncilCode.isNullOrBlank()) {
            val dp = DoctorProfile(
                userId = user.id,
                fullName = req.fullName.ifBlank { user.fullName },
                email = user.email,
                medicalCouncilCode = HealmoRustBridge.normalizePersianText(req.medicalCouncilCode),
                specialty = HealmoRustBridge.normalizePersianText(req.specialty ?: "متخصص طب ورزشی"),
                clinicName = HealmoRustBridge.normalizePersianText(req.clinicName ?: "کلینیک ورزشی هیلمو"),
                city = req.city.ifBlank { user.city },
                bio = HealmoRustBridge.normalizePersianText(req.doctorBio ?: user.bio),
                supportedSports = req.supportedSports?.takeIf { it.isNotEmpty() } ?: sports,
                yearsExperience = req.yearsExperience ?: 7,
                consultationFeeToman = req.consultationFeeToman ?: 480000,
                consultationFeeLabel = HealmoRustBridge.formatTomanLabel(req.consultationFeeToman ?: 480000),
                rating = 4.9,
                isVerified = true,
                acceptsEmergency = req.acceptsEmergency ?: true,
            )
            docProfile = dp
            doctors.removeAll { it.userId == user.id }
            doctors.add(0, dp)
        }
        user = user.copy(
            fullName = req.fullName.ifBlank { user.fullName },
            city = req.city.ifBlank { user.city },
            role = roleClean,
            doctorProfile = docProfile,
            onboardingCompleted = true,
            surveyCompleted = true,
            preferredSports = sports,
            goal = req.goal,
            preferredTime = req.preferredTime,
            levelLabel = level,
            weeklyFrequency = req.weeklyFrequency,
        )
        healthProfile = healthProfile.copy(
            age = req.age ?: healthProfile.age,
            gender = req.gender?.ifBlank { null } ?: healthProfile.gender,
            heightCm = req.heightCm ?: healthProfile.heightCm,
            weightKg = req.weightKg ?: healthProfile.weightKg,
            restingHr = req.restingHr ?: healthProfile.restingHr,
            injuries = req.injuries ?: healthProfile.injuries,
        )
        val offers = buildCustomizedOffers()
        return SubmitSurveyResponse(
            user = user,
            survey = currentSurvey,
            offers = offers,
            message = "پیشنهادهای اختصاصی شما با موتور بومی هیلمو آماده شد.",
        )
    }

    @Synchronized
    fun getOffers(): OffersResponse {
        val offers = buildCustomizedOffers()
        return OffersResponse(
            offers = offers,
            total = offers.size,
            surveyCompleted = surveyCompleted,
            preferredSports = user.preferredSports,
            survey = currentSurvey,
        )
    }

    private fun buildCustomizedOffers(): List<CustomizedOffer> {
        val rawOffers = listOf(
            CustomizedOffer(
                id = "venue-1",
                title = "۲۵٪ تخفیف رزرو مجموعه پدل و تنیس سعادت‌آباد",
                subtitle = "سانس ویژه پدل و تنیس در محدوده سعادت‌آباد با دسترسی سریع",
                description = "چهار زمین استاندارد پدل با چمن موندو و اجاره رایگان راکت",
                badge = "پیشنهاد طلایی نزدیک شما",
                badgeLabel = "پیشنهاد طلایی نزدیک شما",
                discountPercent = 25,
                promoCode = "HLM-PADEL25",
                sport = "پدل",
                targetType = "venue",
                targetId = 1L,
                targetName = "مجموعه پدل و تنیس سعادت‌آباد",
                venueName = "مجموعه پدل و تنیس سعادت‌آباد",
                city = "تهران، سعادت‌آباد",
                venueId = 1L,
                originalPriceToman = 850000,
                discountedPriceToman = 638000,
                discountedPriceLabel = HealmoRustBridge.formatTomanLabel(638000, " / ساعت"),
                priceLabel = HealmoRustBridge.formatTomanLabel(638000, " / ساعت"),
                imageUrl = "/images/venue-stadium.svg",
                matchScore = 92,
                matchPercent = 92,
                validUntil = "تا پایان هفته جاری",
            ),
            CustomizedOffer(
                id = "activity-2",
                title = "۲۰٪ تخفیف تمرین صبحگاهی موبیلیتی و یوگا",
                subtitle = "سه‌شنبه ۱۳ آذر • ۰۷:۳۰ تا ۰۸:۳۰ در شهرک غرب",
                description = "جلسه کششی و تنفسی برای ریکاوری صبحگاهی",
                badge = "هماهنگ با برنامه شما",
                badgeLabel = "هماهنگ با برنامه شما",
                discountPercent = 20,
                promoCode = "HLM-YOGA20",
                sport = "یوگا و تندرستی",
                targetType = "activity",
                targetId = 2L,
                targetName = "تمرین صبحگاهی موبیلیتی و یوگا",
                venueName = "استودیو تندرستی آرامش شهرک غرب",
                city = "تهران، شهرک غرب",
                activityId = 2L,
                originalPriceToman = 190000,
                discountedPriceToman = 152000,
                discountedPriceLabel = HealmoRustBridge.formatTomanLabel(152000, " / نفر"),
                priceLabel = HealmoRustBridge.formatTomanLabel(152000, " / نفر"),
                imageUrl = "/images/activity-wellness.jpg",
                matchScore = 84,
                matchPercent = 84,
                validUntil = "سه‌شنبه ۱۳ آذر",
            ),
            CustomizedOffer(
                id = "venue-4",
                title = "۲۰٪ تخفیف استادیوم روباز پدل انقلاب",
                subtitle = "شش زمین پدل و چهار کورت تنیس خاکی با مربی اختصاصی",
                description = "سانس‌های عصرگاهی و شبانه در خیابان سئول",
                badge = "امتیاز برتر کاربران",
                badgeLabel = "امتیاز برتر کاربران",
                discountPercent = 20,
                promoCode = "HLM-TENNIS20",
                sport = "تنیس",
                targetType = "venue",
                targetId = 4L,
                targetName = "استادیوم روباز پدل انقلاب",
                venueName = "استادیوم روباز پدل انقلاب",
                city = "تهران، سئول",
                venueId = 4L,
                originalPriceToman = 950000,
                discountedPriceToman = 760000,
                discountedPriceLabel = HealmoRustBridge.formatTomanLabel(760000, " / ساعت"),
                priceLabel = HealmoRustBridge.formatTomanLabel(760000, " / ساعت"),
                imageUrl = "/images/venue-stadium.svg",
                matchScore = 86,
                matchPercent = 86,
                validUntil = "تا پایان هفته جاری",
            ),
            CustomizedOffer(
                id = "venue-2",
                title = "۱۵٪ تخفیف باشگاه سرپوشیده شهرک غرب",
                subtitle = "فوتسال، بسکتبال و والیبال در سالن تهویه‌دار",
                description = "مناسب رقابت‌های تیمی شبانه و آخر هفته",
                badge = "انتخاب گروه‌های تیمی",
                badgeLabel = "انتخاب گروه‌های تیمی",
                discountPercent = 15,
                promoCode = "HLM-FUTSAL15",
                sport = "فوتسال",
                targetType = "venue",
                targetId = 2L,
                targetName = "باشگاه سرپوشیده تندرستی شهرک غرب",
                venueName = "باشگاه سرپوشیده تندرستی شهرک غرب",
                city = "تهران، شهرک غرب",
                venueId = 2L,
                originalPriceToman = 420000,
                discountedPriceToman = 357000,
                discountedPriceLabel = HealmoRustBridge.formatTomanLabel(357000, " / ساعت"),
                priceLabel = HealmoRustBridge.formatTomanLabel(357000, " / ساعت"),
                imageUrl = "/images/venue-indoor.svg",
                matchScore = 76,
                matchPercent = 76,
                validUntil = "تا پایان هفته جاری",
            ),
        )
        return HealmoRustBridge.rankOffers(
            preferredSports = user.preferredSports,
            city = user.city,
            preferredTime = user.preferredTime,
            offers = rawOffers,
        )
    }

    @Synchronized
    fun getHome(city: String?): HomeResponse {
        val activeCity = if (isAll(city)) user.city else HealmoRustBridge.normalizePersianText(city ?: "").ifBlank { user.city }
        val root = cityRoot(activeCity)
        val featured = activities
            .filter { root.isBlank() || it.city.contains(root) }
            .sortedWith(
                compareByDescending<Activity> { it.city == activeCity }
                    .thenByDescending { it.isFeatured }
                    .thenBy { it.id },
            )
            .take(6)

        return HomeResponse(
            user = user,
            activeCity = activeCity,
            unreadCount = notifications.count { !it.isRead },
            featuredActivities = featured,
            quickStats = QuickStats(
                matchesPlayed = stats.matchesPlayed,
                hoursOnCourt = stats.hoursOnCourt,
                onTimeRate = stats.onTimeRate,
                noShowRate = stats.noShowRate,
                upcomingActivities = activities.size,
                availableVenues = venues.size,
                activeClubs = clubs.size,
            ),
            offers = buildCustomizedOffers(),
        )
    }

    @Synchronized
    fun getActivities(q: String?, sport: String?, city: String?): ActivitiesResponse {
        val nq = HealmoRustBridge.normalizePersianText(q ?: "")
        val ns = HealmoRustBridge.normalizePersianText(sport ?: "")
        val nc = HealmoRustBridge.normalizePersianText(city ?: "")

        val filtered = activities.filter { a ->
            val hay = "${a.title} ${a.sport} ${a.venueName} ${a.city} ${a.description}"
            (nq.isBlank() || hay.contains(nq)) &&
                (isAll(ns) || a.sport.contains(ns)) &&
                (isAll(nc) || a.city.contains(nc))
        }.sortedWith(compareByDescending<Activity> { it.isFeatured }.thenByDescending { it.id })

        return ActivitiesResponse(activities = filtered, total = filtered.size)
    }

    @Synchronized
    fun createActivity(req: CreateActivityRequest): CreateActivityResponse {
        val sport = HealmoRustBridge.normalizePersianText(req.sport)
        val title = HealmoRustBridge.normalizePersianText(req.title)
        val venueName = HealmoRustBridge.normalizePersianText(req.venueName)
        val img = req.imageUrl.ifBlank {
            if (sport.contains("پدل") || sport.contains("تنیس") || sport.contains("بدمینتون") || sport.contains("اسکواش")) {
                "/images/activity-padel.svg"
            } else {
                "/images/activity-wellness.jpg"
            }
        }

        val item = Activity(
            id = nextActivityId++,
            title = title,
            sport = sport,
            dateLabel = HealmoRustBridge.normalizePersianText(req.dateLabel),
            timeLabel = HealmoRustBridge.normalizePersianText(req.timeLabel),
            venueName = venueName,
            city = HealmoRustBridge.normalizePersianText(req.city),
            priceToman = req.priceToman,
            priceLabel = HealmoRustBridge.formatTomanLabel(req.priceToman, " / نفر"),
            participantsCount = 1,
            maxParticipants = req.maxParticipants,
            levelLabel = HealmoRustBridge.normalizePersianText(req.levelLabel).ifBlank { "همه سطوح" },
            hostUserId = user.id,
            hostName = user.fullName,
            imageUrl = img,
            description = HealmoRustBridge.normalizePersianText(req.description),
            isFeatured = true,
            isJoined = true,
        )
        activities.add(0, item)
        pushNotification("فعالیت جدید ثبت شد", "رویداد «$title» در $venueName ثبت شد و برای عضویت باز است.", "activity")
        return CreateActivityResponse(activity = item, message = "فعالیت با موفقیت ثبت شد.")
    }

    @Synchronized
    fun toggleJoinActivity(id: Long): JoinActivityResponse {
        val idx = activities.indexOfFirst { it.id == id }
        if (idx < 0) throw HealmoApiException("فعالیت موردنظر یافت نشد.", 404)
        val current = activities[idx]

        return if (current.isJoined) {
            val updated = current.copy(
                isJoined = false,
                participantsCount = (current.participantsCount - 1).coerceAtLeast(0),
            )
            activities[idx] = updated
            stats = stats.copy(
                matchesPlayed = (stats.matchesPlayed - 1).coerceAtLeast(0),
                hoursOnCourt = (stats.hoursOnCourt - 1).coerceAtLeast(0),
            )
            pushNotification("لغو عضویت در فعالیت", "عضویت شما در «${current.title}» لغو شد.", "activity")
            JoinActivityResponse(id, false, updated.participantsCount, updated, "عضویت شما در این فعالیت لغو شد.")
        } else {
            if (current.participantsCount >= current.maxParticipants) {
                throw HealmoApiException("ظرفیت این فعالیت تکمیل شده است.", 409)
            }
            val updated = current.copy(
                isJoined = true,
                participantsCount = current.participantsCount + 1,
            )
            activities[idx] = updated
            stats = stats.copy(
                matchesPlayed = stats.matchesPlayed + 1,
                hoursOnCourt = stats.hoursOnCourt + 1,
            )
            pushNotification("عضویت در فعالیت", "عضویت شما در «${current.title}» تایید شد.", "activity")
            JoinActivityResponse(id, true, updated.participantsCount, updated, "عضویت شما در فعالیت ثبت شد.")
        }
    }

    @Synchronized
    fun getVenues(q: String?, city: String?, sport: String?, featured: String?, sortBy: String?): VenuesResponse {
        val nq = HealmoRustBridge.normalizePersianText(q ?: "")
        val nc = HealmoRustBridge.normalizePersianText(city ?: "")
        val ns = HealmoRustBridge.normalizePersianText(sport ?: "")
        val feat = (featured ?: "").trim().lowercase()

        val filtered = venues.filter { v ->
            val hay = "${v.name} ${v.neighborhood} ${v.address} ${v.city} ${v.sports.joinToString(" ")}"
            (nq.isBlank() || hay.contains(nq)) &&
                (isAll(nc) || v.city.contains(nc)) &&
                (isAll(ns) || v.sports.any { it.contains(ns) }) &&
                when (feat) {
                    "true", "1" -> v.isFeatured
                    "false", "0" -> !v.isFeatured
                    else -> true
                }
        }

        val sorted = when ((sortBy ?: "distance").trim().lowercase()) {
            "rating" -> filtered.sortedWith(compareByDescending<Venue> { it.rating }.thenByDescending { it.reviewsCount })
            "price_asc" -> filtered.sortedBy { it.priceFromToman }
            "price_desc" -> filtered.sortedByDescending { it.priceFromToman }
            else -> filtered.sortedBy { it.distanceKm }
        }
        return VenuesResponse(venues = sorted, total = sorted.size)
    }

    @Synchronized
    fun getVenueById(id: Long, date: String?): VenueDetailResponse {
        val venue = venues.firstOrNull { it.id == id }
            ?: throw HealmoApiException("مجموعه موردنظر یافت نشد.", 404)
        val normDate = HealmoRustBridge.normalizePersianText(date ?: "")
        val booked = bookings
            .filter { it.venueId == id && it.status == "confirmed" && (normDate.isBlank() || it.bookingDate == normDate) }
            .map { it.slotLabel }
            .distinct()
        return VenueDetailResponse(venue = venue, bookedSlots = booked, userBookedSlots = booked)
    }

    @Synchronized
    fun createBooking(req: CreateBookingRequest): CreateBookingResponse {
        val venue = venues.firstOrNull { it.id == req.venueId }
            ?: throw HealmoApiException("مجموعه ورزشی یافت نشد.", 404)
        val slot = HealmoRustBridge.normalizePersianText(req.slotLabel)
        val date = HealmoRustBridge.normalizePersianText(req.bookingDate)
        val duplicate = bookings.any {
            it.venueId == req.venueId && it.bookingDate == date && it.slotLabel == slot && it.status == "confirmed"
        }
        if (duplicate) {
            throw HealmoApiException("این بازه زمانی در تاریخ انتخاب‌شده قبلاً رزرو شده است.", 409)
        }
        val booking = Booking(
            id = nextBookingId++,
            userId = user.id,
            venueId = venue.id,
            venueName = venue.name,
            slotLabel = slot,
            bookingDate = date,
            priceToman = venue.priceFromToman,
            priceLabel = HealmoRustBridge.formatTomanLabel(venue.priceFromToman),
            status = "confirmed",
            notes = HealmoRustBridge.normalizePersianText(req.notes),
        )
        bookings.add(booking)
        pushNotification("رزرو زمین ثبت شد", "رزرو شما در «${venue.name}» برای تاریخ $date بازه $slot ثبت شد.", "booking")
        return CreateBookingResponse(booking = booking, message = "رزرو با موفقیت ثبت شد.")
    }

    @Synchronized
    fun getClubs(q: String?, sport: String?, city: String?): ClubsResponse {
        val nq = HealmoRustBridge.normalizePersianText(q ?: "")
        val ns = HealmoRustBridge.normalizePersianText(sport ?: "")
        val nc = HealmoRustBridge.normalizePersianText(city ?: "")

        val filtered = clubs.filter { c ->
            val hay = "${c.name} ${c.sport} ${c.city} ${c.description}"
            (nq.isBlank() || hay.contains(nq)) &&
                (isAll(ns) || c.sport.contains(ns)) &&
                (isAll(nc) || c.city.contains(nc))
        }.sortedWith(compareByDescending<Club> { it.isJoined }.thenByDescending { it.membersCount })

        return ClubsResponse(clubs = filtered, total = filtered.size)
    }

    @Synchronized
    fun toggleJoinClub(id: Long): JoinClubResponse {
        val idx = clubs.indexOfFirst { it.id == id }
        if (idx < 0) throw HealmoApiException("باشگاه موردنظر یافت نشد.", 404)
        val club = clubs[idx]
        val nextJoined = !club.isJoined
        val nextCount = if (nextJoined) club.membersCount + 1 else (club.membersCount - 1).coerceAtLeast(0)
        val updated = club.copy(isJoined = nextJoined, membersCount = nextCount)
        clubs[idx] = updated
        val msg = if (nextJoined) "عضویت شما در باشگاه ثبت شد." else "عضویت شما در باشگاه لغو شد."
        return JoinClubResponse(club = updated, joined = nextJoined, membersCount = nextCount, message = msg)
    }

    @Synchronized
    fun getStandings(sport: String?): StandingsResponse {
        val ns = HealmoRustBridge.normalizePersianText(sport ?: "")
        val list = standings.filter { isAll(ns) || it.sport.contains(ns) }.sortedBy { it.rank }
        return StandingsResponse(standings = list, total = list.size)
    }

    @Synchronized
    fun getNotifications(unreadOnly: Boolean): NotificationsResponse {
        val list = notifications
            .filter { !unreadOnly || !it.isRead }
            .sortedWith(compareBy<AppNotification> { it.isRead }.thenByDescending { it.id })
        return NotificationsResponse(notifications = list, unreadCount = notifications.count { !it.isRead }, total = list.size)
    }

    @Synchronized
    fun markNotificationRead(id: Long): MarkNotificationReadResponse {
        val idx = notifications.indexOfFirst { it.id == id }
        if (idx < 0) throw HealmoApiException("اعلان موردنظر یافت نشد.", 404)
        val updated = notifications[idx].copy(isRead = true)
        notifications[idx] = updated
        return MarkNotificationReadResponse(notification = updated, unreadCount = notifications.count { !it.isRead })
    }

    @Synchronized
    fun markAllNotificationsRead(): MarkAllReadResponse {
        var count = 0L
        for (i in notifications.indices) {
            if (!notifications[i].isRead) {
                notifications[i] = notifications[i].copy(isRead = true)
                count++
            }
        }
        return MarkAllReadResponse(unreadCount = 0, updated = count, message = "همه اعلان‌ها خوانده شد.")
    }

    @Synchronized
    fun getProfile(): ProfileResponse {
        return ProfileResponse(user = user, stats = stats, badges = badges.toList(), survey = currentSurvey)
    }

    @Synchronized
    fun updateProfile(req: UpdateProfileRequest): UpdateProfileResponse {
        val nextName = req.fullName?.let {
            val n = HealmoRustBridge.normalizePersianText(it)
            if (n.isBlank()) throw HealmoApiException("نام کامل نمی‌تواند خالی باشد.", 400)
            n
        } ?: user.fullName
        val nextCity = req.city?.let {
            val c = HealmoRustBridge.normalizePersianText(it)
            if (c.isBlank()) throw HealmoApiException("شهر نمی‌تواند خالی باشد.", 400)
            c
        } ?: user.city
        val nextBio = req.bio?.let { HealmoRustBridge.normalizePersianText(it) } ?: user.bio
        user = user.copy(fullName = nextName, city = nextCity, bio = nextBio)
        return UpdateProfileResponse(user = user, message = "پروفایل با موفقیت به‌روزرسانی شد.")
    }

    @Synchronized
    fun getBadges(): BadgesResponse {
        return BadgesResponse(badges = badges.toList(), earnedCount = badges.count { it.earned }, total = badges.size)
    }

    private fun computeSnapshot(): HealthSnapshot {
        return HealmoRustBridge.computeHealthSnapshotModel(
            weightKg = healthProfile.weightKg,
            heightCm = healthProfile.heightCm,
            age = healthProfile.age,
            gender = healthProfile.gender,
            restingHr = healthProfile.restingHr,
            sleepHours = dailyHealth.sleepHours,
            sleepQuality = dailyHealth.sleepQuality,
            soreness = dailyHealth.soreness,
            stress = dailyHealth.stress,
            steps = dailyHealth.steps,
            waterMl = dailyHealth.waterMl,
            waterGoalMl = healthProfile.waterGoalMl,
        )
    }

    @Synchronized
    fun getPerformanceDashboard(): PerformanceDashboardResponse {
        val snap = computeSnapshot()
        dailyHealth = dailyHealth.copy(readinessScore = snap.readinessScore, waterGoalMl = healthProfile.waterGoalMl)

        val series7d = listOf(
            DailyMetricPoint("شنبه", "۱۴۰۵/۰۹/۰۶", 45, 390, 62, 7.2, 6800, healthProfile.restingHr + 2, 79),
            DailyMetricPoint("یک‌شنبه", "۱۴۰۵/۰۹/۰۷", 65, 540, 88, 7.6, 8400, healthProfile.restingHr + 1, 83),
            DailyMetricPoint("دوشنبه", "۱۴۰۵/۰۹/۰۸", 35, 310, 48, 6.8, 5900, healthProfile.restingHr + 2, 75),
            DailyMetricPoint("سه‌شنبه", "۱۴۰۵/۰۹/۰۹", 80, 680, 114, 8.1, 10200, healthProfile.restingHr, 88),
            DailyMetricPoint("چهارشنبه", "۱۴۰۵/۰۹/۱۰", 25, 220, 44, 7.9, 6300, healthProfile.restingHr, 85),
            DailyMetricPoint("پنج‌شنبه", "۱۴۰۵/۰۹/۱۱", 90, 740, 121, 7.4, 9400, healthProfile.restingHr + 1, 82),
            DailyMetricPoint("امروز", "۱۴۰۵/۰۹/۱۲", (workouts.firstOrNull()?.durationSec ?: 1800) / 60, workouts.firstOrNull()?.caloriesKcal ?: 450, workouts.firstOrNull()?.trimpScore ?: 78, dailyHealth.sleepHours, dailyHealth.steps, healthProfile.restingHr, snap.readinessScore),
        )

        val series30d = listOf(
            DailyMetricPoint("هفته ۱", "آذر ۱–۷", 210, 1820, 290, 7.3, 7100, healthProfile.restingHr + 3, 77),
            DailyMetricPoint("هفته ۲", "آذر ۸–۱۴", 265, 2280, 360, 7.6, 8150, healthProfile.restingHr + 2, 81),
            DailyMetricPoint("هفته ۳", "آذر ۱۵–۲۱", 240, 2050, 325, 7.4, 7800, healthProfile.restingHr + 1, 80),
            DailyMetricPoint("هفته ۴", "آذر ۲۲–۲۸", 295, 2540, 412, 7.9, 8900, healthProfile.restingHr, snap.readinessScore),
        )

        val series90d = listOf(
            DailyMetricPoint("مهر", "۱۴۰۵/۰۷", 880, 7650, 1180, 7.1, 6900, healthProfile.restingHr + 4, 75),
            DailyMetricPoint("آبان", "۱۴۰۵/۰۸", 1040, 8920, 1410, 7.5, 7750, healthProfile.restingHr + 2, 80),
            DailyMetricPoint("آذر", "۱۴۰۵/۰۹", 1180, 9980, 1590, 7.8, 8600, healthProfile.restingHr, snap.readinessScore),
        )

        val totalMin = workouts.sumOf { (it.durationSec / 60).coerceAtLeast(1) }.coerceAtLeast(1)
        val grouped = workouts.groupBy { it.sport.ifBlank { "تمرین" } }
        val palette = listOf("#0066FF", "#C7F636", "#10B981", "#F59E0B", "#8B5CF6")
        val sportMix = grouped.entries.mapIndexed { idx, (sp, list) ->
            val mins = list.sumOf { (it.durationSec / 60).coerceAtLeast(1) }
            SportMixSlice(
                sport = sp,
                minutes = mins,
                percent = ((mins * 100.0) / totalMin).toInt().coerceIn(5, 100),
                colorHex = palette[idx % palette.size],
            )
        }

        return PerformanceDashboardResponse(
            profile = healthProfile,
            dailyHealth = dailyHealth,
            healthSnapshot = snap,
            weeklyMinutes = workouts.sumOf { it.durationSec / 60 } + 195,
            weeklyCalories = workouts.sumOf { it.caloriesKcal } + 1250,
            weeklyDistanceKm = workouts.sumOf { it.distanceKm } + 8.4,
            activeStreakDays = 6,
            series7d = series7d,
            series30d = series30d,
            series90d = series90d,
            sportMix = sportMix,
            workouts = workouts.toList(),
            tabataPresets = tabataPresets.toList(),
        )
    }

    @Synchronized
    fun updateHealthProfile(req: UpdateHealthProfileRequest): HealthProfileResponse {
        healthProfile = HealthProfile(
            age = req.age.coerceIn(10, 100),
            gender = HealmoRustBridge.normalizePersianText(req.gender).ifBlank { "مرد" },
            heightCm = req.heightCm.coerceIn(100.0, 240.0),
            weightKg = req.weightKg.coerceIn(30.0, 250.0),
            restingHr = req.restingHr.coerceIn(35, 130),
            injuries = HealmoRustBridge.normalizePersianText(req.injuries),
            waterGoalMl = req.waterGoalMl.coerceIn(1000, 6000),
            stepsGoal = req.stepsGoal.coerceIn(2000, 30000),
        )
        val snap = computeSnapshot()
        dailyHealth = dailyHealth.copy(readinessScore = snap.readinessScore, waterGoalMl = healthProfile.waterGoalMl)
        return HealthProfileResponse(
            profile = healthProfile,
            snapshot = snap,
            message = "پروفایل بدنی و ناحیه‌های ضربان قلب به‌روزرسانی شد.",
        )
    }

    @Synchronized
    fun submitDailyHealth(req: DailyHealthRequest): DailyHealthResponse {
        dailyHealth = dailyHealth.copy(
            sleepHours = req.sleepHours.coerceIn(0.0, 16.0),
            sleepQuality = req.sleepQuality.coerceIn(1, 5),
            waterMl = req.waterMl.coerceAtLeast(0),
            waterGoalMl = healthProfile.waterGoalMl,
            steps = req.steps.coerceAtLeast(0),
            mood = HealmoRustBridge.normalizePersianText(req.mood).ifBlank { "متعادل" },
            soreness = req.soreness.coerceIn(1, 5),
            stress = req.stress.coerceIn(1, 5),
        )
        val snap = computeSnapshot()
        dailyHealth = dailyHealth.copy(readinessScore = snap.readinessScore)
        return DailyHealthResponse(
            dailyHealth = dailyHealth,
            snapshot = snap,
            message = "چک‌اپ سلامت امروز ثبت شد (آمادگی: ${HealmoRustBridge.toPersian(snap.readinessScore)} از ۱۰۰).",
        )
    }

    @Synchronized
    fun createWorkout(req: CreateWorkoutRequest): CreateWorkoutResponse {
        val est = HealmoRustBridge.estimateWorkoutLoadModel(
            sport = req.sport,
            durationSec = req.durationSec,
            weightKg = healthProfile.weightKg,
            rpe = req.rpe,
        )
        val item = WorkoutSession(
            id = nextWorkoutId++,
            title = HealmoRustBridge.normalizePersianText(req.title).ifBlank { "تمرین ${req.sport}" },
            sport = HealmoRustBridge.normalizePersianText(req.sport).ifBlank { "تمرین" },
            durationSec = req.durationSec.coerceAtLeast(10),
            distanceKm = req.distanceKm.coerceAtLeast(0.0),
            caloriesKcal = if (req.caloriesKcal > 0) req.caloriesKcal else est.caloriesKcal,
            trimpScore = if (req.trimpScore > 0) req.trimpScore else est.trimpScore,
            rpe = req.rpe.coerceIn(1, 10),
            avgHr = req.avgHr.coerceIn(80, 210),
            elevationGainM = req.elevationGainM.coerceAtLeast(0),
            dateLabel = "هم‌اکنون",
            cityArea = req.cityArea.ifBlank { user.city },
            kudosCount = 0,
            hasKudos = false,
            notes = HealmoRustBridge.normalizePersianText(req.notes),
            routePoints = req.routePoints.ifEmpty { defaultSaadatAbadRoute },
        )
        workouts.add(0, item)
        pushNotification("تمرین جدید ثبت شد", "جلسه «${item.title}» با ${HealmoRustBridge.toPersian(item.caloriesKcal)} کیلوکالری در کارنامه ثبت شد.", "stats")
        return CreateWorkoutResponse(workout = item, message = "تمرین با موفقیت در کارنامه تمرینی ثبت شد.")
    }

    @Synchronized
    fun toggleWorkoutKudos(id: Long): WorkoutKudosResponse {
        val idx = workouts.indexOfFirst { it.id == id }
        if (idx < 0) throw HealmoApiException("تمرین موردنظر یافت نشد.", 404)
        val current = workouts[idx]
        val nextHas = !current.hasKudos
        val nextCount = if (nextHas) current.kudosCount + 1 else (current.kudosCount - 1).coerceAtLeast(0)
        val updated = current.copy(hasKudos = nextHas, kudosCount = nextCount)
        workouts[idx] = updated
        return WorkoutKudosResponse(
            workoutId = id,
            hasKudos = nextHas,
            kudosCount = nextCount,
            workout = updated,
            message = if (nextHas) "تشویق شما ثبت شد!" else "تشویق برداشته شد.",
        )
    }

    @Synchronized
    fun createTabataPreset(req: CreateTabataPresetRequest): CreateTabataPresetResponse {
        val preset = TabataPreset(
            id = nextPresetId++,
            name = HealmoRustBridge.normalizePersianText(req.name).ifBlank { "پریست سفارشی تاباتا" },
            workSec = req.workSec.coerceIn(5, 300),
            restSec = req.restSec.coerceIn(5, 180),
            rounds = req.rounds.coerceIn(1, 30),
            sets = req.sets.coerceIn(1, 10),
            setRestSec = req.setRestSec.coerceIn(10, 300),
            sport = HealmoRustBridge.normalizePersianText(req.sport).ifBlank { "تاباتا" },
            isCustom = true,
        )
        tabataPresets.add(0, preset)
        return CreateTabataPresetResponse(preset = preset, message = "پریست تاباتا ذخیره شد.")
    }

    // --- Step 3: Telemetry, Doctors, Injury Reports & Gear Store ---

    private val doctors = mutableListOf(
        DoctorProfile(
            userId = 101L,
            fullName = "دکتر بهرام رادمنش",
            email = "dr.radmanesh@healmo.ir",
            medicalCouncilCode = "IRMC-۱۴۸۲۰",
            specialty = "متخصص طب ورزشی و آسیب‌های دویدن",
            clinicName = "کلینیک طب ورزش آفتاب ونک",
            city = "تهران، ونک",
            bio = "ارزیابی بیومکانیک دویدن، پیشگیری از التهاب تاندون آشیل و زانوی دونده با پروتکل بازگشت تدریجی.",
            supportedSports = listOf("دویدن", "کوهنوردی و تریل", "دوچرخه‌سواری", "فوتسال"),
            yearsExperience = 11,
            consultationFeeToman = 480000,
            consultationFeeLabel = HealmoRustBridge.formatTomanLabel(480000),
            rating = 4.9,
            isVerified = true,
            acceptsEmergency = true,
        ),
        DoctorProfile(
            userId = 102L,
            fullName = "دکتر سارا مهرآیین",
            email = "dr.mehrayeen@healmo.ir",
            medicalCouncilCode = "IRMC-۱۷۳۹۵",
            specialty = "فوق‌تخصص ارتوپدی شانه و زانو و ورزش‌های راکتی",
            clinicName = "مرکز ارتوپدی ورزشی پالس سعادت‌آباد",
            city = "تهران، سعادت‌آباد",
            bio = "تشخیص و درمان کشیدگی روتاتور کاف، آرنج تنیس‌بازان، پیچ‌خوردگی مچ پا و آسیب‌های منیسک در پدل و تنیس.",
            supportedSports = listOf("پدل", "تنیس", "اسکواش", "بدمینتون", "فوتسال"),
            yearsExperience = 14,
            consultationFeeToman = 620000,
            consultationFeeLabel = HealmoRustBridge.formatTomanLabel(620000),
            rating = 4.9,
            isVerified = true,
            acceptsEmergency = true,
        ),
        DoctorProfile(
            userId = 103L,
            fullName = "دکتر علیرضا توکلی",
            email = "dr.tavakoli@healmo.ir",
            medicalCouncilCode = "IRMC-۲۱۹۰۴",
            specialty = "دکترای تخصصی فیزیوتراپی و بازتوانی ورزشی",
            clinicName = "کلینیک توان‌بخشی حرکت‌نو",
            city = "تهران و کرج",
            bio = "طراحی برنامه فیزیوتراپی مرحله‌به‌مرحله برای کمر، زانو و مچ پا همراه با تمرینات موبیلیتی و پایداری مفصل.",
            supportedSports = listOf("یوگا و تندرستی", "پیلاتس", "بدنسازی", "دویدن", "پدل"),
            yearsExperience = 9,
            consultationFeeToman = 420000,
            consultationFeeLabel = HealmoRustBridge.formatTomanLabel(420000),
            rating = 4.8,
            isVerified = true,
            acceptsEmergency = true,
        ),
        DoctorProfile(
            userId = 104L,
            fullName = "دکتر فریدون صادقی",
            email = "dr.sadeghi@healmo.ir",
            medicalCouncilCode = "IRMC-۱۰۶۵۱",
            specialty = "متخصص قلب و فیزیولوژی ورزش",
            clinicName = "مرکز سنجش قلب و عملکرد ورزشی الهیه",
            city = "تهران، الهیه",
            bio = "پایش نوسانات ضربان قلب، اکسیژن خون و تعیین سقف مجاز ضربان برای تمرینات HIIT و استقامتی.",
            supportedSports = listOf("HIIT و تاباتا", "دویدن", "دوچرخه‌سواری", "پدل"),
            yearsExperience = 16,
            consultationFeeToman = 590000,
            consultationFeeLabel = HealmoRustBridge.formatTomanLabel(590000),
            rating = 5.0,
            isVerified = true,
            acceptsEmergency = true,
        ),
    )

    private val gearItems = mutableListOf(
        WorkoutGearItemDto(
            id = 1L,
            slug = "polar-h10-chest-strap",
            name = "سنسور سینه ضربان قلب پولار H10",
            brand = "Polar",
            category = "سنسور و پایش",
            sport = "دویدن و HIIT",
            trainingModes = listOf("endurance_gps", "hiit_tabata", "racket_court"),
            injuryTags = listOf("پایش ضربان"),
            priceToman = 4850000,
            originalPriceToman = 5300000,
            priceLabel = "۴٬۸۵۰٬۰۰۰ تومان",
            rating = 4.9,
            stockCount = 18,
            badgeLabel = "پرفروش کلینیکی",
            whyNeeded = "ثبت دقیق ECG ضربان قلب بدون تاخیر در تمرینات انفجاری تاباتا و کنترل سقف مجاز ضربان پزشک.",
            features = listOf("دقت ECG با بلوتوث دوگانه", "ضدآب تا ۳۰ متر", "هشدار عبور از سقف ضربان مجاز"),
            imageUrl = "/images/activity-wellness.jpg",
        ),
        WorkoutGearItemDto(
            id = 2L,
            slug = "bauerfeind-malleotrain-ankle",
            name = "مچ‌بند طبی تثبیت‌کننده مچ پا باوئرفیند",
            brand = "Bauerfeind",
            category = "محافظ مفصل",
            sport = "پدل و دویدن",
            trainingModes = listOf("racket_court", "endurance_gps", "rehab_physio"),
            injuryTags = listOf("مچ پا"),
            priceToman = 2350000,
            originalPriceToman = 2650000,
            priceLabel = "۲٬۳۵۰٬۰۰۰ تومان",
            rating = 4.9,
            stockCount = 14,
            badgeLabel = "تایید پزشک ارتوپد",
            whyNeeded = "کاهش ریسک پیچ‌خوردگی مچ پا در تغییر جهت‌های ناگهانی پدل و دویدن روی سطوح ناهموار.",
            features = listOf("بافت تنفس‌پذیر سه‌بعدی", "پد سیلیکونی ماساژ تاندون", "مناسب استفاده داخل کفش ورزشی"),
            imageUrl = "/images/activity-padel.svg",
        ),
        WorkoutGearItemDto(
            id = 3L,
            slug = "asics-gel-nimbus-26-stability",
            name = "کفش دویدن استقامتی اسیکس ژل‌نیمبوس ۲۶",
            brand = "ASICS",
            category = "کفش تخصصی",
            sport = "دویدن",
            trainingModes = listOf("endurance_gps"),
            injuryTags = listOf("زانو", "مچ پا"),
            priceToman = 7900000,
            originalPriceToman = 8500000,
            priceLabel = "۷٬۹۰۰٬۰۰۰ تومان",
            rating = 4.8,
            stockCount = 10,
            badgeLabel = "جذب ضربه حداکثری",
            whyNeeded = "کاهش نیروی G-Force وارده به زانو و مچ پا در مسافت‌های طولانی آسفالت و پارک.",
            features = listOf("فوم FF BLAST PLUS", "پاشنه PureGEL جاذب شوک", "کفی تنفس‌پذیر ارتولایت"),
            imageUrl = "/images/venue-stadium.svg",
        ),
        WorkoutGearItemDto(
            id = 4L,
            slug = "babolat-elbow-compression-sleeve",
            name = "آرنج‌بند فشاری ضدلرزش بابولات",
            brand = "Babolat",
            category = "محافظ مفصل",
            sport = "پدل و تنیس",
            trainingModes = listOf("racket_court", "rehab_physio"),
            injuryTags = listOf("شانه و آرنج"),
            priceToman = 1180000,
            originalPriceToman = 1350000,
            priceLabel = "۱٬۱۸۰٬۰۰۰ تومان",
            rating = 4.7,
            stockCount = 25,
            badgeLabel = "ویژه ورزش‌های راکتی",
            whyNeeded = "جذب ارتعاش ضربه راکت پدل و تنیس برای پیشگیری از آرنج تنیس‌بازان و التهاب تاندون ساعد.",
            features = listOf("فشار مدرج پزشکی", "بافت ضدتعریق", "بدون محدودیت دامنه حرکت"),
            imageUrl = "/images/activity-padel.svg",
        ),
        WorkoutGearItemDto(
            id = 5L,
            slug = "mcdavid-patella-knee-strap",
            name = "زانوبند کشکک و تثبیت رباط مک‌دیوید",
            brand = "McDavid",
            category = "محافظ مفصل",
            sport = "پدل، دویدن و بدنسازی",
            trainingModes = listOf("racket_court", "endurance_gps", "strength_hypertrophy", "rehab_physio"),
            injuryTags = listOf("زانو"),
            priceToman = 1690000,
            originalPriceToman = 1920000,
            priceLabel = "۱٬۶۹۰٬۰۰۰ تومان",
            rating = 4.8,
            stockCount = 22,
            badgeLabel = "پیشنهاد بازتوانی",
            whyNeeded = "توزیع یکنواخت فشار روی تاندون کشکک هنگام اسکوات، لانج جهشی و اسمش‌های پدل.",
            features = listOf("استرپ دوتایی قابل تنظیم", "نئوپرن حرارتی درمانی", "ثبات جانبی کشکک زانو"),
            imageUrl = "/images/venue-center.jpg",
        ),
        WorkoutGearItemDto(
            id = 6L,
            slug = "reebok-hiit-speed-rope-mat",
            name = "پکیج مت ضدلغزش و طناب سرعتی HIIT",
            brand = "Reebok",
            category = "تجهیزات تمرینی",
            sport = "HIIT و تاباتا",
            trainingModes = listOf("hiit_tabata"),
            injuryTags = listOf("زانو", "مچ پا"),
            priceToman = 1450000,
            originalPriceToman = 1650000,
            priceLabel = "۱٬۴۵۰٬۰۰۰ تومان",
            rating = 4.7,
            stockCount = 30,
            badgeLabel = "مناسب تاباتا",
            whyNeeded = "جذب فشار فرود در برپی و اسکات پرشی روی کف سخت با ضخامت استاندارد ۸ میلی‌متر.",
            features = listOf("فوم TPE ضدلغزش با چگالی بالا", "بلبرینگ فلزی سریع طناب", "قابل شست‌وشو و سبک"),
            imageUrl = "/images/venue-indoor.svg",
        ),
        WorkoutGearItemDto(
            id = 7L,
            slug = "sbd-neoprene-lifting-belt",
            name = "کمربند بدنسازی و محافظ کمر نئوپرن پاور",
            brand = "SBD",
            category = "محافظ ستون فقرات",
            sport = "بدنسازی",
            trainingModes = listOf("strength_hypertrophy"),
            injuryTags = listOf("کمر"),
            priceToman = 2890000,
            originalPriceToman = 3200000,
            priceLabel = "۲٬۸۹۰٬۰۰۰ تومان",
            rating = 4.9,
            stockCount = 12,
            badgeLabel = "حمایت کمری سنگین",
            whyNeeded = "افزایش فشار داخل شکمی و پایداری مهره‌های کمری در ددلیفت، اسکوات و پرس سرشانه.",
            features = listOf("عرض یکنواخت ۱۰ سانتی‌متری", "قفل ایمنی سریع", "دوخت سه‌ردیفه صنعتی"),
            imageUrl = "/images/venue-indoor.svg",
        ),
        WorkoutGearItemDto(
            id = 9L,
            slug = "triggerpoint-grid-foam-roller",
            name = "فوم رولر ریکاوری عضلانی تریگرپوینت",
            brand = "TriggerPoint",
            category = "ریکاوری و موبیلیتی",
            sport = "یوگا و تندرستی",
            trainingModes = listOf("mobility_recovery", "rehab_physio", "endurance_gps"),
            injuryTags = listOf("کمر", "زانو"),
            priceToman = 1750000,
            originalPriceToman = 1980000,
            priceLabel = "۱٬۷۵۰٬۰۰۰ تومان",
            rating = 4.9,
            stockCount = 24,
            badgeLabel = "ریکاوری فاسیا",
            whyNeeded = "آزادسازی گره‌های عضلانی کمر، همسترینگ و باند ایلیوتیبیال پس از تمرینات استقامتی.",
            features = listOf("الگوی چندسطحی", "هسته مقاوم تا ۲۲۰ کیلوگرم", "افزایش جریان خون موضعی"),
            imageUrl = "/images/activity-wellness.jpg",
        ),
        WorkoutGearItemDto(
            id = 10L,
            slug = "theraband-clx-rehab-kit",
            name = "ست کش مقاومتی فیزیوتراپی شانه و زانو تراباند",
            brand = "TheraBand",
            category = "تجهیزات بازتوانی",
            sport = "بازتوانی",
            trainingModes = listOf("rehab_physio", "mobility_recovery"),
            injuryTags = listOf("شانه و آرنج", "زانو", "مچ پا"),
            priceToman = 980000,
            originalPriceToman = 1150000,
            priceLabel = "۹۸۰٬۰۰۰ تومان",
            rating = 4.9,
            stockCount = 40,
            badgeLabel = "پروتکل کلینیکی",
            whyNeeded = "ست ۳ سطح مقاومت سبک تا متوسط برای تقویت تدریجی روتاتور کاف، زانو و مچ پا در فاز بازتوانی.",
            features = listOf("بدون لاتکس و ضدحساسیت", "دارای حلقه‌های شماره‌دار", "راهنمای حرکات فیزیوتراپی"),
            imageUrl = "/images/activity-wellness.jpg",
        ),
        WorkoutGearItemDto(
            id = 11L,
            slug = "garmin-hrm-spo2-band",
            name = "مچ‌بند هوشمند پایش ضربان و اکسیژن خون گارمین فیت",
            brand = "Garmin",
            category = "سنسور و پایش",
            sport = "همه رشته‌ها",
            trainingModes = listOf("endurance_gps", "hiit_tabata", "racket_court", "strength_hypertrophy", "mobility_recovery", "rehab_physio"),
            injuryTags = listOf("پایش ضربان"),
            priceToman = 5400000,
            originalPriceToman = 5950000,
            priceLabel = "۵٬۴۰۰٬۰۰۰ تومان",
            rating = 4.8,
            stockCount = 15,
            badgeLabel = "هشدار ناهنجاری زنده",
            whyNeeded = "پایش پیوسته ضربان قلب، اکسیژن خون و لرزش هشدار در لحظه عبور از آستانه مجاز پزشکی.",
            features = listOf("سنسور اپتیکال نسل جدید", "تخمین مداوم SpO2", "باتری ۷ روزه"),
            imageUrl = "/images/venue-center.jpg",
        ),
    )

    private val telemetrySessions = mutableListOf(
        TelemetrySessionDto(
            id = 1L,
            userId = 1L,
            clientLocalId = "seed-telemetry-run-001",
            workoutId = 1L,
            trainingMode = "endurance_gps",
            sport = "دویدن",
            title = "تله‌متری تمپو صبحگاهی پارک ملت",
            startedAt = "۱۴۰۵/۰۹/۱۱ • ۰۷:۱۵",
            endedAt = "۱۴۰۵/۰۹/۱۱ • ۰۷:۴۶",
            durationSec = 1860,
            sensorPermissions = SensorPermissionsSnapshot(true, true, true, true, true),
            avgHr = 156,
            maxHr = 175,
            estSpo2 = 98.2,
            peakGForce = 1.65,
            avgCadence = 174,
            stepsCount = 5400,
            distanceKm = 6.4,
            caloriesKcal = 495,
            strainScore = 76,
            anomalyDetected = false,
            anomalySummary = "",
            deviceSource = "phone_sensors",
        ),
        TelemetrySessionDto(
            id = 2L,
            userId = 1L,
            clientLocalId = "seed-telemetry-padel-002",
            workoutId = 2L,
            trainingMode = "racket_court",
            sport = "پدل",
            title = "تله‌متری مسابقه پدل سعادت‌آباد",
            startedAt = "۱۴۰۵/۰۹/۱۰ • ۲۰:۰۰",
            endedAt = "۱۴۰۵/۰۹/۱۰ • ۲۱:۰۰",
            durationSec = 3600,
            sensorPermissions = SensorPermissionsSnapshot(true, true, true, true, true),
            avgHr = 146,
            maxHr = 172,
            estSpo2 = 97.6,
            peakGForce = 2.74,
            avgCadence = 132,
            stepsCount = 4820,
            distanceKm = 2.6,
            caloriesKcal = 540,
            strainScore = 82,
            anomalyDetected = true,
            anomalySummary = "ثبت شتاب ناگهانی ۲.۷۴G در تغییر جهت جانبی",
            deviceSource = "phone_sensors",
        ),
    )

    private val injuryReports = mutableListOf(
        InjuryReportDto(
            id = 1L,
            athleteUserId = 1L,
            athleteName = "آرمان کاظمی",
            athleteEmail = "arman@healmo.ir",
            athleteCity = "تهران، سعادت‌آباد",
            doctorUserId = 102L,
            doctorName = "دکتر سارا مهرآیین",
            doctorSpecialty = "فوق‌تخصص ارتوپدی شانه و زانو و ورزش‌های راکتی",
            clinicName = "مرکز ارتوپدی ورزشی پالس سعادت‌آباد",
            telemetrySessionId = 2L,
            clientLocalId = "seed-injury-padel-001",
            trainingMode = "racket_court",
            sport = "پدل",
            injuredArea = "زانو و مچ پا",
            severity = "moderate",
            painLevel = 5,
            triggerType = "sensor_impact",
            description = "هنگام اسپرینت جانبی برای توپ شیشه، ضربه ۲.۷۴G و درد خفیف در قسمت خارجی زانو و مچ پای راست احساس شد.",
            peakGForce = 2.74,
            hrAtIncident = 172,
            gpsLat = 35.78409,
            gpsLng = 51.375851,
            attachedTelemetry = buildJsonObject {
                put("training_mode", "racket_court")
                put("avg_hr", 146)
                put("max_hr", 172)
                put("peak_g_force", 2.74)
            },
            attachedHealthSnapshot = buildJsonObject {
                put("age", 27)
                put("resting_hr", 56)
                put("latest_readiness_score", 86)
            },
            status = "in_rehab",
            doctorDiagnosis = "کشیدگی خفیف رباط جانبی مچ پا همراه با التهاب تاندون کشکک زانو در اثر تغییر جهت پرشتاب",
            doctorRehabPlan = "۵ روز استراحت نسبی از پرش و اسپرینت، یخ‌درمانی ۱۵ دقیقه‌ای روزی ۲ بار، تمرین ایزومتریک چهارسر ران با زانوبند و بازگشت کنترل‌شده در حالت بازتوانی با سقف ضربان ۱۳۵.",
            restDays = 5,
            safeMaxHr = 135,
            safeMaxGForce = 1.8,
            recommendedGearIds = listOf(2L, 5L),
            recommendedGear = listOf(gearItems[1], gearItems[4]),
            respondedAt = "۲ روز پیش",
            createdAt = "۳ روز پیش",
        ),
    )

    private val gearOrders = mutableListOf<GearOrderDto>()

    @Synchronized
    fun syncTelemetrySessions(req: SyncTelemetryRequest): SyncTelemetryResponse {
        val synced = mutableListOf<TelemetrySessionDto>()
        for (input in req.sessions) {
            if (!input.sensorPermissions.hasAnyPermission) {
                throw HealmoApiException("برای همگام‌سازی تله‌متری، مجوز دسترسی سنسور الزامی است.", 400)
            }
            val existingIdx = telemetrySessions.indexOfFirst { it.clientLocalId == input.clientLocalId && input.clientLocalId.isNotBlank() }
            val dto = TelemetrySessionDto(
                id = if (existingIdx >= 0) telemetrySessions[existingIdx].id else nextTelemetryId++,
                userId = user.id,
                clientLocalId = input.clientLocalId,
                workoutId = input.workoutId,
                trainingMode = input.trainingMode,
                sport = input.sport,
                title = input.title,
                startedAt = input.startedAt,
                endedAt = input.endedAt,
                durationSec = input.durationSec,
                sensorPermissions = input.sensorPermissions,
                avgHr = input.avgHr,
                maxHr = input.maxHr,
                estSpo2 = input.estSpo2,
                peakGForce = input.peakGForce,
                avgCadence = input.avgCadence,
                stepsCount = input.stepsCount,
                distanceKm = input.distanceKm,
                caloriesKcal = input.caloriesKcal,
                strainScore = input.strainScore,
                anomalyDetected = input.anomalyDetected,
                anomalySummary = input.anomalySummary,
                vitalSamples = input.vitalSamples,
                summaryMetrics = input.summaryMetrics,
                deviceSource = input.deviceSource,
                createdAt = "هم‌اکنون",
            )
            if (existingIdx >= 0) {
                telemetrySessions[existingIdx] = dto
            } else {
                telemetrySessions.add(0, dto)
            }
            synced.add(dto)
        }
        return SyncTelemetryResponse(
            syncedCount = synced.size,
            sessions = synced,
            message = "${HealmoRustBridge.toPersian(synced.size)} جلسه تله‌متری در فضای ابری ذخیره شد.",
        )
    }

    @Synchronized
    fun getTelemetrySessions(trainingMode: String?): TelemetryListResponse {
        val mode = trainingMode?.trim().orEmpty()
        val list = telemetrySessions.filter { mode.isBlank() || it.trainingMode == mode }
        return TelemetryListResponse(sessions = list, total = list.size)
    }

    @Synchronized
    fun getDoctors(sport: String?, city: String?, specialty: String?): DoctorsListResponse {
        val ns = HealmoRustBridge.normalizePersianText(sport ?: "")
        val nc = HealmoRustBridge.normalizePersianText(city ?: "")
        val nspec = HealmoRustBridge.normalizePersianText(specialty ?: "")
        val list = doctors.filter { doc ->
            (isAll(ns) || doc.supportedSports.any { it.contains(ns) } || doc.specialty.contains(ns)) &&
                (isAll(nc) || doc.city.contains(cityRoot(nc))) &&
                (isAll(nspec) || doc.specialty.contains(nspec))
        }
        return DoctorsListResponse(doctors = list, total = list.size)
    }

    @Synchronized
    fun registerDoctor(req: RegisterDoctorRequest): RegisterDoctorResponse {
        val code = HealmoRustBridge.normalizePersianText(req.medicalCouncilCode)
        val spec = HealmoRustBridge.normalizePersianText(req.specialty)
        val clinic = HealmoRustBridge.normalizePersianText(req.clinicName)
        if (code.isBlank() || spec.isBlank() || clinic.isBlank()) {
            throw HealmoApiException("کد نظام پزشکی، تخصص و نام کلینیک الزامی است.", 400)
        }
        val name = HealmoRustBridge.normalizePersianText(req.fullName ?: "").ifBlank { user.fullName }
        val dp = DoctorProfile(
            userId = user.id,
            fullName = name,
            email = user.email,
            medicalCouncilCode = code,
            specialty = spec,
            clinicName = clinic,
            city = HealmoRustBridge.normalizePersianText(req.city).ifBlank { user.city },
            bio = HealmoRustBridge.normalizePersianText(req.bio),
            supportedSports = req.supportedSports.ifEmpty { listOf("پدل", "دویدن") },
            yearsExperience = req.yearsExperience.coerceAtLeast(1),
            consultationFeeToman = req.consultationFeeToman.coerceAtLeast(0),
            consultationFeeLabel = HealmoRustBridge.formatTomanLabel(req.consultationFeeToman),
            rating = 4.9,
            isVerified = true,
            acceptsEmergency = req.acceptsEmergency ?: true,
        )
        user = user.copy(fullName = name, role = "doctor", doctorProfile = dp)
        doctors.removeAll { it.userId == user.id }
        doctors.add(0, dp)
        return RegisterDoctorResponse(
            user = user,
            doctorProfile = dp,
            message = "پروفایل پزشک ورزشی شما با موفقیت فعال شد.",
        )
    }

    @Synchronized
    fun reportInjury(req: CreateInjuryReportRequest): CreateInjuryReportResponse {
        val doc = doctors.firstOrNull { it.userId == req.doctorUserId }
            ?: doctors.first()
        val matchedGear = gearItems.filter { g ->
            g.injuryTags.any { req.injuredArea.contains(it) || it.contains(req.injuredArea) } ||
                g.trainingModes.contains(req.trainingMode)
        }.take(4)

        val report = InjuryReportDto(
            id = nextInjuryId++,
            athleteUserId = user.id,
            athleteName = user.fullName,
            athleteEmail = user.email,
            athleteCity = user.city,
            doctorUserId = doc.userId,
            doctorName = doc.fullName,
            doctorSpecialty = doc.specialty,
            clinicName = doc.clinicName,
            telemetrySessionId = req.telemetrySessionId,
            clientLocalId = req.clientLocalId.orEmpty(),
            trainingMode = req.trainingMode,
            sport = HealmoRustBridge.normalizePersianText(req.sport),
            injuredArea = HealmoRustBridge.normalizePersianText(req.injuredArea),
            severity = req.severity,
            painLevel = req.painLevel.coerceIn(1, 10),
            triggerType = req.triggerType,
            description = HealmoRustBridge.normalizePersianText(req.description),
            peakGForce = req.peakGForce,
            hrAtIncident = req.hrAtIncident,
            gpsLat = req.gpsLat,
            gpsLng = req.gpsLng,
            attachedTelemetry = req.attachedTelemetry ?: JsonObject(emptyMap()),
            attachedHealthSnapshot = req.attachedHealthSnapshot ?: JsonObject(emptyMap()),
            status = "pending_review",
            recommendedGearIds = matchedGear.map { it.id },
            recommendedGear = matchedGear,
            createdAt = "هم‌اکنون",
        )
        injuryReports.add(0, report)
        pushNotification(
            "گزارش آسیب ارسال شد",
            "پرونده آسیب ${report.injuredArea} به همراه تله‌متری برای ${doc.fullName} ارسال شد.",
            "clinical",
        )
        return CreateInjuryReportResponse(
            injuryReport = report,
            recommendedGear = matchedGear,
            message = "گزارش آسیب و داده‌های سنسور با موفقیت برای پزشک متخصص ارسال شد.",
        )
    }

    @Synchronized
    fun getAthleteInjuries(): InjuryListResponse {
        val list = injuryReports.filter { it.athleteUserId == user.id }
        return InjuryListResponse(injuries = list, total = list.size)
    }

    @Synchronized
    fun getDoctorCases(): DoctorCasesResponse {
        val isDoc = user.role == "doctor"
        if (!isDoc) return DoctorCasesResponse(cases = emptyList(), total = 0, isDoctor = false)
        val assigned = injuryReports.filter { it.doctorUserId == user.id }
            .ifEmpty { injuryReports.toList() }
        return DoctorCasesResponse(cases = assigned, total = assigned.size, isDoctor = true)
    }

    @Synchronized
    fun respondToDoctorCase(caseId: Long, req: DoctorCaseRespondRequest): DoctorCaseRespondResponse {
        if (user.role != "doctor") {
            throw HealmoApiException("فقط حساب پزشک مجاز به ثبت نسخه بازتوانی است.", 403)
        }
        val idx = injuryReports.indexOfFirst { it.id == caseId }
        if (idx < 0) throw HealmoApiException("پرونده آسیب یافت نشد.", 404)
        val cur = injuryReports[idx]
        val recGear = gearItems.filter { req.recommendedGearIds.contains(it.id) }
        val updated = cur.copy(
            status = req.status.ifBlank { "in_rehab" },
            doctorDiagnosis = HealmoRustBridge.normalizePersianText(req.doctorDiagnosis),
            doctorRehabPlan = HealmoRustBridge.normalizePersianText(req.doctorRehabPlan),
            restDays = req.restDays.coerceIn(0, 365),
            safeMaxHr = req.safeMaxHr.coerceIn(70, 220),
            safeMaxGForce = req.safeMaxGForce.coerceIn(0.5, 10.0),
            recommendedGearIds = req.recommendedGearIds,
            recommendedGear = recGear,
            respondedAt = "هم‌اکنون",
        )
        injuryReports[idx] = updated
        return DoctorCaseRespondResponse(
            doctorCase = updated,
            message = "تشخیص پزشکی و برنامه بازتوانی با موفقیت ثبت و برای ورزشکار ارسال شد.",
        )
    }

    @Synchronized
    fun getWorkoutGear(trainingMode: String?, sport: String?, injuryTag: String?, q: String?): GearListResponse {
        val mode = trainingMode?.trim().orEmpty()
        val ns = HealmoRustBridge.normalizePersianText(sport ?: "")
        val ni = HealmoRustBridge.normalizePersianText(injuryTag ?: "")
        val nq = HealmoRustBridge.normalizePersianText(q ?: "")
        val list = gearItems.filter { item ->
            (isAll(mode) || item.trainingModes.contains(mode)) &&
                (isAll(ns) || item.sport.contains(ns) || item.name.contains(ns)) &&
                (isAll(ni) || item.injuryTags.any { it.contains(ni) || ni.contains(it) }) &&
                (nq.isBlank() || item.name.contains(nq) || item.whyNeeded.contains(nq) || item.brand.contains(nq))
        }
        return GearListResponse(items = list, total = list.size)
    }

    @Synchronized
    fun createGearOrder(req: CreateGearOrderRequest): CreateGearOrderResponse {
        if (req.items.isEmpty()) throw HealmoApiException("سبد خرید خالی است.", 400)
        if (req.shippingAddress.isBlank()) throw HealmoApiException("نشانی تحویل الزامی است.", 400)
        val orderItems = req.items.mapNotNull { inp ->
            val gear = gearItems.firstOrNull { it.id == inp.gearId } ?: return@mapNotNull null
            val qty = inp.quantity.coerceAtLeast(1)
            GearOrderItemDto(
                gearId = gear.id,
                quantity = qty,
                name = gear.name,
                unitPriceToman = gear.priceToman,
                subtotalToman = gear.priceToman * qty,
                priceLabel = HealmoRustBridge.formatTomanLabel(gear.priceToman * qty),
                imageUrl = gear.imageUrl,
            )
        }
        val totalToman = orderItems.sumOf { it.subtotalToman }
        val order = GearOrderDto(
            id = nextOrderId++,
            userId = user.id,
            trainingMode = req.trainingMode.orEmpty(),
            totalToman = totalToman,
            totalLabel = HealmoRustBridge.formatTomanLabel(totalToman),
            city = HealmoRustBridge.normalizePersianText(req.city),
            shippingAddress = HealmoRustBridge.normalizePersianText(req.shippingAddress),
            notes = HealmoRustBridge.normalizePersianText(req.notes.orEmpty()),
            status = "confirmed",
            items = orderItems,
            createdAt = "هم‌اکنون",
        )
        gearOrders.add(0, order)
        pushNotification(
            "سفارش تجهیزات ثبت شد",
            "سفارش شما به مبلغ ${order.totalLabel} تایید شد.",
            "system",
        )
        return CreateGearOrderResponse(order = order, message = "سفارش تجهیزات ورزشی با موفقیت ثبت شد.")
    }

    @Synchronized
    fun getGearOrders(): GearOrdersResponse {
        return GearOrdersResponse(orders = gearOrders.toList(), total = gearOrders.size)
    }

    private fun pushNotification(title: String, message: String, type: String) {
        notifications.add(
            0,
            AppNotification(
                id = nextNotificationId++,
                userId = user.id,
                title = title,
                message = message,
                type = type,
                timeLabel = "هم‌اکنون",
                isRead = false,
            ),
        )
    }

    private fun isAll(value: String?): Boolean {
        val n = HealmoRustBridge.normalizePersianText(value ?: "").lowercase()
        return n.isBlank() || n == "همه" || n == "همه شهرها" || n == "all"
    }

    private fun cityRoot(city: String): String {
        val n = HealmoRustBridge.normalizePersianText(city)
        val idx = n.indexOf('،').let { if (it > 0) it else n.indexOf(',') }
        return if (idx > 0) n.substring(0, idx).trim() else n
    }

    private fun buildOfflineOtpEmailHtml(email: String, code: String): String {
        val persianCode = HealmoRustBridge.toPersian(code)
        return """
            <!DOCTYPE html>
            <html lang="fa" dir="rtl">
            <head>
              <meta charset="utf-8" />
              <style>
                body { margin: 0; padding: 18px; background: #F1F5F9; font-family: Tahoma, sans-serif; color: #0F172A; direction: rtl; }
                .card { max-width: 440px; margin: 0 auto; background: #FFFFFF; border-radius: 20px; border: 1px solid #E2E8F0; overflow: hidden; }
                .head { background: #0066FF; color: #FFFFFF; padding: 20px; text-align: center; }
                .badge { display: inline-block; background: #C7F636; color: #0B0C0E; padding: 4px 12px; border-radius: 999px; font-weight: 800; font-size: 12px; }
                .body { padding: 22px; line-height: 1.8; font-size: 13px; }
                .code { margin: 16px 0; padding: 16px; border-radius: 16px; background: #F8FAFC; border: 2px dashed #0066FF; text-align: center; font-size: 32px; font-weight: 900; letter-spacing: 8px; direction: ltr; color: #0F172A; }
              </style>
            </head>
            <body>
              <div class="card">
                <div class="head">
                  <div style="font-size:20px;font-weight:900;margin-bottom:6px;">HEALMO • هیلمو</div>
                  <span class="badge">کد ورود امن یک‌بارمصرف</span>
                </div>
                <div class="body">
                  <p>سلام! کد تایید ورود شما برای نشانی <bdi dir="ltr"><strong>$email</strong></bdi> صادر شد:</p>
                  <div class="code">$persianCode</div>
                  <p style="color:#475569;margin:0;">این کد به مدت ۱۰ دقیقه معتبر است. لطفاً آن را در اختیار دیگران قرار ندهید.</p>
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()
    }
}
