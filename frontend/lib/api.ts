import { calculateKarvonenZones } from "./biometrics";
import { fallbackApi } from "./fallback-data";
import { toPersianDigits } from "./persian";
import type {
  ActivitiesResponse,
  ActivitySeriesPoint,
  AuthMeResponse,
  BadgesResponse,
  ClubsResponse,
  ConsistencyDay,
  CreateActivityRequest,
  CreateActivityResponse,
  CreateBookingRequest,
  CreateBookingResponse,
  CreateGearOrderRequest,
  CreateGearOrderResponse,
  CreateInjuryReportRequest,
  CreateInjuryReportResponse,
  CreateTabataPresetRequest,
  CreateTabataPresetResponse,
  CreateWorkoutRequest,
  CreateWorkoutResponse,
  DailyHealthLog,
  DoctorCaseRespondRequest,
  DoctorCaseRespondResponse,
  DoctorCasesResponse,
  DoctorsListResponse,
  GearListResponse,
  GearOrdersResponse,
  HealthProfile,
  HeartRateZone,
  HomeResponse,
  InjuryListResponse,
  JoinActivityResponse,
  JoinClubResponse,
  LogDailyHealthRequest,
  LogDailyHealthResponse,
  LogoutResponse,
  MarkAllReadResponse,
  MarkNotificationReadResponse,
  NotificationsResponse,
  OffersResponse,
  PerformanceDashboardResponse,
  PerformanceRange,
  ProfileResponse,
  RegisterDoctorRequest,
  RegisterDoctorResponse,
  RequestOtpRequest,
  RequestOtpResponse,
  RoutePoint,
  SportBreakdownItem,
  StandingsResponse,
  SubmitSurveyRequest,
  SubmitSurveyResponse,
  SyncTelemetryRequest,
  SyncTelemetryResponse,
  TabataPreset,
  TelemetryListResponse,
  ToggleKudosResponse,
  UpdateHealthProfileRequest,
  UpdateHealthProfileResponse,
  UpdateProfileRequest,
  UpdateProfileResponse,
  VenueDetailResponse,
  VenuesResponse,
  VerifyOtpRequest,
  VerifyOtpResponse,
  Workout,
  WorkoutDetailResponse,
  WorkoutsResponse,
} from "./types";

const AUTH_TOKEN_STORAGE_KEY = "healmo_auth_token";

