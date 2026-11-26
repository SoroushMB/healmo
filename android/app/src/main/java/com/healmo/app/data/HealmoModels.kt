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
    @SerialName("preferred_sports") val preferredSports: List<String>,
    @SerialName("favorite_sports") val favoriteSports: List<String>,
    val goal: String,
    @SerialName("preferred_time") val preferredTime: String,
    @SerialName("level_label") val levelLabel: String,
    @SerialName("skill_level") val skillLevel: String,
    @SerialName("weekly_frequency") val weeklyFrequency: Int = 3,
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
