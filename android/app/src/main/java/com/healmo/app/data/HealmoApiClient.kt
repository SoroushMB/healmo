package com.healmo.app.data

import android.content.Context
import android.os.Build
import com.healmo.app.rust.HealmoRustBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class HealmoApiException(
    override val message: String,
    val statusCode: Int = 400,
) : Exception(message)

data class ApiCallResult<T>(
    val data: T,
    val isOffline: Boolean,
)

class HealmoApiClient(context: Context) {
    private val prefs = context.getSharedPreferences("healmo_prefs", Context.MODE_PRIVATE)
    private val offlineStore = OfflinePreviewStore()

    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .build()

    // Default to 127.0.0.1:8080 so `adb reverse tcp:8080 tcp:8080` works on Pixel 7 & emulators.
    private val primaryBaseUrl: String = "http://127.0.0.1:8080"

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    @Volatile
    private var lastKnownWeightKg: Double = 74.5

    var authToken: String?
        get() = prefs.getString(KEY_AUTH_TOKEN, null)?.takeIf { it.isNotBlank() }
        set(value) {
            prefs.edit().apply {
                if (value.isNullOrBlank()) remove(KEY_AUTH_TOKEN) else putString(KEY_AUTH_TOKEN, value.trim())
            }.apply()
        }

    var savedDarkMode: Boolean
        get() = prefs.getBoolean(KEY_DARK_MODE, false) // Light Mode default!
        set(value) {
            prefs.edit().putBoolean(KEY_DARK_MODE, value).apply()
        }

