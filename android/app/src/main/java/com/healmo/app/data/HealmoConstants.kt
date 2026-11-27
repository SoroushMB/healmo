package com.healmo.app.data

import androidx.annotation.DrawableRes
import com.healmo.app.R
import com.healmo.app.rust.HealmoRustBridge

data class SurveyGoalOption(
    val id: String,
    val label: String,
    val hint: String,
)

data class BookingDateOption(
    val value: String,
    val shortLabel: String,
    val dayName: String,
)

data class SortOptionItem(
    val key: String,
    val label: String,
    val hint: String,
)

object HealmoConstants {
    val CITY_OPTIONS = listOf(
        "تهران، سعادت‌آباد",
        "تهران، شهرک غرب",
        "تهران، ونک",
        "تهران، سئول",
        "تهران، الهیه",
        "تهران، نیاوران",
        "تهران، فرمانیه",
        "کرج، مهرشهر",
    )

    val VENUE_CITY_CHIPS = listOf("همه", "تهران", "کرج") + CITY_OPTIONS

    val SPORT_FILTER_OPTIONS = listOf(
        "همه",
        "پدل",
        "تنیس",
        "فوتسال",
        "یوگا و تندرستی",
        "پیلاتس",
        "بسکتبال",
        "والیبال",
        "بدمینتون",
        "اسکواش",
        "دویدن",
    )

    val SURVEY_SPORT_OPTIONS = listOf(
        "پدل",
        "تنیس",
        "فوتسال",
        "یوگا و تندرستی",
        "پیلاتس",
        "دویدن",
        "بسکتبال",
        "اسکواش",
    )

    val SURVEY_GOAL_OPTIONS = listOf(
        SurveyGoalOption(
            id = "تناسب اندام و انرژی روزانه",
            label = "تناسب اندام و انرژی روزانه",
            hint = "برنامه‌های مستمر، تمرینات هوازی و حفظ شادابی",
        ),
        SurveyGoalOption(
            id = "کاهش استرس و ریکاوری",
            label = "کاهش استرس و ریکاوری",
            hint = "جلسات آرامش‌بخش، یوگا، پیلاتس و حرکات اصلاحی",
        ),
        SurveyGoalOption(
            id = "ورزش گروهی و پیدا کردن هم‌تیمی",
            label = "ورزش گروهی و پیدا کردن هم‌تیمی",
            hint = "بازی‌های دونفره و تیمی با افراد هم‌سطح در محله شما",
        ),
        SurveyGoalOption(
            id = "رقابت و ارتقای رده‌بندی",
            label = "رقابت و ارتقای رده‌بندی",
            hint = "مسابقات چالش‌برانگیز، تورنمنت‌ها و کسب امتیاز جدول",
        ),
    )

    val SURVEY_TIME_OPTIONS = listOf("صبحگاهی", "عصرگاهی", "شبانه", "آخر هفته")

    val SURVEY_LEVEL_OPTIONS = listOf("مقدماتی", "متوسط", "پیشرفته")

    val HOST_LEVEL_OPTIONS = listOf("همه سطوح", "مقدماتی", "سطح متوسط", "سطح پیشرفته")

    val BOOKING_DATE_OPTIONS = listOf(
        BookingDateOption("۱۴۰۵/۰۹/۱۲", "۱۲ آذر", "دوشنبه"),
        BookingDateOption("۱۴۰۵/۰۹/۱۳", "۱۳ آذر", "سه‌شنبه"),
        BookingDateOption("۱۴۰۵/۰۹/۱۴", "۱۴ آذر", "چهارشنبه"),
        BookingDateOption("۱۴۰۵/۰۹/۱۵", "۱۵ آذر", "پنج‌شنبه"),
    )

    val VENUE_SORT_OPTIONS = listOf(
        SortOptionItem("distance", "نزدیک‌ترین", "بر اساس فاصله از شما"),
        SortOptionItem("rating", "بیشترین امتیاز", "محبوب‌ترین مجموعه‌ها"),
        SortOptionItem("price_asc", "ارزان‌ترین", "شروع از کمترین تعرفه"),
        SortOptionItem("price_desc", "گران‌ترین", "مجموعه‌های لوکس و ویژه"),
    )

    val CLUB_SPORTS = listOf("همه", "پدل", "دویدن", "فوتسال", "یوگا و تندرستی", "تنیس")

    val STANDING_SPORTS = listOf("همه", "پدل", "فوتسال", "تنیس", "اسکواش")

