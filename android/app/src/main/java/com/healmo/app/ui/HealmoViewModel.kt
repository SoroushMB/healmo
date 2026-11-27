package com.healmo.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.healmo.app.data.Activity
import com.healmo.app.data.AppNotification
import com.healmo.app.data.Badge
import com.healmo.app.data.Club
import com.healmo.app.data.CreateActivityRequest
import com.healmo.app.data.CreateBookingRequest
import com.healmo.app.data.CreateGearOrderRequest
import com.healmo.app.data.CreateInjuryReportRequest
import com.healmo.app.data.CreateTabataPresetRequest
import com.healmo.app.data.CreateWorkoutRequest
import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.DailyHealthLog
import com.healmo.app.data.DailyHealthRequest
import com.healmo.app.data.DoctorCaseRespondRequest
import com.healmo.app.data.DoctorProfile
import com.healmo.app.data.GearOrderDto
import com.healmo.app.data.GearOrderItemInput
import com.healmo.app.data.GpsTrackPoint
import com.healmo.app.data.HealmoApiClient
import com.healmo.app.data.HealmoApiException
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.HealmoLocalTelemetryVault
import com.healmo.app.data.HealthProfile
import com.healmo.app.data.HealthSnapshot
import com.healmo.app.data.HomeResponse
import com.healmo.app.data.InjuryReportDto
import com.healmo.app.data.LiveTelemetryAnalysis
import com.healmo.app.data.LocalGearCartItem
import com.healmo.app.data.LocalTelemetrySessionRecord
import com.healmo.app.data.PerformanceDashboardResponse
import com.healmo.app.data.ProfileResponse
import com.healmo.app.data.RegisterDoctorRequest
import com.healmo.app.data.SensorPermissionsSnapshot
import com.healmo.app.data.Standing
import com.healmo.app.data.SubmitSurveyRequest
import com.healmo.app.data.SyncTelemetryRequest
import com.healmo.app.data.SyncTelemetrySessionInput
import com.healmo.app.data.TabataPreset
import com.healmo.app.data.TelemetrySessionDto
import com.healmo.app.data.UpdateHealthProfileRequest
import com.healmo.app.data.UpdateProfileRequest
import com.healmo.app.data.User
import com.healmo.app.data.UserSurvey
import com.healmo.app.data.Venue
import com.healmo.app.data.VitalSampleDto
import com.healmo.app.data.WorkoutGearItemDto
import com.healmo.app.data.WorkoutSession
import com.healmo.app.rust.HealmoRustBridge
import com.healmo.app.sensors.HealmoSensorEngine
import com.healmo.app.sensors.LiveSensorReading
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.util.UUID
import kotlin.math.roundToInt

enum class AuthGateState {
    CHECKING,
    UNAUTHENTICATED,
    NEEDS_SURVEY,
    AUTHENTICATED,
}

enum class ExploreMode {
    VENUES,
    ACTIVITIES,
}

enum class NotifTab {
    ALL,
    UNREAD,
}

enum class ToastTone {
    SUCCESS,
    ERROR,
    INFO,
}

data class ToastBanner(
    val id: Long,
    val message: String,
    val tone: ToastTone,
)

data class HealmoUiState(
    val isDarkMode: Boolean = false,
    val isOffline: Boolean = false,
    val offlineBannerDismissed: Boolean = false,
    val authGate: AuthGateState = AuthGateState.CHECKING,
    val resurveyMode: Boolean = false,

    // Auth OTP flow
    val authEmail: String = "",
    val isOtpStep: Boolean = false,
    val otpDigits: List<String> = listOf("", "", "", ""),
    val otpCountdownSeconds: Int = 60,
    val requestingOtp: Boolean = false,
    val verifyingOtp: Boolean = false,
    val authError: String? = null,
    val devOtp: String? = null,
    val emailPreviewHtml: String? = null,
    val emailPreviewOpen: Boolean = false,

    // Survey flow
    val surveyStep: Int = 1,
    val surveyFullName: String = "",
    val surveyCity: String = HealmoConstants.CITY_OPTIONS.first(),
    val surveySports: List<String> = listOf("پدل"),
    val surveyGoal: String = HealmoConstants.SURVEY_GOAL_OPTIONS.first().id,
    val surveyTime: String = HealmoConstants.SURVEY_TIME_OPTIONS[1],
    val surveyLevel: String = HealmoConstants.SURVEY_LEVEL_OPTIONS[1],
    val surveyFrequency: Int = 3,
    val surveyAge: String = "",
    val surveyGender: String = "مرد",
    val surveyHeightCm: String = "",
    val surveyWeightKg: String = "",
    val surveyRestingHr: String = "",
    val surveyInjuries: String = "",
    val surveyRole: String = "athlete",
    val surveyDoctorCode: String = "",
    val surveyDoctorSpecialty: String = HealmoConstants.DOCTOR_SPECIALTY_OPTIONS.first(),
    val surveyDoctorClinic: String = "",
    val submittingSurvey: Boolean = false,
    val surveyError: String? = null,

    // Core User & App State
    val user: User? = null,
    val survey: UserSurvey? = null,
    val activeCity: String = HealmoConstants.CITY_OPTIONS.first(),
    val unreadCount: Int = 0,
    val cityPickerOpen: Boolean = false,
    val hostSheetOpen: Boolean = false,
    val hostSubmitting: Boolean = false,
    val hostError: String? = null,

    // Home
    val homeLoading: Boolean = false,
    val homeData: HomeResponse? = null,
    val customizedOffers: List<CustomizedOffer> = emptyList(),
    val offersLoading: Boolean = false,
    val joiningActivityId: Long? = null,

    // Explore
    val exploreMode: ExploreMode = ExploreMode.VENUES,
    val exploreQuery: String = "",
    val exploreSportFilter: String = "همه",
    val exploreCityFilter: String = "همه",
    val exploreSort: String = "distance",
    val exploreLoading: Boolean = false,
    val featuredVenues: List<Venue> = emptyList(),
    val venues: List<Venue> = emptyList(),
    val activities: List<Activity> = emptyList(),

    // Venue Booking Sheet
    val selectedVenue: Venue? = null,
    val bookingDate: String = HealmoConstants.BOOKING_DATE_OPTIONS.first().value,
    val bookedSlots: List<String> = emptyList(),
    val selectedSlot: String = "",
    val bookingNotes: String = "",
    val loadingVenueSlots: Boolean = false,
    val bookingSubmitting: Boolean = false,
    val bookingError: String? = null,
    val bookingConfirmedMsg: String? = null,

    // Notifications
    val notifTab: NotifTab = NotifTab.ALL,
    val notificationsLoading: Boolean = false,
    val notifications: List<AppNotification> = emptyList(),
    val markingAllRead: Boolean = false,

    // Profile & Badges
    val profileLoading: Boolean = false,
    val profileData: ProfileResponse? = null,
    val profileSaving: Boolean = false,
    val profileEditError: String? = null,
    val badgesSheetOpen: Boolean = false,
    val badgesLoading: Boolean = false,
    val allBadges: List<Badge> = emptyList(),
    val badgesEarnedCount: Int = 0,
    val badgesTotalCount: Int = 0,

    // Clubs & Standings
    val clubsQuery: String = "",
    val clubsSport: String = "همه",
    val clubsLoading: Boolean = false,
    val clubs: List<Club> = emptyList(),
    val togglingClubId: Long? = null,

    val standingsSport: String = "همه",
    val standingsLoading: Boolean = false,
    val standings: List<Standing> = emptyList(),

    // Performance, Health & Tabata Studio
    val performanceLoading: Boolean = false,
    val performanceRange: String = "7d",
    val performanceData: PerformanceDashboardResponse? = null,
    val healthProfile: HealthProfile = HealthProfile(),
    val dailyHealth: DailyHealthLog = DailyHealthLog(),
    val healthSnapshot: HealthSnapshot = HealmoRustBridge.computeHealthSnapshotModel(
        weightKg = 75.0,
        heightCm = 178.0,
        age = 27,
        gender = "مرد",
        restingHr = 56,
        sleepHours = 7.8,
        sleepQuality = 4,
        soreness = 2,
        stress = 2,
        steps = 7420,
        waterMl = 1750,
        waterGoalMl = 2500,
    ),
    val workouts: List<WorkoutSession> = emptyList(),
    val tabataPresets: List<TabataPreset> = emptyList(),
    val savingHealthProfile: Boolean = false,
    val savingDailyHealth: Boolean = false,
    val savingWorkout: Boolean = false,
    val savingTabataPreset: Boolean = false,
    val togglingKudosWorkoutId: Long? = null,

    // Step 3: Live Sensor Telemetry & Dual Local+Cloud Storage
    val sensorPermissions: SensorPermissionsSnapshot = SensorPermissionsSnapshot(),
    val selectedTrainingMode: String = "endurance_gps",
    val liveSensorReading: LiveSensorReading = LiveSensorReading(),
    val liveTelemetryAnalysis: LiveTelemetryAnalysis = LiveTelemetryAnalysis(),
    val isSensorSessionRunning: Boolean = false,
    val isSensorSessionPaused: Boolean = false,
    val liveSessionElapsedSec: Int = 0,
    val activeSafeMaxHr: Int = 0,
    val activeSafeMaxGForce: Double = 0.0,
    val localTelemetrySessions: List<LocalTelemetrySessionRecord> = emptyList(),
    val pendingTelemetrySyncCount: Int = 0,
    val syncingTelemetry: Boolean = false,
    val sosInjuryDialogOpen: Boolean = false,
    val performanceRequestedTabIndex: Int? = null,

    // Step 3: Doctors, Injury Dispatch & Workout Gear Store
    val careLoading: Boolean = false,
    val doctors: List<DoctorProfile> = emptyList(),
    val athleteInjuries: List<InjuryReportDto> = emptyList(),
    val doctorCases: List<InjuryReportDto> = emptyList(),
    val isDoctorAccount: Boolean = false,
    val registeringDoctor: Boolean = false,
    val submittingInjury: Boolean = false,
    val respondingCaseId: Long? = null,
    val gearCatalog: List<WorkoutGearItemDto> = emptyList(),
    val gearModeFilter: String = "همه",
    val gearInjuryFilter: String = "همه",
    val gearSearchQuery: String = "",
    val gearCart: List<LocalGearCartItem> = emptyList(),
    val gearOrders: List<GearOrderDto> = emptyList(),
    val checkingOutGear: Boolean = false,

    val toast: ToastBanner? = null,
)

class HealmoViewModel(application: Application) : AndroidViewModel(application) {
    private val api = HealmoApiClient(application.applicationContext)
    private val vault = HealmoLocalTelemetryVault(application.applicationContext)
    private val sensorEngine = HealmoSensorEngine(application.applicationContext)

    private val _uiState = MutableStateFlow(
        HealmoUiState(
            isDarkMode = api.savedDarkMode,
            authEmail = api.savedEmail,
        ),
    )
    val uiState: StateFlow<HealmoUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var toastJob: Job? = null
    private var sensorTickerJob: Job? = null
    private var lastSubmittedOtp: String = ""
    private var activeClientLocalId: String = ""
    private var activeSessionStartedIso: String = ""
    private val activeVitalSamples = mutableListOf<VitalSampleDto>()
    private var activeHrSum: Long = 0L
    private var activeHrSamples: Int = 0
    private var activeObservedMaxHr: Int = 0
    private var activeAnomalyTriggered: Boolean = false
    private var activeAnomalySummary: String = ""