    var savedEmail: String
        get() = prefs.getString(KEY_SAVED_EMAIL, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_SAVED_EMAIL, value.trim()).apply()
        }

    suspend fun requestOtp(email: String): ApiCallResult<RequestOtpResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/auth/request-otp",
            bodyJson = HealmoJson.encodeToString(RequestOtpRequest.serializer(), RequestOtpRequest(email)),
            decode = { HealmoJson.decodeFromString(RequestOtpResponse.serializer(), it) },
            fallback = { offlineStore.requestOtp(email) },
        )

    suspend fun verifyOtp(email: String, code: String): ApiCallResult<VerifyOtpResponse> {
        val result = executeWithFallback(
            method = "POST",
            path = "/api/auth/verify-otp",
            bodyJson = HealmoJson.encodeToString(VerifyOtpRequest.serializer(), VerifyOtpRequest(email, code)),
            decode = { HealmoJson.decodeFromString(VerifyOtpResponse.serializer(), it) },
            fallback = { offlineStore.verifyOtp(email, code) },
        )
        val token = result.data.effectiveToken
        if (token.isNotBlank()) {
            authToken = token
        }
        savedEmail = email
        return result
    }

    suspend fun getMe(): ApiCallResult<AuthMeResponse> =
        executeWithFallback(
            method = "GET",
            path = "/api/auth/me",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(AuthMeResponse.serializer(), it) },
            fallback = { offlineStore.getMe() },
        )

    suspend fun logout(): ApiCallResult<LogoutResponse> {
        return try {
            executeWithFallback(
                method = "POST",
                path = "/api/auth/logout",
                bodyJson = "{}",
                decode = { HealmoJson.decodeFromString(LogoutResponse.serializer(), it) },
                fallback = { offlineStore.logout() },
            )
        } finally {
            authToken = null
        }
    }

    suspend fun submitSurvey(req: SubmitSurveyRequest): ApiCallResult<SubmitSurveyResponse> {
        val res = executeWithFallback(
            method = "POST",
            path = "/api/auth/survey",
            bodyJson = HealmoJson.encodeToString(SubmitSurveyRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(SubmitSurveyResponse.serializer(), it) },
            fallback = { offlineStore.submitSurvey(req) },
        )
        val ranked = HealmoRustBridge.rankOffers(
            preferredSports = req.preferredSports,
            city = req.city,
            preferredTime = req.preferredTime,
            offers = res.data.offers,
        )
        return res.copy(data = res.data.copy(offers = ranked))
    }

    suspend fun getOffers(
        preferredSports: List<String> = emptyList(),
        city: String = "",
        preferredTime: String = "",
    ): ApiCallResult<OffersResponse> {
        val res = executeWithFallback(
            method = "GET",
            path = "/api/offers",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(OffersResponse.serializer(), it) },
            fallback = { offlineStore.getOffers() },
        )
        val sports = preferredSports.ifEmpty { res.data.preferredSports }.ifEmpty { res.data.survey?.effectiveSports.orEmpty() }
        val targetCity = city.ifBlank { res.data.survey?.city ?: "" }
        val targetTime = preferredTime.ifBlank { res.data.survey?.preferredTime ?: "" }
        val ranked = HealmoRustBridge.rankOffers(sports, targetCity, targetTime, res.data.offers)
        return res.copy(data = res.data.copy(offers = ranked, total = ranked.size))
    }

    suspend fun getHome(city: String? = null): ApiCallResult<HomeResponse> {
        val path = buildPath("/api/home", mapOf("city" to city))
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(HomeResponse.serializer(), it) },
            fallback = { offlineStore.getHome(city) },
        )
    }

    suspend fun getActivities(
        q: String? = null,
        sport: String? = null,
        city: String? = null,
    ): ApiCallResult<ActivitiesResponse> {
        val path = buildPath("/api/activities", mapOf("q" to q, "sport" to sport, "city" to city))
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(ActivitiesResponse.serializer(), it) },
            fallback = { offlineStore.getActivities(q, sport, city) },
        )
    }

    suspend fun createActivity(req: CreateActivityRequest): ApiCallResult<CreateActivityResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/activities",
            bodyJson = HealmoJson.encodeToString(CreateActivityRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(CreateActivityResponse.serializer(), it) },
            fallback = { offlineStore.createActivity(req) },
        )

    suspend fun toggleJoinActivity(id: Long): ApiCallResult<JoinActivityResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/activities/$id/join",
            bodyJson = "{}",
            decode = { HealmoJson.decodeFromString(JoinActivityResponse.serializer(), it) },
            fallback = { offlineStore.toggleJoinActivity(id) },
        )

    suspend fun getVenues(
        q: String? = null,
        city: String? = null,
        sport: String? = null,
        featured: String? = null,
        sort: String? = null,
    ): ApiCallResult<VenuesResponse> {
        val path = buildPath(
            "/api/venues",
            mapOf("q" to q, "city" to city, "sport" to sport, "featured" to featured, "sort" to sort),
        )
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(VenuesResponse.serializer(), it) },
            fallback = { offlineStore.getVenues(q, city, sport, featured, sort) },
        )
    }

    suspend fun getVenueById(id: Long, date: String? = null): ApiCallResult<VenueDetailResponse> {
        val path = buildPath("/api/venues/$id", mapOf("date" to date))
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(VenueDetailResponse.serializer(), it) },
            fallback = { offlineStore.getVenueById(id, date) },
        )
    }

    suspend fun createBooking(req: CreateBookingRequest): ApiCallResult<CreateBookingResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/bookings",
            bodyJson = HealmoJson.encodeToString(CreateBookingRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(CreateBookingResponse.serializer(), it) },
            fallback = { offlineStore.createBooking(req) },
        )

    suspend fun getClubs(
        q: String? = null,
        sport: String? = null,
        city: String? = null,
    ): ApiCallResult<ClubsResponse> {
        val path = buildPath("/api/clubs", mapOf("q" to q, "sport" to sport, "city" to city))
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(ClubsResponse.serializer(), it) },
            fallback = { offlineStore.getClubs(q, sport, city) },
        )
    }

    suspend fun toggleJoinClub(id: Long): ApiCallResult<JoinClubResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/clubs/$id/join",
            bodyJson = "{}",
            decode = { HealmoJson.decodeFromString(JoinClubResponse.serializer(), it) },
            fallback = { offlineStore.toggleJoinClub(id) },
        )

    suspend fun getStandings(sport: String? = null): ApiCallResult<StandingsResponse> {
        val path = buildPath("/api/standings", mapOf("sport" to sport))
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(StandingsResponse.serializer(), it) },
            fallback = { offlineStore.getStandings(sport) },
        )
    }

    suspend fun getNotifications(unreadOnly: Boolean = false): ApiCallResult<NotificationsResponse> {
        val path = if (unreadOnly) "/api/notifications?unread_only=true" else "/api/notifications"
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(NotificationsResponse.serializer(), it) },
            fallback = { offlineStore.getNotifications(unreadOnly) },
        )
    }

    suspend fun markNotificationRead(id: Long): ApiCallResult<MarkNotificationReadResponse> =
        executeWithFallback(
            method = "PATCH",
            path = "/api/notifications/$id/read",
            bodyJson = "{}",
            decode = { HealmoJson.decodeFromString(MarkNotificationReadResponse.serializer(), it) },
            fallback = { offlineStore.markNotificationRead(id) },
        )

    suspend fun markAllNotificationsRead(): ApiCallResult<MarkAllReadResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/notifications/read-all",
            bodyJson = "{}",
            decode = { HealmoJson.decodeFromString(MarkAllReadResponse.serializer(), it) },
            fallback = { offlineStore.markAllNotificationsRead() },
        )

    suspend fun getProfile(): ApiCallResult<ProfileResponse> =
        executeWithFallback(
            method = "GET",
            path = "/api/profile",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(ProfileResponse.serializer(), it) },
            fallback = { offlineStore.getProfile() },
        )

    suspend fun updateProfile(req: UpdateProfileRequest): ApiCallResult<UpdateProfileResponse> =
        executeWithFallback(
            method = "PATCH",
            path = "/api/profile",
            bodyJson = HealmoJson.encodeToString(UpdateProfileRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(UpdateProfileResponse.serializer(), it) },
            fallback = { offlineStore.updateProfile(req) },
        )

    suspend fun getBadges(): ApiCallResult<BadgesResponse> =
        executeWithFallback(
            method = "GET",
            path = "/api/badges",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(BadgesResponse.serializer(), it) },
            fallback = { offlineStore.getBadges() },
        )

    suspend fun getPerformanceDashboard(range: String = "7d"): ApiCallResult<PerformanceDashboardResponse> {
        val path = buildPath("/api/performance/dashboard", mapOf("range" to range))
        val res = executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoBackendContractAdapter.decodePerformanceDashboard(it, requestedRange = range) },
            fallback = { offlineStore.getPerformanceDashboard() },
        )
        val data = res.data
        if (data.profile.weightKg > 0.0) {
            lastKnownWeightKg = data.profile.weightKg
        }
        val snap = data.healthSnapshot ?: HealmoRustBridge.computeHealthSnapshotModel(
            weightKg = data.profile.weightKg,
            heightCm = data.profile.heightCm,
            age = data.profile.age,
            gender = data.profile.gender,
            restingHr = data.profile.restingHr,
            sleepHours = data.dailyHealth.sleepHours,
            sleepQuality = data.dailyHealth.sleepQuality,
            soreness = data.dailyHealth.soreness,
            stress = data.dailyHealth.stress,
            steps = data.dailyHealth.steps,
            waterMl = data.dailyHealth.waterMl,
            waterGoalMl = data.profile.waterGoalMl,
        )
        return res.copy(data = data.copy(healthSnapshot = snap))
    }

    suspend fun updateHealthProfile(req: UpdateHealthProfileRequest): ApiCallResult<HealthProfileResponse> {
        val res = executeWithFallback(
            method = "PUT",
            path = "/api/health/profile",
            bodyJson = HealmoBackendContractAdapter.encodeUpdateHealthProfileRequest(req),
            decode = { HealmoBackendContractAdapter.decodeUpdateHealthProfileResponse(it) },
            fallback = { offlineStore.updateHealthProfile(req) },
        )
        if (res.data.profile.weightKg > 0.0) {
            lastKnownWeightKg = res.data.profile.weightKg
        }
        return res
    }

    suspend fun submitDailyHealth(req: DailyHealthRequest): ApiCallResult<DailyHealthResponse> {
        val res = executeWithFallback(
            method = "POST",
            path = "/api/health/daily",
            bodyJson = HealmoBackendContractAdapter.encodeLogDailyHealthRequest(req),
            decode = { HealmoBackendContractAdapter.decodeLogDailyHealthResponse(it) },
            fallback = { offlineStore.submitDailyHealth(req) },
        )
        return res
    }

    suspend fun createWorkout(req: CreateWorkoutRequest): ApiCallResult<CreateWorkoutResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/workouts",
            bodyJson = HealmoBackendContractAdapter.encodeCreateWorkoutRequest(req),
            decode = { HealmoBackendContractAdapter.decodeCreateWorkoutResponse(it, lastKnownWeightKg) },
            fallback = { offlineStore.createWorkout(req) },
        )

    suspend fun toggleWorkoutKudos(id: Long): ApiCallResult<WorkoutKudosResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/workouts/$id/kudos",
            bodyJson = "{}",
            decode = { HealmoBackendContractAdapter.decodeToggleKudosResponse(it) },
            fallback = { offlineStore.toggleWorkoutKudos(id) },
        )

    suspend fun createTabataPreset(req: CreateTabataPresetRequest): ApiCallResult<CreateTabataPresetResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/tabata/presets",
            bodyJson = HealmoBackendContractAdapter.encodeCreateTabataPresetRequest(req),
            decode = { HealmoBackendContractAdapter.decodeCreateTabataPresetResponse(it) },
            fallback = { offlineStore.createTabataPreset(req) },
        )

    // --- Step 3: Sensor Telemetry, Doctors, Injury Dispatch & Workout Gear ---

    suspend fun syncTelemetrySessions(req: SyncTelemetryRequest): ApiCallResult<SyncTelemetryResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/telemetry/sessions/sync",
            bodyJson = HealmoJson.encodeToString(SyncTelemetryRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(SyncTelemetryResponse.serializer(), it) },
            fallback = { offlineStore.syncTelemetrySessions(req) },
        )

    suspend fun getTelemetrySessions(trainingMode: String? = null): ApiCallResult<TelemetryListResponse> {
        val path = buildPath("/api/telemetry/sessions", mapOf("training_mode" to trainingMode))
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(TelemetryListResponse.serializer(), it) },
            fallback = { offlineStore.getTelemetrySessions(trainingMode) },
        )
    }

    suspend fun getDoctors(
        sport: String? = null,
        city: String? = null,
        specialty: String? = null,
    ): ApiCallResult<DoctorsListResponse> {
        val path = buildPath(
            "/api/doctors",
            mapOf("sport" to sport, "city" to city, "specialty" to specialty),
        )
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(DoctorsListResponse.serializer(), it) },
            fallback = { offlineStore.getDoctors(sport, city, specialty) },
        )
    }

    suspend fun registerDoctor(req: RegisterDoctorRequest): ApiCallResult<RegisterDoctorResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/doctors/register",
            bodyJson = HealmoJson.encodeToString(RegisterDoctorRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(RegisterDoctorResponse.serializer(), it) },
            fallback = { offlineStore.registerDoctor(req) },
        )

    suspend fun reportInjury(req: CreateInjuryReportRequest): ApiCallResult<CreateInjuryReportResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/injuries/report",
            bodyJson = HealmoJson.encodeToString(CreateInjuryReportRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(CreateInjuryReportResponse.serializer(), it) },
            fallback = { offlineStore.reportInjury(req) },
        )

    suspend fun getAthleteInjuries(): ApiCallResult<InjuryListResponse> =
        executeWithFallback(
            method = "GET",
            path = "/api/injuries",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(InjuryListResponse.serializer(), it) },
            fallback = { offlineStore.getAthleteInjuries() },
        )

    suspend fun getDoctorCases(): ApiCallResult<DoctorCasesResponse> =
        executeWithFallback(
            method = "GET",
            path = "/api/doctor/cases",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(DoctorCasesResponse.serializer(), it) },
            fallback = { offlineStore.getDoctorCases() },
        )

    suspend fun respondToDoctorCase(
        caseId: Long,
        req: DoctorCaseRespondRequest,
    ): ApiCallResult<DoctorCaseRespondResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/doctor/cases/$caseId/respond",
            bodyJson = HealmoJson.encodeToString(DoctorCaseRespondRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(DoctorCaseRespondResponse.serializer(), it) },
            fallback = { offlineStore.respondToDoctorCase(caseId, req) },
        )

    suspend fun getWorkoutGear(
        trainingMode: String? = null,
        sport: String? = null,
        injuryTag: String? = null,
        q: String? = null,
    ): ApiCallResult<GearListResponse> {
        val path = buildPath(
            "/api/gear",
            mapOf(
                "training_mode" to trainingMode,
                "sport" to sport,
                "injury_tag" to injuryTag,
                "q" to q,
            ),
        )
        return executeWithFallback(
            method = "GET",
            path = path,
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(GearListResponse.serializer(), it) },
            fallback = { offlineStore.getWorkoutGear(trainingMode, sport, injuryTag, q) },
        )
    }

    suspend fun createGearOrder(req: CreateGearOrderRequest): ApiCallResult<CreateGearOrderResponse> =
        executeWithFallback(
            method = "POST",
            path = "/api/gear/orders",
            bodyJson = HealmoJson.encodeToString(CreateGearOrderRequest.serializer(), req),
            decode = { HealmoJson.decodeFromString(CreateGearOrderResponse.serializer(), it) },
            fallback = { offlineStore.createGearOrder(req) },
        )

    suspend fun getGearOrders(): ApiCallResult<GearOrdersResponse> =
        executeWithFallback(
            method = "GET",
            path = "/api/gear/orders",
            bodyJson = null,
            decode = { HealmoJson.decodeFromString(GearOrdersResponse.serializer(), it) },
            fallback = { offlineStore.getGearOrders() },
        )

    private suspend fun <T> executeWithFallback(
        method: String,
        path: String,
        bodyJson: String?,
        decode: (String) -> T,
        fallback: () -> T,
        fallbackOn404: Boolean = false,
    ): ApiCallResult<T> = withContext(Dispatchers.IO) {
        val candidateBases = if (isRunningOnEmulator()) {
            listOf(primaryBaseUrl, "http://10.0.2.2:8080")
        } else {
            listOf(primaryBaseUrl)
        }

        for (base in candidateBases) {
            val url = "$base$path"
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Accept", "application/json")

            authToken?.let { token ->
                reqBuilder.header("Authorization", "Bearer $token")
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            when (method) {
                "GET" -> reqBuilder.get()
                "POST" -> reqBuilder.post((bodyJson ?: "{}").toRequestBody(mediaType))
                "PATCH" -> reqBuilder.patch((bodyJson ?: "{}").toRequestBody(mediaType))
                "PUT" -> reqBuilder.put((bodyJson ?: "{}").toRequestBody(mediaType))
                "DELETE" -> reqBuilder.delete(bodyJson?.toRequestBody(mediaType))
            }

            try {
                client.newCall(reqBuilder.build()).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (response.isSuccessful) {
                        _isOffline.value = false
                        val decoded = try {
                            decode(rawBody)
                        } catch (e: Exception) {
                            throw HealmoApiException(
                                "خطا در خواندن پاسخ سرور: ${e.message ?: "ساختار نامعتبر"}",
                                response.code,
                            )
                        }
                        return@withContext ApiCallResult(data = decoded, isOffline = false)
                    }

                    if (response.code == 404 && fallbackOn404) {
                        _isOffline.value = false
                        return@withContext ApiCallResult(data = fallback(), isOffline = false)
                    }

                    if (response.code in 400..499) {
                        _isOffline.value = false
                        val errorMsg = try {
                            HealmoJson.decodeFromString(ErrorResponse.serializer(), rawBody).error
                        } catch (_: Exception) {
                            ""
                        }.ifBlank { "خطایی در پردازش درخواست رخ داد." }
                        throw HealmoApiException(errorMsg, response.code)
                    }
                }
            } catch (e: HealmoApiException) {
                throw e
            } catch (_: IOException) {
                // Try next candidate base URL or fall back offline
            } catch (_: Exception) {
                // Try next candidate base URL or fall back offline
            }
        }

        _isOffline.value = true
        return@withContext ApiCallResult(data = fallback(), isOffline = true)
    }

    private fun buildPath(path: String, params: Map<String, String?>): String {
        val urlBuilder = "http://localhost$path".toHttpUrl().newBuilder()
        for ((k, v) in params) {
            val trimmed = v?.trim()
            if (!trimmed.isNullOrEmpty()) {
                urlBuilder.addQueryParameter(k, trimmed)
            }
        }
        val built = urlBuilder.build()
        return if (built.encodedQuery.isNullOrEmpty()) built.encodedPath else "${built.encodedPath}?${built.encodedQuery}"
    }

    private fun isRunningOnEmulator(): Boolean {
        return (Build.FINGERPRINT.startsWith("generic")
            || Build.FINGERPRINT.startsWith("unknown")
            || Build.MODEL.contains("google_sdk")
            || Build.MODEL.contains("Emulator")
            || Build.MODEL.contains("Android SDK built for x86")
            || Build.MANUFACTURER.contains("Genymotion")
            || Build.PRODUCT.contains("sdk_gphone")
            || Build.PRODUCT.contains("emulator"))
    }

    companion object {
        private const val KEY_AUTH_TOKEN = "healmo_auth_token"
        private const val KEY_DARK_MODE = "healmo_dark_mode"
        private const val KEY_SAVED_EMAIL = "healmo_saved_email"
    }
}

