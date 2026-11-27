package com.healmo.app

import com.healmo.app.data.CreateBookingRequest
import com.healmo.app.data.CreateGearOrderRequest
import com.healmo.app.data.CreateInjuryReportRequest
import com.healmo.app.data.CreateInjuryReportResponse
import com.healmo.app.data.CreateTabataPresetRequest
import com.healmo.app.data.CreateWorkoutRequest
import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.DailyHealthRequest
import com.healmo.app.data.DoctorCaseRespondRequest
import com.healmo.app.data.DoctorCaseRespondResponse
import com.healmo.app.data.DoctorsListResponse
import com.healmo.app.data.GearListResponse
import com.healmo.app.data.GearOrderItemInput
import com.healmo.app.data.GearOrdersResponse
import com.healmo.app.data.GpsTrackPoint
import com.healmo.app.data.HealmoApiException
import com.healmo.app.data.HealmoBackendContractAdapter
import com.healmo.app.data.HealmoJson
import com.healmo.app.data.HomeResponse
import com.healmo.app.data.OfflinePreviewStore
import com.healmo.app.data.RegisterDoctorRequest
import com.healmo.app.data.RegisterDoctorResponse
import com.healmo.app.data.RequestOtpResponse
import com.healmo.app.data.SensorPermissionsSnapshot
import com.healmo.app.data.SubmitSurveyRequest
import com.healmo.app.data.SyncTelemetryRequest
import com.healmo.app.data.SyncTelemetryResponse
import com.healmo.app.data.SyncTelemetrySessionInput
import com.healmo.app.data.UpdateHealthProfileRequest
import com.healmo.app.data.VerifyOtpResponse
import com.healmo.app.data.VitalSampleDto
import com.healmo.app.rust.HealmoRustBridge
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HealmoUnitTest {
    @Test
    fun bridgeHelpersFormatPersianAndOtp() {
        assertEquals("۱۴۰۵/۰۹/۱۲", HealmoRustBridge.toPersian("1405/09/12"))
        assertEquals("۲۸۰٬۰۰۰ تومان / نفر", HealmoRustBridge.formatTomanLabel(280000, " / نفر"))
        assertEquals("رایگان", HealmoRustBridge.formatTomanLabel(0))
        assertEquals("1234", HealmoRustBridge.normalizeOtp("۱۲-۳۴"))
        assertTrue(HealmoRustBridge.isEmailValid("arman@healmo.ir"))
        assertFalse(HealmoRustBridge.isEmailValid("not-an-email"))
    }

    @Test
    fun deserializesGoBackendAuthAndOfferPayloads() {
        val otpJson = """
            {
              "message": "کد تایید ارسال شد.",
              "email": "user@healmo.ir",
              "expires_in_seconds": 600,
              "delivery_mode": "outbox",
              "dev_otp": "4921",
              "email_subject": "کد ورود",
              "email_preview_html": "<html><body>4921</body></html>"
            }
        """.trimIndent()
        val otpResp = HealmoJson.decodeFromString(RequestOtpResponse.serializer(), otpJson)
        assertEquals("4921", otpResp.effectiveDevOtp)
        assertTrue(otpResp.effectivePreviewHtml.contains("4921"))

        val verifyJson = """
            {
              "token": "abc123token",
              "user": {
                "id": 2,
                "email": "user@healmo.ir",
                "full_name": "عضو جدید هیلمو",
                "city": "تهران، سعادت‌آباد",
                "onboarding_completed": false,
                "survey_completed": false,
                "preferred_sports": []
              },
              "is_new_user": true,
              "needs_survey": true,
              "message": "ورود تایید شد"
            }
        """.trimIndent()
        val verifyResp = HealmoJson.decodeFromString(VerifyOtpResponse.serializer(), verifyJson)
        assertEquals("abc123token", verifyResp.effectiveToken)
        assertTrue(verifyResp.needsSurvey)

        val offerJson = """
            {
              "id": "venue-1",
              "title": "۲۵٪ تخفیف رزرو مجموعه سعادت‌آباد",
              "subtitle": "سانس پدل",
              "description": "سانس پدل",
              "badge": "پیشنهاد طلایی",
              "badge_label": "پیشنهاد طلایی",
              "discount_percent": 25,
              "promo_code": "HLM-PADEL25",
              "sport": "پدل",
              "target_type": "venue",
              "target_id": 1,
              "target_name": "مجموعه سعادت‌آباد",
              "original_price_toman": 850000,
              "discounted_price_toman": 638000,
              "discounted_price_label": "۶۳۸٬۰۰۰ تومان / ساعت",
              "price_label": "۶۳۸٬۰۰۰ تومان / ساعت",
              "match_score": 94,
              "match_percent": 94
            }
        """.trimIndent()
        val offer = HealmoJson.decodeFromString(CustomizedOffer.serializer(), offerJson)
        assertEquals("venue-1", offer.id)
        assertEquals(94, offer.effectiveMatchPercent)
        assertEquals(1L, offer.effectiveVenueId)
    }

    @Test
    fun offlineStoreFullOtpSurveyBookingFlow() {
        val store = OfflinePreviewStore()
        val otp = store.requestOtp("test@healmo.ir")
        assertEquals(4, otp.effectiveDevOtp.length)

        val verify = store.verifyOtp("test@healmo.ir", otp.effectiveDevOtp)
        assertTrue(verify.needsSurvey)

        val surveyResp = store.submitSurvey(
            SubmitSurveyRequest(
                fullName = "سروش بابایی",
                city = "تهران، سعادت‌آباد",
                preferredSports = listOf("پدل"),
                favoriteSports = listOf("پدل"),
                goal = "ورزش گروهی و پیدا کردن هم‌تیمی",
                preferredTime = "عصرگاهی",
                levelLabel = "متوسط",
                skillLevel = "متوسط",
                weeklyFrequency = 3,
            ),
        )
        assertTrue(surveyResp.offers.isNotEmpty())
        assertTrue(surveyResp.user.surveyCompleted)

        val home: HomeResponse = store.getHome("تهران، سعادت‌آباد")
        assertEquals("سروش بابایی", home.user.fullName)
        assertTrue(home.featuredActivities.isNotEmpty())

        val booking = store.createBooking(
            CreateBookingRequest(
                venueId = 1L,
                slotLabel = "۱۶:۰۰ - ۱۷:۳۰",
                bookingDate = "۱۴۰۵/۰۹/۱۲",
                notes = "زمین ۱",
            ),
        )
        assertEquals("confirmed", booking.booking.status)

        var duplicateCaught = false
        try {
            store.createBooking(
                CreateBookingRequest(
                    venueId = 1L,
                    slotLabel = "۱۶:۰۰ - ۱۷:۳۰",
                    bookingDate = "۱۴۰۵/۰۹/۱۲",
                ),
            )
        } catch (e: HealmoApiException) {
            duplicateCaught = e.statusCode == 409
        }
        assertTrue(duplicateCaught)
    }

    @Test
    fun sportsScienceEngineComputesHealthSnapshotAndWorkoutLoad() {
        val snap = HealmoRustBridge.computeHealthSnapshotModel(
            weightKg = 75.0,
            heightCm = 178.0,
            age = 28,
            gender = "مرد",
            restingHr = 56,
            sleepHours = 8.0,
            sleepQuality = 5,
            soreness = 1,
            stress = 1,
            steps = 8500,
            waterMl = 2500,
            waterGoalMl = 2500,
        )
        assertEquals(23.7, snap.bmi, 0.05)
        assertEquals("وزن نرمال", snap.bmiCategory)
        assertEquals(1728, snap.bmrKcal)
        assertEquals(188, snap.maxHr)
        assertEquals(100, snap.readinessScore)
        assertEquals("آمادگی اوج", snap.readinessLabel)
        assertEquals(5, snap.hrZones.size)
        assertEquals("Z1", snap.hrZones.first().zone)
        assertEquals("Z5", snap.hrZones.last().zone)
        assertEquals(snap.maxHr, snap.hrZones.last().maxBpm)

        val tabataLoad = HealmoRustBridge.estimateWorkoutLoadModel(
            sport = "تاباتا",
            durationSec = 1200,
            weightKg = 75.0,
            rpe = 9,
        )
        assertTrue(tabataLoad.caloriesKcal > 200)
        assertTrue(tabataLoad.trimpScore > 40)

        val zeroLoad = HealmoRustBridge.estimateWorkoutLoadModel("پدل", 0, 75.0, 6)
        assertEquals(0, zeroLoad.caloriesKcal)
        assertEquals(0, zeroLoad.trimpScore)
    }

    @Test
    fun offlineStorePerformanceHealthWorkoutsAndTabataFlow() {
        val store = OfflinePreviewStore()
        store.submitSurvey(
            SubmitSurveyRequest(
                fullName = "سروش بابایی",
                city = "تهران، سعادت‌آباد",
                preferredSports = listOf("پدل", "دویدن"),
                favoriteSports = listOf("پدل", "دویدن"),
                goal = "تناسب اندام و انرژی روزانه",
                preferredTime = "صبحگاهی",
                levelLabel = "متوسط",
                skillLevel = "متوسط",
                weeklyFrequency = 4,
                age = 29,
                gender = "مرد",
                heightCm = 180.0,
                weightKg = 78.0,
                restingHr = 55,
                injuries = "بدون آسیب",
            ),
        )

        val dash = store.getPerformanceDashboard()
        assertEquals(29, dash.profile.age)
        assertTrue(dash.series7d.isNotEmpty())
        assertTrue(dash.workouts.isNotEmpty())
        assertTrue(dash.tabataPresets.isNotEmpty())

        val profResp = store.updateHealthProfile(
            UpdateHealthProfileRequest(
                age = 30,
                gender = "مرد",
                heightCm = 180.0,
                weightKg = 76.0,
                restingHr = 54,
                injuries = "",
            ),
        )
        assertEquals(30, profResp.profile.age)
        assertEquals(5, profResp.snapshot?.hrZones?.size)

        val dailyResp = store.submitDailyHealth(
            DailyHealthRequest(
                sleepHours = 8.0,
                sleepQuality = 5,
                waterMl = 2500,
                steps = 9200,
                mood = "پرانرژی",
                soreness = 1,
                stress = 1,
            ),
        )
        assertTrue((dailyResp.snapshot?.readinessScore ?: 0) >= 95)

        val workoutResp = store.createWorkout(
            CreateWorkoutRequest(
                title = "دوی پارک ملت",
                sport = "دویدن",
                durationSec = 1800,
                distanceKm = 5.5,
                rpe = 7,
            ),
        )
        assertTrue(workoutResp.workout.caloriesKcal > 200)
        assertFalse(workoutResp.workout.hasKudos)

        val kudosResp = store.toggleWorkoutKudos(workoutResp.workout.id)
        assertTrue(kudosResp.hasKudos)
        assertEquals(1, kudosResp.kudosCount)

        val presetResp = store.createTabataPreset(
            CreateTabataPresetRequest(
                name = "اینتروال اختصاصی",
                workSec = 25,
                restSec = 10,
                rounds = 10,
                sets = 2,
                setRestSec = 45,
                sport = "تاباتا",
            ),
        )
        assertTrue(presetResp.preset.isCustom)
        assertEquals(10, presetResp.preset.rounds)
    }

    @Test
    fun adaptsGoPerformanceDashboardPayloadAcrossRanges() {
        val seriesJson = (1..30).joinToString(",") { day ->
            """
            {
              "date": "2026-11-${day.toString().padStart(2, '0')}",
              "date_label": "${HealmoRustBridge.toPersian(day)} آبان",
              "distance_km": ${if (day % 2 == 0) 5.2 else 0.0},
              "active_minutes": ${30 + day},
              "calories_kcal": ${250 + day * 10},
              "workouts_count": 1,
              "readiness_score": ${75 + (day % 15)},
              "sleep_hours": 7.6,
              "water_ml": 2400,
              "steps_count": ${7500 + day * 100},
              "weight_kg": 74.5,
              "resting_hr": 58
            }
            """.trimIndent()
        }

        val dashboardJson = """
            {
              "range": "30d",
              "health_profile": {
                "user_id": 1,
                "age": 29,
                "gender": "مرد",
                "height_cm": 179.0,
                "weight_kg": 74.5,
                "target_weight_kg": 72.0,
                "resting_hr": 58,
                "max_hr": 188,
                "vo2max_est": 47.2,
                "injuries": ["زانوی چپ", "مچ دست"],
                "weekly_distance_goal_km": 28.0,
                "weekly_active_minutes_goal": 260,
                "daily_steps_goal": 9500,
                "daily_water_goal_ml": 2800,
                "bmi": 23.3,
                "bmi_category": "نرمال",
                "bmr": 1732,
                "hr_zones": [
                  {"zone": "Z1", "label": "ریکاوری", "min_bpm": 123, "max_bpm": 136, "minutes": 0, "percent": 0, "color_hex": "#38BDF8"},
                  {"zone": "Z2", "label": "چربی‌سوزی هوازی", "min_bpm": 137, "max_bpm": 149, "minutes": 0, "percent": 0, "color_hex": "#22C55E"},
                  {"zone": "Z3", "label": "استقامت هوازی", "min_bpm": 150, "max_bpm": 162, "minutes": 0, "percent": 0, "color_hex": "#EAB308"},
                  {"zone": "Z4", "label": "آستانه بی‌هوازی", "min_bpm": 163, "max_bpm": 175, "minutes": 0, "percent": 0, "color_hex": "#F97316"},
                  {"zone": "Z5", "label": "حداکثر توان", "min_bpm": 176, "max_bpm": 188, "minutes": 0, "percent": 0, "color_hex": "#EF4444"}
                ]
              },
              "latest_daily_log": {
                "id": 14,
                "user_id": 1,
                "log_date": "2026-11-27",
                "date_label": "۶ آذر",
                "weight_kg": 74.5,
                "sleep_hours": 8.1,
                "sleep_quality": 5,
                "water_ml": 2600,
                "steps_count": 10400,
                "mood_level": 5,
                "soreness_level": 1,
                "stress_level": 2,
                "resting_hr": 58,
                "readiness_score": 91,
                "readiness_label": "آمادگی عالی",
                "readiness_advice": "بدن در بهترین وضعیت است.",
                "notes": "انرژی بالا"
              },
              "daily_logs": [],
              "weekly_summary": {
                "distance_km": 22.4,
                "distance_goal_km": 28.0,
                "distance_progress_pct": 80,
                "active_minutes": 215,
                "active_minutes_goal": 260,
                "active_minutes_progress_pct": 83,
                "workouts_count": 5,
                "calories_kcal": 2480,
                "elevation_gain_m": 190,
                "avg_readiness_score": 88,
                "current_streak_days": 7
              },
              "daily_series": [$seriesJson],
              "sport_breakdown": [
                {"sport": "دویدن", "workouts_count": 3, "total_minutes": 115, "distance_km": 16.4, "calories_kcal": 1350, "percent": 53, "color_hex": "#A3E635"},
                {"sport": "پدل", "workouts_count": 2, "total_minutes": 100, "distance_km": 6.0, "calories_kcal": 1130, "percent": 47, "color_hex": "#38BDF8"}
              ],
              "personal_records": [],
              "recent_workouts": [
                {
                  "id": 11,
                  "user_id": 1,
                  "workout_type": "gps_endurance",
                  "title": "تمپو پارک ملت",
                  "sport": "دویدن",
                  "date_label": "۶ آذر",
                  "recorded_at": "2026-11-27 07:15:00",
                  "duration_sec": 1800,
                  "distance_km": 6.0,
                  "elevation_gain_m": 62,
                  "calories_kcal": 480,
                  "avg_pace_sec_per_km": 300,
                  "avg_hr": 156,
                  "max_hr": 174,
                  "cadence": 172,
                  "rpe": 7,
                  "feeling_label": "پرقدرت",
                  "gear_name": "نایکی پگاسوس",
                  "segment_name": "مسیر چنارهای پارک ملت",
                  "hr_zones": [],
                  "splits": [],
                  "route_points": [
                    {"lat": 35.777, "lng": 51.4085, "elev": 1385.0, "hr": 145, "pace_sec": 306, "dist_km": 0.0},
                    {"lat": 35.782, "lng": 51.4112, "elev": 1412.5, "hr": 161, "pace_sec": 294, "dist_km": 6.0}
                  ],
                  "kudos_count": 12,
                  "kudos_given": true,
                  "notes": "ریتم پایدار"
                }
              ],
              "tabata_presets": [
                {
                  "id": 1,
                  "is_system": true,
                  "title": "تاباتای کلاسیک چربی‌سوزی",
                  "subtitle": "پروتکل ۲۰/۱۰",
                  "sport_focus": "HIIT",
                  "prepare_sec": 10,
                  "work_sec": 20,
                  "rest_sec": 10,
                  "rounds": 8,
                  "cycles": 3,
                  "cycle_rest_sec": 60,
                  "total_sec": 1020,
                  "exercises": ["برپی"],
                  "estimated_kcal": 210
                }
              ]
            }
        """.trimIndent()

        val mapped = HealmoBackendContractAdapter.decodePerformanceDashboard(dashboardJson, requestedRange = "30d")
        assertEquals(29, mapped.profile.age)
        assertEquals("زانوی چپ، مچ دست", mapped.profile.injuries)
        assertEquals(2800, mapped.profile.waterGoalMl)
        assertEquals(9500, mapped.profile.stepsGoal)

        assertEquals("۶ آذر", mapped.dailyHealth.date)
        assertEquals("پرانرژی", mapped.dailyHealth.mood)
        assertEquals(10400, mapped.dailyHealth.steps)
        assertEquals(91, mapped.dailyHealth.readinessScore)

        assertNotNull(mapped.healthSnapshot)
        assertEquals(91, mapped.healthSnapshot?.readinessScore)
        assertEquals("آمادگی عالی", mapped.healthSnapshot?.readinessLabel)
        assertEquals(5, mapped.healthSnapshot?.hrZones?.size)
        assertEquals("ریکاوری", mapped.healthSnapshot?.hrZones?.first()?.name)

        assertEquals(215, mapped.weeklyMinutes)
        assertEquals(2480, mapped.weeklyCalories)
        assertEquals(22.4, mapped.weeklyDistanceKm, 0.01)
        assertEquals(7, mapped.activeStreakDays)

        assertEquals(7, mapped.series7d.size)
        assertEquals(30, mapped.series30d.size)
        assertEquals("۱ آبان", mapped.series30d.first().label)
        assertEquals(31, mapped.series30d.first().minutes)
        assertEquals(260, mapped.series30d.first().calories)
        assertTrue(mapped.series30d.first().trimp > 0)

        assertEquals(2, mapped.sportMix.size)
        assertEquals(115, mapped.sportMix[0].minutes)

        assertEquals(1, mapped.workouts.size)
        val w = mapped.workouts[0]
        assertTrue(w.hasKudos)
        assertEquals(12, w.kudosCount)
        assertEquals("مسیر چنارهای پارک ملت", w.cityArea)
        assertTrue(w.trimpScore > 0)
        assertEquals(2, w.routePoints.size)
        assertEquals(1412.5, w.routePoints[1].elevationM, 0.01)
        assertEquals(161, w.routePoints[1].heartRate)
        assertEquals(4.9, w.routePoints[1].paceMinPerKm, 0.01)
        assertEquals(1800, w.routePoints[1].elapsedSec)

        assertEquals(1, mapped.tabataPresets.size)
        assertFalse(mapped.tabataPresets[0].isCustom)
        assertEquals("تاباتای کلاسیک چربی‌سوزی", mapped.tabataPresets[0].name)
        assertEquals(3, mapped.tabataPresets[0].sets)
    }

    @Test
    fun adaptsGoHealthProfilePutRoundTrip() {
        val encoded = HealmoBackendContractAdapter.encodeUpdateHealthProfileRequest(
            UpdateHealthProfileRequest(
                age = 31,
                gender = "زن",
                heightCm = 167.0,
                weightKg = 61.5,
                restingHr = 57,
                injuries = "زانوی راست، کمر",
                waterGoalMl = 2700,
                stepsGoal = 11000,
            ),
        )
        val reqObj = HealmoJson.parseToJsonElement(encoded).jsonObject
        assertEquals(31, reqObj["age"]!!.jsonPrimitive.int)
        assertEquals(2700, reqObj["daily_water_goal_ml"]!!.jsonPrimitive.int)
        assertEquals(11000, reqObj["daily_steps_goal"]!!.jsonPrimitive.int)
        assertEquals(2, reqObj["injuries"]!!.jsonArray.size)
        assertEquals("زانوی راست", reqObj["injuries"]!!.jsonArray[0].jsonPrimitive.content)

        val goResponseJson = """
            {
              "health_profile": {
                "user_id": 1,
                "age": 31,
                "gender": "زن",
                "height_cm": 167.0,
                "weight_kg": 61.5,
                "resting_hr": 57,
                "max_hr": 186,
                "injuries": ["زانوی راست", "کمر"],
                "daily_steps_goal": 11000,
                "daily_water_goal_ml": 2700,
                "bmi": 22.1,
                "bmi_category": "نرمال",
                "bmr": 1343,
                "hr_zones": [
                  {"zone": "Z1", "label": "ریکاوری", "min_bpm": 122, "max_bpm": 134, "color_hex": "#38BDF8"},
                  {"zone": "Z2", "label": "چربی‌سوزی هوازی", "min_bpm": 135, "max_bpm": 147, "color_hex": "#22C55E"},
                  {"zone": "Z3", "label": "استقامت هوازی", "min_bpm": 148, "max_bpm": 160, "color_hex": "#EAB308"},
                  {"zone": "Z4", "label": "آستانه بی‌هوازی", "min_bpm": 161, "max_bpm": 173, "color_hex": "#F97316"},
                  {"zone": "Z5", "label": "حداکثر توان", "min_bpm": 174, "max_bpm": 186, "color_hex": "#EF4444"}
                ]
              },
              "message": "پروفایل سلامت و اهداف بدنی با موفقیت به‌روزرسانی شد."
            }
        """.trimIndent()

        val decoded = HealmoBackendContractAdapter.decodeUpdateHealthProfileResponse(goResponseJson)
        assertEquals(31, decoded.profile.age)
        assertEquals("زانوی راست، کمر", decoded.profile.injuries)
        assertEquals(2700, decoded.profile.waterGoalMl)
        assertEquals(11000, decoded.profile.stepsGoal)
        assertNotNull(decoded.snapshot)
        assertEquals(186, decoded.snapshot?.maxHr)
        assertEquals(1343, decoded.snapshot?.bmrKcal)
        assertEquals(5, decoded.snapshot?.hrZones?.size)
        assertEquals("نرمال", decoded.snapshot?.bmiCategory)
    }

    @Test
    fun adaptsGoDailyHealthPostRoundTrip() {
        val encoded = HealmoBackendContractAdapter.encodeLogDailyHealthRequest(
            DailyHealthRequest(
                sleepHours = 8.0,
                sleepQuality = 5,
                waterMl = 2900,
                steps = 12300,
                mood = "پرانرژی",
                soreness = 1,
                stress = 2,
            ),
        )
        val reqObj = HealmoJson.parseToJsonElement(encoded).jsonObject
        assertEquals(12300, reqObj["steps_count"]!!.jsonPrimitive.int)
        assertEquals(5, reqObj["mood_level"]!!.jsonPrimitive.int)
        assertEquals(1, reqObj["soreness_level"]!!.jsonPrimitive.int)
        assertEquals(2, reqObj["stress_level"]!!.jsonPrimitive.int)

        val goResponseJson = """
            {
              "daily_log": {
                "id": 9,
                "user_id": 1,
                "log_date": "2026-11-27",
                "date_label": "۶ آذر",
                "weight_kg": 74.0,
                "sleep_hours": 8.0,
                "sleep_quality": 5,
                "water_ml": 2900,
                "steps_count": 12300,
                "mood_level": 2,
                "soreness_level": 1,
                "stress_level": 2,
                "resting_hr": 57,
                "readiness_score": 89,
                "readiness_label": "آمادگی عالی",
                "readiness_advice": "آماده تمرین پرفشار هستید."
              },
              "health_profile": {
                "user_id": 1,
                "age": 28,
                "gender": "مرد",
                "height_cm": 178.0,
                "weight_kg": 74.0,
                "resting_hr": 57,
                "max_hr": 188,
                "daily_steps_goal": 10000,
                "daily_water_goal_ml": 2600,
                "bmi": 23.4,
                "bmi_category": "نرمال",
                "bmr": 1718
              },
              "message": "چک‌این روزانه سلامت ثبت شد."
            }
        """.trimIndent()

        val decoded = HealmoBackendContractAdapter.decodeLogDailyHealthResponse(goResponseJson)
        assertEquals("۶ آذر", decoded.dailyHealth.date)
        assertEquals(12300, decoded.dailyHealth.steps)
        assertEquals(2600, decoded.dailyHealth.waterGoalMl)
        assertEquals("خسته", decoded.dailyHealth.mood)
        assertEquals(89, decoded.dailyHealth.readinessScore)
        assertEquals(89, decoded.snapshot?.readinessScore)
        assertEquals("آمادگی عالی", decoded.snapshot?.readinessLabel)
    }

    @Test
    fun adaptsGoWorkoutCreateAndKudosAndTabataPresetPayloads() {
        val createWorkoutJson = HealmoBackendContractAdapter.encodeCreateWorkoutRequest(
            CreateWorkoutRequest(
                title = "دویدن عصرگاهی چیتگر",
                sport = "دویدن",
                durationSec = 1500,
                distanceKm = 5.0,
                caloriesKcal = 410,
                trimpScore = 72,
                rpe = 7,
                avgHr = 154,
                elevationGainM = 40,
                cityArea = "تهران، چیتگر",
                notes = "هوای عالی",
                routePoints = listOf(
                    GpsTrackPoint(lat = 35.74, lng = 51.21, elevationM = 1270.0, paceMinPerKm = 5.0, heartRate = 148, elapsedSec = 0),
                    GpsTrackPoint(lat = 35.75, lng = 51.22, elevationM = 1295.0, paceMinPerKm = 4.5, heartRate = 162, elapsedSec = 1500),
                ),
            ),
        )
        val workoutReqObj = HealmoJson.parseToJsonElement(createWorkoutJson).jsonObject
        assertEquals("gps_endurance", workoutReqObj["workout_type"]!!.jsonPrimitive.content)
        assertEquals("تهران، چیتگر", workoutReqObj["segment_name"]!!.jsonPrimitive.content)
        assertEquals(300, workoutReqObj["avg_pace_sec_per_km"]!!.jsonPrimitive.int)
        val firstPt = workoutReqObj["route_points"]!!.jsonArray[1].jsonObject
        assertEquals(1295.0, firstPt["elev"]!!.jsonPrimitive.double, 0.01)
        assertEquals(162, firstPt["hr"]!!.jsonPrimitive.int)
        assertEquals(270, firstPt["pace_sec"]!!.jsonPrimitive.int)
        assertEquals(5.0, firstPt["dist_km"]!!.jsonPrimitive.double, 0.01)

        val goCreateWorkoutResp = """
            {
              "workout": {
                "id": 42,
                "user_id": 1,
                "workout_type": "gps_endurance",
                "title": "دویدن عصرگاهی چیتگر",
                "sport": "دویدن",
                "date_label": "۶ آذر",
                "recorded_at": "2026-11-27 17:00:00",
                "duration_sec": 1500,
                "distance_km": 5.0,
                "elevation_gain_m": 40,
                "calories_kcal": 410,
                "avg_pace_sec_per_km": 300,
                "avg_hr": 154,
                "max_hr": 170,
                "cadence": 0,
                "rpe": 7,
                "feeling_label": "پرقدرت",
                "gear_name": "",
                "segment_name": "تهران، چیتگر",
                "hr_zones": [],
                "splits": [],
                "route_points": [
                  {"lat": 35.74, "lng": 51.21, "elev": 1270.0, "hr": 148, "pace_sec": 300, "dist_km": 0.0},
                  {"lat": 35.75, "lng": 51.22, "elev": 1295.0, "hr": 162, "pace_sec": 270, "dist_km": 5.0}
                ],
                "kudos_count": 0,
                "kudos_given": false,
                "notes": "هوای عالی"
              },
              "message": "تمرین جدید با تحلیل کامل ثبت شد."
            }
        """.trimIndent()
        val workoutResp = HealmoBackendContractAdapter.decodeCreateWorkoutResponse(goCreateWorkoutResp, weightKg = 74.5)
        assertEquals(42L, workoutResp.workout.id)
        assertFalse(workoutResp.workout.hasKudos)
        assertEquals("تهران، چیتگر", workoutResp.workout.cityArea)
        assertTrue(workoutResp.workout.trimpScore > 0)
        assertEquals(4.5, workoutResp.workout.routePoints[1].paceMinPerKm, 0.01)
        assertEquals(1500, workoutResp.workout.routePoints[1].elapsedSec)

        val goKudosJson = """
            {
              "workout_id": 42,
              "kudos_given": true,
              "kudos_count": 1,
              "message": "تشویق (Kudos) برای این تمرین ثبت شد."
            }
        """.trimIndent()
        val kudosResp = HealmoBackendContractAdapter.decodeToggleKudosResponse(goKudosJson)
        assertEquals(42L, kudosResp.workoutId)
        assertTrue(kudosResp.hasKudos)
        assertEquals(1, kudosResp.kudosCount)

        val presetReqJson = HealmoBackendContractAdapter.encodeCreateTabataPresetRequest(
            CreateTabataPresetRequest(
                name = "تاباتای پدل انفجاری",
                workSec = 30,
                restSec = 15,
                rounds = 6,
                sets = 3,
                setRestSec = 45,
                sport = "پدل",
            ),
        )
        val presetReqObj = HealmoJson.parseToJsonElement(presetReqJson).jsonObject
        assertEquals("تاباتای پدل انفجاری", presetReqObj["title"]!!.jsonPrimitive.content)
        assertEquals("پدل", presetReqObj["sport_focus"]!!.jsonPrimitive.content)
        assertEquals(3, presetReqObj["cycles"]!!.jsonPrimitive.int)
        assertEquals(45, presetReqObj["cycle_rest_sec"]!!.jsonPrimitive.int)
        assertEquals(10, presetReqObj["prepare_sec"]!!.jsonPrimitive.int)

        val goPresetResp = """
            {
              "preset": {
                "id": 9,
                "user_id": 1,
                "is_system": false,
                "title": "تاباتای پدل انفجاری",
                "subtitle": "۳۰ ثانیه فعالیت، ۱۵ ثانیه استراحت",
                "sport_focus": "پدل",
                "prepare_sec": 10,
                "work_sec": 30,
                "rest_sec": 15,
                "rounds": 6,
                "cycles": 3,
                "cycle_rest_sec": 45,
                "total_sec": 865,
                "exercises": ["شفل جانبی"],
                "estimated_kcal": 240
              },
              "message": "پروتکل تاباتای اختصاصی با موفقیت ذخیره شد."
            }
        """.trimIndent()
        val presetResp = HealmoBackendContractAdapter.decodeCreateTabataPresetResponse(goPresetResp)
        assertEquals(9L, presetResp.preset.id)
        assertEquals("تاباتای پدل انفجاری", presetResp.preset.name)
        assertEquals("پدل", presetResp.preset.sport)
        assertEquals(3, presetResp.preset.sets)
        assertEquals(45, presetResp.preset.setRestSec)
        assertTrue(presetResp.preset.isCustom)
    }

    @Test
    fun incompatibleGoPayloadsThrowInsteadOfSilentDefaults() {
        val badPayloads = listOf(
            { HealmoBackendContractAdapter.decodePerformanceDashboard("{}") },
            { HealmoBackendContractAdapter.decodeUpdateHealthProfileResponse("{}") },
            { HealmoBackendContractAdapter.decodeLogDailyHealthResponse("{}") },
            { HealmoBackendContractAdapter.decodeCreateWorkoutResponse("{}") },
            { HealmoBackendContractAdapter.decodeToggleKudosResponse("{}") },
            { HealmoBackendContractAdapter.decodeCreateTabataPresetResponse("{}") },
        )
        for (call in badPayloads) {
            var threw = false
            try {
                call()
            } catch (_: SerializationException) {
                threw = true
            }
            assertTrue("Expected SerializationException for empty JSON payload", threw)
        }
    }

    @Test
    fun liveTelemetryEngineDetectsNormalImpactAndRehabHrCeiling() {
        val normal = HealmoRustBridge.analyzeLiveTelemetryModel(
            trainingMode = "endurance_gps",
            accelX = 1.2,
            accelY = 0.8,
            accelZ = 11.4,
            gyroMag = 1.4,
            stepDelta = 165,
            currentHr = 148,
            restingHr = 58,
            maxHr = 188,
            safeMaxHr = 0,
            safeMaxG = 0.0,
            elapsedSec = 60,
            weightKg = 75.0,
        )
        assertTrue(normal.gForce > 1.0 && normal.gForce < 1.5)
        assertEquals(148, normal.smoothedHr)
        assertEquals("Z2", normal.hrZone)
        assertEquals(165, normal.cadenceSpm)
        assertFalse(normal.impactDetected)
        assertFalse(normal.hrAlert)
        assertTrue(normal.caloriesKcal > 5)

        val impact = HealmoRustBridge.analyzeLiveTelemetryModel(
            trainingMode = "racket_court",
            accelX = 24.5,
            accelY = 22.0,
            accelZ = 20.5,
            gyroMag = 4.2,
            stepDelta = 210,
            currentHr = 166,
            restingHr = 60,
            maxHr = 188,
            safeMaxHr = 0,
            safeMaxG = 0.0,
            elapsedSec = 120,
            weightKg = 74.0,
        )
        assertTrue(impact.gForce > 3.5)
        assertTrue(impact.impactDetected)
        assertFalse(impact.hrAlert)
        assertTrue(impact.safetyMessage.contains("ضربه"))

        val rehabAlert = HealmoRustBridge.analyzeLiveTelemetryModel(
            trainingMode = "rehab_physio",
            accelX = 0.5,
            accelY = 0.5,
            accelZ = 9.8,
            gyroMag = 0.6,
            stepDelta = 80,
            currentHr = 146,
            restingHr = 60,
            maxHr = 188,
            safeMaxHr = 135,
            safeMaxG = 1.8,
            elapsedSec = 90,
            weightKg = 74.0,
        )
        assertFalse(rehabAlert.impactDetected)
        assertTrue(rehabAlert.hrAlert)
        assertTrue(rehabAlert.safetyMessage.contains("بازتوانی"))
        assertTrue(rehabAlert.safetyMessage.contains("۱۳۵"))
    }

    @Test
    fun step3GoContractsSerializeAndDeserializeAccurately() {
        val syncReq = SyncTelemetryRequest(
            sessions = listOf(
                SyncTelemetrySessionInput(
                    clientLocalId = "local-101",
                    trainingMode = "racket_court",
                    sport = "پدل",
                    title = "جلسه پدل",
                    startedAt = "2026-11-27T09:00:00Z",
                    endedAt = "2026-11-27T09:30:00Z",
                    durationSec = 1800,
                    sensorPermissions = SensorPermissionsSnapshot(granted = true, location = true, motion = true, heartRate = false, activity = true),
                    avgHr = 146,
                    maxHr = 172,
                    estSpo2 = 97.8,
                    peakGForce = 2.8,
                    avgCadence = 130,
                    stepsCount = 2400,
                    distanceKm = 2.1,
                    caloriesKcal = 340,
                    strainScore = 72,
                    anomalyDetected = true,
                    anomalySummary = "شتاب جانبی بالا",
                    vitalSamples = listOf(VitalSampleDto(timestampSec = 10, hr = 146, spo2 = 97.8, gForce = 2.8, cadence = 130)),
                    summaryMetrics = buildJsonObject { put("hr_zone", "Z4") },
                    deviceSource = "phone_sensors",
                ),
            ),
        )
        val syncReqJson = HealmoJson.encodeToString(SyncTelemetryRequest.serializer(), syncReq)
        val syncReqObj = HealmoJson.parseToJsonElement(syncReqJson).jsonObject
        val firstSessionObj = syncReqObj["sessions"]!!.jsonArray[0].jsonObject
        assertEquals("local-101", firstSessionObj["client_local_id"]!!.jsonPrimitive.content)
        assertTrue(firstSessionObj["sensor_permissions"]!!.jsonObject["granted"]!!.jsonPrimitive.boolean)

        val syncRespJson = """
            {
              "synced_count": 1,
              "sessions": [
                {
                  "id": 77,
                  "user_id": 1,
                  "client_local_id": "local-101",
                  "training_mode": "racket_court",
                  "sport": "پدل",
                  "title": "جلسه پدل",
                  "started_at": "2026-11-27T09:00:00Z",
                  "ended_at": "2026-11-27T09:30:00Z",
                  "duration_sec": 1800,
                  "sensor_permissions": {"granted": true, "location": true, "motion": true, "heart_rate": false, "activity": true},
                  "avg_hr": 146,
                  "max_hr": 172,
                  "est_spo2": 97.8,
                  "peak_g_force": 2.8,
                  "avg_cadence": 130,
                  "steps_count": 2400,
                  "distance_km": 2.1,
                  "calories_kcal": 340,
                  "strain_score": 72,
                  "anomaly_detected": true,
                  "anomaly_summary": "شتاب جانبی بالا",
                  "vital_samples": [],
                  "summary_metrics": {},
                  "device_source": "phone_sensors"
                }
              ],
              "message": "همگام‌سازی انجام شد"
            }
        """.trimIndent()
        val syncResp = HealmoJson.decodeFromString(SyncTelemetryResponse.serializer(), syncRespJson)
        assertEquals(1, syncResp.syncedCount)
        assertEquals(77L, syncResp.sessions.first().id)

        val docRegRespJson = """
            {
              "user": {
                "id": 5,
                "email": "dr@healmo.ir",
                "full_name": "دکتر سارا مهرآیین",
                "city": "تهران، سعادت‌آباد",
                "role": "doctor",
                "onboarding_completed": true,
                "survey_completed": true
              },
              "doctor_profile": {
                "user_id": 5,
                "full_name": "دکتر سارا مهرآیین",
                "medical_council_code": "IRMC-17395",
                "specialty": "ارتوپدی ورزشی",
                "clinic_name": "کلینیک پالس",
                "city": "تهران، سعادت‌آباد",
                "bio": "متخصص",
                "supported_sports": ["پدل"],
                "years_experience": 12,
                "consultation_fee_toman": 600000,
                "rating": 4.9,
                "is_verified": true,
                "accepts_emergency": true
              },
              "message": "ثبت شد"
            }
        """.trimIndent()
        val docRegResp = HealmoJson.decodeFromString(RegisterDoctorResponse.serializer(), docRegRespJson)
        assertEquals("doctor", docRegResp.user.role)
        assertEquals("IRMC-17395", docRegResp.doctorProfile.medicalCouncilCode)

        val doctorsListJson = """{"doctors": [], "total": 0}"""
        assertEquals(0, HealmoJson.decodeFromString(DoctorsListResponse.serializer(), doctorsListJson).total)

        val injuryRespJson = """
            {
              "injury_report": {
                "id": 12,
                "athlete_user_id": 1,
                "doctor_user_id": 102,
                "training_mode": "racket_court",
                "sport": "پدل",
                "injured_area": "زانو",
                "severity": "moderate",
                "pain_level": 6,
                "trigger_type": "sensor_impact",
                "description": "درد حین فرود",
                "peak_g_force": 3.9,
                "hr_at_incident": 168,
                "gps_lat": 35.78,
                "gps_lng": 51.37,
                "attached_telemetry": {"peak_g_force": 3.9},
                "attached_health_snapshot": {"resting_hr": 58},
                "status": "pending_review",
                "recommended_gear_ids": [5]
              },
              "recommended_gear": [
                {
                  "id": 5,
                  "slug": "knee-strap",
                  "name": "زانوبند مک‌دیوید",
                  "brand": "McDavid",
                  "category": "محافظ مفصل",
                  "sport": "پدل",
                  "training_modes": ["rehab_physio"],
                  "injury_tags": ["زانو"],
                  "price_toman": 1690000,
                  "original_price_toman": 1920000,
                  "price_label": "۱٬۶۹۰٬۰۰۰ تومان",
                  "rating": 4.8,
                  "stock_count": 20,
                  "badge_label": "پیشنهاد بازتوانی",
                  "why_needed": "تثبیت کشکک زانو",
                  "features": ["استرپ دوتایی"]
                }
              ],
              "message": "ارسال شد"
            }
        """.trimIndent()
        val injuryResp = HealmoJson.decodeFromString(CreateInjuryReportResponse.serializer(), injuryRespJson)
        assertEquals(12L, injuryResp.injuryReport.id)
        assertEquals(3.9, injuryResp.injuryReport.peakGForce, 0.01)
        assertEquals(1, injuryResp.recommendedGear.size)

        val respondRespJson = """
            {
              "case": {
                "id": 12,
                "athlete_user_id": 1,
                "doctor_user_id": 102,
                "training_mode": "racket_court",
                "sport": "پدل",
                "injured_area": "زانو",
                "severity": "moderate",
                "pain_level": 6,
                "trigger_type": "sensor_impact",
                "status": "in_rehab",
                "doctor_diagnosis": "التهاب تاندون کشکک",
                "doctor_rehab_plan": "تمرین بازتوانی کنترل‌شده",
                "rest_days": 5,
                "safe_max_hr": 135,
                "safe_max_g_force": 1.8,
                "recommended_gear_ids": [5]
              },
              "message": "ثبت شد"
            }
        """.trimIndent()
        val respondResp = HealmoJson.decodeFromString(DoctorCaseRespondResponse.serializer(), respondRespJson)
        assertEquals("in_rehab", respondResp.doctorCase.status)
        assertEquals(135, respondResp.doctorCase.safeMaxHr)
        assertEquals(1.8, respondResp.doctorCase.safeMaxGForce, 0.01)

        val gearOrderReq = CreateGearOrderRequest(
            trainingMode = "rehab_physio",
            city = "تهران، سعادت‌آباد",
            shippingAddress = "بلوار دریا، پلاک ۱۴",
            notes = "عصر ارسال شود",
            items = listOf(GearOrderItemInput(gearId = 5L, quantity = 2)),
        )
        val orderReqJson = HealmoJson.encodeToString(CreateGearOrderRequest.serializer(), gearOrderReq)
        val orderReqObj = HealmoJson.parseToJsonElement(orderReqJson).jsonObject
        assertEquals(5L, orderReqObj["items"]!!.jsonArray[0].jsonObject["gear_id"]!!.jsonPrimitive.content.toLong())
        assertEquals(2, orderReqObj["items"]!!.jsonArray[0].jsonObject["quantity"]!!.jsonPrimitive.int)

        val store = OfflinePreviewStore()
        val gearList: GearListResponse = store.getWorkoutGear("rehab_physio", null, null, null)
        assertTrue(gearList.items.isNotEmpty())
        val createdOrder = store.createGearOrder(gearOrderReq)
        assertEquals("confirmed", createdOrder.order.status)
        val ordersHistory: GearOrdersResponse = store.getGearOrders()
        assertEquals(1, ordersHistory.total)

        val regDoc = store.registerDoctor(
            RegisterDoctorRequest(
                fullName = "دکتر تست",
                medicalCouncilCode = "IRMC-99999",
                specialty = "طب ورزشی",
                clinicName = "کلینیک تست",
                city = "تهران",
                bio = "تجربه بالینی",
                supportedSports = listOf("پدل"),
                yearsExperience = 10,
                consultationFeeToman = 500000,
            ),
        )
        assertEquals("doctor", regDoc.user.role)
        val createdInj = store.reportInjury(
            CreateInjuryReportRequest(
                doctorUserId = regDoc.doctorProfile.userId,
                trainingMode = "rehab_physio",
                sport = "پدل",
                injuredArea = "زانو",
                severity = "moderate",
                painLevel = 6,
                triggerType = "sensor_impact",
                description = "ضربه در بازی",
                peakGForce = 3.85,
                hrAtIncident = 165,
            ),
        )
        val cases = store.getDoctorCases()
        assertTrue(cases.isDoctor)
        val responded = store.respondToDoctorCase(
            createdInj.injuryReport.id,
            DoctorCaseRespondRequest(
                status = "in_rehab",
                doctorDiagnosis = "کشیدگی خفیف",
                doctorRehabPlan = "پروتکل بازتوانی ۵ روزه",
                restDays = 5,
                safeMaxHr = 132,
                safeMaxGForce = 1.7,
                recommendedGearIds = listOf(5L),
            ),
        )
        assertEquals(132, responded.doctorCase.safeMaxHr)
    }
}
