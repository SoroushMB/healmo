"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import dynamic from "next/dynamic";
import {
  Activity,
  Award,
  Flame,
  Heart,
  HeartPulse,
  MapPin,
  Mountain,
  Radio,
  Route,
  Sparkles,
  Timer,
  TrendingUp,
} from "lucide-react";
import { HealthProfileStudio } from "@/components/HealthProfileStudio";
import { useHealmo } from "@/components/HealmoProvider";
import { LiveTrainingSensorHub } from "@/components/LiveTrainingSensorHub";
import { LiveWorkoutRecorder } from "@/components/LiveWorkoutRecorder";
import {
  ActivityTrendChart,
  BiometricTrendChart,
  HeartRateZonesChart,
  ReadinessRingChart,
  RouteElevationChart,
  SportBreakdownAndHeatmap,
} from "@/components/PerformanceCharts";
import { TabataTimerStudio } from "@/components/TabataTimerStudio";
import { ApiError, healmoApi } from "@/lib/api";
import {
  formatDurationClock,
  formatPace,
  formatPersianDecimal,
  formatPersianNumber,
  toPersianDigits,
} from "@/lib/persian";
import type {
  LogDailyHealthResponse,
  PerformanceDashboardResponse,
  PerformanceRange,
  RoutePoint,
  TabataPreset,
  TrainingModeId,
  UpdateHealthProfileResponse,
  Workout,
} from "@/lib/types";

const RouteMap3D = dynamic(
  () => import("@/components/RouteMap3D").then((mod) => mod.RouteMap3D),
  {
    ssr: false,
    loading: () => (
      <div className="h-[340px] sm:h-[400px] rounded-[24px] bg-white dark:bg-[#14161A] border border-[#E2E8F0] dark:border-white/[0.08] animate-pulse flex items-center justify-center text-xs font-bold text-[#64748B] dark:text-[#9CA3AF]">
        در حال بارگذاری نقشه سه‌بعدی...
      </div>
    ),
  }
);

type PerformanceTab = "live" | "analytics" | "routes" | "tabata" | "health";

const VALID_MODES: TrainingModeId[] = [
  "endurance_gps",
  "hiit_tabata",
  "racket_court",
  "strength_hypertrophy",
  "mobility_recovery",
  "rehab_physio",
];

const TABS: Array<{ id: PerformanceTab; label: string; icon: React.ComponentType<{ className?: string }> }> = [
  { id: "live", label: "پایش زنده و حسگرها", icon: Radio },
  { id: "analytics", label: "تحلیل و نمودارها", icon: TrendingUp },
  { id: "routes", label: "نقشه سه‌بعدی و ثبت مسیر", icon: Route },
  { id: "tabata", label: "تایمر تاباتا و HIIT", icon: Timer },
  { id: "health", label: "ورودی‌های سلامت و بدن", icon: HeartPulse },
];