internal object HealmoBackendContractAdapter {
    @Serializable
    private data class GoHrZoneBand(
        val zone: String = "Z1",
        val label: String = "",
        @SerialName("min_bpm") val minBpm: Int = 100,
        @SerialName("max_bpm") val maxBpm: Int = 120,
        val minutes: Int = 0,
        val percent: Int = 0,
        @SerialName("color_hex") val colorHex: String = "#38BDF8",
    )

    @Serializable
    private data class GoHealthProfile(
        @SerialName("user_id") val userId: Long = 0L,
        val age: Int = 28,
        val gender: String = "مرد",
        @SerialName("height_cm") val heightCm: Double = 178.0,
        @SerialName("weight_kg") val weightKg: Double = 74.5,
        @SerialName("target_weight_kg") val targetWeightKg: Double = 72.0,
        @SerialName("resting_hr") val restingHr: Int = 62,
        @SerialName("max_hr") val maxHr: Int = 188,
        @SerialName("vo2max_est") val vo2MaxEst: Double = 46.5,
        val injuries: List<String>? = null,
        @SerialName("weekly_distance_goal_km") val weeklyDistanceGoalKm: Double = 25.0,
        @SerialName("weekly_active_minutes_goal") val weeklyActiveMinutesGoal: Int = 240,
        @SerialName("daily_steps_goal") val dailyStepsGoal: Int = 10000,
        @SerialName("daily_water_goal_ml") val dailyWaterGoalMl: Int = 2500,
        val bmi: Double = 0.0,
        @SerialName("bmi_category") val bmiCategory: String = "",
        val bmr: Int = 0,
        @SerialName("hr_zones") val hrZones: List<GoHrZoneBand>? = null,
        @SerialName("updated_at") val updatedAt: String? = null,
    )