export function getAuthToken(): string | null {
  if (typeof window === "undefined") return null;
  try {
    return window.localStorage.getItem(AUTH_TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function setAuthToken(token: string | null | undefined): void {
  if (typeof window === "undefined") return;
  try {
    if (token && token.trim()) {
      window.localStorage.setItem(AUTH_TOKEN_STORAGE_KEY, token.trim());
    } else {
      window.localStorage.removeItem(AUTH_TOKEN_STORAGE_KEY);
    }
  } catch {
    // Ignore storage access errors
  }
}

export function clearAuthToken(): void {
  setAuthToken(null);
}

export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

type OfflineListener = (offline: boolean) => void;
const listeners = new Set<OfflineListener>();
let offlineState = false;

export function subscribeOfflineState(listener: OfflineListener): () => void {
  listeners.add(listener);
  listener(offlineState);
  return () => {
    listeners.delete(listener);
  };
}

function setOfflineState(next: boolean) {
  if (offlineState !== next) {
    offlineState = next;
    listeners.forEach((fn) => fn(next));
  }
}

function buildQuery(params?: Record<string, string | undefined>): string {
  if (!params) return "";
  const sp = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) {
    if (v !== undefined && v.trim() !== "") {
      sp.set(k, v.trim());
    }
  }
  const qs = sp.toString();
  return qs ? `?${qs}` : "";
}

function runFallback<T>(fallbackFn: () => T): { data: T; offline: boolean } {
  setOfflineState(true);
  try {
    return { data: fallbackFn(), offline: true };
  } catch (fallbackErr) {
    if (fallbackErr instanceof ApiError) {
      throw fallbackErr;
    }
    const message =
      fallbackErr instanceof Error
        ? fallbackErr.message
        : "خطایی در پردازش درخواست رخ داد.";
    throw new ApiError(message, 400);
  }
}

async function requestWithFallback<T>(
  path: string,
  init: RequestInit | undefined,
  fallbackFn: () => T
): Promise<{ data: T; offline: boolean }> {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 4000);
  const token = getAuthToken();

  let res: Response;
  try {
    res = await fetch(path, {
      ...init,
      credentials: "include",
      cache: "no-store",
      signal: controller.signal,
      headers: {
        Accept: "application/json",
        ...(init?.body ? { "Content-Type": "application/json" } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
        ...(init?.headers || {}),
      },
    });
  } catch {
    clearTimeout(timeout);
    return runFallback(fallbackFn);
  }

  try {
    const contentType = res.headers.get("content-type") || "";
    const isJson = contentType.includes("application/json");

    if (res.ok && isJson) {
      const json = (await res.json()) as T;
      setOfflineState(false);
      return { data: json, offline: false };
    }

    if (isJson) {
      const errBody = (await res.json().catch(() => ({}))) as { error?: string };
      setOfflineState(false);
      throw new ApiError(
        errBody.error || "خطایی در پردازش درخواست رخ داد.",
        res.status
      );
    }

    // Non-JSON 5xx from Next.js proxy when Go server on :8080 is unreachable
    if (res.status >= 500) {
      return runFallback(fallbackFn);
    }

    throw new ApiError("پاسخ نامعتبر از سرور دریافت شد.", res.status);
  } catch (err) {
    if (err instanceof ApiError) {
      throw err;
    }
    return runFallback(fallbackFn);
  } finally {
    clearTimeout(timeout);
  }
}

export const healmoApi = {
  // Authentication & Onboarding Survey
  requestOtp(
    payload: RequestOtpRequest
  ): Promise<{ data: RequestOtpResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/auth/request-otp",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.requestOtp(payload)
    );
  },

  async verifyOtp(
    payload: VerifyOtpRequest
  ): Promise<{ data: VerifyOtpResponse; offline: boolean }> {
    const res = await requestWithFallback(
      "/api/auth/verify-otp",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.verifyOtp(payload)
    );
    const token = res.data.token || res.data.access_token;
    if (token) {
      setAuthToken(token);
    }
    return res;
  },

  getMe(): Promise<{ data: AuthMeResponse; offline: boolean }> {
    return requestWithFallback("/api/auth/me", undefined, () =>
      fallbackApi.getMe()
    );
  },

  async logout(): Promise<{ data: LogoutResponse; offline: boolean }> {
    try {
      return await requestWithFallback(
        "/api/auth/logout",
        { method: "POST" },
        () => fallbackApi.logout()
      );
    } finally {
      clearAuthToken();
    }
  },

  submitSurvey(
    payload: SubmitSurveyRequest
  ): Promise<{ data: SubmitSurveyResponse; offline: boolean }> {
    const bodyPayload: Record<string, unknown> = {
      ...payload,
      injuries:
        typeof payload.injuries === "string"
          ? payload.injuries
              .split(/[,،]+/)
              .map((s) => s.trim())
              .filter(Boolean)
          : payload.injuries,
    };
    return requestWithFallback(
      "/api/auth/survey",
      {
        method: "POST",
        body: JSON.stringify(bodyPayload),
      },
      () => fallbackApi.submitSurvey(payload)
    );
  },

  getOffers(): Promise<{ data: OffersResponse; offline: boolean }> {
    return requestWithFallback("/api/offers", undefined, () =>
      fallbackApi.getOffers()
    );
  },

  // Core App Endpoints
  getHome(city?: string): Promise<{ data: HomeResponse; offline: boolean }> {
    const qs = buildQuery({ city });
    return requestWithFallback(`/api/home${qs}`, undefined, () =>
      fallbackApi.getHome(city)
    );
  },

  getActivities(params?: {
    q?: string;
    sport?: string;
    city?: string;
  }): Promise<{ data: ActivitiesResponse; offline: boolean }> {
    const qs = buildQuery(params);
    return requestWithFallback(`/api/activities${qs}`, undefined, () =>
      fallbackApi.getActivities(params)
    );
  },

  createActivity(
    payload: CreateActivityRequest
  ): Promise<{ data: CreateActivityResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/activities",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.createActivity(payload)
    );
  },

  toggleJoinActivity(
    id: number
  ): Promise<{ data: JoinActivityResponse; offline: boolean }> {
    return requestWithFallback(
      `/api/activities/${id}/join`,
      { method: "POST" },
      () => fallbackApi.toggleJoinActivity(id)
    );
  },

  getVenues(params?: {
    q?: string;
    city?: string;
    sport?: string;
    featured?: string;
    sort?: string;
  }): Promise<{ data: VenuesResponse; offline: boolean }> {
    const qs = buildQuery(params);
    return requestWithFallback(`/api/venues${qs}`, undefined, () =>
      fallbackApi.getVenues(params)
    );
  },

  getVenueById(
    id: number,
    date?: string
  ): Promise<{ data: VenueDetailResponse; offline: boolean }> {
    const qs = buildQuery({ date });
    return requestWithFallback(`/api/venues/${id}${qs}`, undefined, () =>
      fallbackApi.getVenueById(id, date)
    );
  },

  createBooking(
    payload: CreateBookingRequest
  ): Promise<{ data: CreateBookingResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/bookings",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.createBooking(payload)
    );
  },

  getClubs(params?: {
    q?: string;
    sport?: string;
    city?: string;
  }): Promise<{ data: ClubsResponse; offline: boolean }> {
    const qs = buildQuery(params);
    return requestWithFallback(`/api/clubs${qs}`, undefined, () =>
      fallbackApi.getClubs(params)
    );
  },

  toggleJoinClub(
    id: number
  ): Promise<{ data: JoinClubResponse; offline: boolean }> {
    return requestWithFallback(
      `/api/clubs/${id}/join`,
      { method: "POST" },
      () => fallbackApi.toggleJoinClub(id)
    );
  },

  getStandings(
    sport?: string
  ): Promise<{ data: StandingsResponse; offline: boolean }> {
    const qs = buildQuery({ sport });
    return requestWithFallback(`/api/standings${qs}`, undefined, () =>
      fallbackApi.getStandings(sport)
    );
  },

  getNotifications(
    unreadOnly?: boolean
  ): Promise<{ data: NotificationsResponse; offline: boolean }> {
    const qs = unreadOnly ? "?unread_only=true" : "";
    return requestWithFallback(`/api/notifications${qs}`, undefined, () =>
      fallbackApi.getNotifications(unreadOnly)
    );
  },

  markNotificationRead(
    id: number
  ): Promise<{ data: MarkNotificationReadResponse; offline: boolean }> {
    return requestWithFallback(
      `/api/notifications/${id}/read`,
      { method: "PATCH" },
      () => fallbackApi.markNotificationRead(id)
    );
  },

  markAllNotificationsRead(): Promise<{
    data: MarkAllReadResponse;
    offline: boolean;
  }> {
    return requestWithFallback(
      "/api/notifications/read-all",
      { method: "POST" },
      () => fallbackApi.markAllNotificationsRead()
    );
  },

  getProfile(): Promise<{ data: ProfileResponse; offline: boolean }> {
    return requestWithFallback("/api/profile", undefined, () =>
      fallbackApi.getProfile()
    );
  },

  updateProfile(
    payload: UpdateProfileRequest
  ): Promise<{ data: UpdateProfileResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/profile",
      {
        method: "PATCH",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.updateProfile(payload)
    );
  },

  getBadges(): Promise<{ data: BadgesResponse; offline: boolean }> {
    return requestWithFallback("/api/badges", undefined, () =>
      fallbackApi.getBadges()
    );
  },

  // Performance, 3D Routes, Health Profile & Tabata Endpoints
  async getPerformanceDashboard(
    range: PerformanceRange = "7d"
  ): Promise<{ data: PerformanceDashboardResponse; offline: boolean }> {
    const qs = buildQuery({ range });
    const res = await requestWithFallback<Record<string, unknown>>(
      `/api/performance/dashboard${qs}`,
      undefined,
      () =>
        fallbackApi.getPerformanceDashboard(range) as unknown as Record<
          string,
          unknown
        >
    );
    return {
      data: adaptPerformanceDashboard(res.data, range),
      offline: res.offline,
    };
  },

  async updateHealthProfile(
    payload: UpdateHealthProfileRequest
  ): Promise<{ data: UpdateHealthProfileResponse; offline: boolean }> {
    const injuriesArr = (payload.injuries || "")
      .split(/[,،]+/)
      .map((s) => s.trim())
      .filter(Boolean);
    const bodyPayload = {
      age: payload.age,
      gender: payload.gender,
      height_cm: payload.height_cm,
      weight_kg: payload.weight_kg,
      target_weight_kg: payload.target_weight_kg,
      resting_hr: payload.resting_hr,
      injuries: injuriesArr,
      daily_steps_goal: payload.daily_steps_goal,
      daily_water_goal_ml: payload.daily_water_goal_ml,
    };
    const res = await requestWithFallback<Record<string, unknown>>(
      "/api/health/profile",
      {
        method: "PUT",
        body: JSON.stringify(bodyPayload),
      },
      () =>
        fallbackApi.updateHealthProfile(payload) as unknown as Record<
          string,
          unknown
        >
    );
    const rawHp = (res.data.health_profile || {}) as Record<string, unknown>;
    const adaptedHp = adaptHealthProfile(rawHp);
    const zones = Array.isArray(res.data.hr_zones)
      ? (res.data.hr_zones as HeartRateZone[])
      : Array.isArray(rawHp.hr_zones)
      ? (rawHp.hr_zones as HeartRateZone[])
      : calculateKarvonenZones(adaptedHp.age, adaptedHp.resting_hr);
    return {
      data: {
        health_profile: adaptedHp,
        hr_zones: zones,
        message:
          typeof res.data.message === "string"
            ? res.data.message
            : "پروفایل بدنی به‌روزرسانی شد.",
      },
      offline: res.offline,
    };
  },

  async logDailyHealth(
    payload: LogDailyHealthRequest
  ): Promise<{ data: LogDailyHealthResponse; offline: boolean }> {
    const bodyPayload = {
      log_date: payload.date,
      sleep_hours: payload.sleep_hours,
      sleep_quality: payload.sleep_quality,
      water_ml: payload.water_ml,
      steps_count: payload.steps_count,
      mood_level: payload.mood,
      soreness_level: payload.soreness,
      stress_level: payload.stress,
      resting_hr: payload.resting_hr,
      weight_kg: payload.weight_kg,
      notes: payload.notes,
    };
    const res = await requestWithFallback<Record<string, unknown>>(
      "/api/health/daily",
      {
        method: "POST",
        body: JSON.stringify(bodyPayload),
      },
      () =>
        fallbackApi.logDailyHealth(payload) as unknown as Record<string, unknown>
    );
    const rawLog = (res.data.today_log || res.data.daily_log || {}) as Record<
      string,
      unknown
    >;
    const adaptedLog = adaptDailyLog(rawLog);
    return {
      data: {
        today_log: adaptedLog,
        readiness_score:
          typeof res.data.readiness_score === "number"
            ? res.data.readiness_score
            : adaptedLog.readiness_score,
        readiness_label:
          typeof res.data.readiness_label === "string"
            ? res.data.readiness_label
            : typeof rawLog.readiness_label === "string"
            ? rawLog.readiness_label
            : "آمادگی خوب",
        readiness_advice:
          typeof res.data.readiness_advice === "string"
            ? res.data.readiness_advice
            : typeof rawLog.readiness_advice === "string"
            ? rawLog.readiness_advice
            : "",
        message:
          typeof res.data.message === "string"
            ? res.data.message
            : "وضعیت روزانه ثبت شد.",
      },
      offline: res.offline,
    };
  },

  async getWorkouts(): Promise<{ data: WorkoutsResponse; offline: boolean }> {
    const res = await requestWithFallback<Record<string, unknown>>(
      "/api/workouts",
      undefined,
      () => fallbackApi.getWorkouts() as unknown as Record<string, unknown>
    );
    const list = Array.isArray(res.data.workouts)
      ? (res.data.workouts as Record<string, unknown>[]).map(adaptWorkout)
      : [];
    return {
      data: {
        workouts: list,
        total: typeof res.data.total === "number" ? res.data.total : list.length,
      },
      offline: res.offline,
    };
  },

  async getWorkoutById(
    id: number
  ): Promise<{ data: WorkoutDetailResponse; offline: boolean }> {
    const res = await requestWithFallback<Record<string, unknown>>(
      `/api/workouts/${id}`,
      undefined,
      () => fallbackApi.getWorkoutById(id) as unknown as Record<string, unknown>
    );
    return {
      data: {
        workout: adaptWorkout((res.data.workout || {}) as Record<string, unknown>),
      },
      offline: res.offline,
    };
  },

  async createWorkout(
    payload: CreateWorkoutRequest
  ): Promise<{ data: CreateWorkoutResponse; offline: boolean }> {
    const pts = payload.route_points || [];
    const totalDist = Math.max(0, payload.distance_km || 0);
    const bodyPayload = {
      workout_type: payload.workout_type,
      title: payload.title,
      sport: payload.sport,
      duration_sec: payload.duration_sec,
      distance_km: totalDist,
      elevation_gain_m: payload.elevation_gain_m,
      calories_kcal: payload.calories,
      avg_pace_sec_per_km: payload.avg_pace_sec_per_km ?? 0,
      avg_hr: payload.avg_hr ?? 0,
      max_hr: payload.max_hr ?? 0,
      rpe: payload.rpe,
      feeling_label: payload.feeling ?? "",
      gear_name: payload.gear ?? "",
      segment_name: payload.route_name ?? "",
      notes: payload.notes ?? "",
      route_points: pts.map((pt, idx) => ({
        lat: pt.lat,
        lng: pt.lng,
        elev: pt.ele ?? 1450,
        hr: pt.hr ?? 148,
        pace_sec: pt.pace_sec_per_km ?? 330,
        dist_km:
          pts.length > 1
            ? Number(((idx / (pts.length - 1)) * totalDist).toFixed(2))
            : 0,
      })),
      tabata_config: payload.tabata_summary
        ? {
            prepare_sec: 10,
            work_sec: payload.tabata_summary.work_sec,
            rest_sec: payload.tabata_summary.rest_sec,
            rounds: payload.tabata_summary.rounds,
            cycles: payload.tabata_summary.cycles,
            cycle_rest_sec: 45,
            exercises: [] as string[],
          }
        : undefined,
    };
    const res = await requestWithFallback<Record<string, unknown>>(
      "/api/workouts",
      {
        method: "POST",
        body: JSON.stringify(bodyPayload),
      },
      () =>
        fallbackApi.createWorkout(payload) as unknown as Record<string, unknown>
    );
    return {
      data: {
        workout: adaptWorkout((res.data.workout || {}) as Record<string, unknown>),
        message:
          typeof res.data.message === "string"
            ? res.data.message
            : "تمرین جدید ثبت شد.",
      },
      offline: res.offline,
    };
  },

  async toggleWorkoutKudos(
    id: number
  ): Promise<{ data: ToggleKudosResponse; offline: boolean }> {
    const res = await requestWithFallback<Record<string, unknown>>(
      `/api/workouts/${id}/kudos`,
      { method: "POST" },
      () =>
        fallbackApi.toggleWorkoutKudos(id) as unknown as Record<string, unknown>
    );
    return {
      data: {
        workout_id:
          typeof res.data.workout_id === "number" ? res.data.workout_id : id,
        kudos_count:
          typeof res.data.kudos_count === "number" ? res.data.kudos_count : 0,
        has_kudos: Boolean(
          res.data.has_kudos !== undefined
            ? res.data.has_kudos
            : res.data.kudos_given
        ),
        message:
          typeof res.data.message === "string" ? res.data.message : "ثبت شد.",
      },
      offline: res.offline,
    };
  },

  async createTabataPreset(
    payload: CreateTabataPresetRequest
  ): Promise<{ data: CreateTabataPresetResponse; offline: boolean }> {
    const bodyPayload = {
      title: payload.name,
      subtitle: payload.description || "برنامه تمرینی اختصاصی",
      sport_focus: "HIIT",
      prepare_sec: payload.prepare_sec,
      work_sec: payload.work_sec,
      rest_sec: payload.rest_sec,
      rounds: payload.rounds,
      cycles: payload.cycles,
      cycle_rest_sec: payload.cycle_rest_sec,
      exercises: payload.exercises || [],
    };
    const res = await requestWithFallback<Record<string, unknown>>(
      "/api/tabata/presets",
      {
        method: "POST",
        body: JSON.stringify(bodyPayload),
      },
      () =>
        fallbackApi.createTabataPreset(payload) as unknown as Record<
          string,
          unknown
        >
    );
    return {
      data: {
        preset: adaptTabataPreset(
          (res.data.preset || {}) as Record<string, unknown>
        ),
        message:
          typeof res.data.message === "string"
            ? res.data.message
            : "برنامه ذخیره شد.",
      },
      offline: res.offline,
    };
  },

  // Step 2: Sensor Telemetry, Registered Doctors, Injury Dispatch & Gear Store
  syncTelemetrySessions(
    payload: SyncTelemetryRequest
  ): Promise<{ data: SyncTelemetryResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/telemetry/sessions/sync",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.syncTelemetrySessions(payload)
    );
  },

  getTelemetrySessions(
    trainingMode?: string
  ): Promise<{ data: TelemetryListResponse; offline: boolean }> {
    const qs = buildQuery({ training_mode: trainingMode });
    return requestWithFallback(`/api/telemetry/sessions${qs}`, undefined, () =>
      fallbackApi.getTelemetrySessions(trainingMode)
    );
  },

  getDoctors(params?: {
    sport?: string;
    city?: string;
    specialty?: string;
  }): Promise<{ data: DoctorsListResponse; offline: boolean }> {
    const qs = buildQuery(params);
    return requestWithFallback(`/api/doctors${qs}`, undefined, () =>
      fallbackApi.getDoctors(params)
    );
  },

  registerDoctor(
    payload: RegisterDoctorRequest
  ): Promise<{ data: RegisterDoctorResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/doctors/register",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.registerDoctor(payload)
    );
  },

  reportInjury(
    payload: CreateInjuryReportRequest
  ): Promise<{ data: CreateInjuryReportResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/injuries/report",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.reportInjury(payload)
    );
  },

  getInjuries(): Promise<{ data: InjuryListResponse; offline: boolean }> {
    return requestWithFallback("/api/injuries", undefined, () =>
      fallbackApi.getInjuries()
    );
  },

  getDoctorCases(): Promise<{ data: DoctorCasesResponse; offline: boolean }> {
    return requestWithFallback("/api/doctor/cases", undefined, () =>
      fallbackApi.getDoctorCases()
    );
  },

  respondToDoctorCase(
    id: number,
    payload: DoctorCaseRespondRequest
  ): Promise<{ data: DoctorCaseRespondResponse; offline: boolean }> {
    return requestWithFallback(
      `/api/doctor/cases/${id}/respond`,
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.respondToDoctorCase(id, payload)
    );
  },

  getGear(params?: {
    training_mode?: string;
    sport?: string;
    injury_tag?: string;
    q?: string;
  }): Promise<{ data: GearListResponse; offline: boolean }> {
    const qs = buildQuery(params);
    return requestWithFallback(`/api/gear${qs}`, undefined, () =>
      fallbackApi.getGear(params)
    );
  },

  createGearOrder(
    payload: CreateGearOrderRequest
  ): Promise<{ data: CreateGearOrderResponse; offline: boolean }> {
    return requestWithFallback(
      "/api/gear/orders",
      {
        method: "POST",
        body: JSON.stringify(payload),
      },
      () => fallbackApi.createGearOrder(payload)
    );
  },

  getGearOrders(): Promise<{ data: GearOrdersResponse; offline: boolean }> {
    return requestWithFallback("/api/gear/orders", undefined, () =>
      fallbackApi.getGearOrders()
    );
  },
};

