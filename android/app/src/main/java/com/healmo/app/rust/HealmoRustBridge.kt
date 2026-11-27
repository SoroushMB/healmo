package com.healmo.app.rust

import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.HealmoJson
import com.healmo.app.data.HealthSnapshot
import com.healmo.app.data.HrZone
import com.healmo.app.data.LiveTelemetryAnalysis
import com.healmo.app.data.WorkoutLoadEstimate
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.util.Locale
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object HealmoRustBridge {
    @Volatile
    var isNativeLoaded: Boolean = false
        private set

    init {
        isNativeLoaded = try {
            System.loadLibrary("healmo_core")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    external fun formatPersianDigits(input: String): String

    external fun formatToman(amount: Int, suffix: String): String

    external fun normalizeOtpCode(input: String): String

    external fun validateEmail(email: String): Boolean

    external fun scoreCustomizedOffers(
        preferredSportsJson: String,
        city: String,
        preferredTime: String,
        itemsJson: String,
    ): String

    external fun computeHealthSnapshot(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: String,
        restingHr: Int,
        sleepHours: Double,
        sleepQuality: Int,
        soreness: Int,
        stress: Int,
        steps: Int,
        waterMl: Int,
        waterGoalMl: Int,
    ): String

    external fun estimateWorkoutLoad(
        sport: String,
        durationSec: Int,
        weightKg: Double,
        rpe: Int,
    ): String

    external fun analyzeLiveTelemetry(
        trainingMode: String,
        accelX: Double,
        accelY: Double,
        accelZ: Double,
        gyroMag: Double,
        stepDelta: Int,
        currentHr: Int,
        restingHr: Int,
        maxHr: Int,
        safeMaxHr: Int,
        safeMaxG: Double,
        elapsedSec: Int,
        weightKg: Double,
    ): String

    fun toPersian(input: Any?): String {
        val raw = input?.toString() ?: return ""
        return if (isNativeLoaded) {
            formatPersianDigits(raw)
        } else {
            fallbackPersianDigits(raw)
        }
    }

    fun toPersianDecimal(value: Double, fractionDigits: Int = 1): String {
        val formatted = String.format(Locale.US, "%.${fractionDigits}f", value).replace(".", "٫")
        return toPersian(formatted)
    }

    fun formatTomanLabel(amount: Int, suffix: String = ""): String {
        return if (isNativeLoaded) {
            formatToman(amount, suffix)
        } else {
            if (amount <= 0) "رایگان" else "${fallbackPersianDigits(formatWithThousands(amount))} تومان$suffix"
        }
    }

    fun formatCompactTomanLabel(amount: Int, suffix: String = ""): String {
        if (amount <= 0) return "رایگان"
        val full = formatTomanLabel(amount, "")
        val numberPart = full.removeSuffix(" تومان").trim()
        return "$numberPart ت$suffix"
    }

    fun normalizeOtp(input: String): String {
        return if (isNativeLoaded) {
            normalizeOtpCode(input)
        } else {
            fallbackNormalizeOtp(input)
        }
    }

    fun isEmailValid(email: String): Boolean {
        return if (isNativeLoaded) {
            validateEmail(email)
        } else {
            val trimmed = email.trim()
            trimmed.isNotEmpty() && !trimmed.contains(' ') && Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$").matches(trimmed)
        }
    }

    fun rankOffers(
        preferredSports: List<String>,
        city: String,
        preferredTime: String,
        offers: List<CustomizedOffer>,
    ): List<CustomizedOffer> {
        if (offers.isEmpty()) return offers
        if (!isNativeLoaded) {
            return offers.sortedByDescending { it.effectiveMatchPercent }
        }
        return try {
            val sportsJson = HealmoJson.encodeToString(ListSerializer(String.serializer()), preferredSports)
            val itemsJson = HealmoJson.encodeToString(ListSerializer(CustomizedOffer.serializer()), offers)
            val scoredJson = scoreCustomizedOffers(sportsJson, city, preferredTime, itemsJson)
            HealmoJson.decodeFromString(ListSerializer(CustomizedOffer.serializer()), scoredJson)
        } catch (_: Throwable) {
            offers.sortedByDescending { it.effectiveMatchPercent }
        }
    }

    fun normalizePersianText(input: String): String {
        return input
            .trim()
            .replace('\u064A', '\u06CC')
            .replace('\u0643', '\u06A9')
    }

    fun computeHealthSnapshotModel(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: String,
        restingHr: Int,
        sleepHours: Double,
        sleepQuality: Int,
        soreness: Int,
        stress: Int,
        steps: Int,
        waterMl: Int,
        waterGoalMl: Int,
    ): HealthSnapshot {
        if (isNativeLoaded) {
            try {
                val json = computeHealthSnapshot(
                    weightKg,
                    heightCm,
                    age,
                    gender,
                    restingHr,
                    sleepHours,
                    sleepQuality,
                    soreness,
                    stress,
                    steps,
                    waterMl,
                    waterGoalMl,
                )
                return HealmoJson.decodeFromString(HealthSnapshot.serializer(), json)
            } catch (_: Throwable) {
                // Fall back to identical JVM sports-science formula
            }
        }
        return fallbackComputeHealthSnapshot(
            weightKg,
            heightCm,
            age,
            gender,
            restingHr,
            sleepHours,
            sleepQuality,
            soreness,
            stress,
            steps,
            waterMl,
            waterGoalMl,
        )
    }

    fun estimateWorkoutLoadModel(
        sport: String,
        durationSec: Int,
        weightKg: Double,
        rpe: Int,
    ): WorkoutLoadEstimate {
        if (isNativeLoaded) {
            try {
                val json = estimateWorkoutLoad(sport, durationSec, weightKg, rpe)
                return HealmoJson.decodeFromString(WorkoutLoadEstimate.serializer(), json)
            } catch (_: Throwable) {
                // Fall back to identical JVM sports-science formula
            }
        }
        return fallbackEstimateWorkoutLoad(sport, durationSec, weightKg, rpe)
    }

    fun analyzeLiveTelemetryModel(
        trainingMode: String,
        accelX: Double,
        accelY: Double,
        accelZ: Double,
        gyroMag: Double,
        stepDelta: Int,
        currentHr: Int,
        restingHr: Int,
        maxHr: Int,
        safeMaxHr: Int,
        safeMaxG: Double,
        elapsedSec: Int,
        weightKg: Double,
    ): LiveTelemetryAnalysis {
        if (isNativeLoaded) {
            try {
                val json = analyzeLiveTelemetry(
                    trainingMode = trainingMode,
                    accelX = accelX,
                    accelY = accelY,
                    accelZ = accelZ,
                    gyroMag = gyroMag,
                    stepDelta = stepDelta,
                    currentHr = currentHr,
                    restingHr = restingHr,
                    maxHr = maxHr,
                    safeMaxHr = safeMaxHr,
                    safeMaxG = safeMaxG,
                    elapsedSec = elapsedSec,
                    weightKg = weightKg,
                )
                return HealmoJson.decodeFromString(LiveTelemetryAnalysis.serializer(), json)
            } catch (_: Throwable) {
                // Fall back to identical JVM sports-science formula
            }
        }
        return fallbackAnalyzeLiveTelemetry(
            trainingMode = trainingMode,
            accelX = accelX,
            accelY = accelY,
            accelZ = accelZ,
            gyroMag = gyroMag,
            stepDelta = stepDelta,
            currentHr = currentHr,
            restingHr = restingHr,
            maxHr = maxHr,
            safeMaxHr = safeMaxHr,
            safeMaxG = safeMaxG,
            elapsedSec = elapsedSec,
            weightKg = weightKg,
        )
    }

    private fun fallbackAnalyzeLiveTelemetry(
        trainingMode: String,
        accelX: Double,
        accelY: Double,
        accelZ: Double,
        gyroMag: Double,
        stepDelta: Int,
        currentHr: Int,
        restingHr: Int,
        maxHr: Int,
        safeMaxHr: Int,
        safeMaxG: Double,
        elapsedSec: Int,
        weightKg: Double,
    ): LiveTelemetryAnalysis {
        val mode = trainingMode.trim().lowercase(Locale.US)
        val ax = if (accelX.isFinite()) accelX else 0.0
        val ay = if (accelY.isFinite()) accelY else 0.0
        val az = if (accelZ.isFinite()) accelZ else 9.80665
        val gyro = if (gyroMag.isFinite()) abs(gyroMag).coerceIn(0.0, 25.0) else 0.0
        val dur = elapsedSec.coerceAtLeast(0)
        val w = if (weightKg.isFinite()) weightKg.coerceIn(30.0, 250.0) else 72.0

        val rawAccelMag = sqrt(ax * ax + ay * ay + az * az)
        val rawG = if (rawAccelMag > 0.1) rawAccelMag / 9.80665 else 1.0
        val gForce = (rawG.coerceIn(0.2, 20.0) * 100.0).roundToInt() / 100.0

        val rhr = restingHr.coerceIn(35, 130)
        val mhr = maxHr.coerceIn(max(rhr + 40, 120), 220)
        val hrr = (mhr - rhr).coerceAtLeast(30).toDouble()

        val modeHrOffset = when (mode) {
            "hiit_tabata" -> 68
            "endurance_gps" -> 62
            "racket_court" -> 56
            "strength_hypertrophy" -> 44
            "rehab_physio" -> 32
            "mobility_recovery" -> 26
            else -> 48
        }
        val dynamicMotionHr = (max(0.0, gForce - 1.0) * 14.0 + gyro * 3.5).roundToInt()
        val smoothedHr = if (currentHr > 0) {
            currentHr.coerceIn(40, 220)
        } else {
            (rhr + modeHrOffset + dynamicMotionHr).coerceIn(45, mhr)
        }

        val hrFrac = ((smoothedHr - rhr) / hrr).coerceIn(0.0, 1.15)
        val hrZone = when {
            hrFrac < 0.60 -> "Z1"
            hrFrac < 0.70 -> "Z2"
            hrFrac < 0.80 -> "Z3"
            hrFrac < 0.90 -> "Z4"
            else -> "Z5"
        }

        val steps = stepDelta.coerceAtLeast(0)
        val cadenceSpm = if (steps > 0 && dur > 0) {
            ((steps.toDouble() / (dur.toDouble() / 60.0)).roundToInt()).coerceIn(0, 240)
        } else {
            0
        }

        val baseMet = when (mode) {
            "hiit_tabata" -> 9.6
            "endurance_gps" -> 8.8
            "racket_court" -> 7.4
            "strength_hypertrophy" -> 6.0
            "rehab_physio" -> 3.5
            "mobility_recovery" -> 3.2
            else -> 6.5
        }
        val intensityMult = 0.72 + hrFrac * 0.68
        val caloriesKcal = if (dur == 0) {
            0
        } else {
            (baseMet * intensityMult * w * (dur / 3600.0)).roundToInt().coerceAtLeast(1)
        }

        val durMin = dur / 60.0
        val gLoad = min(24.0, max(0.0, gForce - 1.0) * 9.0)
        val gyroLoad = min(12.0, gyro * 2.5)
        val cardioLoad = hrFrac * 55.0 + min(25.0, durMin * 0.45)
        val strainScore = (cardioLoad + gLoad + gyroLoad).roundToInt().coerceIn(0, 100)

        val impactThreshold = when {
            safeMaxG.isFinite() && safeMaxG > 0.5 -> min(safeMaxG, 3.5)
            mode == "rehab_physio" -> 1.8
            else -> 3.5
        }
        val impactDetected = gForce > impactThreshold

        val hrCeiling = when {
            safeMaxHr > 0 -> safeMaxHr.coerceIn(70, 220)
            mode == "rehab_physio" -> 135
            else -> (mhr * 0.95).roundToInt()
        }
        val hrAlert = smoothedHr > hrCeiling

        val gStr = toPersianDecimal(gForce, 2)
        val ceilingStr = toPersian(hrCeiling)
        val safetyMessage = when {
            impactDetected && hrAlert ->
                "هشدار فوری: ضربه شدید (${gStr}G) و عبور ضربان قلب از سقف مجاز ($ceilingStr)؛ تمرین را متوقف کنید."
            impactDetected ->
                "هشدار ضربه ناگهانی (${gStr}G): احتمال فشار یا آسیب مفصلی — وضعیت بدن را بررسی کنید."
            hrAlert && mode == "rehab_physio" ->
                "هشدار بازتوانی: ضربان قلب از سقف ایمن پزشک ($ceilingStr) عبور کرد؛ شدت تمرین را کاهش دهید."
            hrAlert ->
                "هشدار ضربان قلب بالا: ضربان از آستانه ایمن ($ceilingStr) فراتر رفت؛ کمی استراحت کنید."
            mode == "rehab_physio" ->
                "وضعیت بازتوانی ایمن است؛ ضربان قلب و شتاب حرکتی در محدوده مجاز پزشک قرار دارد."
            else ->
                "پایش سنسورها پایدار است؛ ضربان قلب و فشار تمرینی در محدوده مطلوب قرار دارد."
        }

        return LiveTelemetryAnalysis(
            gForce = gForce,
            smoothedHr = smoothedHr,
            hrZone = hrZone,
            cadenceSpm = cadenceSpm,
            strainScore = strainScore,
            caloriesKcal = caloriesKcal,
            impactDetected = impactDetected,
            hrAlert = hrAlert,
            safetyMessage = safetyMessage,
        )
    }

    private fun fallbackComputeHealthSnapshot(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        gender: String,
        restingHr: Int,
        sleepHours: Double,
        sleepQuality: Int,
        soreness: Int,
        stress: Int,
        steps: Int,
        waterMl: Int,
        waterGoalMl: Int,
    ): HealthSnapshot {
        val w = if (weightKg.isFinite()) weightKg.coerceIn(30.0, 250.0) else 72.0
        val h = if (heightCm.isFinite()) heightCm.coerceIn(100.0, 240.0) else 175.0
        val a = age.coerceIn(10, 100)
        val rhr = restingHr.coerceIn(35, 130)
        val sleepH = if (sleepHours.isFinite()) sleepHours.coerceIn(0.0, 16.0) else 7.5
        val sq = sleepQuality.coerceIn(1, 5)
        val sor = soreness.coerceIn(1, 5)
        val strLvl = stress.coerceIn(1, 5)
        val stp = steps.coerceAtLeast(0)
        val wMl = waterMl.coerceAtLeast(0)
        val wGoal = waterGoalMl.coerceAtLeast(500)

        val hM = h / 100.0
        val bmi = ((w / (hM * hM)) * 10.0).roundToInt() / 10.0
        val bmiCategory = when {
            bmi < 18.5 -> "کمبود وزن"
            bmi < 25.0 -> "وزن نرمال"
            bmi < 30.0 -> "اضافه‌وزن"
            else -> "چاقی"
        }

        val gNorm = normalizePersianText(gender).lowercase()
        val sexOffset = when {
            gNorm.contains("زن") || gNorm.contains("خانم") || gNorm.contains("female") || gNorm == "f" -> -161.0
            gNorm.contains("مرد") || gNorm.contains("آقا") || gNorm.contains("male") || gNorm == "m" -> 5.0
            else -> -78.0
        }
        val bmrKcal = (10.0 * w + 6.25 * h - 5.0 * a + sexOffset).coerceAtLeast(800.0).roundToInt()
        val maxHr = (208.0 - 0.7 * a).coerceIn(120.0, 210.0).roundToInt()
        val hrr = (maxHr - rhr).coerceAtLeast(30).toDouble()

        val zones = listOf(
            Triple("Z1", "ریکاوری فعال", Triple(0.50, 0.60, "#38BDF8")),
            Triple("Z2", "چربی‌سوزی و پایه", Triple(0.60, 0.70, "#10B981")),
            Triple("Z3", "هوازی متعادل", Triple(0.70, 0.80, "#C7F636")),
            Triple("Z4", "آستانه بی‌هوازی", Triple(0.80, 0.90, "#F59E0B")),
            Triple("Z5", "حداکثر توان", Triple(0.90, 1.00, "#EF4444")),
        ).map { (z, name, meta) ->
            HrZone(
                zone = z,
                name = name,
                minBpm = (rhr + hrr * meta.first).roundToInt(),
                maxBpm = (rhr + hrr * meta.second).roundToInt(),
                colorHex = meta.third,
            )
        }

        val sleepDurPts = (32.0 - abs(sleepH - 8.0) * 6.5).coerceIn(0.0, 32.0)
        val sleepQualPts = (sq / 5.0) * 20.0
        val sorenessPts = ((6 - sor) / 5.0) * 18.0
        val stressPts = ((6 - strLvl) / 5.0) * 15.0
        val hydrationRatio = (wMl.toDouble() / wGoal.toDouble()).coerceIn(0.0, 1.0)
        val hydrationPts = hydrationRatio * 10.0
        val stepsPts = (stp / 8000.0).coerceIn(0.0, 1.0) * 5.0
        val rhrAdj = when {
            rhr <= 56 -> 3.0
            rhr <= 65 -> 1.0
            rhr >= 80 -> -4.0
            else -> 0.0
        }
        val readinessScore = (sleepDurPts + sleepQualPts + sorenessPts + stressPts + hydrationPts + stepsPts + rhrAdj)
            .roundToInt()
            .coerceIn(0, 100)

        val readinessLabel = when {
            readinessScore >= 85 -> "آمادگی اوج"
            readinessScore >= 70 -> "آمادگی مطلوب"
            readinessScore >= 50 -> "آمادگی متوسط"
            else -> "نیاز به ریکاوری"
        }

        val readinessAdvice = when {
            readinessScore >= 85 -> "بدن شما در بهترین وضعیت ریکاوری است؛ امروز برای تمرین پرفشار یا مسابقه کاملاً آماده‌اید."
            sleepH < 6.5 || sq <= 2 -> "خواب دیشب کمتر از حد بهینه بوده است؛ شدت تمرین را متوسط نگه دارید و امشب زودتر بخوابید."
            sor >= 4 -> "کوفتگی عضلانی بالاست؛ یک جلسه ریکاوری فعال در ناحیه Z1 یا حرکات کششی توصیه می‌شود."
            strLvl >= 4 -> "سطح استرس بالا گزارش شده است؛ تمرین هوازی ملایم یا یوگا و تنفس عمیق انتخاب بهتری است."
            hydrationRatio < 0.65 -> "آبرسانی بدن کافی نیست؛ پیش از شروع تمرین حداقل ۵۰۰ میلی‌لیتر آب بنوشید."
            readinessScore >= 70 -> "وضعیت بدنی متعادل و پایدار است؛ تمرین در ناحیه‌های Z2 و Z3 بازدهی بالایی خواهد داشت."
            else -> "امروز تمرین سبک تا متوسط همراه با گرم‌کردن کامل و توجه به ریکاوری را در اولویت قرار دهید."
        }

        return HealthSnapshot(
            bmi = bmi,
            bmiCategory = bmiCategory,
            bmrKcal = bmrKcal,
            maxHr = maxHr,
            readinessScore = readinessScore,
            readinessLabel = readinessLabel,
            readinessAdvice = readinessAdvice,
            hrZones = zones,
        )
    }

    private fun fallbackEstimateWorkoutLoad(
        sport: String,
        durationSec: Int,
        weightKg: Double,
        rpe: Int,
    ): WorkoutLoadEstimate {
        val dur = durationSec.coerceAtLeast(0)
        if (dur == 0) return WorkoutLoadEstimate(caloriesKcal = 0, trimpScore = 0)
        val w = if (weightKg.isFinite()) weightKg.coerceIn(30.0, 250.0) else 72.0
        val rpeC = rpe.coerceIn(1, 10)
        val norm = normalizePersianText(sport).lowercase()
        val baseMet = when {
            norm.contains("تاباتا") || norm.contains("hiit") || norm.contains("اینتروال") -> 9.5
            norm.contains("دویدن") || norm.contains("دو") || norm.contains("run") -> 9.0
            norm.contains("فوتسال") || norm.contains("فوتبال") -> 8.5
            norm.contains("بسکتبال") || norm.contains("اسکواش") -> 8.0
            norm.contains("پدل") || norm.contains("تنیس") || norm.contains("بدمینتون") -> 7.0
            norm.contains("والیبال") -> 5.5
            norm.contains("پیلاتس") -> 4.0
            norm.contains("یوگا") || norm.contains("تندرستی") || norm.contains("ریکاوری") -> 3.2
            else -> 6.5
        }
        val rpeFactor = 0.65 + rpeC * 0.06
        val calories = (baseMet * rpeFactor * w * (dur / 3600.0)).roundToInt().coerceAtLeast(1)
        val durationMin = dur / 60.0
        val hrFrac = (0.35 + (rpeC / 10.0) * 0.58).coerceIn(0.35, 0.95)
        val trimp = (durationMin * hrFrac * 0.64 * exp(1.92 * hrFrac)).roundToInt().coerceAtLeast(1)
        return WorkoutLoadEstimate(caloriesKcal = calories, trimpScore = trimp)
    }

    private fun formatWithThousands(amount: Int): String {
        val raw = amount.toString()
        val sb = StringBuilder(raw.length + raw.length / 3)
        for (i in raw.indices) {
            if (i > 0 && (raw.length - i) % 3 == 0) {
                sb.append('٬')
            }
            sb.append(raw[i])
        }
        return sb.toString()
    }

    private fun fallbackPersianDigits(input: String): String {
        val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '0'..'9' -> sb.append(persianDigits[ch - '0'])
                in '\u0660'..'\u0669' -> sb.append(persianDigits[ch.code - 0x0660])
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun fallbackNormalizeOtp(input: String): String {
        val sb = StringBuilder()
        for (ch in input) {
            val mapped = when (ch) {
                in '0'..'9' -> ch
                in '\u06F0'..'\u06F9' -> ('0'.code + (ch.code - 0x06F0)).toChar()
                in '\u0660'..'\u0669' -> ('0'.code + (ch.code - 0x0660)).toChar()
                else -> null
            }
            if (mapped != null) {
                sb.append(mapped)
                if (sb.length == 4) break
            }
        }
        return sb.toString()
    }
}