    @Serializable
    private data class GoDailyHealthLog(
        val id: Long = 0L,
        @SerialName("user_id") val userId: Long = 0L,
        @SerialName("log_date") val logDate: String = "",
        @SerialName("date_label") val dateLabel: String = "",
        @SerialName("weight_kg") val weightKg: Double = 74.5,
        @SerialName("sleep_hours") val sleepHours: Double = 7.5,
        @SerialName("sleep_quality") val sleepQuality: Int = 4,
        @SerialName("water_ml") val waterMl: Int = 2000,
        @SerialName("steps_count") val stepsCount: Int = 8000,
        @SerialName("mood_level") val moodLevel: Int = 4,
        @SerialName("soreness_level") val sorenessLevel: Int = 2,
        @SerialName("stress_level") val stressLevel: Int = 2,
        @SerialName("resting_hr") val restingHr: Int = 62,
        @SerialName("readiness_score") val readinessScore: Int = 0,
        @SerialName("readiness_label") val readinessLabel: String = "",
        @SerialName("readiness_advice") val readinessAdvice: String = "",
        val notes: String = "",
        @SerialName("created_at") val createdAt: String? = null,
    )

    @Serializable
    private data class GoRoutePoint(
        val lat: Double = 0.0,
        val lng: Double = 0.0,
        val elev: Double = 0.0,
        val hr: Int = 140,
        @SerialName("pace_sec") val paceSec: Int = 300,
        @SerialName("dist_km") val distKm: Double = 0.0,
    )

    @Serializable
    private data class GoWorkoutSplit(
        @SerialName("split_index") val splitIndex: Int = 1,
        val label: String = "",
        @SerialName("distance_km") val distanceKm: Double = 0.0,
        @SerialName("duration_sec") val durationSec: Int = 0,
        @SerialName("pace_sec_per_km") val paceSecPerKm: Int = 0,
        @SerialName("avg_hr") val avgHr: Int = 0,
        @SerialName("elev_diff_m") val elevDiffM: Int = 0,
    )

    @Serializable
    private data class GoTabataConfig(
        @SerialName("preset_id") val presetId: Long? = null,
        @SerialName("prepare_sec") val prepareSec: Int = 10,
        @SerialName("work_sec") val workSec: Int = 20,
        @SerialName("rest_sec") val restSec: Int = 10,
        val rounds: Int = 8,
        val cycles: Int = 1,
        @SerialName("cycle_rest_sec") val cycleRestSec: Int = 60,
        val exercises: List<String>? = null,
    )