function num(v: unknown, fallback = 0): number {
  return typeof v === "number" && Number.isFinite(v) ? v : fallback;
}

function str(v: unknown, fallback = ""): string {
  return typeof v === "string" ? v : fallback;
}

function adaptHealthProfile(raw: Record<string, unknown>): HealthProfile {
  const rawInjuries = raw.injuries;
  const injuries = Array.isArray(rawInjuries)
    ? rawInjuries.map((x) => String(x)).join("، ")
    : str(rawInjuries, "");
  return {
    user_id: typeof raw.user_id === "number" ? raw.user_id : undefined,
    age: num(raw.age, 28),
    gender: str(raw.gender, "male"),
    height_cm: num(raw.height_cm, 176),
    weight_kg: num(raw.weight_kg, 74),
    target_weight_kg: num(raw.target_weight_kg, 72),
    resting_hr: num(raw.resting_hr, 60),
    max_hr: typeof raw.max_hr === "number" ? raw.max_hr : undefined,
    bmi: typeof raw.bmi === "number" ? raw.bmi : undefined,
    bmi_category:
      typeof raw.bmi_category === "string" ? raw.bmi_category : undefined,
    bmr: typeof raw.bmr === "number" ? raw.bmr : undefined,
    injuries,
    daily_steps_goal: num(raw.daily_steps_goal, 9000),
    daily_water_goal_ml: num(raw.daily_water_goal_ml, 2500),
    daily_sleep_goal_hours: num(raw.daily_sleep_goal_hours, 8),
    updated_at: typeof raw.updated_at === "string" ? raw.updated_at : undefined,
  };
}

