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
import com.healmo.app.data.CustomizedOffer
import com.healmo.app.data.HealmoApiClient
import com.healmo.app.data.HealmoApiException
import com.healmo.app.data.HealmoConstants
import com.healmo.app.data.HomeResponse
import com.healmo.app.data.ProfileResponse
import com.healmo.app.data.Standing
import com.healmo.app.data.SubmitSurveyRequest
import com.healmo.app.data.UpdateProfileRequest
import com.healmo.app.data.User
import com.healmo.app.data.UserSurvey
import com.healmo.app.data.Venue
import com.healmo.app.rust.HealmoRustBridge
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    val toast: ToastBanner? = null,
)

class HealmoViewModel(application: Application) : AndroidViewModel(application) {
    private val api = HealmoApiClient(application.applicationContext)

    private val _uiState = MutableStateFlow(
        HealmoUiState(
            isDarkMode = api.savedDarkMode,
            authEmail = api.savedEmail,
        ),
    )
    val uiState: StateFlow<HealmoUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var toastJob: Job? = null
    private var lastSubmittedOtp: String = ""

    init {
        viewModelScope.launch {
            api.isOffline.collect { offline ->
                _uiState.update { it.copy(isOffline = offline) }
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

    fun nextSurveyStep() {
        val state = _uiState.value
        when (state.surveyStep) {
            1 -> {
                if (state.surveyFullName.isBlank()) {
                    _uiState.update { it.copy(surveyError = "لطفاً نام و نام خانوادگی خود را وارد کنید.") }
                    return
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
                val req = SubmitSurveyRequest(
                    fullName = state.surveyFullName.trim(),
                    city = state.surveyCity,
                    preferredSports = state.surveySports,
                    favoriteSports = state.surveySports,
                    goal = state.surveyGoal,
                    preferredTime = state.surveyTime,
                    levelLabel = state.surveyLevel,
                    skillLevel = state.surveyLevel,
                    weeklyFrequency = state.surveyFrequency,
                )
                val res = api.submitSurvey(req)
                val data = res.data
                _uiState.update {
                    it.copy(
                        submittingSurvey = false,
                        authGate = AuthGateState.AUTHENTICATED,
                        resurveyMode = false,
                        user = data.user,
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
}
