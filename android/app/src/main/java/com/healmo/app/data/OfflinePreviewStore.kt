package com.healmo.app.data

import com.healmo.app.rust.HealmoRustBridge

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
        user = user.copy(
            fullName = req.fullName.ifBlank { user.fullName },
            city = req.city.ifBlank { user.city },
            onboardingCompleted = true,
            surveyCompleted = true,
            preferredSports = sports,
            goal = req.goal,
            preferredTime = req.preferredTime,
            levelLabel = level,
            weeklyFrequency = req.weeklyFrequency,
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