    val TRAINING_MODES = listOf(
        TrainingModeSpec(
            id = "endurance_gps",
            title = "استقامتی و GPS",
            defaultSport = "دویدن",
            subtitle = "شتاب‌سنج + GPS مسیر + ضربان هوازی",
            iconKey = "run",
        ),
        TrainingModeSpec(
            id = "hiit_tabata",
            title = "HIIT و تاباتا",
            defaultSport = "تاباتا",
            subtitle = "پایش ضربان انفجاری و اوج فشار قلبی",
            iconKey = "bolt",
        ),
        TrainingModeSpec(
            id = "racket_court",
            title = "راکتی و زمین",
            defaultSport = "پدل",
            subtitle = "تشخیص شتاب تغییر جهت و ضربه مفصلی",
            iconKey = "racket",
        ),
        TrainingModeSpec(
            id = "strength_hypertrophy",
            title = "قدرتی و بدنسازی",
            defaultSport = "بدنسازی",
            subtitle = "کنترل ثبات کمری و فشار وزنه",
            iconKey = "strength",
        ),
        TrainingModeSpec(
            id = "mobility_recovery",
            title = "موبیلیتی و ریکاوری",
            defaultSport = "یوگا و تندرستی",
            subtitle = "پایش آرامش، تنفس و ریکاوری Z1",
            iconKey = "mobility",
        ),
        TrainingModeSpec(
            id = "rehab_physio",
            title = "بازتوانی و فیزیوتراپی",
            defaultSport = "بازتوانی",
            subtitle = "محدودیت ایمن سقف ضربان و G-Force پزشک",
            iconKey = "rehab",
        ),
    )

    val INJURED_AREA_OPTIONS = listOf(
        "زانو و مچ پا",
        "شانه و آرنج",
        "کمر",
        "مچ پا",
        "زانو",
        "همسترینگ و کشاله",
    )

    val DOCTOR_SPECIALTY_OPTIONS = listOf(
        "متخصص طب ورزشی و آسیب‌های دویدن",
        "فوق‌تخصص ارتوپدی شانه و زانو و ورزش‌های راکتی",
        "دکترای تخصصی فیزیوتراپی و بازتوانی ورزشی",
        "متخصص قلب و فیزیولوژی ورزش",
    )
}

data class TrainingModeSpec(
    val id: String,
    val title: String,
    val defaultSport: String,
    val subtitle: String,
    val iconKey: String,
)

enum class AssetKind {
    ACTIVITY,
    VENUE,
    AVATAR,
    BANNER,
    HERO,
}

@DrawableRes
fun resolveDrawableRes(
    rawUrl: String?,
    kind: AssetKind = AssetKind.ACTIVITY,
    sportHint: String? = null,
): Int {
    val trimmed = (rawUrl ?: "").trim()
    when (trimmed) {
        "/images/avatar-user.png", "/images/avatar-user.jpg" -> return R.drawable.avatar_user
        "/images/profile-skyline.png", "/images/profile-skyline.svg" -> return R.drawable.profile_skyline
        "/images/hero-court.png", "/images/hero-court.svg" -> return R.drawable.hero_court
        "/images/activity-padel.png", "/images/activity-padel.svg" -> return R.drawable.activity_padel
        "/images/activity-wellness.png", "/images/activity-wellness.jpg" -> return R.drawable.activity_wellness
        "/images/venue-center.png", "/images/venue-center.jpg" -> return R.drawable.venue_center
        "/images/venue-stadium.png", "/images/venue-stadium.svg" -> return R.drawable.venue_stadium
        "/images/venue-indoor.png", "/images/venue-indoor.svg" -> return R.drawable.venue_indoor
    }

    return when (kind) {
        AssetKind.AVATAR -> R.drawable.avatar_user
        AssetKind.BANNER -> R.drawable.profile_skyline
        AssetKind.HERO -> R.drawable.hero_court
        AssetKind.VENUE -> R.drawable.venue_center
        AssetKind.ACTIVITY -> {
            val s = HealmoRustBridge.normalizePersianText(sportHint ?: "")
            if (s.contains("پدل") || s.contains("تنیس") || s.contains("اسکواش") || s.contains("بدمینتون")) {
                R.drawable.activity_padel
            } else {
                R.drawable.activity_wellness
            }
        }
    }
}

@DrawableRes
fun resolveBadgeDrawable(slug: String): Int? {
    return when (slug) {
        "streak-3-weeks" -> R.drawable.badge_streak
        "early-bird" -> R.drawable.badge_earlybird
        "zero-no-shows" -> R.drawable.badge_zeronoshow
        else -> null
    }
}
