import { fallbackApi } from "./fallback-data";
import type {
  ActivitiesResponse,
  AuthMeResponse,
  BadgesResponse,
  ClubsResponse,
  CreateActivityRequest,
  CreateActivityResponse,
  CreateBookingRequest,
  CreateBookingResponse,
  HomeResponse,
  JoinActivityResponse,
  JoinClubResponse,
  LogoutResponse,
  MarkAllReadResponse,
  MarkNotificationReadResponse,
  NotificationsResponse,
  OffersResponse,
  ProfileResponse,
  RequestOtpRequest,
  RequestOtpResponse,
  StandingsResponse,
  SubmitSurveyRequest,
  SubmitSurveyResponse,
  UpdateProfileRequest,
  UpdateProfileResponse,
  VenueDetailResponse,
  VenuesResponse,
  VerifyOtpRequest,
  VerifyOtpResponse,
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
    return requestWithFallback(
      "/api/auth/survey",
      {
        method: "POST",
        body: JSON.stringify(payload),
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
};