    init {
        val savedPermissions = vault.getSensorPermissions()
        val runtimePermissions = sensorEngine.readCurrentRuntimePermissions()
        val effectivePermissions = if (runtimePermissions.hasAnyPermission) runtimePermissions else savedPermissions
        val savedSessions = vault.getTelemetrySessions()
        val savedCart = vault.getGearCart()
        val savedInjuries = vault.getInjuryReports()
        _uiState.update {
            it.copy(
                sensorPermissions = effectivePermissions,
                localTelemetrySessions = savedSessions,
                pendingTelemetrySyncCount = savedSessions.count { rec -> !rec.syncedToCloud },
                gearCart = savedCart,
                athleteInjuries = savedInjuries,
                liveSensorReading = sensorEngine.reading.value,
            )
        }
        viewModelScope.launch {
            api.isOffline.collect { offline ->
                _uiState.update { it.copy(isOffline = offline) }
            }
        }
        viewModelScope.launch {
            sensorEngine.reading.collect { reading ->
                _uiState.update { it.copy(liveSensorReading = reading) }
            }
        }
        checkSession()
    }

    fun checkSession() {
        viewModelScope.launch {
            if (api.authToken.isNullOrBlank()) {
                _uiState.update { it.copy(authGate = AuthGateState.UNAUTHENTICATED) }
                return@launch
            }
            _uiState.update { it.copy(authGate = AuthGateState.CHECKING) }
            try {
                val res = api.getMe()
                val me = res.data
                val gate = if (me.needsSurvey) AuthGateState.NEEDS_SURVEY else AuthGateState.AUTHENTICATED
                _uiState.update { state ->
                    state.copy(
                        authGate = gate,
                        user = me.user,
                        isDoctorAccount = me.user.role == "doctor",
                        survey = me.survey,
                        activeCity = me.user.city.ifBlank { state.activeCity },
                        unreadCount = me.unreadCount,
                        surveyFullName = me.user.fullName.takeIf { it.isNotBlank() && it != "کاربر هیلمو" && it != "عضو جدید هیلمو" } ?: "",
                        surveyCity = me.survey?.city?.ifBlank { me.user.city } ?: me.user.city.ifBlank { state.surveyCity },
                        surveySports = me.survey?.effectiveSports?.ifEmpty { me.user.preferredSports }?.ifEmpty { listOf("پدل") } ?: listOf("پدل"),
                        surveyGoal = me.survey?.goal?.ifBlank { state.surveyGoal } ?: state.surveyGoal,
                        surveyTime = me.survey?.preferredTime?.ifBlank { state.surveyTime } ?: state.surveyTime,
                        surveyLevel = me.survey?.effectiveLevel?.ifBlank { state.surveyLevel } ?: state.surveyLevel,
                    )
                }
                if (gate == AuthGateState.AUTHENTICATED) {
                    loadInitialAuthenticatedData()
                }
            } catch (_: Exception) {
                api.authToken = null
                _uiState.update {
                    it.copy(
                        authGate = AuthGateState.UNAUTHENTICATED,
                        user = null,
                        survey = null,
                    )
                }
            }
        }
    }

    private fun loadInitialAuthenticatedData() {
        loadHome()
        loadOffers()
        loadExplore()
        loadNotifications()
        loadProfile()
        loadPerformanceDashboard()
        loadCareAndGearData()
    }

    fun setDarkMode(dark: Boolean) {
        api.savedDarkMode = dark
        _uiState.update { it.copy(isDarkMode = dark) }
    }

    fun toggleDarkMode() {
        setDarkMode(!_uiState.value.isDarkMode)
    }

    fun dismissOfflineBanner() {
        _uiState.update { it.copy(offlineBannerDismissed = true) }
    }