    @Serializable
    private data class GoWorkoutLog(
        val id: Long = 0L,
        @SerialName("user_id") val userId: Long = 0L,
        @SerialName("workout_type") val workoutType: String = "",
        val title: String = "",
        val sport: String = "",
        @SerialName("date_label") val dateLabel: String = "",
        @SerialName("recorded_at") val recordedAt: String = "",
        @SerialName("duration_sec") val durationSec: Int = 0,
        @SerialName("distance_km") val distanceKm: Double = 0.0,
        @SerialName("elevation_gain_m") val elevationGainM: Int = 0,
        @SerialName("calories_kcal") val caloriesKcal: Int = 0,
        @SerialName("avg_pace_sec_per_km") val avgPaceSecPerKm: Int = 0,
        @SerialName("avg_hr") val avgHr: Int = 145,
        @SerialName("max_hr") val maxHr: Int = 170,
        val cadence: Int = 0,
        val rpe: Int = 6,
        @SerialName("feeling_label") val feelingLabel: String = "",
        @SerialName("gear_name") val gearName: String = "",
        @SerialName("segment_name") val segmentName: String = "",
        @SerialName("tabata_config") val tabataConfig: GoTabataConfig? = null,
        @SerialName("hr_zones") val hrZones: List<GoHrZoneBand>? = null,
        val splits: List<GoWorkoutSplit>? = null,
        @SerialName("route_points") val routePoints: List<GoRoutePoint>? = null,
        @SerialName("kudos_count") val kudosCount: Int = 0,
        @SerialName("kudos_given") val kudosGiven: Boolean = false,
        val notes: String = "",
    )

    @Serializable
    private data class GoTabataPreset(
        val id: Long = 0L,
        @SerialName("user_id") val userId: Long? = null,
        @SerialName("is_system") val isSystem: Boolean = false,
        val title: String = "",
        val subtitle: String = "",
        @SerialName("sport_focus") val sportFocus: String = "تاباتا",
        @SerialName("prepare_sec") val prepareSec: Int = 10,
        @SerialName("work_sec") val workSec: Int = 20,
        @SerialName("rest_sec") val restSec: Int = 10,
        val rounds: Int = 8,
        val cycles: Int = 1,
        @SerialName("cycle_rest_sec") val cycleRestSec: Int = 60,
        @SerialName("total_sec") val totalSec: Int = 0,
        val exercises: List<String>? = null,
        @SerialName("estimated_kcal") val estimatedKcal: Int = 0,
        @SerialName("created_at") val createdAt: String? = null,
    )

    @Serializable
    private data class GoDailySeriesPoint(
        val date: String = "",
        @SerialName("date_label") val dateLabel: String = "",
        @SerialName("distance_km") val distanceKm: Double = 0.0,
        @SerialName("active_minutes") val activeMinutes: Int = 0,
        @SerialName("calories_kcal") val caloriesKcal: Int = 0,
        @SerialName("workouts_count") val workoutsCount: Int = 0,
        @SerialName("readiness_score") val readinessScore: Int = 80,
        @SerialName("sleep_hours") val sleepHours: Double = 7.5,
        @SerialName("water_ml") val waterMl: Int = 2000,
        @SerialName("steps_count") val stepsCount: Int = 7000,
        @SerialName("weight_kg") val weightKg: Double = 74.5,
        @SerialName("resting_hr") val restingHr: Int = 62,
    )

    @Serializable
    private data class GoSportBreakdownItem(
        val sport: String = "",
        @SerialName("workouts_count") val workoutsCount: Int = 0,
        @SerialName("total_minutes") val totalMinutes: Int = 0,
        @SerialName("distance_km") val distanceKm: Double = 0.0,
        @SerialName("calories_kcal") val caloriesKcal: Int = 0,
        val percent: Int = 0,
        @SerialName("color_hex") val colorHex: String = "#0066FF",
    )

    @Serializable
    private data class GoWeeklySummary(
        @SerialName("distance_km") val distanceKm: Double = 0.0,
        @SerialName("distance_goal_km") val distanceGoalKm: Double = 25.0,
        @SerialName("distance_progress_pct") val distanceProgressPct: Int = 0,
        @SerialName("active_minutes") val activeMinutes: Int = 0,
        @SerialName("active_minutes_goal") val activeMinutesGoal: Int = 240,
        @SerialName("active_minutes_progress_pct") val activeMinutesProgressPct: Int = 0,
        @SerialName("workouts_count") val workoutsCount: Int = 0,
        @SerialName("calories_kcal") val caloriesKcal: Int = 0,
        @SerialName("elevation_gain_m") val elevationGainM: Int = 0,
        @SerialName("avg_readiness_score") val avgReadinessScore: Int = 80,
        @SerialName("current_streak_days") val currentStreakDays: Int = 0,
    )

    @Serializable
    private data class GoPerformanceDashboardResponse(
        val range: String = "7d",
        @SerialName("health_profile") val healthProfile: GoHealthProfile,
        @SerialName("latest_daily_log") val latestDailyLog: GoDailyHealthLog,
        @SerialName("daily_logs") val dailyLogs: List<GoDailyHealthLog>? = null,
        @SerialName("weekly_summary") val weeklySummary: GoWeeklySummary,
        @SerialName("daily_series") val dailySeries: List<GoDailySeriesPoint>? = null,
        @SerialName("sport_breakdown") val sportBreakdown: List<GoSportBreakdownItem>? = null,
        @SerialName("recent_workouts") val recentWorkouts: List<GoWorkoutLog>? = null,
        @SerialName("tabata_presets") val tabataPresets: List<GoTabataPreset>? = null,
    )

    @Serializable
    private data class GoUpdateHealthProfileRequest(
        val age: Int,
        val gender: String,
        @SerialName("height_cm") val heightCm: Double,
        @SerialName("weight_kg") val weightKg: Double,
        @SerialName("resting_hr") val restingHr: Int,
        val injuries: List<String>,
        @SerialName("daily_steps_goal") val dailyStepsGoal: Int,
        @SerialName("daily_water_goal_ml") val dailyWaterGoalMl: Int,
    )

    @Serializable
    private data class GoUpdateHealthProfileResponse(
        @SerialName("health_profile") val healthProfile: GoHealthProfile,
        val message: String = "",
    )

    @Serializable
    private data class GoLogDailyHealthRequest(
        @SerialName("sleep_hours") val sleepHours: Double,
        @SerialName("sleep_quality") val sleepQuality: Int,
        @SerialName("water_ml") val waterMl: Int,
        @SerialName("steps_count") val stepsCount: Int,
        @SerialName("mood_level") val moodLevel: Int,
        @SerialName("soreness_level") val sorenessLevel: Int,
        @SerialName("stress_level") val stressLevel: Int,
    )

    @Serializable
    private data class GoLogDailyHealthResponse(
        @SerialName("daily_log") val dailyLog: GoDailyHealthLog,
        @SerialName("health_profile") val healthProfile: GoHealthProfile = GoHealthProfile(),
        val message: String = "",
    )

