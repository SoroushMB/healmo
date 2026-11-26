package com.healmo.app.data

import android.content.Context
import android.os.Build
import com.healmo.app.rust.HealmoRustBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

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

    private suspend fun <T> executeWithFallback(
        method: String,
        path: String,
        bodyJson: String?,
        decode: (String) -> T,
        fallback: () -> T,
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
                        return@withContext ApiCallResult(data = decode(rawBody), isOffline = false)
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