function adaptDailyLog(raw: Record<string, unknown>): DailyHealthLog {
  return {
    id: typeof raw.id === "number" ? raw.id : undefined,
    date: str(raw.date) || str(raw.log_date),
    date_label: typeof raw.date_label === "string" ? raw.date_label : undefined,
    sleep_hours: num(raw.sleep_hours, 7.5),
    sleep_quality: num(raw.sleep_quality, 4),
    water_ml: num(raw.water_ml, 2000),
    steps_count: num(raw.steps_count, 8000),
    mood: num(raw.mood, num(raw.mood_level, 4)),
    soreness: num(raw.soreness, num(raw.soreness_level, 2)),
    stress: num(raw.stress, num(raw.stress_level, 2)),
    resting_hr: typeof raw.resting_hr === "number" ? raw.resting_hr : undefined,
    weight_kg: typeof raw.weight_kg === "number" ? raw.weight_kg : undefined,
    readiness_score: num(raw.readiness_score, 80),
    notes: typeof raw.notes === "string" ? raw.notes : undefined,
  };
}

function adaptRoutePoint(
  raw: Record<string, unknown>,
  prevDistRef: { lastKm: number }
): RoutePoint {
  const distKm = typeof raw.dist_km === "number" ? raw.dist_km : undefined;
  const pace =
    typeof raw.pace_sec_per_km === "number"
      ? raw.pace_sec_per_km
      : typeof raw.pace_sec === "number"
      ? raw.pace_sec
      : undefined;
  let kmSplit = typeof raw.km_split === "number" ? raw.km_split : undefined;
  if (kmSplit === undefined && distKm !== undefined) {
    const wholeKm = Math.floor(distKm);
    if (wholeKm >= 1 && wholeKm > prevDistRef.lastKm) {
      prevDistRef.lastKm = wholeKm;
      kmSplit = wholeKm;
    }
  }
  const timestampSec =
    typeof raw.timestamp_sec === "number"
      ? raw.timestamp_sec
      : distKm !== undefined && pace !== undefined
      ? Math.round(distKm * pace)
      : undefined;
  return {
    lat: num(raw.lat, 35.8048),
    lng: num(raw.lng, 51.4012),
    ele:
      typeof raw.ele === "number"
        ? raw.ele
        : typeof raw.elev === "number"
        ? Math.round(raw.elev)
        : undefined,
    hr: typeof raw.hr === "number" ? raw.hr : undefined,
    pace_sec_per_km: pace,
    timestamp_sec: timestampSec,
    km_split: kmSplit,
  };
}