    @Serializable
    private data class GoCreateWorkoutRequest(
        @SerialName("workout_type") val workoutType: String,
        val title: String,
        val sport: String,
        @SerialName("duration_sec") val durationSec: Int,
        @SerialName("distance_km") val distanceKm: Double,
        @SerialName("elevation_gain_m") val elevationGainM: Int,
        @SerialName("calories_kcal") val caloriesKcal: Int,
        @SerialName("avg_pace_sec_per_km") val avgPaceSecPerKm: Int,
        @SerialName("avg_hr") val avgHr: Int,
        @SerialName("max_hr") val maxHr: Int,
        val cadence: Int,
        val rpe: Int,
        @SerialName("feeling_label") val feelingLabel: String,
        @SerialName("gear_name") val gearName: String,
        @SerialName("segment_name") val segmentName: String,
        @SerialName("tabata_config") val tabataConfig: GoTabataConfig? = null,
        @SerialName("hr_zones") val hrZones: List<GoHrZoneBand> = emptyList(),
        val splits: List<GoWorkoutSplit> = emptyList(),
        @SerialName("route_points") val routePoints: List<GoRoutePoint> = emptyList(),
        val notes: String = "",
    )

    @Serializable
    private data class GoCreateWorkoutResponse(
        val workout: GoWorkoutLog,
        val message: String = "",
    )

    @Serializable
    private data class GoToggleKudosResponse(
        @SerialName("workout_id") val workoutId: Long,
        @SerialName("kudos_given") val kudosGiven: Boolean,
        @SerialName("kudos_count") val kudosCount: Int,
        val message: String = "",
    )

    @Serializable
    private data class GoCreateTabataPresetRequest(
        val title: String,
        val subtitle: String,
        @SerialName("sport_focus") val sportFocus: String,
        @SerialName("prepare_sec") val prepareSec: Int,
        @SerialName("work_sec") val workSec: Int,
        @SerialName("rest_sec") val restSec: Int,
        val rounds: Int,
        val cycles: Int,
        @SerialName("cycle_rest_sec") val cycleRestSec: Int,
        val exercises: List<String> = emptyList(),
        @SerialName("estimated_kcal") val estimatedKcal: Int = 0,
    )

    @Serializable
    private data class GoCreateTabataPresetResponse(
        val preset: GoTabataPreset,
        val message: String = "",
    )

    fun decodePerformanceDashboard(rawJson: String, requestedRange: String = "7d"): PerformanceDashboardResponse {
        val go = HealmoJson.decodeFromString(GoPerformanceDashboardResponse.serializer(), rawJson)
        val profile = mapHealthProfile(go.healthProfile)
        val dailyHealth = mapDailyHealthLog(go.latestDailyLog, go.healthProfile.dailyWaterGoalMl)
        val snapshot = buildHealthSnapshot(go.healthProfile, go.latestDailyLog)

        val mappedSeries = go.dailySeries.orEmpty().map { pt ->
            val trimp = if (pt.activeMinutes > 0) {
                HealmoRustBridge.estimateWorkoutLoadModel(
                    sport = "تمرین",
                    durationSec = pt.activeMinutes * 60,
                    weightKg = profile.weightKg,
                    rpe = 6,
                ).trimpScore
            } else {
                0
            }
            DailyMetricPoint(
                label = pt.dateLabel.ifBlank { pt.date },
                date = pt.date,
                minutes = pt.activeMinutes,
                calories = pt.caloriesKcal,
                trimp = trimp,
                sleepHours = pt.sleepHours,
                steps = pt.stepsCount,
                restingHr = pt.restingHr.takeIf { it > 0 } ?: profile.restingHr,
                readinessScore = pt.readinessScore.takeIf { it > 0 } ?: snapshot.readinessScore,
            )
        }

        val effectiveRange = go.range.trim().lowercase().ifBlank { requestedRange.trim().lowercase() }
        val series7d = mappedSeries.takeLast(7)
        val series30d = when (effectiveRange) {
            "30d", "90d" -> mappedSeries.takeLast(30)
            else -> mappedSeries
        }
        val series90d = mappedSeries

        val sportMix = go.sportBreakdown.orEmpty().map { item ->
            SportMixSlice(
                sport = item.sport,
                minutes = item.totalMinutes,
                percent = item.percent,
                colorHex = item.colorHex.ifBlank { "#0066FF" },
            )
        }

        val workouts = go.recentWorkouts.orEmpty().map { mapWorkoutLog(it, profile.weightKg) }
        val presets = go.tabataPresets.orEmpty().map { mapTabataPreset(it) }

        return PerformanceDashboardResponse(
            profile = profile,
            dailyHealth = dailyHealth,
            healthSnapshot = snapshot,
            weeklyMinutes = go.weeklySummary.activeMinutes,
            weeklyCalories = go.weeklySummary.caloriesKcal,
            weeklyDistanceKm = go.weeklySummary.distanceKm,
            activeStreakDays = go.weeklySummary.currentStreakDays,
            series7d = series7d,
            series30d = series30d,
            series90d = series90d,
            sportMix = sportMix,
            workouts = workouts,
            tabataPresets = presets,
        )
    }

    fun encodeUpdateHealthProfileRequest(req: UpdateHealthProfileRequest): String {
        val goReq = GoUpdateHealthProfileRequest(
            age = req.age,
            gender = req.gender,
            heightCm = req.heightCm,
            weightKg = req.weightKg,
            restingHr = req.restingHr,
            injuries = parseInjuriesList(req.injuries),
            dailyStepsGoal = req.stepsGoal.takeIf { it > 0 } ?: 8000,
            dailyWaterGoalMl = req.waterGoalMl.takeIf { it > 0 } ?: 2500,
        )
        return HealmoJson.encodeToString(GoUpdateHealthProfileRequest.serializer(), goReq)
    }

    fun decodeUpdateHealthProfileResponse(rawJson: String): HealthProfileResponse {
        val go = HealmoJson.decodeFromString(GoUpdateHealthProfileResponse.serializer(), rawJson)
        val profile = mapHealthProfile(go.healthProfile)
        val snapshot = buildHealthSnapshot(go.healthProfile, null)
        return HealthProfileResponse(
            profile = profile,
            snapshot = snapshot,
            message = go.message,
        )
    }