export default function PerformancePage() {
  const { showToast, setUnreadCount } = useHealmo();

  const [activeTab, setActiveTab] = useState<PerformanceTab>("live");
  const [initialMode, setInitialMode] = useState<TrainingModeId | undefined>(
    undefined
  );
  const [range, setRange] = useState<PerformanceRange>("7d");
  const [dashboard, setDashboard] =
    useState<PerformanceDashboardResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  const [selectedWorkoutId, setSelectedWorkoutId] = useState<number | null>(null);
  const [activePointIndex, setActivePointIndex] = useState<number | null>(null);
  const [liveRecordingPoints, setLiveRecordingPoints] = useState<RoutePoint[]>([]);
  const [kudosLoadingId, setKudosLoadingId] = useState<number | null>(null);

  const loadDashboard = useCallback(async (targetRange: PerformanceRange) => {
    setLoading(true);
    try {
      const { data } = await healmoApi.getPerformanceDashboard(targetRange);
      setDashboard(data);
      setSelectedWorkoutId((prev) => {
        if (prev && data.recent_workouts.some((w) => w.id === prev)) {
          return prev;
        }
        const firstGps = data.recent_workouts.find(
          (w) => w.route_points && w.route_points.length > 0
        );
        return firstGps?.id ?? data.recent_workouts[0]?.id ?? null;
      });
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? err.message
          : "بارگذاری داشبورد عملکرد با خطا مواجه شد.",
        "error"
      );
    } finally {
      setLoading(false);
    }
  }, [showToast]);

  useEffect(() => {
    if (typeof window === "undefined") return;
    const sp = new URLSearchParams(window.location.search);
    const tabParam = sp.get("tab");
    const modeParam = sp.get("mode");
    if (
      modeParam &&
      (VALID_MODES as string[]).includes(modeParam)
    ) {
      setInitialMode(modeParam as TrainingModeId);
      setActiveTab("live");
    }
    if (
      tabParam === "live" ||
      tabParam === "analytics" ||
      tabParam === "routes" ||
      tabParam === "tabata" ||
      tabParam === "health"
    ) {
      setActiveTab(tabParam);
    }
  }, []);

  useEffect(() => {
    void loadDashboard(range);
  }, [loadDashboard, range]);

  const selectedWorkout = useMemo(() => {
    if (!dashboard) return null;
    return (
      dashboard.recent_workouts.find((w) => w.id === selectedWorkoutId) ||
      dashboard.recent_workouts[0] ||
      null
    );
  }, [dashboard, selectedWorkoutId]);

  const activeMapPoints =
    liveRecordingPoints.length >= 2
      ? liveRecordingPoints
      : selectedWorkout?.route_points || [];

  const activeMapTitle =
    liveRecordingPoints.length >= 2
      ? "مسیر زنده در حال ضبط"
      : selectedWorkout?.route_name || selectedWorkout?.title;

  const handleToggleKudos = async (workout: Workout) => {
    setKudosLoadingId(workout.id);
    try {
      const { data } = await healmoApi.toggleWorkoutKudos(workout.id);
      setDashboard((prev) => {
        if (!prev) return prev;
        return {
          ...prev,
          recent_workouts: prev.recent_workouts.map((w) =>
            w.id === workout.id
              ? { ...w, kudos_count: data.kudos_count, has_kudos: data.has_kudos }
              : w
          ),
        };
      });
      showToast(data.message, data.has_kudos ? "success" : "info");
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "خطا در ثبت تشویق.",
        "error"
      );
    } finally {
      setKudosLoadingId(null);
    }
  };

  const handleWorkoutCreated = (newWorkout: Workout) => {
    setSelectedWorkoutId(newWorkout.id);
    setActivePointIndex(null);
    setUnreadCount((c) => c + 1);
    void loadDashboard(range);
  };

  const handlePresetCreated = (preset: TabataPreset) => {
    setDashboard((prev) => {
      if (!prev) return prev;
      return {
        ...prev,
        tabata_presets: [preset, ...prev.tabata_presets],
      };
    });
  };

  const handleDailyLogged = (res: LogDailyHealthResponse) => {
    setDashboard((prev) => {
      if (!prev) return prev;
      const updatedSeries = prev.series.map((p, idx) =>
        idx === prev.series.length - 1
          ? {
              ...p,
              sleep_hours: res.today_log.sleep_hours,
              water_ml: res.today_log.water_ml,
              steps_count: res.today_log.steps_count,
              readiness_score: res.readiness_score,
            }
          : p
      );
      return {
        ...prev,
        today_log: res.today_log,
        readiness_score: res.readiness_score,
        readiness_label: res.readiness_label,
        readiness_advice: res.readiness_advice,
        series: updatedSeries,
      };
    });
  };

  const handleProfileUpdated = (res: UpdateHealthProfileResponse) => {
    setDashboard((prev) => {
      if (!prev) return prev;
      const mergedZones = res.hr_zones.map((z, idx) => {
        const prevZ = prev.hr_zones.find((pz) => pz.zone === z.zone) || prev.hr_zones[idx];
        return {
          ...z,
          minutes: z.minutes > 0 ? z.minutes : prevZ?.minutes ?? 0,
          percent: z.percent > 0 ? z.percent : prevZ?.percent ?? 0,
        };
      });
      return {
        ...prev,
        health_profile: res.health_profile,
        hr_zones: mergedZones,
      };
    });
  };

  const weeklyGoalPct = dashboard
    ? Math.min(
        100,
        Math.round(
          (dashboard.summary.weekly_completed_minutes /
            Math.max(1, dashboard.summary.weekly_goal_minutes)) *
            100
        )
      )
    : 0;

  return (
    <div className="flex-1 px-4 lg:px-8 pt-5 lg:pt-7 pb-28 lg:pb-12 max-w-6xl w-full mx-auto space-y-6">
      {/* Page Header */}
      <header className="rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-6 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div className="space-y-1.5">
          <div className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
            <Activity className="w-3.5 h-3.5" />
            <span>استودیوی عملکرد، نقشه سه‌بعدی و سلامت</span>
          </div>
          <h1 className="text-xl sm:text-2xl font-extrabold text-[#0F172A] dark:text-white">
            تمرین و تحلیل هوشمند هیلمو
          </h1>
          <p className="text-xs sm:text-sm text-[#475569] dark:text-[#9CA3AF]">
            پایش آمادگی روزانه، مسیرهای سه‌بعدی تهران، تایمر حرفه‌ای تاباتا و شاخص‌های بیومتریک در یک نگاه.
          </p>
        </div>

        {dashboard && (
          <div className="flex items-center gap-3 shrink-0">
            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-4 py-2.5 dark:bg-[#1A1D24] dark:border-white/[0.07]">
              <span className="text-[10.5px] font-semibold text-[#64748B] dark:text-[#9CA3AF] block">
                هدف هفتگی ({toPersianDigits(weeklyGoalPct)}٪)
              </span>
              <div className="flex items-center gap-2 mt-1">
                <strong className="text-sm font-black text-[#0F172A] dark:text-white">
                  {toPersianDigits(dashboard.summary.weekly_completed_minutes)} /{" "}
                  {toPersianDigits(dashboard.summary.weekly_goal_minutes)} دقیقه
                </strong>
              </div>
              <div className="h-1.5 w-32 rounded-full bg-[#E2E8F0] dark:bg-white/10 mt-1.5 overflow-hidden">
                <div
                  className="h-full rounded-full bg-[#84CC16] dark:bg-[#C7F636]"
                  style={{ width: `${weeklyGoalPct}%` }}
                />
              </div>
            </div>

            <div className="rounded-2xl bg-[#ECFCCB]/70 border border-[#BEF264] px-4 py-2.5 text-center dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30">
              <span className="text-[10.5px] font-bold text-[#3F6212] dark:text-[#C7F636] block">
                استمرار فعال
              </span>
              <strong className="text-lg font-black text-[#0F172A] dark:text-white">
                {toPersianDigits(dashboard.summary.current_streak_days)} روز
              </strong>
            </div>
          </div>
        )}
      </header>

      {/* 4 Navigation Tabs */}
      <nav
        aria-label="تب‌های تمرین و تحلیل"
        className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1"
      >
        {TABS.map((tab) => {
          const Icon = tab.icon;
          const active = activeTab === tab.id;
          return (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              className={`shrink-0 h-11 px-4 rounded-full border text-xs sm:text-[13px] font-extrabold inline-flex items-center gap-2 transition ${
                active
                  ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E] shadow-lime"
                  : "bg-white border-[#E2E8F0] text-[#475569] hover:border-[#84CC16] hover:text-[#0F172A] dark:bg-[#14161A] dark:border-white/[0.08] dark:text-[#CBD5E1] dark:hover:border-[#C7F636]/45"
              }`}
            >
              <Icon className="w-4 h-4" />
              <span>{tab.label}</span>
            </button>
          );
        })}
      </nav>

      {/* Loading Skeleton */}
      {loading && !dashboard ? (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
          {[1, 2, 3, 4].map((n) => (
            <div
              key={n}
              className="h-64 rounded-[26px] bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.07]"
            />
          ))}
        </div>
      ) : dashboard ? (
        <>
          {/* TAB 0: SENSOR-GATED LIVE MULTI-MODE TRACKING */}
          {activeTab === "live" && (
            <LiveTrainingSensorHub
              initialMode={initialMode}
              healthProfile={dashboard.health_profile}
              onSessionSynced={() => void loadDashboard(range)}
            />
          )}

          {/* TAB 1: ANALYTICS & CHARTS */}
          {activeTab === "analytics" && (
            <div className="space-y-5 healmo-fade-up">
              {/* Summary KPI Strip */}
              <section className="grid grid-cols-2 lg:grid-cols-4 gap-3">
                <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-4 shadow-sm dark:bg-[#14161A] dark:border-white/[0.08]">
                  <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1.5">
                    <Route className="w-3.5 h-3.5 text-[#0066FF]" />
                    <span>مسافت دوره</span>
                  </span>
                  <strong className="text-xl font-black text-[#0F172A] dark:text-white mt-1 block">
                    {formatPersianDecimal(dashboard.summary.total_distance_km)} کیلومتر
                  </strong>
                </div>

                <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-4 shadow-sm dark:bg-[#14161A] dark:border-white/[0.08]">
                  <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1.5">
                    <Flame className="w-3.5 h-3.5 text-[#F97316]" />
                    <span>انرژی مصرفی</span>
                  </span>
                  <strong className="text-xl font-black text-[#0F172A] dark:text-white mt-1 block">
                    {formatPersianNumber(dashboard.summary.total_calories)} کیلوکالری
                  </strong>
                </div>

                <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-4 shadow-sm dark:bg-[#14161A] dark:border-white/[0.08]">
                  <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1.5">
                    <Timer className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                    <span>زمان فعال</span>
                  </span>
                  <strong className="text-xl font-black text-[#0F172A] dark:text-white mt-1 block">
                    {formatPersianNumber(dashboard.summary.total_active_minutes)} دقیقه
                  </strong>
                </div>

                <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-4 shadow-sm dark:bg-[#14161A] dark:border-white/[0.08]">
                  <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1.5">
                    <Mountain className="w-3.5 h-3.5 text-[#A855F7]" />
                    <span>مجموع صعود</span>
                  </span>
                  <strong className="text-xl font-black text-[#0F172A] dark:text-white mt-1 block">
                    {formatPersianNumber(dashboard.summary.total_elevation_m)} متر
                  </strong>
                </div>
              </section>

              {/* Charts 1 & 2 */}
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-stretch">
                <div className="lg:col-span-5">
                  <ReadinessRingChart
                    score={dashboard.readiness_score}
                    label={dashboard.readiness_label}
                    advice={dashboard.readiness_advice}
                    todayLog={dashboard.today_log}
                    profile={dashboard.health_profile}
                  />
                </div>
                <div className="lg:col-span-7">
                  <ActivityTrendChart
                    series={dashboard.series}
                    range={range}
                    onRangeChange={(nextRange) => setRange(nextRange)}
                  />
                </div>
              </div>

              {/* Charts 4 & 5 */}
              <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
                <HeartRateZonesChart zones={dashboard.hr_zones} />
                <BiometricTrendChart series={dashboard.series} />
              </div>

              {/* Chart 6 */}
              <SportBreakdownAndHeatmap
                breakdown={dashboard.sport_breakdown}
                heatmap={dashboard.consistency_heatmap}
              />
            </div>
          )}

          {/* TAB 2: 3D MAP, ELEVATION SCRUBBING & LIVE RECORDER */}
          {activeTab === "routes" && (
            <div className="space-y-5 healmo-fade-up">
              <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
                <div className="lg:col-span-8 space-y-4">
                  <RouteMap3D
                    routePoints={activeMapPoints}
                    routeName={activeMapTitle}
                    sport={selectedWorkout?.sport}
                    activePointIndex={activePointIndex}
                    onSelectPoint={(idx) => setActivePointIndex(idx)}
                  />

                  <RouteElevationChart
                    routePoints={activeMapPoints}
                    activePointIndex={activePointIndex}
                    onSelectPoint={(idx) => setActivePointIndex(idx)}
                  />
                </div>

                {/* Route Selector Sidebar */}
                <div className="lg:col-span-4 rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-3">
                  <div className="flex items-center justify-between">
                    <h2 className="text-sm font-extrabold text-[#0F172A] dark:text-white flex items-center gap-1.5">
                      <MapPin className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
                      <span>مسیرها و تمرین‌های ثبت‌شده</span>
                    </h2>
                    <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
                      {toPersianDigits(dashboard.recent_workouts.length)} مورد
                    </span>
                  </div>

                  <div className="space-y-2.5 max-h-[500px] overflow-y-auto pe-1">
                    {dashboard.recent_workouts.map((w) => {
                      const active = selectedWorkout?.id === w.id;
                      const hasGps = w.route_points && w.route_points.length > 1;
                      return (
                        <div
                          key={w.id}
                          onClick={() => {
                            setSelectedWorkoutId(w.id);
                            setActivePointIndex(0);
                            setLiveRecordingPoints([]);
                          }}
                          className={`rounded-2xl p-3 border cursor-pointer transition space-y-2 ${
                            active
                              ? "bg-[#ECFCCB]/70 border-[#65A30D] dark:bg-[#C7F636]/15 dark:border-[#C7F636]"
                              : "bg-[#F8FAFC] border-[#E2E8F0] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07]"
                          }`}
                        >
                          <div className="flex items-start justify-between gap-2">
                            <div className="min-w-0">
                              <span className="inline-flex items-center gap-1 text-[10px] font-extrabold text-[#3F6212] dark:text-[#C7F636]">
                                {hasGps ? "مسیر سه‌بعدی GPS" : "تاباتا / استودیو"} •{" "}
                                {w.sport}
                              </span>
                              <h3 className="text-xs font-extrabold text-[#0F172A] dark:text-white mt-0.5 line-clamp-1">
                                {w.title}
                              </h3>
                              <p className="text-[10.5px] text-[#64748B] dark:text-[#9CA3AF]">
                                {w.date_label} {w.city ? `• ${w.city}` : ""}
                              </p>
                            </div>

                            <button
                              type="button"
                              disabled={kudosLoadingId === w.id}
                              onClick={(e) => {
                                e.stopPropagation();
                                void handleToggleKudos(w);
                              }}
                              aria-label="تشویق تمرین"
                              className={`shrink-0 h-7 px-2.5 rounded-full border text-[10.5px] font-extrabold inline-flex items-center gap-1 transition ${
                                w.has_kudos
                                  ? "bg-rose-50 border-rose-200 text-rose-600 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-300"
                                  : "bg-white border-[#E2E8F0] text-[#64748B] dark:bg-[#14161A] dark:border-white/10 dark:text-[#9CA3AF]"
                              }`}
                            >
                              <Heart
                                className={`w-3 h-3 ${
                                  w.has_kudos ? "fill-current" : ""
                                }`}
                              />
                              <span>{toPersianDigits(w.kudos_count)}</span>
                            </button>
                          </div>

                          <div className="grid grid-cols-3 gap-1.5 text-[10.5px] font-bold">
                            <div className="rounded-xl bg-white/80 dark:bg-[#14161A] px-2 py-1 text-[#0F172A] dark:text-white">
                              {w.distance_km > 0
                                ? `${formatPersianDecimal(w.distance_km)} ک‌م`
                                : formatDurationClock(w.duration_sec)}
                            </div>
                            <div className="rounded-xl bg-white/80 dark:bg-[#14161A] px-2 py-1 text-[#0066FF] dark:text-[#38BDF8]">
                              {w.elevation_gain_m > 0
                                ? `+${toPersianDigits(w.elevation_gain_m)}م`
                                : `RPE ${toPersianDigits(w.rpe)}`}
                            </div>
                            <div className="rounded-xl bg-white/80 dark:bg-[#14161A] px-2 py-1 text-[#F97316]">
                              {toPersianDigits(w.calories)} کالری
                            </div>
                          </div>

                          {w.notes && (
                            <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] line-clamp-2">
                              {w.notes}
                            </p>
                          )}

                          {Boolean(w.avg_pace_sec_per_km && w.avg_pace_sec_per_km > 0) && (
                            <div className="flex items-center justify-between text-[10px] text-[#64748B] dark:text-[#9CA3AF] pt-0.5">
                              <span>
                                ریتم میانگین: {formatPace(w.avg_pace_sec_per_km!)} /ک‌م
                              </span>
                              {w.feeling && (
                                <span className="inline-flex items-center gap-1 font-bold text-[#3F6212] dark:text-[#C7F636]">
                                  <Award className="w-3 h-3" />
                                  {w.feeling}
                                </span>
                              )}
                            </div>
                          )}
                        </div>
                      );
                    })}
                  </div>
                </div>
              </div>

              {/* Live GPS / Stopwatch Workout Recorder */}
              <LiveWorkoutRecorder
                weightKg={dashboard.health_profile.weight_kg}
                onWorkoutSaved={handleWorkoutCreated}
                onLivePointsChange={(pts) => {
                  setLiveRecordingPoints(pts);
                  if (pts.length > 0) setActivePointIndex(pts.length - 1);
                }}
              />
            </div>
          )}

          {/* TAB 3: TABATA & HIIT STUDIO */}
          {activeTab === "tabata" && (
            <div className="healmo-fade-up">
              <TabataTimerStudio
                presets={dashboard.tabata_presets}
                weightKg={dashboard.health_profile.weight_kg}
                onPresetCreated={handlePresetCreated}
                onWorkoutLogged={handleWorkoutCreated}
              />
            </div>
          )}

          {/* TAB 4: DAILY HEALTH & BODY PROFILE */}
          {activeTab === "health" && (
            <div className="healmo-fade-up">
              <HealthProfileStudio
                profile={dashboard.health_profile}
                todayLog={dashboard.today_log}
                onDailyLogged={handleDailyLogged}
                onProfileUpdated={handleProfileUpdated}
              />
            </div>
          )}
        </>
      ) : (
        <div className="rounded-[26px] bg-white border border-[#E2E8F0] p-8 text-center space-y-2 dark:bg-[#14161A] dark:border-white/[0.08]">
          <Sparkles className="w-8 h-8 mx-auto text-[#4D7C0F] dark:text-[#C7F636]" />
          <p className="text-sm font-bold text-[#0F172A] dark:text-white">
            اطلاعات عملکرد در دسترس نیست
          </p>
          <button
            type="button"
            onClick={() => void loadDashboard(range)}
            className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold"
          >
            تلاش مجدد
          </button>
        </div>
      )}
    </div>
  );
}