function adaptWorkout(raw: Record<string, unknown>): Workout {
  const rawPts = Array.isArray(raw.route_points)
    ? (raw.route_points as Record<string, unknown>[])
    : [];
  const distRef = { lastKm: 0 };
  const routePoints = rawPts.map((p) => adaptRoutePoint(p, distRef));
  const rawTabata = (raw.tabata_summary || raw.tabata_config) as
    | Record<string, unknown>
    | undefined;
  return {
    id: num(raw.id, 0),
    user_id: typeof raw.user_id === "number" ? raw.user_id : undefined,
    title: str(raw.title, "تمرین"),
    sport: str(raw.sport, "دویدن"),
    workout_type: str(raw.workout_type, "outdoor_gps"),
    date_label: str(raw.date_label, "امروز"),
    start_time_label:
      typeof raw.start_time_label === "string"
        ? raw.start_time_label
        : undefined,
    duration_sec: num(raw.duration_sec, 0),
    distance_km: num(raw.distance_km, 0),
    elevation_gain_m: num(raw.elevation_gain_m, 0),
    calories: num(raw.calories, num(raw.calories_kcal, 0)),
    avg_hr: typeof raw.avg_hr === "number" ? raw.avg_hr : undefined,
    max_hr: typeof raw.max_hr === "number" ? raw.max_hr : undefined,
    avg_pace_sec_per_km:
      typeof raw.avg_pace_sec_per_km === "number"
        ? raw.avg_pace_sec_per_km
        : undefined,
    rpe: num(raw.rpe, 6),
    feeling:
      typeof raw.feeling === "string"
        ? raw.feeling
        : typeof raw.feeling_label === "string"
        ? raw.feeling_label
        : undefined,
    gear:
      typeof raw.gear === "string"
        ? raw.gear
        : typeof raw.gear_name === "string"
        ? raw.gear_name
        : undefined,
    notes: typeof raw.notes === "string" ? raw.notes : undefined,
    city: typeof raw.city === "string" ? raw.city : undefined,
    route_name:
      typeof raw.route_name === "string"
        ? raw.route_name
        : typeof raw.segment_name === "string"
        ? raw.segment_name
        : undefined,
    route_points: routePoints,
    kudos_count: num(raw.kudos_count, 0),
    has_kudos: Boolean(
      raw.has_kudos !== undefined ? raw.has_kudos : raw.kudos_given
    ),
    training_load:
      typeof raw.training_load === "number" ? raw.training_load : undefined,
    tabata_summary: rawTabata
      ? {
          rounds: num(rawTabata.rounds, 8),
          cycles: num(rawTabata.cycles, 1),
          work_sec: num(rawTabata.work_sec, 20),
          rest_sec: num(rawTabata.rest_sec, 10),
          preset_name:
            typeof rawTabata.preset_name === "string"
              ? rawTabata.preset_name
              : undefined,
        }
      : undefined,
    created_at: typeof raw.created_at === "string" ? raw.created_at : undefined,
  };
}