    fun encodeLogDailyHealthRequest(req: DailyHealthRequest): String {
        val goReq = GoLogDailyHealthRequest(
            sleepHours = req.sleepHours,
            sleepQuality = req.sleepQuality,
            waterMl = req.waterMl,
            stepsCount = req.steps,
            moodLevel = moodToLevel(req.mood),
            sorenessLevel = req.soreness,
            stressLevel = req.stress,
        )
        return HealmoJson.encodeToString(GoLogDailyHealthRequest.serializer(), goReq)
    }

    fun decodeLogDailyHealthResponse(rawJson: String): DailyHealthResponse {
        val go = HealmoJson.decodeFromString(GoLogDailyHealthResponse.serializer(), rawJson)
        val daily = mapDailyHealthLog(go.dailyLog, go.healthProfile.dailyWaterGoalMl)
        val snapshot = buildHealthSnapshot(go.healthProfile, go.dailyLog)
        return DailyHealthResponse(
            dailyHealth = daily,
            snapshot = snapshot,
            message = go.message,
        )
    }

    fun encodeCreateWorkoutRequest(req: CreateWorkoutRequest): String {
        val normSport = HealmoRustBridge.normalizePersianText(req.sport).lowercase()
        val workoutType = when {
            normSport.contains("تاباتا") || normSport.contains("hiit") || normSport.contains("اینتروال") -> "tabata_hiit"
            req.routePoints.isNotEmpty() || req.distanceKm > 0.0 -> "gps_endurance"
            normSport.contains("یوگا") || normSport.contains("پیلاتس") || normSport.contains("ریکاوری") -> "recovery"
            else -> "studio"
        }
        val avgPaceSecPerKm = if (req.distanceKm > 0.0 && req.durationSec > 0) {
            (req.durationSec / req.distanceKm).roundToInt()
        } else {
            0
        }
        val rpe = req.rpe.coerceIn(1, 10)
        val feelingLabel = when {
            rpe >= 8 -> "پرفشار و انفجاری"
            rpe >= 5 -> "پرقدرت"
            else -> "آرام و ریکاوری"
        }
        val maxHr = if (req.avgHr > 0) (req.avgHr + 16).coerceAtMost(210) else 0

        val totalPts = req.routePoints.size
        val mappedPoints = req.routePoints.mapIndexed { idx, pt ->
            val paceSec = if (pt.paceMinPerKm > 0.0) {
                (pt.paceMinPerKm * 60.0).roundToInt().coerceAtLeast(60)
            } else {
                avgPaceSecPerKm
            }
            val distKm = when {
                req.distanceKm > 0.0 && req.durationSec > 0 && pt.elapsedSec > 0 ->
                    ((pt.elapsedSec.toDouble() / req.durationSec) * req.distanceKm).coerceIn(0.0, req.distanceKm)
                req.distanceKm > 0.0 && totalPts > 1 ->
                    (idx.toDouble() / (totalPts - 1)) * req.distanceKm
                pt.paceMinPerKm > 0.0 && pt.elapsedSec > 0 ->
                    (pt.elapsedSec / 60.0) / pt.paceMinPerKm
                else -> 0.0
            }
            GoRoutePoint(
                lat = pt.lat,
                lng = pt.lng,
                elev = pt.elevationM,
                hr = pt.heartRate,
                paceSec = paceSec,
                distKm = (distKm * 100.0).roundToInt() / 100.0,
            )
        }

        val goReq = GoCreateWorkoutRequest(
            workoutType = workoutType,
            title = req.title,
            sport = req.sport,
            durationSec = req.durationSec,
            distanceKm = req.distanceKm,
            elevationGainM = req.elevationGainM,
            caloriesKcal = req.caloriesKcal,
            avgPaceSecPerKm = avgPaceSecPerKm,
            avgHr = req.avgHr,
            maxHr = maxHr,
            cadence = 0,
            rpe = rpe,
            feelingLabel = feelingLabel,
            gearName = "",
            segmentName = req.cityArea,
            tabataConfig = null,
            hrZones = emptyList(),
            splits = emptyList(),
            routePoints = mappedPoints,
            notes = req.notes,
        )
        return HealmoJson.encodeToString(GoCreateWorkoutRequest.serializer(), goReq)
    }

    fun decodeCreateWorkoutResponse(rawJson: String, weightKg: Double = 74.5): CreateWorkoutResponse {
        val go = HealmoJson.decodeFromString(GoCreateWorkoutResponse.serializer(), rawJson)
        return CreateWorkoutResponse(
            workout = mapWorkoutLog(go.workout, weightKg),
            message = go.message,
        )
    }

    fun decodeToggleKudosResponse(rawJson: String): WorkoutKudosResponse {
        val go = HealmoJson.decodeFromString(GoToggleKudosResponse.serializer(), rawJson)
        return WorkoutKudosResponse(
            workoutId = go.workoutId,
            hasKudos = go.kudosGiven,
            kudosCount = go.kudosCount,
            workout = null,
            message = go.message,
        )
    }

    fun encodeCreateTabataPresetRequest(req: CreateTabataPresetRequest): String {
        val subtitle = "${HealmoRustBridge.toPersian(req.workSec)} ثانیه فعالیت، ${HealmoRustBridge.toPersian(req.restSec)} ثانیه استراحت"
        val goReq = GoCreateTabataPresetRequest(
            title = req.name,
            subtitle = subtitle,
            sportFocus = req.sport.ifBlank { "تاباتا" },
            prepareSec = 10,
            workSec = req.workSec,
            restSec = req.restSec,
            rounds = req.rounds,
            cycles = req.sets.coerceAtLeast(1),
            cycleRestSec = req.setRestSec,
            exercises = emptyList(),
            estimatedKcal = 0,
        )
        return HealmoJson.encodeToString(GoCreateTabataPresetRequest.serializer(), goReq)
    }

    fun decodeCreateTabataPresetResponse(rawJson: String): CreateTabataPresetResponse {
        val go = HealmoJson.decodeFromString(GoCreateTabataPresetResponse.serializer(), rawJson)
        return CreateTabataPresetResponse(
            preset = mapTabataPreset(go.preset),
            message = go.message,
        )
    }

    private fun mapHealthProfile(hp: GoHealthProfile): HealthProfile {
        return HealthProfile(
            age = hp.age,
            gender = hp.gender.ifBlank { "مرد" },
            heightCm = hp.heightCm,
            weightKg = hp.weightKg,
            restingHr = hp.restingHr,
            injuries = hp.injuries.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.joinToString("، "),
            waterGoalMl = hp.dailyWaterGoalMl.takeIf { it > 0 } ?: 2500,
            stepsGoal = hp.dailyStepsGoal.takeIf { it > 0 } ?: 8000,
        )
    }

