package com.healmo.app.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

val HealmoJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    coerceInputValues = true
    encodeDefaults = true
}

object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("FlexibleString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        return if (decoder is JsonDecoder) {
            decoder.decodeJsonElement().jsonPrimitive.content
        } else {
            decoder.decodeString()
        }
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

@Serializable
data class User(
    val id: Long = 1L,
    val email: String = "",
    @SerialName("full_name") val fullName: String = "کاربر هیلمو",
    val city: String = "تهران، سعادت‌آباد",
    val bio: String = "",
    @SerialName("avatar_url") val avatarUrl: String = "/images/avatar-user.jpg",
    @SerialName("banner_url") val bannerUrl: String = "/images/profile-skyline.svg",
    @SerialName("role") val role: String = "athlete",
    @SerialName("doctor_profile") val doctorProfile: DoctorProfile? = null,
    @SerialName("onboarding_completed") val onboardingCompleted: Boolean = false,
    @SerialName("survey_completed") val surveyCompleted: Boolean = false,
    @SerialName("preferred_sports") val preferredSports: List<String> = emptyList(),
    val goal: String = "",
    @SerialName("preferred_time") val preferredTime: String = "",
    @SerialName("level_label") val levelLabel: String = "",
    @SerialName("weekly_frequency") val weeklyFrequency: Int = 2,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class UserSurvey(
    @SerialName("full_name") val fullName: String = "",
    val city: String = "",
    @SerialName("preferred_sports") val preferredSports: List<String> = emptyList(),
    @SerialName("favorite_sports") val favoriteSports: List<String> = emptyList(),
    val goal: String = "",
    @SerialName("preferred_time") val preferredTime: String = "",
    @SerialName("level_label") val levelLabel: String = "",
    @SerialName("skill_level") val skillLevel: String = "",
    @SerialName("weekly_frequency") val weeklyFrequency: Int = 2,
    @SerialName("completed_at") val completedAt: String? = null,
) {
    val effectiveSports: List<String>
        get() = preferredSports.ifEmpty { favoriteSports }

    val effectiveLevel: String
        get() = levelLabel.ifBlank { skillLevel }
}

@Serializable
data class CustomizedOffer(
    @Serializable(with = FlexibleStringSerializer::class)
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val badge: String = "",
    @SerialName("badge_label") val badgeLabel: String = "",
    @SerialName("discount_percent") val discountPercent: Int = 0,
    @SerialName("promo_code") val promoCode: String = "",
    val sport: String = "",
    @SerialName("target_type") val targetType: String = "",
    @SerialName("target_id") val targetId: Long = 0L,
    @SerialName("target_name") val targetName: String = "",
    @SerialName("venue_name") val venueName: String = "",
    val city: String = "",
    @SerialName("venue_id") val venueId: Long? = null,
    @SerialName("activity_id") val activityId: Long? = null,
    @SerialName("original_price_toman") val originalPriceToman: Int = 0,
    @SerialName("discounted_price_toman") val discountedPriceToman: Int = 0,
    @SerialName("discounted_price_label") val discountedPriceLabel: String = "",
    @SerialName("price_label") val priceLabel: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("match_score") val matchScore: Int = 0,
    @SerialName("match_percent") val matchPercent: Int = 0,
    @SerialName("valid_until") val validUntil: String = "",
) {
    val effectiveMatchPercent: Int
        get() = maxOf(matchPercent, matchScore)

    val effectiveBadge: String
        get() = badgeLabel.ifBlank { badge }

    val effectivePriceLabel: String
        get() = priceLabel.ifBlank { discountedPriceLabel }

    val effectiveSubtitle: String
        get() = subtitle.ifBlank { description }

    val effectiveVenueId: Long?
        get() = venueId ?: if (targetType == "venue" && targetId > 0) targetId else null

    val effectiveActivityId: Long?
        get() = activityId ?: if (targetType == "activity" && targetId > 0) targetId else null
}

@Serializable
data class RequestOtpRequest(
    val email: String,
)

@Serializable
data class RequestOtpResponse(
    val message: String = "",
    val email: String = "",
    @SerialName("expires_in_seconds") val expiresInSeconds: Int = 600,
    @SerialName("delivery_mode") val deliveryMode: String = "",
    @SerialName("dev_otp") val devOtp: String = "",
    val otp: String = "",
    @SerialName("email_subject") val emailSubject: String = "",
    @SerialName("email_preview_html") val emailPreviewHtml: String = "",
    @SerialName("preview_html") val previewHtml: String = "",
) {
    val effectiveDevOtp: String
        get() = devOtp.ifBlank { otp }

    val effectivePreviewHtml: String
        get() = emailPreviewHtml.ifBlank { previewHtml }
}

@Serializable
data class VerifyOtpRequest(
    val email: String,
    val code: String,
)

@Serializable
data class VerifyOtpResponse(
    val token: String = "",
    @SerialName("access_token") val accessToken: String = "",
    val user: User = User(),
    @SerialName("is_new_user") val isNewUser: Boolean = false,
    @SerialName("needs_survey") val needsSurvey: Boolean = false,
    val survey: UserSurvey? = null,
    val message: String = "",
) {
    val effectiveToken: String
        get() = token.ifBlank { accessToken }
}

@Serializable
data class AuthMeResponse(
    val authenticated: Boolean = true,
    val user: User = User(),
    @SerialName("needs_survey") val needsSurvey: Boolean = false,
    val survey: UserSurvey? = null,
    @SerialName("unread_count") val unreadCount: Int = 0,
)

@Serializable
data class LogoutResponse(
    val message: String = "",
)

@Serializable
data class SubmitSurveyRequest(
    @SerialName("full_name") val fullName: String,
    val city: String,
    val role: String? = null,
    @SerialName("medical_council_code") val medicalCouncilCode: String? = null,
    val specialty: String? = null,
    @SerialName("clinic_name") val clinicName: String? = null,
    @SerialName("doctor_bio") val doctorBio: String? = null,
    @SerialName("supported_sports") val supportedSports: List<String>? = null,
    @SerialName("consultation_fee_toman") val consultationFeeToman: Int? = null,
    @SerialName("years_experience") val yearsExperience: Int? = null,
    @SerialName("accepts_emergency") val acceptsEmergency: Boolean? = null,
    @SerialName("preferred_sports") val preferredSports: List<String>,
    @SerialName("favorite_sports") val favoriteSports: List<String>,
    val goal: String,
    @SerialName("preferred_time") val preferredTime: String,
    @SerialName("level_label") val levelLabel: String,
    @SerialName("skill_level") val skillLevel: String,
    @SerialName("weekly_frequency") val weeklyFrequency: Int = 3,
    val age: Int? = null,
    val gender: String? = null,
    @SerialName("height_cm") val heightCm: Double? = null,
    @SerialName("weight_kg") val weightKg: Double? = null,
    @SerialName("resting_hr") val restingHr: Int? = null,
    val injuries: String? = null,
)

@Serializable
data class SubmitSurveyResponse(
    val user: User = User(),
    val survey: UserSurvey? = null,
    val offers: List<CustomizedOffer> = emptyList(),
    val message: String = "",
)

@Serializable
data class OffersResponse(
    val offers: List<CustomizedOffer> = emptyList(),
    val total: Int = 0,
    @SerialName("survey_completed") val surveyCompleted: Boolean = false,
    @SerialName("preferred_sports") val preferredSports: List<String> = emptyList(),
    val survey: UserSurvey? = null,
)

@Serializable
data class UserStats(
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("matches_played") val matchesPlayed: Int = 18,
    @SerialName("hours_on_court") val hoursOnCourt: Int = 27,
    @SerialName("on_time_rate") val onTimeRate: Int = 92,
    @SerialName("no_show_rate") val noShowRate: Int = 1,
)

@Serializable
data class QuickStats(
    @SerialName("matches_played") val matchesPlayed: Int = 18,
    @SerialName("hours_on_court") val hoursOnCourt: Int = 27,
    @SerialName("on_time_rate") val onTimeRate: Int = 92,
    @SerialName("no_show_rate") val noShowRate: Int = 1,
    @SerialName("upcoming_activities") val upcomingActivities: Int = 6,
    @SerialName("available_venues") val availableVenues: Int = 8,
    @SerialName("active_clubs") val activeClubs: Int = 5,
)

@Serializable
data class Badge(
    val id: Long = 0L,
    val slug: String = "",
    val title: String = "",
    val description: String = "",
    @SerialName("icon_name") val iconName: String = "",
    @SerialName("color_hex") val colorHex: String = "#C7F636",
    val requirement: String = "",
    val earned: Boolean = false,
    @SerialName("earned_at") val earnedAt: String? = null,
)

@Serializable
data class Activity(
    val id: Long = 0L,
    val title: String = "",
    val sport: String = "",
    @SerialName("date_label") val dateLabel: String = "",
    @SerialName("time_label") val timeLabel: String = "",
    @SerialName("venue_name") val venueName: String = "",
    val city: String = "",
    @SerialName("price_toman") val priceToman: Int = 0,
    @SerialName("price_label") val priceLabel: String = "",
    @SerialName("participants_count") val participantsCount: Int = 0,
    @SerialName("max_participants") val maxParticipants: Int = 4,
    @SerialName("level_label") val levelLabel: String = "",
    @SerialName("host_user_id") val hostUserId: Long? = null,
    @SerialName("host_name") val hostName: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    val description: String = "",
    @SerialName("is_featured") val isFeatured: Boolean = false,
    @SerialName("is_joined") val isJoined: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Venue(
    val id: Long = 0L,
    val name: String = "",
    val city: String = "",
    val neighborhood: String = "",
    val address: String = "",
    @SerialName("distance_km") val distanceKm: Double = 0.0,
    @SerialName("distance_label") val distanceLabel: String = "",
    val rating: Double = 4.5,
    @SerialName("reviews_count") val reviewsCount: Int = 0,
    @SerialName("price_from_toman") val priceFromToman: Int = 0,
    @SerialName("price_label") val priceLabel: String = "",
    val sports: List<String> = emptyList(),
    val facilities: List<String> = emptyList(),
    @SerialName("available_slots") val availableSlots: List<String> = emptyList(),
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("is_featured") val isFeatured: Boolean = false,
    @SerialName("open_hours") val openHours: String = "",
    val description: String = "",
)

@Serializable
data class Booking(
    val id: Long = 0L,
    @SerialName("user_id") val userId: Long = 1L,
    @SerialName("venue_id") val venueId: Long = 0L,
    @SerialName("venue_name") val venueName: String = "",
    @SerialName("slot_label") val slotLabel: String = "",
    @SerialName("booking_date") val bookingDate: String = "",
    @SerialName("price_toman") val priceToman: Int = 0,
    @SerialName("price_label") val priceLabel: String = "",
    val status: String = "confirmed",
    val notes: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Club(
    val id: Long = 0L,
    val name: String = "",
    val sport: String = "",
    val city: String = "",
    val description: String = "",
    @SerialName("members_count") val membersCount: Int = 0,
    @SerialName("schedule_label") val scheduleLabel: String = "",
    @SerialName("level_label") val levelLabel: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("is_joined") val isJoined: Boolean = false,
)

@Serializable
data class Standing(
    val id: Long = 0L,
    val rank: Int = 1,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("player_name") val playerName: String = "",
    val city: String = "",
    val sport: String = "",
    @SerialName("matches_played") val matchesPlayed: Int = 0,
    val wins: Int = 0,
    val points: Int = 0,
    @SerialName("win_rate") val winRate: Int = 0,
    @SerialName("avatar_url") val avatarUrl: String = "",
    @SerialName("is_current_user") val isCurrentUser: Boolean = false,
)

@Serializable
data class AppNotification(
    val id: Long = 0L,
    @SerialName("user_id") val userId: Long = 1L,
    val title: String = "",
    val message: String = "",
    val type: String = "system",
    @SerialName("time_label") val timeLabel: String = "",
    @SerialName("is_read") val isRead: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class HomeResponse(
    val user: User = User(),
    @SerialName("active_city") val activeCity: String = "تهران، سعادت‌آباد",
    @SerialName("unread_count") val unreadCount: Int = 0,
    @SerialName("featured_activities") val featuredActivities: List<Activity> = emptyList(),
    @SerialName("quick_stats") val quickStats: QuickStats = QuickStats(),
    val offers: List<CustomizedOffer> = emptyList(),
)

@Serializable
data class ActivitiesResponse(
    val activities: List<Activity> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class CreateActivityRequest(
    val title: String,
    val sport: String,
    @SerialName("date_label") val dateLabel: String,
    @SerialName("time_label") val timeLabel: String,
    @SerialName("venue_name") val venueName: String,
    val city: String,
    @SerialName("price_toman") val priceToman: Int,
    @SerialName("max_participants") val maxParticipants: Int,
    @SerialName("level_label") val levelLabel: String = "همه سطوح",
    val description: String = "",
    @SerialName("image_url") val imageUrl: String = "",
)

@Serializable
data class CreateActivityResponse(
    val activity: Activity,
    val message: String = "",
)

@Serializable
data class JoinActivityResponse(
    @SerialName("activity_id") val activityId: Long,
    val joined: Boolean,
    @SerialName("participants_count") val participantsCount: Int,
    val activity: Activity,
    val message: String = "",
)

@Serializable
data class VenuesResponse(
    val venues: List<Venue> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class VenueDetailResponse(
    val venue: Venue,
    @SerialName("booked_slots") val bookedSlots: List<String> = emptyList(),
    @SerialName("user_booked_slots") val userBookedSlots: List<String> = emptyList(),
)

@Serializable
data class CreateBookingRequest(
    @SerialName("venue_id") val venueId: Long,
    @SerialName("slot_label") val slotLabel: String,
    @SerialName("booking_date") val bookingDate: String,
    val notes: String = "",
)

@Serializable
data class CreateBookingResponse(
    val booking: Booking,
    val message: String = "",
)

@Serializable
data class ClubsResponse(
    val clubs: List<Club> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class JoinClubResponse(
    val club: Club,
    val joined: Boolean,
    @SerialName("members_count") val membersCount: Int,
    val message: String = "",
)

@Serializable
data class StandingsResponse(
    val standings: List<Standing> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class NotificationsResponse(
    val notifications: List<AppNotification> = emptyList(),
    @SerialName("unread_count") val unreadCount: Int = 0,
    val total: Int = 0,
)

@Serializable
data class MarkNotificationReadResponse(
    val notification: AppNotification,
    @SerialName("unread_count") val unreadCount: Int,
)

@Serializable
data class MarkAllReadResponse(
    @SerialName("unread_count") val unreadCount: Int = 0,
    val updated: Long = 0L,
    val message: String = "",
)

@Serializable
data class ProfileResponse(
    val user: User = User(),
    val stats: UserStats = UserStats(),
    val badges: List<Badge> = emptyList(),
    val survey: UserSurvey? = null,
)

@Serializable
data class UpdateProfileRequest(
    @SerialName("full_name") val fullName: String? = null,
    val city: String? = null,
    val bio: String? = null,
)

@Serializable
data class UpdateProfileResponse(
    val user: User,
    val message: String = "",
)

@Serializable
data class BadgesResponse(
    val badges: List<Badge> = emptyList(),
    @SerialName("earned_count") val earnedCount: Int = 0,
    val total: Int = 0,
)

@Serializable
data class ErrorResponse(
    val error: String = "",
)

@Serializable
data class HrZone(
    val zone: String = "Z1",
    val name: String = "",
    @SerialName("min_bpm") val minBpm: Int = 100,
    @SerialName("max_bpm") val maxBpm: Int = 120,
    @SerialName("color_hex") val colorHex: String = "#38BDF8",
)

@Serializable
data class HealthSnapshot(
    val bmi: Double = 23.0,
    @SerialName("bmi_category") val bmiCategory: String = "وزن نرمال",
    @SerialName("bmr_kcal") val bmrKcal: Int = 1700,
    @SerialName("max_hr") val maxHr: Int = 188,
    @SerialName("readiness_score") val readinessScore: Int = 82,
    @SerialName("readiness_label") val readinessLabel: String = "آمادگی مطلوب",
    @SerialName("readiness_advice") val readinessAdvice: String = "",
    @SerialName("hr_zones") val hrZones: List<HrZone> = emptyList(),
)

@Serializable
data class WorkoutLoadEstimate(
    @SerialName("calories_kcal") val caloriesKcal: Int = 0,
    @SerialName("trimp_score") val trimpScore: Int = 0,
)

@Serializable
data class HealthProfile(
    val age: Int = 27,
    val gender: String = "مرد",
    @SerialName("height_cm") val heightCm: Double = 178.0,
    @SerialName("weight_kg") val weightKg: Double = 75.0,
    @SerialName("resting_hr") val restingHr: Int = 58,
    val injuries: String = "",
    @SerialName("water_goal_ml") val waterGoalMl: Int = 2500,
    @SerialName("steps_goal") val stepsGoal: Int = 8000,
)

@Serializable
data class UpdateHealthProfileRequest(
    val age: Int,
    val gender: String,
    @SerialName("height_cm") val heightCm: Double,
    @SerialName("weight_kg") val weightKg: Double,
    @SerialName("resting_hr") val restingHr: Int,
    val injuries: String = "",
    @SerialName("water_goal_ml") val waterGoalMl: Int = 2500,
    @SerialName("steps_goal") val stepsGoal: Int = 8000,
)

@Serializable
data class HealthProfileResponse(
    val profile: HealthProfile = HealthProfile(),
    val snapshot: HealthSnapshot? = null,
    val message: String = "",
)

@Serializable
data class DailyHealthLog(
    val date: String = "",
    @SerialName("sleep_hours") val sleepHours: Double = 7.5,
    @SerialName("sleep_quality") val sleepQuality: Int = 4,
    @SerialName("water_ml") val waterMl: Int = 1750,
    @SerialName("water_goal_ml") val waterGoalMl: Int = 2500,
    val steps: Int = 6400,
    val mood: String = "پرانرژی",
    val soreness: Int = 2,
    val stress: Int = 2,
    @SerialName("readiness_score") val readinessScore: Int = 84,
)

@Serializable
data class DailyHealthRequest(
    @SerialName("sleep_hours") val sleepHours: Double,
    @SerialName("sleep_quality") val sleepQuality: Int,
    @SerialName("water_ml") val waterMl: Int,
    val steps: Int,
    val mood: String,
    val soreness: Int,
    val stress: Int,
)

@Serializable
data class DailyHealthResponse(
    @SerialName("daily_health") val dailyHealth: DailyHealthLog = DailyHealthLog(),
    val snapshot: HealthSnapshot? = null,
    val message: String = "",
)

@Serializable
data class GpsTrackPoint(
    val lat: Double = 35.7785,
    val lng: Double = 51.3775,
    @SerialName("elevation_m") val elevationM: Double = 1480.0,
    @SerialName("pace_min_per_km") val paceMinPerKm: Double = 5.2,
    @SerialName("heart_rate") val heartRate: Int = 144,
    @SerialName("elapsed_sec") val elapsedSec: Int = 0,
)

@Serializable
data class WorkoutSession(
    val id: Long = 0L,
    val title: String = "",
    val sport: String = "دویدن",
    @SerialName("duration_sec") val durationSec: Int = 0,
    @SerialName("distance_km") val distanceKm: Double = 0.0,
    @SerialName("calories_kcal") val caloriesKcal: Int = 0,
    @SerialName("trimp_score") val trimpScore: Int = 0,
    val rpe: Int = 6,
    @SerialName("avg_hr") val avgHr: Int = 146,
    @SerialName("elevation_gain_m") val elevationGainM: Int = 38,
    @SerialName("date_label") val dateLabel: String = "",
    @SerialName("city_area") val cityArea: String = "",
    @SerialName("kudos_count") val kudosCount: Int = 0,
    @SerialName("has_kudos") val hasKudos: Boolean = false,
    val notes: String = "",
    @SerialName("route_points") val routePoints: List<GpsTrackPoint> = emptyList(),
)

@Serializable
data class CreateWorkoutRequest(
    val title: String,
    val sport: String,
    @SerialName("duration_sec") val durationSec: Int,
    @SerialName("distance_km") val distanceKm: Double = 0.0,
    @SerialName("calories_kcal") val caloriesKcal: Int = 0,
    @SerialName("trimp_score") val trimpScore: Int = 0,
    val rpe: Int = 6,
    @SerialName("avg_hr") val avgHr: Int = 145,
    @SerialName("elevation_gain_m") val elevationGainM: Int = 0,
    @SerialName("city_area") val cityArea: String = "",
    val notes: String = "",
    @SerialName("route_points") val routePoints: List<GpsTrackPoint> = emptyList(),
)

@Serializable
data class CreateWorkoutResponse(
    val workout: WorkoutSession,
    val message: String = "",
)

@Serializable
data class WorkoutKudosResponse(
    @SerialName("workout_id") val workoutId: Long,
    @SerialName("has_kudos") val hasKudos: Boolean,
    @SerialName("kudos_count") val kudosCount: Int,
    val workout: WorkoutSession? = null,
    val message: String = "",
)

@Serializable
data class TabataPreset(
    val id: Long = 0L,
    val name: String = "",
    @SerialName("work_sec") val workSec: Int = 20,
    @SerialName("rest_sec") val restSec: Int = 10,
    val rounds: Int = 8,
    val sets: Int = 1,
    @SerialName("set_rest_sec") val setRestSec: Int = 60,
    val sport: String = "تاباتا",
    @SerialName("is_custom") val isCustom: Boolean = false,
)

@Serializable
data class CreateTabataPresetRequest(
    val name: String,
    @SerialName("work_sec") val workSec: Int,
    @SerialName("rest_sec") val restSec: Int,
    val rounds: Int,
    val sets: Int = 1,
    @SerialName("set_rest_sec") val setRestSec: Int = 60,
    val sport: String = "تاباتا",
)

@Serializable
data class CreateTabataPresetResponse(
    val preset: TabataPreset,
    val message: String = "",
)

@Serializable
data class DailyMetricPoint(
    val label: String = "",
    val date: String = "",
    val minutes: Int = 0,
    val calories: Int = 0,
    val trimp: Int = 0,
    @SerialName("sleep_hours") val sleepHours: Double = 7.5,
    val steps: Int = 7000,
    @SerialName("resting_hr") val restingHr: Int = 58,
    @SerialName("readiness_score") val readinessScore: Int = 80,
)

@Serializable
data class SportMixSlice(
    val sport: String = "",
    val minutes: Int = 0,
    val percent: Int = 0,
    @SerialName("color_hex") val colorHex: String = "#0066FF",
)

@Serializable
data class PerformanceDashboardResponse(
    val profile: HealthProfile = HealthProfile(),
    @SerialName("daily_health") val dailyHealth: DailyHealthLog = DailyHealthLog(),
    @SerialName("health_snapshot") val healthSnapshot: HealthSnapshot? = null,
    @SerialName("weekly_minutes") val weeklyMinutes: Int = 245,
    @SerialName("weekly_calories") val weeklyCalories: Int = 2140,
    @SerialName("weekly_distance_km") val weeklyDistanceKm: Double = 18.4,
    @SerialName("active_streak_days") val activeStreakDays: Int = 6,
    @SerialName("series_7d") val series7d: List<DailyMetricPoint> = emptyList(),
    @SerialName("series_30d") val series30d: List<DailyMetricPoint> = emptyList(),
    @SerialName("series_90d") val series90d: List<DailyMetricPoint> = emptyList(),
    @SerialName("sport_mix") val sportMix: List<SportMixSlice> = emptyList(),
    val workouts: List<WorkoutSession> = emptyList(),
    @SerialName("tabata_presets") val tabataPresets: List<TabataPreset> = emptyList(),
)

// ============================================================================
// Step 3: Live Sensor Telemetry, Doctors, Injury Dispatch & Workout Gear Store
// ============================================================================

@Serializable
data class LiveTelemetryAnalysis(
    @SerialName("g_force") val gForce: Double = 1.0,
    @SerialName("smoothed_hr") val smoothedHr: Int = 72,
    @SerialName("hr_zone") val hrZone: String = "Z1",
    @SerialName("cadence_spm") val cadenceSpm: Int = 0,
    @SerialName("strain_score") val strainScore: Int = 0,
    @SerialName("calories_kcal") val caloriesKcal: Int = 0,
    @SerialName("impact_detected") val impactDetected: Boolean = false,
    @SerialName("hr_alert") val hrAlert: Boolean = false,
    @SerialName("safety_message") val safetyMessage: String = "",
)

@Serializable
data class SensorPermissionsSnapshot(
    val granted: Boolean = false,
    val location: Boolean = false,
    val motion: Boolean = false,
    @SerialName("heart_rate") val heartRate: Boolean = false,
    val activity: Boolean = false,
) {
    val hasAnyPermission: Boolean
        get() = granted || location || motion || heartRate || activity
}

@Serializable
data class VitalSampleDto(
    @SerialName("timestamp_sec") val timestampSec: Int = 0,
    val hr: Int = 120,
    val spo2: Double = 98.0,
    @SerialName("g_force") val gForce: Double = 1.0,
    val cadence: Int = 0,
    @SerialName("speed_kmh") val speedKmh: Double = 0.0,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
)

@Serializable
data class TelemetrySessionDto(
    val id: Long = 0L,
    @SerialName("user_id") val userId: Long = 1L,
    @SerialName("client_local_id") val clientLocalId: String = "",
    @SerialName("workout_id") val workoutId: Long? = null,
    @SerialName("training_mode") val trainingMode: String = "endurance_gps",
    val sport: String = "دویدن",
    val title: String = "",
    @SerialName("started_at") val startedAt: String = "",
    @SerialName("ended_at") val endedAt: String = "",
    @SerialName("duration_sec") val durationSec: Int = 0,
    @SerialName("sensor_permissions") val sensorPermissions: SensorPermissionsSnapshot = SensorPermissionsSnapshot(),
    @SerialName("avg_hr") val avgHr: Int = 120,
    @SerialName("max_hr") val maxHr: Int = 140,
    @SerialName("est_spo2") val estSpo2: Double = 98.0,
    @SerialName("peak_g_force") val peakGForce: Double = 1.2,
    @SerialName("avg_cadence") val avgCadence: Int = 0,
    @SerialName("steps_count") val stepsCount: Int = 0,
    @SerialName("distance_km") val distanceKm: Double = 0.0,
    @SerialName("calories_kcal") val caloriesKcal: Int = 0,
    @SerialName("strain_score") val strainScore: Int = 0,
    @SerialName("anomaly_detected") val anomalyDetected: Boolean = false,
    @SerialName("anomaly_summary") val anomalySummary: String = "",
    @SerialName("vital_samples") val vitalSamples: List<VitalSampleDto> = emptyList(),
    @SerialName("summary_metrics") val summaryMetrics: JsonObject = JsonObject(emptyMap()),
    @SerialName("device_source") val deviceSource: String = "phone_sensors",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class SyncTelemetrySessionInput(
    @SerialName("client_local_id") val clientLocalId: String,
    @SerialName("workout_id") val workoutId: Long? = null,
    @SerialName("training_mode") val trainingMode: String,
    val sport: String,
    val title: String,
    @SerialName("started_at") val startedAt: String,
    @SerialName("ended_at") val endedAt: String,
    @SerialName("duration_sec") val durationSec: Int,
    @SerialName("sensor_permissions") val sensorPermissions: SensorPermissionsSnapshot,
    @SerialName("avg_hr") val avgHr: Int,
    @SerialName("max_hr") val maxHr: Int,
    @SerialName("est_spo2") val estSpo2: Double,
    @SerialName("peak_g_force") val peakGForce: Double,
    @SerialName("avg_cadence") val avgCadence: Int,
    @SerialName("steps_count") val stepsCount: Int,
    @SerialName("distance_km") val distanceKm: Double,
    @SerialName("calories_kcal") val caloriesKcal: Int,
    @SerialName("strain_score") val strainScore: Int,
    @SerialName("anomaly_detected") val anomalyDetected: Boolean = false,
    @SerialName("anomaly_summary") val anomalySummary: String = "",
    @SerialName("vital_samples") val vitalSamples: List<VitalSampleDto> = emptyList(),
    @SerialName("summary_metrics") val summaryMetrics: JsonObject = JsonObject(emptyMap()),
    @SerialName("device_source") val deviceSource: String = "phone_sensors",
    @SerialName("create_workout") val createWorkout: Boolean = false,
    val rpe: Int = 6,
    val notes: String = "",
)

@Serializable
data class SyncTelemetryRequest(
    val sessions: List<SyncTelemetrySessionInput>,
)

@Serializable
data class SyncTelemetryResponse(
    @SerialName("synced_count") val syncedCount: Int = 0,
    val sessions: List<TelemetrySessionDto> = emptyList(),
    val message: String = "",
)

@Serializable
data class TelemetryListResponse(
    val sessions: List<TelemetrySessionDto> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class DoctorProfile(
    @SerialName("user_id") val userId: Long = 0L,
    @SerialName("full_name") val fullName: String = "",
    val email: String = "",
    @SerialName("medical_council_code") val medicalCouncilCode: String = "",
    val specialty: String = "",
    @SerialName("clinic_name") val clinicName: String = "",
    val city: String = "",
    val bio: String = "",
    @SerialName("supported_sports") val supportedSports: List<String> = emptyList(),
    @SerialName("years_experience") val yearsExperience: Int = 5,
    @SerialName("consultation_fee_toman") val consultationFeeToman: Int = 450000,
    @SerialName("consultation_fee_label") val consultationFeeLabel: String = "",
    val rating: Double = 4.9,
    @SerialName("is_verified") val isVerified: Boolean = true,
    @SerialName("accepts_emergency") val acceptsEmergency: Boolean = true,
    @SerialName("avatar_url") val avatarUrl: String = "/images/avatar-user.jpg",
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class RegisterDoctorRequest(
    @SerialName("full_name") val fullName: String? = null,
    @SerialName("medical_council_code") val medicalCouncilCode: String,
    val specialty: String,
    @SerialName("clinic_name") val clinicName: String,
    val city: String,
    val bio: String,
    @SerialName("supported_sports") val supportedSports: List<String>,
    @SerialName("years_experience") val yearsExperience: Int,
    @SerialName("consultation_fee_toman") val consultationFeeToman: Int,
    @SerialName("accepts_emergency") val acceptsEmergency: Boolean? = true,
)

@Serializable
data class RegisterDoctorResponse(
    val user: User = User(),
    @SerialName("doctor_profile") val doctorProfile: DoctorProfile = DoctorProfile(),
    val message: String = "",
)

@Serializable
data class DoctorsListResponse(
    val doctors: List<DoctorProfile> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class WorkoutGearItemDto(
    val id: Long = 0L,
    val slug: String = "",
    val name: String = "",
    val brand: String = "",
    val category: String = "",
    val sport: String = "",
    @SerialName("training_modes") val trainingModes: List<String> = emptyList(),
    @SerialName("injury_tags") val injuryTags: List<String> = emptyList(),
    @SerialName("price_toman") val priceToman: Int = 0,
    @SerialName("original_price_toman") val originalPriceToman: Int = 0,
    @SerialName("price_label") val priceLabel: String = "",
    val rating: Double = 4.8,
    @SerialName("stock_count") val stockCount: Int = 10,
    @SerialName("badge_label") val badgeLabel: String = "",
    @SerialName("why_needed") val whyNeeded: String = "",
    val features: List<String> = emptyList(),
    @SerialName("image_url") val imageUrl: String = "/images/activity-wellness.jpg",
)

@Serializable
data class GearListResponse(
    val items: List<WorkoutGearItemDto> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class GearOrderItemInput(
    @SerialName("gear_id") val gearId: Long,
    val quantity: Int,
)

@Serializable
data class GearOrderItemDto(
    @SerialName("gear_id") val gearId: Long = 0L,
    val quantity: Int = 1,
    val name: String = "",
    @SerialName("unit_price_toman") val unitPriceToman: Int = 0,
    @SerialName("subtotal_toman") val subtotalToman: Int = 0,
    @SerialName("price_label") val priceLabel: String = "",
    @SerialName("image_url") val imageUrl: String = "",
)

@Serializable
data class CreateGearOrderRequest(
    @SerialName("training_mode") val trainingMode: String? = null,
    val city: String,
    @SerialName("shipping_address") val shippingAddress: String,
    val notes: String? = null,
    val items: List<GearOrderItemInput>,
)

@Serializable
data class GearOrderDto(
    val id: Long = 0L,
    @SerialName("user_id") val userId: Long = 1L,
    @SerialName("training_mode") val trainingMode: String = "",
    @SerialName("total_toman") val totalToman: Int = 0,
    @SerialName("total_label") val totalLabel: String = "",
    val city: String = "",
    @SerialName("shipping_address") val shippingAddress: String = "",
    val notes: String = "",
    val status: String = "confirmed",
    val items: List<GearOrderItemDto> = emptyList(),
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CreateGearOrderResponse(
    val order: GearOrderDto = GearOrderDto(),
    val message: String = "",
)

@Serializable
data class GearOrdersResponse(
    val orders: List<GearOrderDto> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class InjuryReportDto(
    val id: Long = 0L,
    @SerialName("athlete_user_id") val athleteUserId: Long = 1L,
    @SerialName("athlete_name") val athleteName: String = "",
    @SerialName("athlete_email") val athleteEmail: String = "",
    @SerialName("athlete_city") val athleteCity: String = "",
    @SerialName("doctor_user_id") val doctorUserId: Long = 0L,
    @SerialName("doctor_name") val doctorName: String = "",
    @SerialName("doctor_specialty") val doctorSpecialty: String = "",
    @SerialName("clinic_name") val clinicName: String = "",
    @SerialName("telemetry_session_id") val telemetrySessionId: Long? = null,
    @SerialName("client_local_id") val clientLocalId: String = "",
    @SerialName("training_mode") val trainingMode: String = "racket_court",
    val sport: String = "پدل",
    @SerialName("injured_area") val injuredArea: String = "",
    val severity: String = "moderate",
    @SerialName("pain_level") val painLevel: Int = 5,
    @SerialName("trigger_type") val triggerType: String = "manual",
    val description: String = "",
    @SerialName("peak_g_force") val peakGForce: Double = 1.0,
    @SerialName("hr_at_incident") val hrAtIncident: Int = 120,
    @SerialName("gps_lat") val gpsLat: Double = 0.0,
    @SerialName("gps_lng") val gpsLng: Double = 0.0,
    @SerialName("attached_telemetry") val attachedTelemetry: JsonObject = JsonObject(emptyMap()),
    @SerialName("attached_health_snapshot") val attachedHealthSnapshot: JsonObject = JsonObject(emptyMap()),
    val status: String = "pending_review",
    @SerialName("doctor_diagnosis") val doctorDiagnosis: String = "",
    @SerialName("doctor_rehab_plan") val doctorRehabPlan: String = "",
    @SerialName("rest_days") val restDays: Int = 0,
    @SerialName("safe_max_hr") val safeMaxHr: Int = 0,
    @SerialName("safe_max_g_force") val safeMaxGForce: Double = 0.0,
    @SerialName("recommended_gear_ids") val recommendedGearIds: List<Long> = emptyList(),
    @SerialName("recommended_gear") val recommendedGear: List<WorkoutGearItemDto> = emptyList(),
    @SerialName("responded_at") val respondedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CreateInjuryReportRequest(
    @SerialName("doctor_user_id") val doctorUserId: Long,
    @SerialName("telemetry_session_id") val telemetrySessionId: Long? = null,
    @SerialName("client_local_id") val clientLocalId: String? = null,
    @SerialName("training_mode") val trainingMode: String,
    val sport: String,
    @SerialName("injured_area") val injuredArea: String,
    val severity: String,
    @SerialName("pain_level") val painLevel: Int,
    @SerialName("trigger_type") val triggerType: String = "manual",
    val description: String,
    @SerialName("peak_g_force") val peakGForce: Double = 1.0,
    @SerialName("hr_at_incident") val hrAtIncident: Int = 120,
    @SerialName("gps_lat") val gpsLat: Double = 0.0,
    @SerialName("gps_lng") val gpsLng: Double = 0.0,
    @SerialName("attached_telemetry") val attachedTelemetry: JsonObject? = null,
    @SerialName("attached_health_snapshot") val attachedHealthSnapshot: JsonObject? = null,
)

@Serializable
data class CreateInjuryReportResponse(
    @SerialName("injury_report") val injuryReport: InjuryReportDto = InjuryReportDto(),
    @SerialName("recommended_gear") val recommendedGear: List<WorkoutGearItemDto> = emptyList(),
    val message: String = "",
)

@Serializable
data class InjuryListResponse(
    val injuries: List<InjuryReportDto> = emptyList(),
    val total: Int = 0,
)

@Serializable
data class DoctorCasesResponse(
    val cases: List<InjuryReportDto> = emptyList(),
    val total: Int = 0,
    @SerialName("is_doctor") val isDoctor: Boolean = false,
)

@Serializable
data class DoctorCaseRespondRequest(
    val status: String,
    @SerialName("doctor_diagnosis") val doctorDiagnosis: String,
    @SerialName("doctor_rehab_plan") val doctorRehabPlan: String,
    @SerialName("rest_days") val restDays: Int,
    @SerialName("safe_max_hr") val safeMaxHr: Int,
    @SerialName("safe_max_g_force") val safeMaxGForce: Double,
    @SerialName("recommended_gear_ids") val recommendedGearIds: List<Long> = emptyList(),
)

@Serializable
data class DoctorCaseRespondResponse(
    @SerialName("case") val doctorCase: InjuryReportDto = InjuryReportDto(),
    val message: String = "",
)

@Serializable
data class LocalTelemetrySessionRecord(
    @SerialName("client_local_id") val clientLocalId: String,
    @SerialName("synced_to_cloud") val syncedToCloud: Boolean = false,
    @SerialName("remote_id") val remoteId: Long? = null,
    val session: TelemetrySessionDto,
    val rpe: Int = 6,
    val notes: String = "",
)

@Serializable
data class LocalGearCartItem(
    val gear: WorkoutGearItemDto,
    val quantity: Int = 1,
)