function adaptTabataPreset(raw: Record<string, unknown>): TabataPreset {
  const isCustom =
    typeof raw.is_custom === "boolean"
      ? raw.is_custom
      : typeof raw.is_system === "boolean"
      ? !raw.is_system
      : false;
  return {
    id:
      typeof raw.id === "number" || typeof raw.id === "string"
        ? raw.id
        : "tabata-1",
    name: str(raw.name) || str(raw.title, "برنامه تاباتا"),
    description:
      typeof raw.description === "string"
        ? raw.description
        : typeof raw.subtitle === "string"
        ? raw.subtitle
        : undefined,
    prepare_sec: num(raw.prepare_sec, 10),
    work_sec: num(raw.work_sec, 20),
    rest_sec: num(raw.rest_sec, 10),
    rounds: num(raw.rounds, 8),
    cycles: num(raw.cycles, 1),
    cycle_rest_sec: num(raw.cycle_rest_sec, 45),
    met_value: typeof raw.met_value === "number" ? raw.met_value : 10,
    exercises: Array.isArray(raw.exercises)
      ? raw.exercises.map((e) => String(e))
      : ["برپی کامل", "اسکات پرشی"],
    is_custom: isCustom,
  };
}

function adaptPerformanceDashboard(
  raw: Record<string, unknown>,
  fallbackRange: PerformanceRange
): PerformanceDashboardResponse {
  if (raw.today_log && raw.summary && raw.series) {
    return raw as unknown as PerformanceDashboardResponse;
  }

  const rawHp = (raw.health_profile || {}) as Record<string, unknown>;
  const healthProfile = adaptHealthProfile(rawHp);
  const rawLatest = (raw.latest_daily_log || {}) as Record<string, unknown>;
  const todayLog = adaptDailyLog(rawLatest);

  const readinessScore = num(rawLatest.readiness_score, todayLog.readiness_score);
  const readinessLabel = str(rawLatest.readiness_label, "آمادگی خوب");
  const readinessAdvice = str(
    rawLatest.readiness_advice,
    "سطح انرژی و ریکاوری مناسب است؛ تمرین هوازی یا جلسه تکنیکی پیشنهاد می‌شود."
  );

  const rawSeries = Array.isArray(raw.daily_series)
    ? (raw.daily_series as Record<string, unknown>[])
    : [];
  const series: ActivitySeriesPoint[] = rawSeries.map((p) => {
    const mins = num(p.active_minutes, 0);
    const cal = num(p.calories_kcal, num(p.calories, 0));
    const sleep = num(p.sleep_hours, 0);
    const ready = num(p.readiness_score, 0);
    const weight = num(p.weight_kg, 0);
    return {
      date: str(p.date),
      label: str(p.date_label) || str(p.label) || str(p.date),
      distance_km: num(p.distance_km, 0),
      calories: cal,
      active_minutes: mins,
      training_load: Math.round(mins * 1.15 + cal * 0.04),
      workouts_count: num(p.workouts_count, 0),
      sleep_hours: sleep > 0 ? sleep : todayLog.sleep_hours,
      weight_kg: weight > 0 ? weight : healthProfile.weight_kg,
      readiness_score: ready > 0 ? ready : readinessScore,
      water_ml: num(p.water_ml, todayLog.water_ml),
      steps_count: num(p.steps_count, todayLog.steps_count),
    };
  });

  const rawWorkoutsArr = Array.isArray(raw.recent_workouts)
    ? (raw.recent_workouts as Record<string, unknown>[])
    : [];
  const recentWorkouts = rawWorkoutsArr.map(adaptWorkout);

  const zoneMinuteTotals = new Map<string, number>();
  for (const rw of rawWorkoutsArr) {
    if (Array.isArray(rw.hr_zones)) {
      for (const zItem of rw.hr_zones as Record<string, unknown>[]) {
        const zName = str(zItem.zone);
        if (zName) {
          zoneMinuteTotals.set(
            zName,
            (zoneMinuteTotals.get(zName) || 0) + num(zItem.minutes, 0)
          );
        }
      }
    }
  }
  const fallbackZoneDefaults = [42, 88, 64, 36, 18];

  const hrZones: HeartRateZone[] =
    Array.isArray(rawHp.hr_zones) && rawHp.hr_zones.length > 0
      ? (rawHp.hr_zones as HeartRateZone[]).map((z, idx) => ({
          ...z,
          minutes:
            z.minutes > 0
              ? z.minutes
              : zoneMinuteTotals.get(z.zone) ||
                fallbackZoneDefaults[idx % fallbackZoneDefaults.length],
        }))
      : calculateKarvonenZones(healthProfile.age, healthProfile.resting_hr);

  const rawBreakdown = Array.isArray(raw.sport_breakdown)
    ? (raw.sport_breakdown as Record<string, unknown>[])
    : [];
  const sportBreakdown: SportBreakdownItem[] = rawBreakdown.map((s) => ({
    sport: str(s.sport),
    minutes: num(s.minutes, num(s.total_minutes, 0)),
    calories: num(s.calories, num(s.calories_kcal, 0)),
    sessions: num(s.sessions, num(s.workouts_count, 0)),
    percent: num(s.percent, 0),
    color_hex: str(s.color_hex, "#C7F636"),
  }));

  const heatmapSlice = series.slice(-28);
  const consistencyHeatmap: ConsistencyDay[] = [];
  const missingDays = Math.max(0, 28 - heatmapSlice.length);
  for (let i = 0; i < missingDays; i++) {
    consistencyHeatmap.push({
      date: `روز ${toPersianDigits(i + 1)}`,
      label: `روز ${toPersianDigits(i + 1)}`,
      active_minutes: 0,
      intensity: 0,
    });
  }
  for (const p of heatmapSlice) {
    const m = p.active_minutes;
    const intensity: ConsistencyDay["intensity"] =
      m >= 60 ? 4 : m >= 35 ? 3 : m >= 15 ? 2 : m > 0 ? 1 : 0;
    consistencyHeatmap.push({
      date: p.label,
      label: p.label,
      active_minutes: m,
      intensity,
    });
  }

  const ws = (raw.weekly_summary || {}) as Record<string, unknown>;
  const totalDist = Number(
    series.reduce((acc, p) => acc + p.distance_km, 0).toFixed(1)
  );
  const totalCal = Math.round(series.reduce((acc, p) => acc + p.calories, 0));
  const totalMin = Math.round(
    series.reduce((acc, p) => acc + p.active_minutes, 0)
  );
  const totalElev = recentWorkouts.reduce(
    (acc, w) => acc + w.elevation_gain_m,
    0
  );
  const avgSleep =
    series.length > 0
      ? Number(
          (
            series.reduce((acc, p) => acc + p.sleep_hours, 0) / series.length
          ).toFixed(1)
        )
      : todayLog.sleep_hours;

  const tabataPresets = Array.isArray(raw.tabata_presets)
    ? (raw.tabata_presets as Record<string, unknown>[]).map(adaptTabataPreset)
    : [];

  const rangeVal: PerformanceRange =
    raw.range === "30d" || raw.range === "90d" || raw.range === "7d"
      ? raw.range
      : fallbackRange;

  return {
    range: rangeVal,
    health_profile: healthProfile,
    today_log: todayLog,
    readiness_score: readinessScore,
    readiness_label: readinessLabel,
    readiness_advice: readinessAdvice,
    hr_zones: hrZones,
    summary: {
      total_distance_km: totalDist || num(ws.distance_km, 0),
      total_calories: totalCal || num(ws.calories_kcal, 0),
      total_active_minutes: totalMin || num(ws.active_minutes, 0),
      total_workouts: Math.max(
        series.reduce((acc, p) => acc + p.workouts_count, 0),
        recentWorkouts.length
      ),
      total_elevation_m: totalElev || num(ws.elevation_gain_m, 0),
      current_streak_days: num(ws.current_streak_days, 1),
      weekly_goal_minutes: num(ws.active_minutes_goal, 240),
      weekly_completed_minutes: num(ws.active_minutes, totalMin),
      avg_readiness: num(ws.avg_readiness_score, readinessScore),
      avg_sleep_hours: avgSleep,
    },
    series,
    sport_breakdown: sportBreakdown,
    consistency_heatmap: consistencyHeatmap,
    recent_workouts: recentWorkouts,
    tabata_presets: tabataPresets,
  };
}
