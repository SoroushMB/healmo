"use client";

import React, {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";
import {
  ApiError,
  clearAuthToken,
  healmoApi,
  subscribeOfflineState,
} from "@/lib/api";
import { loadGearCart, VAULT_UPDATED_EVENT } from "@/lib/local-vault";
import type {
  Activity,
  CustomizedOffer,
  SubmitSurveyResponse,
  User,
  UserSurvey,
  VerifyOtpResponse,
} from "@/lib/types";

export type ThemeMode = "light" | "dark";
export type AuthStatus = "checking" | "authenticated" | "unauthenticated";

const THEME_STORAGE_KEY = "healmo_theme";

export interface ToastState {
  id: number;
  message: string;
  tone: "success" | "error" | "info";
}

interface HealmoContextValue {
  theme: ThemeMode;
  setTheme: (next: ThemeMode) => void;
  toggleTheme: () => void;
  authStatus: AuthStatus;
  needsSurvey: boolean;
  resurveyOpen: boolean;
  openResurvey: () => void;
  closeResurvey: () => void;
  survey: UserSurvey | null;
  offers: CustomizedOffer[];
  offersLoading: boolean;
  refreshOffers: () => Promise<void>;
  completeOtpLogin: (res: VerifyOtpResponse) => Promise<void>;
  completeSurvey: (res: SubmitSurveyResponse) => Promise<void>;
  logout: () => Promise<void>;
  user: User | null;
  setUser: React.Dispatch<React.SetStateAction<User | null>>;
  updateUserState: (nextUser: User) => void;
  refreshUser: () => Promise<User | null>;
  cartCount: number;
  activeCity: string;
  setActiveCity: (city: string) => void;
  unreadCount: number;
  setUnreadCount: React.Dispatch<React.SetStateAction<number>>;
  isOffline: boolean;
  offlineDismissed: boolean;
  dismissOfflineBanner: () => void;
  toast: ToastState | null;
  showToast: (message: string, tone?: ToastState["tone"]) => void;
  cityPickerOpen: boolean;
  openCityPicker: () => void;
  closeCityPicker: () => void;
  hostModalOpen: boolean;
  openHostModal: () => void;
  closeHostModal: () => void;
  lastHostedActivity: Activity | null;
  notifyActivityCreated: (activity: Activity) => void;
  refreshGlobal: (cityOverride?: string) => Promise<void>;
}

const HealmoContext = createContext<HealmoContextValue | null>(null);

function applyThemeToDom(mode: ThemeMode) {
  if (typeof document === "undefined") return;
  const root = document.documentElement;
  if (mode === "dark") {
    root.classList.add("dark");
    root.style.colorScheme = "dark";
  } else {
    root.classList.remove("dark");
    root.style.colorScheme = "light";
  }
}

export function HealmoProvider({ children }: { children: React.ReactNode }) {
  const [theme, setThemeState] = useState<ThemeMode>("light");
  const [authStatus, setAuthStatus] = useState<AuthStatus>("checking");
  const [needsSurvey, setNeedsSurvey] = useState<boolean>(false);
  const [resurveyOpen, setResurveyOpen] = useState<boolean>(false);
  const [survey, setSurvey] = useState<UserSurvey | null>(null);
  const [offers, setOffers] = useState<CustomizedOffer[]>([]);
  const [offersLoading, setOffersLoading] = useState<boolean>(false);

  const [user, setUser] = useState<User | null>(null);
  const [activeCity, setActiveCityState] =
    useState<string>("تهران، سعادت‌آباد");
  const [unreadCount, setUnreadCount] = useState<number>(0);
  const [isOffline, setIsOffline] = useState<boolean>(false);
  const [offlineDismissed, setOfflineDismissed] = useState<boolean>(false);
  const [toast, setToast] = useState<ToastState | null>(null);
  const [cityPickerOpen, setCityPickerOpen] = useState<boolean>(false);
  const [hostModalOpen, setHostModalOpen] = useState<boolean>(false);
  const [lastHostedActivity, setLastHostedActivity] =
    useState<Activity | null>(null);
  const [cartCount, setCartCount] = useState<number>(0);

  useEffect(() => {
    let active = true;
    const syncCartCount = async () => {
      try {
        const items = await loadGearCart();
        if (!active) return;
        setCartCount(items.reduce((sum, item) => sum + item.quantity, 0));
      } catch {
        // Ignore vault errors
      }
    };
    void syncCartCount();
    const handler = () => {
      void syncCartCount();
    };
    window.addEventListener(VAULT_UPDATED_EVENT, handler);
    return () => {
      active = false;
      window.removeEventListener(VAULT_UPDATED_EVENT, handler);
    };
  }, []);

  useEffect(() => {
    try {
      const saved = window.localStorage.getItem(THEME_STORAGE_KEY);
      const initial: ThemeMode = saved === "dark" ? "dark" : "light";
      setThemeState(initial);
      applyThemeToDom(initial);
    } catch {
      setThemeState("light");
      applyThemeToDom("light");
    }
  }, []);

  const setTheme = useCallback((next: ThemeMode) => {
    setThemeState(next);
    applyThemeToDom(next);
    try {
      window.localStorage.setItem(THEME_STORAGE_KEY, next);
    } catch {
      // Ignore storage errors
    }
  }, []);

  const toggleTheme = useCallback(() => {
    setThemeState((prev) => {
      const next: ThemeMode = prev === "dark" ? "light" : "dark";
      applyThemeToDom(next);
      try {
        window.localStorage.setItem(THEME_STORAGE_KEY, next);
      } catch {
        // Ignore storage errors
      }
      return next;
    });
  }, []);

  useEffect(() => {
    return subscribeOfflineState((offline) => {
      setIsOffline(offline);
    });
  }, []);

  const showToast = useCallback(
    (message: string, tone: ToastState["tone"] = "success") => {
      const id = Date.now();
      setToast({ id, message, tone });
      window.setTimeout(() => {
        setToast((prev) => (prev && prev.id === id ? null : prev));
      }, 3600);
    },
    []
  );

  const refreshOffers = useCallback(async () => {
    setOffersLoading(true);
    try {
      const { data } = await healmoApi.getOffers();
      setOffers(data.offers || []);
      if (data.survey) {
        setSurvey(data.survey);
      }
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        clearAuthToken();
        setAuthStatus("unauthenticated");
      }
    } finally {
      setOffersLoading(false);
    }
  }, []);

  const refreshGlobal = useCallback(async (cityOverride?: string) => {
    try {
      const targetCity = cityOverride ?? undefined;
      const { data } = await healmoApi.getHome(
        targetCity && targetCity !== "همه شهرها" ? targetCity : undefined
      );
      setUser(data.user);
      setUnreadCount(data.unread_count);
      if (data.offers && data.offers.length > 0) {
        setOffers(data.offers);
      }
      if (!cityOverride && data.active_city) {
        setActiveCityState(data.active_city);
      }
    } catch (err) {
      if (err instanceof ApiError && err.status === 401) {
        clearAuthToken();
        setAuthStatus("unauthenticated");
      }
    }
  }, []);

  // Forced Auth Gate Initialization via GET /api/auth/me
  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const { data } = await healmoApi.getMe();
        if (!active) return;
        setUser(data.user);
        if (data.user?.city) {
          setActiveCityState(data.user.city);
        }
        if (typeof data.unread_count === "number") {
          setUnreadCount(data.unread_count);
        }
        setSurvey(data.survey || null);
        const pendingSurvey = Boolean(data.needs_survey);
        setNeedsSurvey(pendingSurvey);
        setAuthStatus("authenticated");

        if (!pendingSurvey) {
          void Promise.all([refreshGlobal(), refreshOffers()]);
        }
      } catch {
        if (!active) return;
        clearAuthToken();
        setUser(null);
        setSurvey(null);
        setNeedsSurvey(false);
        setAuthStatus("unauthenticated");
      }
    })();

    return () => {
      active = false;
    };
  }, [refreshGlobal, refreshOffers]);

  const completeOtpLogin = useCallback(
    async (res: VerifyOtpResponse) => {
      setUser(res.user);
      if (res.user?.city) {
        setActiveCityState(res.user.city);
      }
      setSurvey(res.survey || null);
      const pendingSurvey = Boolean(res.needs_survey);
      setNeedsSurvey(pendingSurvey);
      setResurveyOpen(false);
      setAuthStatus("authenticated");

      if (!pendingSurvey) {
        await Promise.all([refreshGlobal(), refreshOffers()]);
      }
    },
    [refreshGlobal, refreshOffers]
  );

  const completeSurvey = useCallback(
    async (res: SubmitSurveyResponse) => {
      setUser(res.user);
      setSurvey(res.survey || null);
      if (res.user?.city) {
        setActiveCityState(res.user.city);
      }
      setNeedsSurvey(false);
      setResurveyOpen(false);
      setAuthStatus("authenticated");
      if (res.offers) {
        setOffers(res.offers);
      } else {
        await refreshOffers();
      }
      await refreshGlobal(res.user?.city);
    },
    [refreshGlobal, refreshOffers]
  );

  const logout = useCallback(async () => {
    try {
      await healmoApi.logout();
    } catch {
      // Clear local session even if request fails
    }
    clearAuthToken();
    setUser(null);
    setSurvey(null);
    setOffers([]);
    setUnreadCount(0);
    setNeedsSurvey(false);
    setResurveyOpen(false);
    setAuthStatus("unauthenticated");
    showToast("از حساب کاربری خارج شدید.", "info");
  }, [showToast]);

  const setActiveCity = useCallback((city: string) => {
    setActiveCityState(city);
  }, []);

  const dismissOfflineBanner = useCallback(() => {
    setOfflineDismissed(true);
  }, []);

  const openCityPicker = useCallback(() => setCityPickerOpen(true), []);
  const closeCityPicker = useCallback(() => setCityPickerOpen(false), []);
  const openHostModal = useCallback(() => setHostModalOpen(true), []);
  const closeHostModal = useCallback(() => setHostModalOpen(false), []);
  const openResurvey = useCallback(() => setResurveyOpen(true), []);
  const closeResurvey = useCallback(() => setResurveyOpen(false), []);

  const notifyActivityCreated = useCallback((activity: Activity) => {
    setLastHostedActivity(activity);
    setUnreadCount((c) => c + 1);
  }, []);

  const updateUserState = useCallback((nextUser: User) => {
    setUser(nextUser);
    if (nextUser?.city) {
      setActiveCityState(nextUser.city);
    }
  }, []);

  const refreshUser = useCallback(async (): Promise<User | null> => {
    try {
      const { data } = await healmoApi.getMe();
      setUser(data.user);
      if (data.user?.city) {
        setActiveCityState(data.user.city);
      }
      if (typeof data.unread_count === "number") {
        setUnreadCount(data.unread_count);
      }
      setSurvey(data.survey || null);
      return data.user;
    } catch {
      return null;
    }
  }, []);

  const value = useMemo<HealmoContextValue>(
    () => ({
      theme,
      setTheme,
      toggleTheme,
      authStatus,
      needsSurvey,
      resurveyOpen,
      openResurvey,
      closeResurvey,
      survey,
      offers,
      offersLoading,
      refreshOffers,
      completeOtpLogin,
      completeSurvey,
      logout,
      user,
      setUser,
      updateUserState,
      refreshUser,
      cartCount,
      activeCity,
      setActiveCity,
      unreadCount,
      setUnreadCount,
      isOffline,
      offlineDismissed,
      dismissOfflineBanner,
      toast,
      showToast,
      cityPickerOpen,
      openCityPicker,
      closeCityPicker,
      hostModalOpen,
      openHostModal,
      closeHostModal,
      lastHostedActivity,
      notifyActivityCreated,
      refreshGlobal,
    }),
    [
      theme,
      setTheme,
      toggleTheme,
      authStatus,
      needsSurvey,
      resurveyOpen,
      openResurvey,
      closeResurvey,
      survey,
      offers,
      offersLoading,
      refreshOffers,
      completeOtpLogin,
      completeSurvey,
      logout,
      user,
      updateUserState,
      refreshUser,
      cartCount,
      activeCity,
      setActiveCity,
      unreadCount,
      isOffline,
      offlineDismissed,
      dismissOfflineBanner,
      toast,
      showToast,
      cityPickerOpen,
      openCityPicker,
      closeCityPicker,
      hostModalOpen,
      openHostModal,
      closeHostModal,
      lastHostedActivity,
      notifyActivityCreated,
      refreshGlobal,
    ]
  );

  return (
    <HealmoContext.Provider value={value}>{children}</HealmoContext.Provider>
  );
}

export function useHealmo() {
  const ctx = useContext(HealmoContext);
  if (!ctx) {
    throw new Error("useHealmo must be used within HealmoProvider");
  }
  return ctx;
}