    private fun mapDailyHealthLog(log: GoDailyHealthLog, waterGoalMl: Int): DailyHealthLog {
        return DailyHealthLog(
            date = log.dateLabel.ifBlank { log.logDate },
            sleepHours = log.sleepHours,
            sleepQuality = log.sleepQuality.coerceIn(1, 5),
            waterMl = log.waterMl,
            waterGoalMl = waterGoalMl.takeIf { it > 0 } ?: 2500,
            steps = log.stepsCount,
            mood = levelToMood(log.moodLevel),
            soreness = log.sorenessLevel.coerceIn(1, 5),
            stress = log.stressLevel.coerceIn(1, 5),
            readinessScore = log.readinessScore,
        )
    }

    private fun buildHealthSnapshot(hp: GoHealthProfile, daily: GoDailyHealthLog?): HealthSnapshot {
        val rustSnap = HealmoRustBridge.computeHealthSnapshotModel(
            weightKg = hp.weightKg,
            heightCm = hp.heightCm,
            age = hp.age,
            gender = hp.gender,
            restingHr = hp.restingHr,
            sleepHours = daily?.sleepHours ?: 7.5,
            sleepQuality = daily?.sleepQuality ?: 4,
            soreness = daily?.sorenessLevel ?: 2,
            stress = daily?.stressLevel ?: 2,
            steps = daily?.stepsCount ?: hp.dailyStepsGoal.takeIf { it > 0 } ?: 8000,
            waterMl = daily?.waterMl ?: hp.dailyWaterGoalMl.takeIf { it > 0 } ?: 2000,
            waterGoalMl = hp.dailyWaterGoalMl.takeIf { it > 0 } ?: 2500,
        )
        val mappedZones = hp.hrZones.orEmpty().map { z ->
            HrZone(
                zone = z.zone,
                name = z.label,
                minBpm = z.minBpm,
                maxBpm = z.maxBpm,
                colorHex = z.colorHex.ifBlank { "#38BDF8" },
            )
        }
        return rustSnap.copy(
            bmi = if (hp.bmi > 0.0) hp.bmi else rustSnap.bmi,
            bmiCategory = hp.bmiCategory.ifBlank { rustSnap.bmiCategory },
            bmrKcal = if (hp.bmr > 0) hp.bmr else rustSnap.bmrKcal,
            maxHr = if (hp.maxHr > 0) hp.maxHr else rustSnap.maxHr,
            readinessScore = daily?.readinessScore?.takeIf { it > 0 } ?: rustSnap.readinessScore,
            readinessLabel = daily?.readinessLabel?.ifBlank { rustSnap.readinessLabel } ?: rustSnap.readinessLabel,
            readinessAdvice = daily?.readinessAdvice?.ifBlank { rustSnap.readinessAdvice } ?: rustSnap.readinessAdvice,
            hrZones = mappedZones.ifEmpty { rustSnap.hrZones },
        )
    }

    private fun mapWorkoutLog(w: GoWorkoutLog, weightKg: Double): WorkoutSession {
        val rawPoints = w.routePoints.orEmpty()
        val totalPts = rawPoints.size
        val mappedRoute = rawPoints.mapIndexed { idx, pt ->
            val paceMin = if (pt.paceSec > 0) {
                ((pt.paceSec / 60.0) * 100.0).roundToInt() / 100.0
            } else {
                0.0
            }
            val elapsedSec = when {
                w.distanceKm > 0.0 && w.durationSec > 0 ->
                    ((pt.distKm / w.distanceKm) * w.durationSec).roundToInt().coerceIn(0, w.durationSec)
                pt.distKm > 0.0 && pt.paceSec > 0 ->
                    (pt.distKm * pt.paceSec).roundToInt()
                totalPts > 1 && w.durationSec > 0 ->
                    ((idx.toDouble() / (totalPts - 1)) * w.durationSec).roundToInt()
                else -> 0
            }
            GpsTrackPoint(
                lat = pt.lat,
                lng = pt.lng,
                elevationM = pt.elev,
                paceMinPerKm = paceMin,
                heartRate = pt.hr,
                elapsedSec = elapsedSec,
            )
        }
        val trimp = HealmoRustBridge.estimateWorkoutLoadModel(
            sport = w.sport,
            durationSec = w.durationSec,
            weightKg = weightKg,
            rpe = w.rpe,
        ).trimpScore

        return WorkoutSession(
            id = w.id,
            title = w.title,
            sport = w.sport,
            durationSec = w.durationSec,
            distanceKm = w.distanceKm,
            caloriesKcal = w.caloriesKcal,
            trimpScore = trimp,
            rpe = w.rpe,
            avgHr = w.avgHr,
            elevationGainM = w.elevationGainM,
            dateLabel = w.dateLabel,
            cityArea = w.segmentName.ifBlank { w.gearName },
            kudosCount = w.kudosCount,
            hasKudos = w.kudosGiven,
            notes = w.notes,
            routePoints = mappedRoute,
        )
    }

    private fun mapTabataPreset(p: GoTabataPreset): TabataPreset {
        return TabataPreset(
            id = p.id,
            name = p.title,
            workSec = p.workSec,
            restSec = p.restSec,
            rounds = p.rounds,
            sets = p.cycles.coerceAtLeast(1),
            setRestSec = p.cycleRestSec,
            sport = p.sportFocus.ifBlank { "تاباتا" },
            isCustom = !p.isSystem,
        )
    }

    fun parseInjuriesList(raw: String): List<String> {
        return raw.split('،', ',', '؛', ';', '\n')
            .map { HealmoRustBridge.normalizePersianText(it) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    fun moodToLevel(mood: String): Int {
        val norm = HealmoRustBridge.normalizePersianText(mood).lowercase()
        return when {
            norm.contains("پرانرژی") || norm.contains("عالی") || norm.contains("شاد") || norm == "5" || norm == "۵" -> 5
            norm.contains("متعادل") || norm.contains("خوب") || norm.contains("سرحال") || norm == "4" || norm == "۴" -> 4
            norm.contains("معمولی") || norm.contains("متوسط") || norm == "3" || norm == "۳" -> 3
            norm.contains("خسته") || norm.contains("کسالت") || norm == "2" || norm == "۲" -> 2
            norm.contains("پراسترس") || norm.contains("استرس") || norm.contains("بد") || norm == "1" || norm == "۱" -> 1
            else -> 4
        }
    }

    fun levelToMood(level: Int): String {
        return when (level) {
            5 -> "پرانرژی"
            4, 3 -> "متعادل"
            2 -> "خسته"
            1 -> "پراسترس"
            else -> "متعادل"
        }
    }
}