    fun showToast(message: String, tone: ToastTone = ToastTone.SUCCESS) {
        val id = System.currentTimeMillis()
        _uiState.update { it.copy(toast = ToastBanner(id, message, tone)) }
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            delay(3600)
            _uiState.update { if (it.toast?.id == id) it.copy(toast = null) else it }
        }
    }

    // --- Auth & OTP ---
    fun onAuthEmailChanged(value: String) {
        _uiState.update { it.copy(authEmail = value, authError = null) }
    }

    fun requestOtp() {
        val cleanedEmail = _uiState.value.authEmail.trim().lowercase()
        if (!HealmoRustBridge.isEmailValid(cleanedEmail)) {
            _uiState.update { it.copy(authError = "لطفاً یک نشانی ایمیل معتبر وارد کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(requestingOtp = true, authError = null) }
            try {
                val res = api.requestOtp(cleanedEmail)
                val data = res.data
                lastSubmittedOtp = ""
                _uiState.update {
                    it.copy(
                        authEmail = cleanedEmail,
                        requestingOtp = false,
                        isOtpStep = true,
                        otpDigits = listOf("", "", "", ""),
                        otpCountdownSeconds = minOf(60, data.expiresInSeconds.takeIf { s -> s > 0 } ?: 60),
                        devOtp = data.effectiveDevOtp.takeIf { code -> code.isNotBlank() },
                        emailPreviewHtml = data.effectivePreviewHtml.takeIf { h -> h.isNotBlank() },
                    )
                }
                startOtpCountdown()
                showToast(data.message.ifBlank { "کد تایید به ایمیل شما ارسال شد." }, ToastTone.SUCCESS)
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(requestingOtp = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(requestingOtp = false, authError = "ارسال کد تایید انجام نشد. دوباره تلاش کنید.") }
            }
        }
    }

    private fun startOtpCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (_uiState.value.otpCountdownSeconds > 0 && _uiState.value.isOtpStep) {
                delay(1000)
                _uiState.update { state ->
                    state.copy(otpCountdownSeconds = (state.otpCountdownSeconds - 1).coerceAtLeast(0))
                }
            }
        }
    }

    fun backToEmailStep() {
        countdownJob?.cancel()
        lastSubmittedOtp = ""
        _uiState.update { it.copy(isOtpStep = false, authError = null, otpDigits = listOf("", "", "", "")) }
    }

    fun onOtpDigitInput(index: Int, rawValue: String): Int? {
        if (index !in 0..3) return null
        lastSubmittedOtp = ""
        val normalized = HealmoRustBridge.normalizeOtp(rawValue)
        if (normalized.isEmpty()) {
            _uiState.update { state ->
                val next = state.otpDigits.toMutableList()
                next[index] = ""
                state.copy(otpDigits = next, authError = null)
            }
            return null
        }

        val nextList = _uiState.value.otpDigits.toMutableList()
        var lastFilled = index
        if (normalized.length > 1) {
            val chars = normalized.take(4 - index)
            chars.forEachIndexed { offset, ch ->
                nextList[index + offset] = ch.toString()
                lastFilled = index + offset
            }
        } else {
            nextList[index] = normalized
            lastFilled = index
        }

        _uiState.update { it.copy(otpDigits = nextList, authError = null) }

        val joined = nextList.joinToString("")
        if (joined.length == 4 && nextList.all { it.length == 1 && it[0].isDigit() }) {
            verifyOtp(joined)
            return null
        }
        return if (lastFilled < 3) lastFilled + 1 else 3
    }

    fun onOtpBackspace(index: Int): Int? {
        if (index !in 0..3) return null
        lastSubmittedOtp = ""
        val current = _uiState.value.otpDigits
        return if (current[index].isNotEmpty()) {
            _uiState.update { state ->
                val next = state.otpDigits.toMutableList()
                next[index] = ""
                state.copy(otpDigits = next, authError = null)
            }
            index
        } else if (index > 0) {
            _uiState.update { state ->
                val next = state.otpDigits.toMutableList()
                next[index - 1] = ""
                state.copy(otpDigits = next, authError = null)
            }
            index - 1
        } else {
            null
        }
    }

    fun quickFillDevOtp() {
        val code = HealmoRustBridge.normalizeOtp(_uiState.value.devOtp ?: "")
        if (code.length != 4) return
        lastSubmittedOtp = ""
        _uiState.update {
            it.copy(
                otpDigits = code.map { ch -> ch.toString() },
                emailPreviewOpen = false,
                authError = null,
            )
        }
        verifyOtp(code)
    }

    fun setEmailPreviewOpen(open: Boolean) {
        _uiState.update { it.copy(emailPreviewOpen = open) }
    }

    fun verifyOtp(rawCode: String = _uiState.value.otpDigits.joinToString("")) {
        val clean = HealmoRustBridge.normalizeOtp(rawCode)
        if (clean.length != 4 || _uiState.value.verifyingOtp || lastSubmittedOtp == clean) return

        lastSubmittedOtp = clean
        viewModelScope.launch {
            _uiState.update { it.copy(verifyingOtp = true, authError = null) }
            try {
                val res = api.verifyOtp(_uiState.value.authEmail.trim().lowercase(), clean)
                val data = res.data
                countdownJob?.cancel()
                val nextGate = if (data.needsSurvey) AuthGateState.NEEDS_SURVEY else AuthGateState.AUTHENTICATED
                _uiState.update { state ->
                    state.copy(
                        verifyingOtp = false,
                        authGate = nextGate,
                        isOtpStep = false,
                        user = data.user,
                        isDoctorAccount = data.user.role == "doctor",
                        survey = data.survey,
                        activeCity = data.user.city.ifBlank { state.activeCity },
                        surveyStep = 1,
                        surveyFullName = data.user.fullName.takeIf { it.isNotBlank() && it != "کاربر هیلمو" && it != "عضو جدید هیلمو" } ?: "",
                        surveyCity = data.survey?.city?.ifBlank { data.user.city } ?: data.user.city.ifBlank { state.surveyCity },
                        surveySports = data.survey?.effectiveSports?.ifEmpty { data.user.preferredSports }?.ifEmpty { listOf("پدل") } ?: listOf("پدل"),
                        surveyGoal = data.survey?.goal?.ifBlank { state.surveyGoal } ?: state.surveyGoal,
                        surveyTime = data.survey?.preferredTime?.ifBlank { state.surveyTime } ?: state.surveyTime,
                        surveyLevel = data.survey?.effectiveLevel?.ifBlank { state.surveyLevel } ?: state.surveyLevel,
                    )
                }
                if (nextGate == AuthGateState.NEEDS_SURVEY) {
                    showToast("ورود تایید شد. پروفایل ورزشی خود را شخصی‌سازی کنید.", ToastTone.INFO)
                } else {
                    showToast(data.message.ifBlank { "خوش آمدید!" }, ToastTone.SUCCESS)
                    loadInitialAuthenticatedData()
                }
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(verifyingOtp = false, authError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(verifyingOtp = false, authError = "کد تایید معتبر نیست. دوباره بررسی کنید.") }
            }
        }
    }

    // --- Survey ---
    fun updateSurveyFullName(v: String) = _uiState.update { it.copy(surveyFullName = v, surveyError = null) }
    fun updateSurveyCity(v: String) = _uiState.update { it.copy(surveyCity = v, surveyError = null) }
    fun toggleSurveySport(sport: String) {
        _uiState.update { state ->
            val current = state.surveySports.toMutableList()
            if (current.contains(sport)) current.remove(sport) else current.add(sport)
            state.copy(surveySports = current, surveyError = null)
        }
    }
    fun updateSurveyGoal(v: String) = _uiState.update { it.copy(surveyGoal = v) }
    fun updateSurveyTime(v: String) = _uiState.update { it.copy(surveyTime = v) }
    fun updateSurveyLevel(v: String) = _uiState.update { it.copy(surveyLevel = v) }
    fun updateSurveyAge(v: String) = _uiState.update { it.copy(surveyAge = v) }
    fun updateSurveyGender(v: String) = _uiState.update { it.copy(surveyGender = v) }
    fun updateSurveyHeightCm(v: String) = _uiState.update { it.copy(surveyHeightCm = v) }
    fun updateSurveyWeightKg(v: String) = _uiState.update { it.copy(surveyWeightKg = v) }
    fun updateSurveyRestingHr(v: String) = _uiState.update { it.copy(surveyRestingHr = v) }
    fun updateSurveyInjuries(v: String) = _uiState.update { it.copy(surveyInjuries = v) }
    fun updateSurveyRole(role: String) = _uiState.update { it.copy(surveyRole = role, surveyError = null) }
    fun updateSurveyDoctorCode(v: String) = _uiState.update { it.copy(surveyDoctorCode = v, surveyError = null) }
    fun updateSurveyDoctorSpecialty(v: String) = _uiState.update { it.copy(surveyDoctorSpecialty = v, surveyError = null) }
    fun updateSurveyDoctorClinic(v: String) = _uiState.update { it.copy(surveyDoctorClinic = v, surveyError = null) }

    fun nextSurveyStep() {
        val state = _uiState.value
        when (state.surveyStep) {
            1 -> {
                if (state.surveyFullName.isBlank()) {
                    _uiState.update { it.copy(surveyError = "لطفاً نام و نام خانوادگی خود را وارد کنید.") }
                    return
                }
                if (state.surveyRole == "doctor") {
                    if (state.surveyDoctorCode.isBlank() || state.surveyDoctorSpecialty.isBlank() || state.surveyDoctorClinic.isBlank()) {
                        _uiState.update { it.copy(surveyError = "برای ثبت‌نام پزشک، کد نظام پزشکی، تخصص و نام کلینیک الزامی است.") }
                        return
                    }
                }
                _uiState.update { it.copy(surveyStep = 2, surveyError = null) }
            }
            2 -> {
                if (state.surveySports.isEmpty()) {
                    _uiState.update { it.copy(surveyError = "لطفاً حداقل یک رشته ورزشی مورد علاقه انتخاب کنید.") }
                    return
                }
                _uiState.update { it.copy(surveyStep = 3, surveyError = null) }
            }
            3 -> {
                _uiState.update { it.copy(surveyStep = 4, surveyError = null) }
            }
        }
    }

    fun prevSurveyStep() {
        _uiState.update { state ->
            state.copy(surveyStep = (state.surveyStep - 1).coerceAtLeast(1), surveyError = null)
        }
    }

    fun openResurveyFromProfile() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                resurveyMode = true,
                surveyStep = 1,
                surveyError = null,
                surveyFullName = state.user?.fullName?.takeIf { n -> n.isNotBlank() } ?: state.surveyFullName,
                surveyCity = state.user?.city?.ifBlank { state.surveyCity } ?: state.surveyCity,
                surveySports = state.survey?.effectiveSports?.ifEmpty { state.user?.preferredSports.orEmpty() }?.ifEmpty { state.surveySports } ?: state.surveySports,
            )
        }
    }

    fun closeResurvey() {
        _uiState.update { it.copy(resurveyMode = false, surveyError = null) }
    }

    fun submitSurvey() {
        val state = _uiState.value
        if (state.surveyFullName.isBlank()) {
            _uiState.update { it.copy(surveyStep = 1, surveyError = "نام و نام خانوادگی الزامی است.") }
            return
        }
        if (state.surveySports.isEmpty()) {
            _uiState.update { it.copy(surveyStep = 2, surveyError = "حداقل یک رشته ورزشی انتخاب کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(submittingSurvey = true, surveyError = null) }
            try {
                val parsedAge = parseIntOrNull(state.surveyAge)?.coerceIn(10, 100)
                val parsedHeight = parseDoubleOrNull(state.surveyHeightCm)?.coerceIn(100.0, 240.0)
                val parsedWeight = parseDoubleOrNull(state.surveyWeightKg)?.coerceIn(30.0, 250.0)
                val parsedRhr = parseIntOrNull(state.surveyRestingHr)?.coerceIn(35, 130)
                val isDoc = state.surveyRole == "doctor"
                val req = SubmitSurveyRequest(
                    fullName = state.surveyFullName.trim(),
                    city = state.surveyCity,
                    role = state.surveyRole,
                    medicalCouncilCode = if (isDoc) state.surveyDoctorCode.trim() else null,
                    specialty = if (isDoc) state.surveyDoctorSpecialty.trim() else null,
                    clinicName = if (isDoc) state.surveyDoctorClinic.trim() else null,
                    doctorBio = if (isDoc) "پزشک ورزشی عضو هیلمو در ${state.surveyCity}" else null,
                    supportedSports = if (isDoc) state.surveySports else null,
                    consultationFeeToman = if (isDoc) 480000 else null,
                    yearsExperience = if (isDoc) 8 else null,
                    acceptsEmergency = if (isDoc) true else null,
                    preferredSports = state.surveySports,
                    favoriteSports = state.surveySports,
                    goal = state.surveyGoal,
                    preferredTime = state.surveyTime,
                    levelLabel = state.surveyLevel,
                    skillLevel = state.surveyLevel,
                    weeklyFrequency = state.surveyFrequency,
                    age = parsedAge,
                    gender = state.surveyGender.takeIf { it.isNotBlank() },
                    heightCm = parsedHeight,
                    weightKg = parsedWeight,
                    restingHr = parsedRhr,
                    injuries = state.surveyInjuries.trim().takeIf { it.isNotEmpty() },
                )
                val res = api.submitSurvey(req)
                val data = res.data
                _uiState.update {
                    it.copy(
                        submittingSurvey = false,
                        authGate = AuthGateState.AUTHENTICATED,
                        resurveyMode = false,
                        user = data.user,
                        isDoctorAccount = data.user.role == "doctor",
                        survey = data.survey ?: it.survey,
                        activeCity = data.user.city.ifBlank { state.surveyCity },
                        customizedOffers = data.offers.ifEmpty { it.customizedOffers },
                    )
                }
                showToast(data.message.ifBlank { "پیشنهادهای اختصاصی شما آماده شد." }, ToastTone.SUCCESS)
                loadInitialAuthenticatedData()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(submittingSurvey = false, surveyError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(submittingSurvey = false, surveyError = "ذخیره نظرسنجی با خطا مواجه شد.") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            try {
                api.logout()
            } catch (_: Exception) {
            }
            countdownJob?.cancel()
            lastSubmittedOtp = ""
            _uiState.update {
                it.copy(
                    authGate = AuthGateState.UNAUTHENTICATED,
                    resurveyMode = false,
                    isOtpStep = false,
                    otpDigits = listOf("", "", "", ""),
                    devOtp = null,
                    emailPreviewHtml = null,
                    user = null,
                    survey = null,
                    homeData = null,
                    customizedOffers = emptyList(),
                    unreadCount = 0,
                )
            }
            showToast("از حساب کاربری خارج شدید.", ToastTone.INFO)
        }
    }

    // --- City Picker & Home ---
    fun setCityPickerOpen(open: Boolean) = _uiState.update { it.copy(cityPickerOpen = open) }

    fun selectCity(city: String) {
        _uiState.update { it.copy(activeCity = city, cityPickerOpen = false) }
        loadHome(cityOverride = city)
        showToast("موقعیت به «$city» تغییر یافت.", ToastTone.INFO)
    }

    fun loadHome(cityOverride: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(homeLoading = true) }
            try {
                val targetCity = (cityOverride ?: _uiState.value.activeCity).takeIf { it != "همه شهرها" }
                val res = api.getHome(targetCity)
                val home = res.data
                val state = _uiState.value
                val sports = state.survey?.effectiveSports?.ifEmpty { home.user.preferredSports } ?: home.user.preferredSports
                val prefTime = state.survey?.preferredTime ?: home.user.preferredTime
                val rankedOffers = if (home.offers.isNotEmpty()) {
                    HealmoRustBridge.rankOffers(sports, home.activeCity, prefTime, home.offers)
                } else {
                    state.customizedOffers
                }
                _uiState.update {
                    it.copy(
                        homeLoading = false,
                        homeData = home,
                        user = home.user,
                        unreadCount = home.unreadCount,
                        customizedOffers = rankedOffers,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(homeLoading = false) }
            }
        }
    }

    fun loadOffers() {
        viewModelScope.launch {
            _uiState.update { it.copy(offersLoading = true) }
            try {
                val state = _uiState.value
                val res = api.getOffers(
                    preferredSports = state.survey?.effectiveSports ?: state.user?.preferredSports.orEmpty(),
                    city = state.activeCity,
                    preferredTime = state.survey?.preferredTime ?: state.user?.preferredTime ?: "",
                )
                _uiState.update {
                    it.copy(
                        offersLoading = false,
                        customizedOffers = res.data.offers,
                        survey = res.data.survey ?: it.survey,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(offersLoading = false) }
            }
        }
    }

    fun toggleJoinActivity(activity: Activity) {
        if (_uiState.value.joiningActivityId == activity.id) return
        viewModelScope.launch {
            _uiState.update { it.copy(joiningActivityId = activity.id) }
            try {
                val res = api.toggleJoinActivity(activity.id)
                val data = res.data
                _uiState.update { state ->
                    val updatedHome = state.homeData?.let { h ->
                        h.copy(
                            featuredActivities = h.featuredActivities.map {
                                if (it.id == activity.id) data.activity else it
                            },
                        )
                    }
                    val updatedExplore = state.activities.map {
                        if (it.id == activity.id) data.activity else it
                    }
                    state.copy(
                        joiningActivityId = null,
                        homeData = updatedHome,
                        activities = updatedExplore,
                        unreadCount = state.unreadCount + 1,
                    )
                }
                showToast(data.message, if (data.joined) ToastTone.SUCCESS else ToastTone.INFO)
                loadProfile()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(joiningActivityId = null) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(joiningActivityId = null) }
                showToast("خطا در تغییر وضعیت عضویت.", ToastTone.ERROR)
            }
        }
    }

    // --- Host Activity Sheet ---
    fun setHostSheetOpen(open: Boolean) = _uiState.update { it.copy(hostSheetOpen = open, hostError = null) }

    fun createActivity(
        title: String,
        sport: String,
        dateLabel: String,
        timeLabel: String,
        venueName: String,
        city: String,
        priceToman: Int,
        maxParticipants: Int,
        levelLabel: String,
        description: String,
    ) {
        if (title.isBlank()) {
            _uiState.update { it.copy(hostError = "لطفاً عنوان رویداد را وارد کنید.") }
            return
        }
        if (venueName.isBlank()) {
            _uiState.update { it.copy(hostError = "نام مجموعه یا محل برگزاری الزامی است.") }
            return
        }
        if (maxParticipants !in 1..200) {
            _uiState.update { it.copy(hostError = "ظرفیت شرکت‌کنندگان باید بین ۱ تا ۲۰۰ نفر باشد.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(hostSubmitting = true, hostError = null) }
            try {
                val res = api.createActivity(
                    CreateActivityRequest(
                        title = title.trim(),
                        sport = sport,
                        dateLabel = dateLabel.trim(),
                        timeLabel = timeLabel.trim(),
                        venueName = venueName.trim(),
                        city = city,
                        priceToman = priceToman.coerceAtLeast(0),
                        maxParticipants = maxParticipants,
                        levelLabel = levelLabel,
                        description = description.trim(),
                    ),
                )
                _uiState.update {
                    it.copy(
                        hostSubmitting = false,
                        hostSheetOpen = false,
                        unreadCount = it.unreadCount + 1,
                    )
                }
                showToast(res.data.message.ifBlank { "فعالیت جدید با موفقیت ثبت شد." }, ToastTone.SUCCESS)
                loadHome()
                loadExplore()
                loadNotifications()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(hostSubmitting = false, hostError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(hostSubmitting = false, hostError = "ثبت فعالیت انجام نشد.") }
            }
        }
    }

    // --- Explore & Venue Booking ---
    fun openExploreWith(mode: ExploreMode? = null, query: String? = null) {
        _uiState.update {
            it.copy(
                exploreMode = mode ?: it.exploreMode,
                exploreQuery = query ?: it.exploreQuery,
            )
        }
        loadExplore()
    }

    fun setExploreMode(mode: ExploreMode) {
        _uiState.update { it.copy(exploreMode = mode) }
        loadExplore()
    }

    fun setExploreQuery(q: String) {
        _uiState.update { it.copy(exploreQuery = q) }
        loadExplore()
    }

    fun setExploreFilters(sport: String, city: String) {
        _uiState.update { it.copy(exploreSportFilter = sport, exploreCityFilter = city) }
        loadExplore()
    }

    fun setExploreSort(sort: String) {
        _uiState.update { it.copy(exploreSort = sort) }
        loadExplore()
    }

    fun loadExplore() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(exploreLoading = true) }
            val q = state.exploreQuery.trim().takeIf { it.isNotEmpty() }
            val sport = state.exploreSportFilter.takeIf { it != "همه" }
            val city = state.exploreCityFilter.takeIf { it != "همه" }
            try {
                if (state.exploreMode == ExploreMode.VENUES) {
                    val feat = api.getVenues(q = q, city = city, sport = sport, featured = "true")
                    val all = api.getVenues(q = q, city = city, sport = sport, sort = state.exploreSort)
                    _uiState.update {
                        it.copy(
                            exploreLoading = false,
                            featuredVenues = feat.data.venues,
                            venues = all.data.venues,
                        )
                    }
                } else {
                    val acts = api.getActivities(q = q, sport = sport, city = city)
                    _uiState.update {
                        it.copy(
                            exploreLoading = false,
                            activities = acts.data.activities,
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(exploreLoading = false) }
            }
        }
    }

    fun openVenueBooking(venue: Venue) {
        val defaultDate = HealmoConstants.BOOKING_DATE_OPTIONS.first().value
        _uiState.update {
            it.copy(
                selectedVenue = venue,
                bookingDate = defaultDate,
                bookedSlots = emptyList(),
                selectedSlot = "",
                bookingNotes = "",
                bookingError = null,
                bookingConfirmedMsg = null,
            )
        }
        fetchVenueSlots(venue.id, defaultDate)
    }

    fun openVenueById(venueId: Long) {
        val existing = _uiState.value.venues.firstOrNull { it.id == venueId }
            ?: _uiState.value.featuredVenues.firstOrNull { it.id == venueId }
        if (existing != null) {
            openVenueBooking(existing)
            return
        }
        viewModelScope.launch {
            try {
                val defaultDate = HealmoConstants.BOOKING_DATE_OPTIONS.first().value
                val res = api.getVenueById(venueId, defaultDate)
                _uiState.update {
                    it.copy(
                        selectedVenue = res.data.venue,
                        bookingDate = defaultDate,
                        bookedSlots = res.data.bookedSlots,
                        selectedSlot = "",
                        bookingNotes = "",
                        bookingError = null,
                        bookingConfirmedMsg = null,
                    )
                }
            } catch (_: Exception) {
            }
        }
    }

    fun closeVenueBooking() {
        _uiState.update { it.copy(selectedVenue = null, bookingError = null, bookingConfirmedMsg = null) }
    }

    fun selectBookingDate(date: String) {
        val venueId = _uiState.value.selectedVenue?.id ?: return
        _uiState.update { it.copy(bookingDate = date, bookingError = null) }
        fetchVenueSlots(venueId, date)
    }

    fun selectBookingSlot(slot: String) {
        _uiState.update { it.copy(selectedSlot = slot, bookingError = null) }
    }

    fun updateBookingNotes(notes: String) {
        _uiState.update { it.copy(bookingNotes = notes) }
    }

    private fun fetchVenueSlots(venueId: Long, date: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(loadingVenueSlots = true) }
            try {
                val res = api.getVenueById(venueId, date)
                val booked = (res.data.bookedSlots + res.data.userBookedSlots).distinct()
                _uiState.update { state ->
                    val validSelected = if (booked.contains(state.selectedSlot)) "" else state.selectedSlot
                    state.copy(
                        loadingVenueSlots = false,
                        selectedVenue = res.data.venue,
                        bookedSlots = booked,
                        selectedSlot = validSelected,
                    )
                }
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(loadingVenueSlots = false, bookingError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(loadingVenueSlots = false) }
            }
        }
    }

    fun submitBooking() {
        val state = _uiState.value
        val venue = state.selectedVenue ?: return
        if (state.selectedSlot.isBlank()) {
            _uiState.update { it.copy(bookingError = "لطفاً یکی از بازه‌های زمانی آزاد را انتخاب کنید.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(bookingSubmitting = true, bookingError = null) }
            try {
                val res = api.createBooking(
                    CreateBookingRequest(
                        venueId = venue.id,
                        slotLabel = state.selectedSlot,
                        bookingDate = state.bookingDate,
                        notes = state.bookingNotes.trim(),
                    ),
                )
                val booking = res.data.booking
                val confirm = "نوبت ${HealmoRustBridge.toPersian(booking.slotLabel)} برای تاریخ ${HealmoRustBridge.toPersian(booking.bookingDate)} با موفقیت رزرو شد."
                _uiState.update {
                    it.copy(
                        bookingSubmitting = false,
                        bookedSlots = (it.bookedSlots + state.selectedSlot).distinct(),
                        selectedSlot = "",
                        bookingNotes = "",
                        bookingConfirmedMsg = confirm,
                        unreadCount = it.unreadCount + 1,
                    )
                }
                showToast(res.data.message.ifBlank { "رزرو با موفقیت ثبت شد." }, ToastTone.SUCCESS)
                loadNotifications()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(bookingSubmitting = false, bookingError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(bookingSubmitting = false, bookingError = "ثبت رزرو با خطا مواجه شد.") }
            }
        }
    }

    // --- Notifications ---
    fun setNotifTab(tab: NotifTab) {
        _uiState.update { it.copy(notifTab = tab) }
        loadNotifications()
    }

    fun loadNotifications() {
        viewModelScope.launch {
            _uiState.update { it.copy(notificationsLoading = true) }
            try {
                val unreadOnly = _uiState.value.notifTab == NotifTab.UNREAD
                val res = api.getNotifications(unreadOnly)
                _uiState.update {
                    it.copy(
                        notificationsLoading = false,
                        notifications = res.data.notifications,
                        unreadCount = res.data.unreadCount,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(notificationsLoading = false) }
            }
        }
    }

    fun markNotificationRead(notif: AppNotification) {
        if (notif.isRead) return
        viewModelScope.launch {
            try {
                val res = api.markNotificationRead(notif.id)
                _uiState.update { state ->
                    val list = if (state.notifTab == NotifTab.UNREAD) {
                        state.notifications.filterNot { it.id == notif.id }
                    } else {
                        state.notifications.map { if (it.id == notif.id) res.data.notification else it }
                    }
                    state.copy(notifications = list, unreadCount = res.data.unreadCount)
                }
            } catch (e: HealmoApiException) {
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
            }
        }
    }

    fun markAllNotificationsRead() {
        if (_uiState.value.unreadCount == 0) return
        viewModelScope.launch {
            _uiState.update { it.copy(markingAllRead = true) }
            try {
                val res = api.markAllNotificationsRead()
                _uiState.update { state ->
                    val list = if (state.notifTab == NotifTab.UNREAD) {
                        emptyList()
                    } else {
                        state.notifications.map { it.copy(isRead = true) }
                    }
                    state.copy(
                        markingAllRead = false,
                        notifications = list,
                        unreadCount = res.data.unreadCount,
                    )
                }
                showToast(res.data.message.ifBlank { "همه اعلان‌ها خوانده شد." }, ToastTone.SUCCESS)
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(markingAllRead = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(markingAllRead = false) }
            }
        }
    }

    // --- Profile & Badges ---
    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(profileLoading = true) }
            try {
                val res = api.getProfile()
                _uiState.update {
                    it.copy(
                        profileLoading = false,
                        profileData = res.data,
                        user = res.data.user,
                        survey = res.data.survey ?: it.survey,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(profileLoading = false) }
            }
        }
    }

    fun updateProfile(fullName: String, city: String, bio: String, onSuccess: () -> Unit) {
        if (fullName.isBlank()) {
            _uiState.update { it.copy(profileEditError = "نام کامل نمی‌تواند خالی باشد.") }
            return
        }
        if (city.isBlank()) {
            _uiState.update { it.copy(profileEditError = "انتخاب شهر الزامی است.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(profileSaving = true, profileEditError = null) }
            try {
                val res = api.updateProfile(
                    UpdateProfileRequest(
                        fullName = fullName.trim(),
                        city = city.trim(),
                        bio = bio.trim(),
                    ),
                )
                val updatedUser = res.data.user
                _uiState.update { state ->
                    state.copy(
                        profileSaving = false,
                        user = updatedUser,
                        activeCity = updatedUser.city,
                        profileData = state.profileData?.copy(user = updatedUser),
                    )
                }
                showToast(res.data.message.ifBlank { "پروفایل با موفقیت به‌روزرسانی شد." }, ToastTone.SUCCESS)
                onSuccess()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(profileSaving = false, profileEditError = e.message) }
            } catch (_: Exception) {
                _uiState.update { it.copy(profileSaving = false, profileEditError = "ذخیره تغییرات با خطا مواجه شد.") }
            }
        }
    }

    fun openBadgesSheet() {
        _uiState.update { it.copy(badgesSheetOpen = true, badgesLoading = true) }
        viewModelScope.launch {
            try {
                val res = api.getBadges()
                _uiState.update {
                    it.copy(
                        badgesLoading = false,
                        allBadges = res.data.badges,
                        badgesEarnedCount = res.data.earnedCount,
                        badgesTotalCount = res.data.total,
                    )
                }
            } catch (_: Exception) {
                val fallbackBadges = _uiState.value.profileData?.badges.orEmpty()
                _uiState.update {
                    it.copy(
                        badgesLoading = false,
                        allBadges = fallbackBadges,
                        badgesEarnedCount = fallbackBadges.count { b -> b.earned },
                        badgesTotalCount = fallbackBadges.size,
                    )
                }
            }
        }
    }

    fun closeBadgesSheet() {
        _uiState.update { it.copy(badgesSheetOpen = false) }
    }

    // --- Clubs & Standings ---
    fun setClubsFilter(query: String? = null, sport: String? = null) {
        _uiState.update {
            it.copy(
                clubsQuery = query ?: it.clubsQuery,
                clubsSport = sport ?: it.clubsSport,
            )
        }
        loadClubs()
    }

    fun loadClubs() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(clubsLoading = true) }
            try {
                val res = api.getClubs(
                    q = state.clubsQuery.trim().takeIf { it.isNotEmpty() },
                    sport = state.clubsSport.takeIf { it != "همه" },
                )
                _uiState.update { it.copy(clubsLoading = false, clubs = res.data.clubs) }
            } catch (_: Exception) {
                _uiState.update { it.copy(clubsLoading = false) }
            }
        }
    }

    fun toggleJoinClub(club: Club) {
        if (_uiState.value.togglingClubId == club.id) return
        viewModelScope.launch {
            _uiState.update { it.copy(togglingClubId = club.id) }
            try {
                val res = api.toggleJoinClub(club.id)
                _uiState.update { state ->
                    state.copy(
                        togglingClubId = null,
                        clubs = state.clubs.map { if (it.id == club.id) res.data.club else it },
                    )
                }
                showToast(res.data.message, if (res.data.joined) ToastTone.SUCCESS else ToastTone.INFO)
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(togglingClubId = null) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(togglingClubId = null) }
                showToast("خطا در تغییر عضویت باشگاه.", ToastTone.ERROR)
            }
        }
    }

    fun setStandingsSport(sport: String) {
        _uiState.update { it.copy(standingsSport = sport) }
        loadStandings()
    }

    fun loadStandings() {
        viewModelScope.launch {
            _uiState.update { it.copy(standingsLoading = true) }
            try {
                val sport = _uiState.value.standingsSport.takeIf { it != "همه" }
                val res = api.getStandings(sport)
                _uiState.update { it.copy(standingsLoading = false, standings = res.data.standings) }
            } catch (_: Exception) {
                _uiState.update { it.copy(standingsLoading = false) }
            }
        }
    }

    // --- Performance, Sports Science, Health & Tabata ---
    fun loadPerformanceDashboard(range: String = _uiState.value.performanceRange) {
        viewModelScope.launch {
            _uiState.update { it.copy(performanceLoading = true, performanceRange = range) }
            try {
                val res = api.getPerformanceDashboard(range)
                val data = res.data
                val snap = data.healthSnapshot ?: computeLocalSnapshot(data.profile, data.dailyHealth)
                _uiState.update {
                    it.copy(
                        performanceLoading = false,
                        performanceData = data.copy(healthSnapshot = snap),
                        healthProfile = data.profile,
                        dailyHealth = data.dailyHealth,
                        healthSnapshot = snap,
                        workouts = data.workouts,
                        tabataPresets = data.tabataPresets,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(performanceLoading = false) }
            }
        }
    }

    fun setPerformanceRange(range: String) {
        if (_uiState.value.performanceRange == range && _uiState.value.performanceData != null) return
        loadPerformanceDashboard(range)
    }

    fun updateHealthProfile(
        age: Int,
        gender: String,
        heightCm: Double,
        weightKg: Double,
        restingHr: Int,
        injuries: String,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(savingHealthProfile = true) }
            try {
                val res = api.updateHealthProfile(
                    UpdateHealthProfileRequest(
                        age = age.coerceIn(10, 100),
                        gender = gender.ifBlank { "مرد" },
                        heightCm = heightCm.coerceIn(100.0, 240.0),
                        weightKg = weightKg.coerceIn(30.0, 250.0),
                        restingHr = restingHr.coerceIn(35, 130),
                        injuries = injuries.trim(),
                        waterGoalMl = _uiState.value.healthProfile.waterGoalMl,
                        stepsGoal = _uiState.value.healthProfile.stepsGoal,
                    ),
                )
                val snap = res.data.snapshot ?: computeLocalSnapshot(res.data.profile, _uiState.value.dailyHealth)
                _uiState.update {
                    it.copy(
                        savingHealthProfile = false,
                        healthProfile = res.data.profile,
                        healthSnapshot = snap,
                        performanceData = it.performanceData?.copy(profile = res.data.profile, healthSnapshot = snap),
                    )
                }
                showToast(res.data.message.ifBlank { "پروفایل بدنی ذخیره شد." }, ToastTone.SUCCESS)
                loadPerformanceDashboard()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(savingHealthProfile = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(savingHealthProfile = false) }
                showToast("خطا در ذخیره پروفایل بدنی.", ToastTone.ERROR)
            }
        }
    }

    fun submitDailyHealth(
        sleepHours: Double,
        sleepQuality: Int,
        waterMl: Int,
        steps: Int,
        mood: String,
        soreness: Int,
        stress: Int,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(savingDailyHealth = true) }
            try {
                val res = api.submitDailyHealth(
                    DailyHealthRequest(
                        sleepHours = sleepHours.coerceIn(0.0, 16.0),
                        sleepQuality = sleepQuality.coerceIn(1, 5),
                        waterMl = waterMl.coerceAtLeast(0),
                        steps = steps.coerceAtLeast(0),
                        mood = mood.ifBlank { "متعادل" },
                        soreness = soreness.coerceIn(1, 5),
                        stress = stress.coerceIn(1, 5),
                    ),
                )
                val snap = res.data.snapshot ?: computeLocalSnapshot(_uiState.value.healthProfile, res.data.dailyHealth)
                _uiState.update {
                    it.copy(
                        savingDailyHealth = false,
                        dailyHealth = res.data.dailyHealth,
                        healthSnapshot = snap,
                        performanceData = it.performanceData?.copy(dailyHealth = res.data.dailyHealth, healthSnapshot = snap),
                    )
                }
                showToast(res.data.message.ifBlank { "چک‌اپ امروز ثبت شد." }, ToastTone.SUCCESS)
                loadPerformanceDashboard()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(savingDailyHealth = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(savingDailyHealth = false) }
                showToast("ثبت وضعیت روزانه با خطا مواجه شد.", ToastTone.ERROR)
            }
        }
    }

    fun createWorkout(
        title: String,
        sport: String,
        durationSec: Int,
        distanceKm: Double,
        rpe: Int,
        avgHr: Int = 148,
        elevationGainM: Int = 0,
        notes: String = "",
        routePoints: List<GpsTrackPoint> = emptyList(),
        onSuccess: (() -> Unit)? = null,
    ) {
        val dur = durationSec.coerceAtLeast(10)
        val profile = _uiState.value.healthProfile
        val est = HealmoRustBridge.estimateWorkoutLoadModel(
            sport = sport,
            durationSec = dur,
            weightKg = profile.weightKg,
            rpe = rpe,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(savingWorkout = true) }
            try {
                val res = api.createWorkout(
                    CreateWorkoutRequest(
                        title = title.trim().ifBlank { "تمرین $sport" },
                        sport = sport,
                        durationSec = dur,
                        distanceKm = distanceKm,
                        caloriesKcal = est.caloriesKcal,
                        trimpScore = est.trimpScore,
                        rpe = rpe.coerceIn(1, 10),
                        avgHr = avgHr,
                        elevationGainM = elevationGainM,
                        cityArea = _uiState.value.activeCity,
                        notes = notes.trim(),
                        routePoints = routePoints,
                    ),
                )
                _uiState.update { state ->
                    state.copy(
                        savingWorkout = false,
                        workouts = listOf(res.data.workout) + state.workouts,
                        unreadCount = state.unreadCount + 1,
                    )
                }
                showToast(res.data.message.ifBlank { "تمرین با موفقیت ثبت شد." }, ToastTone.SUCCESS)
                loadPerformanceDashboard()
                onSuccess?.invoke()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(savingWorkout = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(savingWorkout = false) }
                showToast("ثبت تمرین انجام نشد.", ToastTone.ERROR)
            }
        }
    }

    fun toggleWorkoutKudos(workoutId: Long) {
        if (_uiState.value.togglingKudosWorkoutId == workoutId) return
        viewModelScope.launch {
            _uiState.update { it.copy(togglingKudosWorkoutId = workoutId) }
            try {
                val res = api.toggleWorkoutKudos(workoutId)
                _uiState.update { state ->
                    state.copy(
                        togglingKudosWorkoutId = null,
                        workouts = state.workouts.map { w ->
                            if (w.id == workoutId) {
                                res.data.workout ?: w.copy(
                                    hasKudos = res.data.hasKudos,
                                    kudosCount = res.data.kudosCount,
                                )
                            } else {
                                w
                            }
                        },
                    )
                }
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(togglingKudosWorkoutId = null) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(togglingKudosWorkoutId = null) }
            }
        }
    }

    fun createTabataPreset(
        name: String,
        workSec: Int,
        restSec: Int,
        rounds: Int,
        sets: Int,
        setRestSec: Int,
        sport: String = "تاباتا",
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(savingTabataPreset = true) }
            try {
                val res = api.createTabataPreset(
                    CreateTabataPresetRequest(
                        name = name.trim().ifBlank { "پریست سفارشی" },
                        workSec = workSec,
                        restSec = restSec,
                        rounds = rounds,
                        sets = sets,
                        setRestSec = setRestSec,
                        sport = sport,
                    ),
                )
                _uiState.update { state ->
                    state.copy(
                        savingTabataPreset = false,
                        tabataPresets = listOf(res.data.preset) + state.tabataPresets,
                    )
                }
                showToast(res.data.message.ifBlank { "پریست تاباتا ذخیره شد." }, ToastTone.SUCCESS)
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(savingTabataPreset = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(savingTabataPreset = false) }
                showToast("ذخیره پریست انجام نشد.", ToastTone.ERROR)
            }
        }
    }

    private fun computeLocalSnapshot(profile: HealthProfile, daily: DailyHealthLog): HealthSnapshot {
        return HealmoRustBridge.computeHealthSnapshotModel(
            weightKg = profile.weightKg,
            heightCm = profile.heightCm,
            age = profile.age,
            gender = profile.gender,
            restingHr = profile.restingHr,
            sleepHours = daily.sleepHours,
            sleepQuality = daily.sleepQuality,
            soreness = daily.soreness,
            stress = daily.stress,
            steps = daily.steps,
            waterMl = daily.waterMl,
            waterGoalMl = profile.waterGoalMl,
        )
    }

    private fun parseIntOrNull(raw: String): Int? {
        val ascii = toAsciiDigits(raw).trim()
        return ascii.toIntOrNull()
    }

    private fun parseDoubleOrNull(raw: String): Double? {
        val ascii = toAsciiDigits(raw).replace('٫', '.').replace('/', '.').trim()
        return ascii.toDoubleOrNull()
    }

    private fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '\u06F0'..'\u06F9' -> sb.append(('0'.code + (ch.code - 0x06F0)).toChar())
                in '\u0660'..'\u0669' -> sb.append(('0'.code + (ch.code - 0x0660)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    // =========================================================================
    // Step 3: Sensor-Gated Live Health Tracking & Dual Local+Cloud Vault
    // =========================================================================

    fun refreshSensorPermissions(explicitSnapshot: SensorPermissionsSnapshot? = null) {
        val runtime = explicitSnapshot ?: sensorEngine.readCurrentRuntimePermissions()
        vault.saveSensorPermissions(runtime)
        _uiState.update { it.copy(sensorPermissions = runtime) }
    }

    fun updatePermissionsFromSystemResult(grants: Map<String, Boolean>) {
        val runtime = sensorEngine.readCurrentRuntimePermissions()
        val hasLoc = runtime.location ||
            (grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
            (grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true)
        val hasAct = runtime.activity ||
            (grants[android.Manifest.permission.ACTIVITY_RECOGNITION] == true)
        val hasHr = runtime.heartRate ||
            (grants[android.Manifest.permission.BODY_SENSORS] == true)
        val snap = SensorPermissionsSnapshot(
            granted = hasLoc || hasAct || hasHr,
            location = hasLoc,
            motion = hasAct || hasLoc || hasHr,
            heartRate = hasHr,
            activity = hasAct,
        )
        vault.saveSensorPermissions(snap)
        _uiState.update { it.copy(sensorPermissions = snap) }
        if (snap.hasAnyPermission) {
            showToast("دسترسی سنسورهای گوشی فعال شد.", ToastTone.SUCCESS)
        } else {
            showToast("برای شروع پایش زنده، دسترسی حداقل یک سنسور الزامی است.", ToastTone.INFO)
        }
    }

    fun selectTrainingMode(modeId: String) {
        val mode = HealmoConstants.TRAINING_MODES.firstOrNull { it.id == modeId } ?: return
        val activePrescription = _uiState.value.athleteInjuries.firstOrNull {
            it.status == "in_rehab" || it.status == "urgent_visit"
        }
        val safeHr = if (mode.id == "rehab_physio") {
            (activePrescription?.safeMaxHr ?: 0).takeIf { it > 0 } ?: 135
        } else {
            0
        }
        val safeG = if (mode.id == "rehab_physio") {
            (activePrescription?.safeMaxGForce ?: 0.0).takeIf { it > 0.5 } ?: 1.8
        } else {
            0.0
        }
        _uiState.update {
            it.copy(
                selectedTrainingMode = mode.id,
                activeSafeMaxHr = safeHr,
                activeSafeMaxGForce = safeG,
            )
        }
        recomputeLiveAnalysis()
    }

    fun startRehabModeFromPrescription(injury: InjuryReportDto) {
        val safeHr = injury.safeMaxHr.takeIf { it > 0 } ?: 135
        val safeG = injury.safeMaxGForce.takeIf { it > 0.5 } ?: 1.8
        _uiState.update {
            it.copy(
                selectedTrainingMode = "rehab_physio",
                activeSafeMaxHr = safeHr,
                activeSafeMaxGForce = safeG,
                performanceRequestedTabIndex = 0,
            )
        }
        recomputeLiveAnalysis()
        showToast(
            "حالت بازتوانی ایمن فعال شد (سقف ضربان ${HealmoRustBridge.toPersian(safeHr)} • شتاب ${HealmoRustBridge.toPersianDecimal(safeG, 1)}G)",
            ToastTone.INFO,
        )
    }

    fun consumePerformanceRequestedTab() {
        _uiState.update { it.copy(performanceRequestedTabIndex = null) }
    }

    fun startLiveSensorSession() {
        val state = _uiState.value
        val perms = state.sensorPermissions
        if (!perms.hasAnyPermission) {
            showToast("ابتدا دسترسی سنسورهای گوشی را تایید کنید.", ToastTone.ERROR)
            return
        }
        if (state.isSensorSessionRunning && !state.isSensorSessionPaused) return

        if (!state.isSensorSessionRunning) {
            val started = sensorEngine.startStreaming(perms, state.healthProfile.restingHr)
            if (!started) {
                showToast("دسترسی سنسور برای شروع ثبت زنده فعال نیست.", ToastTone.ERROR)
                return
            }
            activeClientLocalId = "hlm-tel-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}"
            activeSessionStartedIso = Instant.now().toString()
            activeVitalSamples.clear()
            activeHrSum = 0L
            activeHrSamples = 0
            activeObservedMaxHr = 0
            activeAnomalyTriggered = false
            activeAnomalySummary = ""
            _uiState.update {
                it.copy(
                    isSensorSessionRunning = true,
                    isSensorSessionPaused = false,
                    liveSessionElapsedSec = 0,
                )
            }
        } else {
            _uiState.update { it.copy(isSensorSessionPaused = false) }
        }

        startSensorTicker()
    }

    fun pauseOrResumeLiveSensorSession() {
        val state = _uiState.value
        if (!state.isSensorSessionRunning) return
        val nextPaused = !state.isSensorSessionPaused
        _uiState.update { it.copy(isSensorSessionPaused = nextPaused) }
        if (nextPaused) {
            sensorTickerJob?.cancel()
        } else {
            startSensorTicker()
        }
    }

    private fun startSensorTicker() {
        sensorTickerJob?.cancel()
        sensorTickerJob = viewModelScope.launch {
            while (_uiState.value.isSensorSessionRunning && !_uiState.value.isSensorSessionPaused) {
                delay(1000)
                val curState = _uiState.value
                val nextSec = curState.liveSessionElapsedSec + 1
                sensorEngine.tickAdaptiveTelemetry(curState.selectedTrainingMode, nextSec)
                val reading = sensorEngine.reading.value
                val analysis = analyzeReadingWithRust(
                    modeId = curState.selectedTrainingMode,
                    reading = reading,
                    elapsedSec = nextSec,
                    safeMaxHr = curState.activeSafeMaxHr,
                    safeMaxG = curState.activeSafeMaxGForce,
                )

                activeHrSum += analysis.smoothedHr.toLong()
                activeHrSamples += 1
                activeObservedMaxHr = maxOf(activeObservedMaxHr, analysis.smoothedHr)

                if (analysis.impactDetected || analysis.hrAlert) {
                    activeAnomalyTriggered = true
                    activeAnomalySummary = analysis.safetyMessage
                }

                if (nextSec == 1 || nextSec % 3 == 0) {
                    activeVitalSamples.add(
                        VitalSampleDto(
                            timestampSec = nextSec,
                            hr = analysis.smoothedHr,
                            spo2 = reading.estSpo2,
                            gForce = analysis.gForce,
                            cadence = analysis.cadenceSpm,
                            speedKmh = reading.speedKmh,
                            lat = reading.lat,
                            lng = reading.lng,
                        ),
                    )
                }

                _uiState.update {
                    it.copy(
                        liveSessionElapsedSec = nextSec,
                        liveSensorReading = reading,
                        liveTelemetryAnalysis = analysis,
                    )
                }

                if (nextSec % 15 == 0) {
                    persistLocalCheckpoint(nextSec, reading, analysis)
                }
            }
        }
    }

    fun simulateSensorImpactSpike() {
        val state = _uiState.value
        if (!state.sensorPermissions.hasAnyPermission) {
            showToast("ابتدا دسترسی سنسورهای گوشی را فعال کنید.", ToastTone.ERROR)
            return
        }
        if (!state.isSensorSessionRunning) {
            startLiveSensorSession()
        }
        val ok = sensorEngine.simulateImpactSpike(state.sensorPermissions)
        if (ok) {
            val reading = sensorEngine.reading.value
            val analysis = analyzeReadingWithRust(
                modeId = _uiState.value.selectedTrainingMode,
                reading = reading,
                elapsedSec = _uiState.value.liveSessionElapsedSec.coerceAtLeast(1),
                safeMaxHr = _uiState.value.activeSafeMaxHr,
                safeMaxG = _uiState.value.activeSafeMaxGForce,
            )
            activeAnomalyTriggered = true
            activeAnomalySummary = analysis.safetyMessage
            _uiState.update {
                it.copy(
                    liveSensorReading = reading,
                    liveTelemetryAnalysis = analysis,
                )
            }
            showToast("ضربه ناگهانی ثبت شد! می‌توانید گزارش فوری به پزشک بفرستید.", ToastTone.ERROR)
        }
    }

    fun openSosInjuryDialog() {
        _uiState.update { it.copy(sosInjuryDialogOpen = true) }
    }

    fun dismissSosInjuryDialog() {
        _uiState.update { it.copy(sosInjuryDialogOpen = false) }
    }

    fun stopAndSaveLiveSensorSession(
        createWorkout: Boolean = true,
        rpe: Int = 6,
        notes: String = "",
    ) {
        val state = _uiState.value
        if (!state.isSensorSessionRunning && state.liveSessionElapsedSec == 0) return

        sensorTickerJob?.cancel()
        sensorEngine.stopStreaming()

        val reading = state.liveSensorReading
        val duration = state.liveSessionElapsedSec.coerceAtLeast(10)
        val analysis = analyzeReadingWithRust(
            modeId = state.selectedTrainingMode,
            reading = reading,
            elapsedSec = duration,
            safeMaxHr = state.activeSafeMaxHr,
            safeMaxG = state.activeSafeMaxGForce,
        )
        val clientId = activeClientLocalId.ifBlank {
            "hlm-tel-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}"
        }
        val modeSpec = HealmoConstants.TRAINING_MODES.firstOrNull { it.id == state.selectedTrainingMode }
        val avgHr = if (activeHrSamples > 0) (activeHrSum / activeHrSamples).toInt() else analysis.smoothedHr
        val maxHr = maxOf(activeObservedMaxHr, analysis.smoothedHr)

        val dto = TelemetrySessionDto(
            id = 0L,
            userId = state.user?.id ?: 1L,
            clientLocalId = clientId,
            trainingMode = state.selectedTrainingMode,
            sport = modeSpec?.defaultSport ?: "دویدن",
            title = "جلسه ${modeSpec?.title ?: "تمرین زنده"}",
            startedAt = activeSessionStartedIso.ifBlank { Instant.now().minusSeconds(duration.toLong()).toString() },
            endedAt = Instant.now().toString(),
            durationSec = duration,
            sensorPermissions = state.sensorPermissions,
            avgHr = avgHr,
            maxHr = maxHr,
            estSpo2 = reading.estSpo2,
            peakGForce = (reading.peakGForce * 100.0).roundToInt() / 100.0,
            avgCadence = analysis.cadenceSpm,
            stepsCount = reading.sessionSteps,
            distanceKm = (reading.distanceKm * 100.0).roundToInt() / 100.0,
            caloriesKcal = analysis.caloriesKcal.coerceAtLeast(1),
            strainScore = analysis.strainScore,
            anomalyDetected = activeAnomalyTriggered || analysis.impactDetected || analysis.hrAlert,
            anomalySummary = activeAnomalySummary.ifBlank {
                if (analysis.impactDetected || analysis.hrAlert) analysis.safetyMessage else ""
            },
            vitalSamples = activeVitalSamples.toList(),
            summaryMetrics = buildJsonObject {
                put("hr_zone_peak", analysis.hrZone)
                put("device_source", reading.deviceSource)
                put("local_vault", true)
            },
            deviceSource = reading.deviceSource,
        )

        // 1. Save locally on phone FIRST (offline-safe)
        val localRecord = LocalTelemetrySessionRecord(
            clientLocalId = clientId,
            syncedToCloud = false,
            remoteId = null,
            session = dto,
            rpe = rpe.coerceIn(1, 10),
            notes = notes.ifBlank { "ثبت‌شده با سنسورهای گوشی در حالت ${modeSpec?.title ?: state.selectedTrainingMode}" },
        )
        val updatedLocal = vault.saveTelemetrySession(localRecord)
        _uiState.update {
            it.copy(
                isSensorSessionRunning = false,
                isSensorSessionPaused = false,
                liveSessionElapsedSec = 0,
                localTelemetrySessions = updatedLocal,
                pendingTelemetrySyncCount = updatedLocal.count { rec -> !rec.syncedToCloud },
            )
        }
        sensorEngine.resetSessionCounters()

        // 2. Immediately attempt cloud sync to Go backend
        viewModelScope.launch {
            syncLocalRecordsToCloud(listOf(localRecord), createWorkout = createWorkout, announce = true)
        }
    }

    fun flushPendingTelemetrySync() {
        val pending = vault.getPendingTelemetrySessions()
        if (pending.isEmpty()) {
            showToast("همه جلسات محلی با سرور ابری همگام هستند.", ToastTone.INFO)
            return
        }
        viewModelScope.launch {
            syncLocalRecordsToCloud(pending, createWorkout = false, announce = true)
        }
    }

    private suspend fun syncLocalRecordsToCloud(
        records: List<LocalTelemetrySessionRecord>,
        createWorkout: Boolean,
        announce: Boolean,
    ) {
        if (records.isEmpty()) return
        _uiState.update { it.copy(syncingTelemetry = true) }
        try {
            val inputs = records.map { rec ->
                val s = rec.session
                SyncTelemetrySessionInput(
                    clientLocalId = rec.clientLocalId,
                    workoutId = s.workoutId,
                    trainingMode = s.trainingMode,
                    sport = s.sport,
                    title = s.title,
                    startedAt = s.startedAt,
                    endedAt = s.endedAt,
                    durationSec = s.durationSec,
                    sensorPermissions = s.sensorPermissions,
                    avgHr = s.avgHr,
                    maxHr = s.maxHr,
                    estSpo2 = s.estSpo2,
                    peakGForce = s.peakGForce,
                    avgCadence = s.avgCadence,
                    stepsCount = s.stepsCount,
                    distanceKm = s.distanceKm,
                    caloriesKcal = s.caloriesKcal,
                    strainScore = s.strainScore,
                    anomalyDetected = s.anomalyDetected,
                    anomalySummary = s.anomalySummary,
                    vitalSamples = s.vitalSamples,
                    summaryMetrics = s.summaryMetrics,
                    deviceSource = s.deviceSource,
                    createWorkout = createWorkout,
                    rpe = rec.rpe,
                    notes = rec.notes,
                )
            }
            val res = api.syncTelemetrySessions(SyncTelemetryRequest(sessions = inputs))
            val updatedLocal = vault.markTelemetrySynced(res.data.sessions)
            _uiState.update {
                it.copy(
                    syncingTelemetry = false,
                    localTelemetrySessions = updatedLocal,
                    pendingTelemetrySyncCount = updatedLocal.count { rec -> !rec.syncedToCloud },
                )
            }
            if (announce) {
                val msg = if (res.isOffline) {
                    "جلسه در حافظه گوشی ذخیره شد (در صف همگام‌سازی ابری)."
                } else {
                    res.data.message.ifBlank { "جلسه در گوشی و سرور ابری با موفقیت ذخیره شد." }
                }
                showToast(msg, ToastTone.SUCCESS)
            }
            if (!res.isOffline) {
                loadPerformanceDashboard()
            }
        } catch (e: HealmoApiException) {
            _uiState.update { it.copy(syncingTelemetry = false) }
            if (announce) showToast(e.message, ToastTone.ERROR)
        } catch (_: Exception) {
            _uiState.update { it.copy(syncingTelemetry = false) }
            if (announce) showToast("ذخیره در گوشی انجام شد؛ همگام‌سازی ابری در تلاش بعدی انجام می‌شود.", ToastTone.INFO)
        }
    }

    private fun persistLocalCheckpoint(
        elapsedSec: Int,
        reading: LiveSensorReading,
        analysis: LiveTelemetryAnalysis,
    ) {
        val state = _uiState.value
        val clientId = activeClientLocalId.ifBlank { return }
        val modeSpec = HealmoConstants.TRAINING_MODES.firstOrNull { it.id == state.selectedTrainingMode }
        val avgHr = if (activeHrSamples > 0) (activeHrSum / activeHrSamples).toInt() else analysis.smoothedHr
        val dto = TelemetrySessionDto(
            id = 0L,
            userId = state.user?.id ?: 1L,
            clientLocalId = clientId,
            trainingMode = state.selectedTrainingMode,
            sport = modeSpec?.defaultSport ?: "دویدن",
            title = "جلسه زنده ${modeSpec?.title ?: ""}",
            startedAt = activeSessionStartedIso,
            endedAt = Instant.now().toString(),
            durationSec = elapsedSec,
            sensorPermissions = state.sensorPermissions,
            avgHr = avgHr,
            maxHr = maxOf(activeObservedMaxHr, analysis.smoothedHr),
            estSpo2 = reading.estSpo2,
            peakGForce = (reading.peakGForce * 100.0).roundToInt() / 100.0,
            avgCadence = analysis.cadenceSpm,
            stepsCount = reading.sessionSteps,
            distanceKm = (reading.distanceKm * 100.0).roundToInt() / 100.0,
            caloriesKcal = analysis.caloriesKcal,
            strainScore = analysis.strainScore,
            anomalyDetected = activeAnomalyTriggered,
            anomalySummary = activeAnomalySummary,
            vitalSamples = activeVitalSamples.toList(),
            summaryMetrics = buildJsonObject {
                put("checkpoint_sec", elapsedSec)
                put("hr_zone", analysis.hrZone)
            },
            deviceSource = reading.deviceSource,
        )
        val updated = vault.saveTelemetrySession(
            LocalTelemetrySessionRecord(
                clientLocalId = clientId,
                syncedToCloud = false,
                session = dto,
            ),
        )
        _uiState.update {
            it.copy(
                localTelemetrySessions = updated,
                pendingTelemetrySyncCount = updated.count { rec -> !rec.syncedToCloud },
            )
        }
    }

    private fun recomputeLiveAnalysis() {
        val state = _uiState.value
        val analysis = analyzeReadingWithRust(
            modeId = state.selectedTrainingMode,
            reading = state.liveSensorReading,
            elapsedSec = state.liveSessionElapsedSec,
            safeMaxHr = state.activeSafeMaxHr,
            safeMaxG = state.activeSafeMaxGForce,
        )
        _uiState.update { it.copy(liveTelemetryAnalysis = analysis) }
    }

    private fun analyzeReadingWithRust(
        modeId: String,
        reading: LiveSensorReading,
        elapsedSec: Int,
        safeMaxHr: Int,
        safeMaxG: Double,
    ): LiveTelemetryAnalysis {
        val state = _uiState.value
        return HealmoRustBridge.analyzeLiveTelemetryModel(
            trainingMode = modeId,
            accelX = reading.accelX,
            accelY = reading.accelY,
            accelZ = reading.accelZ,
            gyroMag = reading.gyroMag,
            stepDelta = reading.sessionSteps,
            currentHr = reading.heartRate,
            restingHr = state.healthProfile.restingHr,
            maxHr = state.healthSnapshot.maxHr,
            safeMaxHr = safeMaxHr,
            safeMaxG = safeMaxG,
            elapsedSec = elapsedSec,
            weightKg = state.healthProfile.weightKg,
        )
    }

    // =========================================================================
    // Step 3: Care (Registered Doctors, Injury Dispatch) & Workout Gear Store
    // =========================================================================

    fun loadCareAndGearData() {
        viewModelScope.launch {
            _uiState.update { it.copy(careLoading = true) }
            try {
                val docsRes = api.getDoctors()
                val injRes = api.getAthleteInjuries()
                val casesRes = api.getDoctorCases()
                val gearRes = api.getWorkoutGear(
                    trainingMode = _uiState.value.gearModeFilter.takeIf { it != "همه" },
                    injuryTag = _uiState.value.gearInjuryFilter.takeIf { it != "همه" },
                    q = _uiState.value.gearSearchQuery.trim().takeIf { it.isNotEmpty() },
                )
                val ordersRes = api.getGearOrders()
                val telRes = api.getTelemetrySessions()

                val mergedInjuries = vault.mergeRemoteInjuries(injRes.data.injuries)
                val mergedTelemetry = vault.mergeRemoteTelemetrySessions(telRes.data.sessions)
                val activeRehab = mergedInjuries.firstOrNull {
                    it.status == "in_rehab" || it.status == "urgent_visit"
                }

                _uiState.update { state ->
                    val currentMode = state.selectedTrainingMode
                    state.copy(
                        careLoading = false,
                        doctors = docsRes.data.doctors,
                        athleteInjuries = mergedInjuries,
                        doctorCases = casesRes.data.cases,
                        isDoctorAccount = casesRes.data.isDoctor || state.user?.role == "doctor",
                        gearCatalog = gearRes.data.items,
                        gearOrders = ordersRes.data.orders,
                        localTelemetrySessions = mergedTelemetry,
                        pendingTelemetrySyncCount = mergedTelemetry.count { rec -> !rec.syncedToCloud },
                        activeSafeMaxHr = if (currentMode == "rehab_physio" && activeRehab != null && activeRehab.safeMaxHr > 0) {
                            activeRehab.safeMaxHr
                        } else {
                            state.activeSafeMaxHr
                        },
                        activeSafeMaxGForce = if (currentMode == "rehab_physio" && activeRehab != null && activeRehab.safeMaxGForce > 0.5) {
                            activeRehab.safeMaxGForce
                        } else {
                            state.activeSafeMaxGForce
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(careLoading = false) }
            }
        }
    }

    fun registerAsDoctor(
        fullName: String,
        medicalCouncilCode: String,
        specialty: String,
        clinicName: String,
        city: String,
        bio: String,
        supportedSports: List<String>,
        yearsExperience: Int,
        consultationFeeToman: Int,
        acceptsEmergency: Boolean,
    ) {
        if (medicalCouncilCode.isBlank() || specialty.isBlank() || clinicName.isBlank()) {
            showToast("کد نظام پزشکی، تخصص و نام کلینیک الزامی است.", ToastTone.ERROR)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(registeringDoctor = true) }
            try {
                val res = api.registerDoctor(
                    RegisterDoctorRequest(
                        fullName = fullName.trim().takeIf { it.isNotEmpty() },
                        medicalCouncilCode = medicalCouncilCode.trim(),
                        specialty = specialty.trim(),
                        clinicName = clinicName.trim(),
                        city = city.trim(),
                        bio = bio.trim(),
                        supportedSports = supportedSports.ifEmpty { listOf("پدل", "دویدن") },
                        yearsExperience = yearsExperience.coerceAtLeast(1),
                        consultationFeeToman = consultationFeeToman.coerceAtLeast(0),
                        acceptsEmergency = acceptsEmergency,
                    ),
                )
                _uiState.update { state ->
                    state.copy(
                        registeringDoctor = false,
                        user = res.data.user,
                        isDoctorAccount = true,
                        doctors = listOf(res.data.doctorProfile) + state.doctors.filterNot { it.userId == res.data.doctorProfile.userId },
                    )
                }
                showToast(res.data.message.ifBlank { "پروفایل پزشک ورزشی فعال شد." }, ToastTone.SUCCESS)
                loadCareAndGearData()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(registeringDoctor = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(registeringDoctor = false) }
                showToast("ثبت‌نام پزشک با خطا مواجه شد.", ToastTone.ERROR)
            }
        }
    }

    fun submitInjuryReport(
        doctorUserId: Long,
        trainingMode: String,
        sport: String,
        injuredArea: String,
        severity: String,
        painLevel: Int,
        triggerType: String,
        description: String,
        peakGForceOverride: Double? = null,
        hrOverride: Int? = null,
        onSuccess: (() -> Unit)? = null,
    ) {
        if (doctorUserId <= 0L) {
            showToast("لطفاً یک پزشک متخصص انتخاب کنید.", ToastTone.ERROR)
            return
        }
        if (injuredArea.isBlank()) {
            showToast("ناحیه آسیب‌دیده را مشخص کنید.", ToastTone.ERROR)
            return
        }
        val state = _uiState.value
        val latestRecord = state.localTelemetrySessions.firstOrNull()
        val latestRemoteId = latestRecord?.remoteId ?: latestRecord?.session?.id?.takeIf { it > 0L }
        val reading = state.liveSensorReading
        val analysis = state.liveTelemetryAnalysis

        val peakG = peakGForceOverride ?: maxOf(reading.peakGForce, latestRecord?.session?.peakGForce ?: 1.0)
        val hrIncident = hrOverride ?: if (state.isSensorSessionRunning) analysis.smoothedHr else (latestRecord?.session?.maxHr ?: state.healthProfile.restingHr + 40)

        val telemetryObj = buildJsonObject {
            put("training_mode", trainingMode)
            put("peak_g_force", (peakG * 100.0).roundToInt() / 100.0)
            put("hr_at_incident", hrIncident)
            put("est_spo2", reading.estSpo2)
            put("strain_score", analysis.strainScore)
            put("elapsed_sec", state.liveSessionElapsedSec)
        }
        val healthObj = buildJsonObject {
            put("age", state.healthProfile.age)
            put("weight_kg", state.healthProfile.weightKg)
            put("resting_hr", state.healthProfile.restingHr)
            put("max_hr", state.healthSnapshot.maxHr)
            put("readiness_score", state.healthSnapshot.readinessScore)
        }

        viewModelScope.launch {
            _uiState.update { it.copy(submittingInjury = true) }
            try {
                val res = api.reportInjury(
                    CreateInjuryReportRequest(
                        doctorUserId = doctorUserId,
                        telemetrySessionId = latestRemoteId,
                        clientLocalId = "inj-${System.currentTimeMillis()}",
                        trainingMode = trainingMode,
                        sport = sport,
                        injuredArea = injuredArea.trim(),
                        severity = severity,
                        painLevel = painLevel.coerceIn(1, 10),
                        triggerType = triggerType,
                        description = description.trim().ifBlank { "درد یا فشار حین تمرین $sport" },
                        peakGForce = (peakG * 100.0).roundToInt() / 100.0,
                        hrAtIncident = hrIncident,
                        gpsLat = reading.lat,
                        gpsLng = reading.lng,
                        attachedTelemetry = telemetryObj,
                        attachedHealthSnapshot = healthObj,
                    ),
                )
                val updatedInjuries = vault.saveInjuryReport(res.data.injuryReport)
                _uiState.update {
                    it.copy(
                        submittingInjury = false,
                        athleteInjuries = updatedInjuries,
                        sosInjuryDialogOpen = false,
                        unreadCount = it.unreadCount + 1,
                    )
                }
                showToast(res.data.message.ifBlank { "گزارش آسیب برای پزشک ارسال شد." }, ToastTone.SUCCESS)
                loadCareAndGearData()
                onSuccess?.invoke()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(submittingInjury = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(submittingInjury = false) }
                showToast("ارسال گزارش آسیب انجام نشد.", ToastTone.ERROR)
            }
        }
    }

    fun respondToDoctorCase(
        caseId: Long,
        status: String,
        diagnosis: String,
        rehabPlan: String,
        restDays: Int,
        safeMaxHr: Int,
        safeMaxGForce: Double,
        recommendedGearIds: List<Long>,
        onSuccess: (() -> Unit)? = null,
    ) {
        if (diagnosis.isBlank() || rehabPlan.isBlank()) {
            showToast("تشخیص و برنامه بازتوانی الزامی است.", ToastTone.ERROR)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(respondingCaseId = caseId) }
            try {
                val res = api.respondToDoctorCase(
                    caseId = caseId,
                    req = DoctorCaseRespondRequest(
                        status = status,
                        doctorDiagnosis = diagnosis.trim(),
                        doctorRehabPlan = rehabPlan.trim(),
                        restDays = restDays.coerceIn(0, 365),
                        safeMaxHr = safeMaxHr.coerceIn(70, 220),
                        safeMaxGForce = safeMaxGForce.coerceIn(0.5, 10.0),
                        recommendedGearIds = recommendedGearIds,
                    ),
                )
                val updated = res.data.doctorCase
                _uiState.update { state ->
                    state.copy(
                        respondingCaseId = null,
                        doctorCases = state.doctorCases.map { if (it.id == caseId) updated else it },
                        athleteInjuries = state.athleteInjuries.map { if (it.id == caseId) updated else it },
                    )
                }
                showToast(res.data.message.ifBlank { "نسخه بازتوانی برای ورزشکار ارسال شد." }, ToastTone.SUCCESS)
                onSuccess?.invoke()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(respondingCaseId = null) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(respondingCaseId = null) }
                showToast("ثبت پاسخ پزشک با خطا مواجه شد.", ToastTone.ERROR)
            }
        }
    }

    fun setGearFilters(
        trainingMode: String? = null,
        injuryTag: String? = null,
        query: String? = null,
    ) {
        _uiState.update {
            it.copy(
                gearModeFilter = trainingMode ?: it.gearModeFilter,
                gearInjuryFilter = injuryTag ?: it.gearInjuryFilter,
                gearSearchQuery = query ?: it.gearSearchQuery,
            )
        }
        viewModelScope.launch {
            try {
                val s = _uiState.value
                val res = api.getWorkoutGear(
                    trainingMode = s.gearModeFilter.takeIf { it != "همه" },
                    injuryTag = s.gearInjuryFilter.takeIf { it != "همه" },
                    q = s.gearSearchQuery.trim().takeIf { it.isNotEmpty() },
                )
                _uiState.update { it.copy(gearCatalog = res.data.items) }
            } catch (_: Exception) {
            }
        }
    }

    fun addGearToCart(gear: WorkoutGearItemDto) {
        val current = _uiState.value.gearCart.toMutableList()
        val idx = current.indexOfFirst { it.gear.id == gear.id }
        if (idx >= 0) {
            current[idx] = current[idx].copy(quantity = (current[idx].quantity + 1).coerceAtMost(gear.stockCount.coerceAtLeast(1)))
        } else {
            current.add(LocalGearCartItem(gear = gear, quantity = 1))
        }
        vault.saveGearCart(current)
        _uiState.update { it.copy(gearCart = current) }
        showToast("«${gear.name}» به سبد تجهیزات اضافه شد.", ToastTone.SUCCESS)
    }

    fun addRecommendedGearListToCart(items: List<WorkoutGearItemDto>) {
        if (items.isEmpty()) return
        val current = _uiState.value.gearCart.toMutableList()
        for (gear in items) {
            val idx = current.indexOfFirst { it.gear.id == gear.id }
            if (idx < 0) {
                current.add(LocalGearCartItem(gear = gear, quantity = 1))
            }
        }
        vault.saveGearCart(current)
        _uiState.update { it.copy(gearCart = current) }
        showToast("${HealmoRustBridge.toPersian(items.size)} تجهیز تجویزی به سبد خرید اضافه شد.", ToastTone.SUCCESS)
    }

    fun updateCartItemQuantity(gearId: Long, delta: Int) {
        val current = _uiState.value.gearCart.toMutableList()
        val idx = current.indexOfFirst { it.gear.id == gearId }
        if (idx < 0) return
        val nextQty = current[idx].quantity + delta
        if (nextQty <= 0) {
            current.removeAt(idx)
        } else {
            val maxStock = current[idx].gear.stockCount.coerceAtLeast(1)
            current[idx] = current[idx].copy(quantity = nextQty.coerceAtMost(maxStock))
        }
        vault.saveGearCart(current)
        _uiState.update { it.copy(gearCart = current) }
    }

    fun checkoutGearOrder(
        city: String,
        shippingAddress: String,
        notes: String = "",
        onSuccess: (() -> Unit)? = null,
    ) {
        val cart = _uiState.value.gearCart
        if (cart.isEmpty()) {
            showToast("سبد خرید تجهیزات خالی است.", ToastTone.ERROR)
            return
        }
        if (shippingAddress.isBlank()) {
            showToast("نشانی ارسال سفارش را وارد کنید.", ToastTone.ERROR)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(checkingOutGear = true) }
            try {
                val res = api.createGearOrder(
                    CreateGearOrderRequest(
                        trainingMode = _uiState.value.selectedTrainingMode,
                        city = city.trim().ifBlank { _uiState.value.activeCity },
                        shippingAddress = shippingAddress.trim(),
                        notes = notes.trim().takeIf { it.isNotEmpty() },
                        items = cart.map { GearOrderItemInput(gearId = it.gear.id, quantity = it.quantity) },
                    ),
                )
                vault.saveGearCart(emptyList())
                _uiState.update { state ->
                    state.copy(
                        checkingOutGear = false,
                        gearCart = emptyList(),
                        gearOrders = listOf(res.data.order) + state.gearOrders,
                        unreadCount = state.unreadCount + 1,
                    )
                }
                showToast(res.data.message.ifBlank { "سفارش تجهیزات با موفقیت ثبت شد." }, ToastTone.SUCCESS)
                onSuccess?.invoke()
            } catch (e: HealmoApiException) {
                _uiState.update { it.copy(checkingOutGear = false) }
                showToast(e.message, ToastTone.ERROR)
            } catch (_: Exception) {
                _uiState.update { it.copy(checkingOutGear = false) }
                showToast("ثبت سفارش تجهیزات با خطا مواجه شد.", ToastTone.ERROR)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        sensorTickerJob?.cancel()
        sensorEngine.stopStreaming()
    }
}
