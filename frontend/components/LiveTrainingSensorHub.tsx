"use client";

import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import Link from "next/link";
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Cloud,
  CloudUpload,
  Compass,
  Flame,
  Footprints,
  HardDrive,
  HeartPulse,
  Lock,
  Pause,
  Play,
  Radio,
  ShieldAlert,
  ShieldCheck,
  ShoppingBag,
  Sparkles,
  Square,
  Stethoscope,
  Unlock,
  Wind,
  X,
  Zap,
} from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import {
  addGearToCart,
  flushPendingTelemetryToCloud,
  listLocalTelemetrySessions,
  markInjurySynced,
  saveLocalInjuryReport,
  saveLocalTelemetrySession,
  saveVaultSensorPermissions,
} from "@/lib/local-vault";
import {
  formatDurationClock,
  formatPersianDecimal,
  formatPersianNumber,
  formatToman,
  toPersianDigits,
} from "@/lib/persian";
import {
  DEFAULT_LOCKED_PERMISSIONS,
  getTrainingModeConfig,
  hasActiveSensorPermission,
  LiveTelemetryEngine,
  type LiveTelemetrySnapshot,
  loadSensorPermissions,
  requestPhoneSensorPermissions,
  revokeSensorPermissions,
  TRAINING_MODE_CONFIGS,
} from "@/lib/sensors";
import type {
  DoctorProfile,
  HealthProfile,
  InjuryReport,
  LocalTelemetrySession,
  SensorPermissionsSnapshot,
  SyncTelemetrySessionInput,
  TelemetrySession,
  TrainingModeId,
  WorkoutGearItem,
} from "@/lib/types";
import { useHealmo } from "./HealmoProvider";

const INJURED_AREAS = [
  "زانو",
  "مچ پا",
  "شانه و آرنج",
  "کمر",
  "همسترینگ",
  "سایر",
] as const;

const MODE_LABEL_MAP: Record<string, string> = Object.fromEntries(
  TRAINING_MODE_CONFIGS.map((m) => [m.id, m.title])
);

function buildInitialSnapshot(mode: TrainingModeId): LiveTelemetrySnapshot {
  const cfg = getTrainingModeConfig(mode);
  return {
    elapsedSec: 0,
    hr: cfg.baseHr,
    avgHr: cfg.baseHr,
    maxHr: cfg.baseHr,
    spo2: 98.4,
    gForce: 1.0,
    peakGForce: 1.0,
    cadence: cfg.baseCadence,
    stepsCount: 0,
    distanceKm: 0,
    caloriesKcal: 0,
    strainScore: 0,
    speedKmh: cfg.speedKmh,
    lat: 35.78285,
    lng: 51.37736,
    deviceSource: "phone_sensors",
    vitalSamples: [],
    anomalyDetected: false,
    anomalySummary: "",
    lastAlert: null,
  };
}

export function LiveTrainingSensorHub({
  initialMode,
  healthProfile,
  onSessionSynced,
}: {
  initialMode?: TrainingModeId;
  healthProfile?: HealthProfile;
  onSessionSynced?: () => void;
}) {
  const { showToast, activeCity, setUnreadCount } = useHealmo();

  const [permissions, setPermissions] = useState<SensorPermissionsSnapshot>(
    DEFAULT_LOCKED_PERMISSIONS
  );
  const [requestingPerms, setRequestingPerms] = useState<boolean>(false);
  const [selectedMode, setSelectedMode] = useState<TrainingModeId>(
    initialMode || "endurance_gps"
  );
  const [sportInput, setSportInput] = useState<string>(
    getTrainingModeConfig(initialMode || "endurance_gps").defaultSport
  );
  const [sessionTitle, setSessionTitle] = useState<string>(
    `تمرین ${getTrainingModeConfig(initialMode || "endurance_gps").title}`
  );

  // Active rehab prescription from doctor
  const [activeInjuries, setActiveInjuries] = useState<InjuryReport[]>([]);
  // Local + Cloud telemetry sessions
  const [localSessions, setLocalSessions] = useState<LocalTelemetrySession[]>(
    []
  );
  const [cloudSessions, setCloudSessions] = useState<TelemetrySession[]>([]);
  const [syncingCloud, setSyncingCloud] = useState<boolean>(false);

  // Live streaming state
  const [streamStatus, setStreamStatus] = useState<
    "idle" | "running" | "paused"
  >("idle");
  const [snapshot, setSnapshot] = useState<LiveTelemetrySnapshot>(() =>
    buildInitialSnapshot(initialMode || "endurance_gps")
  );
  const [alertDismissed, setAlertDismissed] = useState<boolean>(false);
  const [savingSession, setSavingSession] = useState<boolean>(false);
  const engineRef = useRef<LiveTelemetryEngine | null>(null);
  const sessionStartIsoRef = useRef<string | null>(null);

  // Contextual Gear Shelf
  const [modeGear, setModeGear] = useState<WorkoutGearItem[]>([]);
  const [gearLoading, setGearLoading] = useState<boolean>(false);

  // SOS Doctor Dispatch Modal
  const [sosOpen, setSosOpen] = useState<boolean>(false);
  const [doctors, setDoctors] = useState<DoctorProfile[]>([]);
  const [selectedDoctorId, setSelectedDoctorId] = useState<number>(0);
  const [injuredArea, setInjuredArea] = useState<string>("زانو");
  const [severity, setSeverity] = useState<"mild" | "moderate" | "severe">(
    "moderate"
  );
  const [painLevel, setPainLevel] = useState<number>(6);
  const [triggerType, setTriggerType] = useState<
    "manual" | "sensor_impact" | "hr_anomaly"
  >("manual");
  const [sosDescription, setSosDescription] = useState<string>("");
  const [sendingSos, setSendingSos] = useState<boolean>(false);
  const [lastDispatchedGear, setLastDispatchedGear] = useState<
    WorkoutGearItem[]
  >([]);

  const sensorsGranted = hasActiveSensorPermission(permissions);
  const modeCfg = useMemo(
    () => getTrainingModeConfig(selectedMode),
    [selectedMode]
  );

  // Derive active doctor safety caps (prefers active in_rehab / urgent_visit injury)
  const activeRehabCase = useMemo(() => {
    return (
      activeInjuries.find(
        (inj) =>
          (inj.status === "in_rehab" || inj.status === "urgent_visit") &&
          (inj.safe_max_hr > 0 || inj.safe_max_g_force > 0)
      ) || null
    );
  }, [activeInjuries]);

  const effectiveSafeMaxHr = useMemo(() => {
    if (
      activeRehabCase &&
      activeRehabCase.safe_max_hr > 0 &&
      (selectedMode === "rehab_physio" ||
        activeRehabCase.status === "in_rehab" ||
        activeRehabCase.status === "urgent_visit")
    ) {
      return Math.min(modeCfg.defaultSafeMaxHr, activeRehabCase.safe_max_hr);
    }
    return modeCfg.defaultSafeMaxHr;
  }, [activeRehabCase, modeCfg.defaultSafeMaxHr, selectedMode]);

  const effectiveSafeMaxG = useMemo(() => {
    if (
      activeRehabCase &&
      activeRehabCase.safe_max_g_force > 0 &&
      (selectedMode === "rehab_physio" ||
        activeRehabCase.status === "in_rehab" ||
        activeRehabCase.status === "urgent_visit")
    ) {
      return Math.min(modeCfg.defaultSafeMaxG, activeRehabCase.safe_max_g_force);
    }
    return modeCfg.defaultSafeMaxG;
  }, [activeRehabCase, modeCfg.defaultSafeMaxG, selectedMode]);

  // Load initial permissions, local vault, injuries, doctors, and cloud telemetry
  const refreshVaultAndCloud = useCallback(async () => {
    const [localList, cloudRes, injRes, docRes] = await Promise.all([
      listLocalTelemetrySessions(),
      healmoApi.getTelemetrySessions().catch(() => null),
      healmoApi.getInjuries().catch(() => null),
      healmoApi.getDoctors().catch(() => null),
    ]);
    setLocalSessions(localList);
    if (cloudRes?.data?.sessions) {
      setCloudSessions(cloudRes.data.sessions);
    }
    if (injRes?.data?.injuries) {
      setActiveInjuries(injRes.data.injuries);
    }
    if (docRes?.data?.doctors && docRes.data.doctors.length > 0) {
      setDoctors(docRes.data.doctors);
      setSelectedDoctorId((prev) => prev || docRes.data.doctors[0].user_id);
    }
  }, []);

  useEffect(() => {
    setPermissions(loadSensorPermissions());
    void refreshVaultAndCloud();
  }, [refreshVaultAndCloud]);

  useEffect(() => {
    if (initialMode) {
      setSelectedMode(initialMode);
      const cfg = getTrainingModeConfig(initialMode);
      setSportInput(cfg.defaultSport);
      setSessionTitle(`تمرین ${cfg.title}`);
      if (streamStatus === "idle") {
        setSnapshot(buildInitialSnapshot(initialMode));
      }
    }
  }, [initialMode, streamStatus]);

  // Fetch contextual workout gear whenever mode changes
  useEffect(() => {
    let active = true;
    setGearLoading(true);
    healmoApi
      .getGear({ training_mode: selectedMode })
      .then(({ data }) => {
        if (active) setModeGear(data.items || []);
      })
      .catch(() => {
        if (active) setModeGear([]);
      })
      .finally(() => {
        if (active) setGearLoading(false);
      });
    return () => {
      active = false;
    };
  }, [selectedMode]);

  // Cleanup engine on unmount
  useEffect(() => {
    return () => {
      engineRef.current?.stop();
    };
  }, []);

  // Update caps dynamically when mode or rehab limits change
  useEffect(() => {
    engineRef.current?.updateCaps(effectiveSafeMaxHr, effectiveSafeMaxG);
  }, [effectiveSafeMaxG, effectiveSafeMaxHr]);

  const handleModeSelect = (modeId: TrainingModeId) => {
    if (streamStatus === "running") {
      showToast("برای تغییر حالت تمرینی ابتدا جلسه فعلی را متوقف کنید.", "info");
      return;
    }
    setSelectedMode(modeId);
    const cfg = getTrainingModeConfig(modeId);
    setSportInput(cfg.defaultSport);
    setSessionTitle(`تمرین ${cfg.title}`);
    setSnapshot(buildInitialSnapshot(modeId));
    setAlertDismissed(false);
  };

  const handleGrantPermissions = async () => {
    setRequestingPerms(true);
    try {
      const res = await requestPhoneSensorPermissions();
      setPermissions(res.permissions);
      await saveVaultSensorPermissions(res.permissions);
      showToast("مجوز حسگرهای گوشی فعال شد و پایش زنده آماده است.", "success");
    } catch {
      showToast("فعال‌سازی مجوز حسگرها ناموفق بود.", "error");
    } finally {
      setRequestingPerms(false);
    }
  };

  const handleRevokePermissions = async () => {
    engineRef.current?.stop();
    engineRef.current = null;
    setStreamStatus("idle");
    const locked = revokeSensorPermissions();
    setPermissions(locked);
    await saveVaultSensorPermissions(locked);
    setSnapshot(buildInitialSnapshot(selectedMode));
    showToast("دسترسی حسگرها لغو شد و پایش زنده قفل گردید.", "info");
  };

  const ensureEngine = useCallback(() => {
    if (!engineRef.current) {
      engineRef.current = new LiveTelemetryEngine({
        mode: selectedMode,
        permissions,
        weightKg: healthProfile?.weight_kg ?? 74,
        safeMaxHr: effectiveSafeMaxHr,
        safeMaxGForce: effectiveSafeMaxG,
        onUpdate: (nextSnap) => {
          setSnapshot(nextSnap);
        },
        onAnomaly: () => {
          setAlertDismissed(false);
        },
      });
    }
    return engineRef.current;
  }, [
    effectiveSafeMaxG,
    effectiveSafeMaxHr,
    healthProfile?.weight_kg,
    permissions,
    selectedMode,
  ]);

  const handleStartStream = () => {
    if (!sensorsGranted) {
      showToast("ابتدا مجوز حسگرهای گوشی را صادر کنید.", "error");
      return;
    }
    if (streamStatus === "idle") {
      engineRef.current?.stop();
      engineRef.current = null;
      sessionStartIsoRef.current = new Date().toISOString();
      setAlertDismissed(false);
    }
    const engine = ensureEngine();
    engine.start();
    setStreamStatus("running");
  };

  const handlePauseStream = () => {
    engineRef.current?.pause();
    setStreamStatus("paused");
  };

  const handleSimulateImpact = () => {
    if (!sensorsGranted) {
      showToast("ابتدا مجوز حسگرها را فعال کنید.", "error");
      return;
    }
    if (streamStatus === "idle") {
      sessionStartIsoRef.current = new Date().toISOString();
    }
    const engine = ensureEngine();
    const nextSnap = engine.triggerSimulatedImpact();
    setSnapshot(nextSnap);
    setAlertDismissed(false);
    showToast(
      `ضربه شدید ${formatPersianDecimal(nextSnap.gForce, 2)}G توسط شتاب‌سنج تشخیص داده شد!`,
      "error"
    );
  };

  const handleSaveAndSyncSession = async () => {
    if (!sensorsGranted) return;
    setSavingSession(true);
    engineRef.current?.stop();
    const finalSnap = engineRef.current?.getSnapshot() || snapshot;
    const endedAt = new Date().toISOString();
    const startedAt =
      sessionStartIsoRef.current ||
      new Date(Date.now() - Math.max(30, finalSnap.elapsedSec) * 1000).toISOString();
    const localId = `local-tel-${Date.now()}-${Math.random()
      .toString(36)
      .slice(2, 6)}`;

    const payloadItem: SyncTelemetrySessionInput = {
      client_local_id: localId,
      training_mode: selectedMode,
      sport: sportInput.trim() || modeCfg.defaultSport,
      title: sessionTitle.trim() || `تمرین ${modeCfg.title}`,
      started_at: startedAt,
      ended_at: endedAt,
      duration_sec: Math.max(15, finalSnap.elapsedSec),
      sensor_permissions: permissions,
      avg_hr: finalSnap.avgHr,
      max_hr: finalSnap.maxHr,
      est_spo2: finalSnap.spo2,
      peak_g_force: finalSnap.peakGForce,
      avg_cadence: finalSnap.cadence,
      steps_count: finalSnap.stepsCount,
      distance_km: Number(finalSnap.distanceKm.toFixed(2)),
      calories_kcal: Math.max(5, finalSnap.caloriesKcal),
      strain_score: Math.max(5, finalSnap.strainScore),
      anomaly_detected: finalSnap.anomalyDetected,
      anomaly_summary: finalSnap.anomalySummary,
      vital_samples:
        finalSnap.vitalSamples.length > 0
          ? finalSnap.vitalSamples
          : [
              {
                timestamp_sec: 0,
                hr: finalSnap.hr,
                spo2: finalSnap.spo2,
                g_force: finalSnap.gForce,
                cadence: finalSnap.cadence,
                speed_kmh: finalSnap.speedKmh,
                lat: finalSnap.lat,
                lng: finalSnap.lng,
              },
            ],
      summary_metrics: {
        safe_max_hr: effectiveSafeMaxHr,
        safe_max_g_force: effectiveSafeMaxG,
        city: activeCity,
      },
      device_source: finalSnap.deviceSource,
      create_workout: true,
      rpe: Math.min(10, Math.max(3, Math.round(finalSnap.strainScore / 10))),
    };

    try {
      // Step 1: Always save to local device IndexedDB vault first
      await saveLocalTelemetrySession(payloadItem, "pending_sync");
      setLocalSessions(await listLocalTelemetrySessions());

      // Step 2: Flush pending sessions to Go cloud backend
      const syncResult = await flushPendingTelemetryToCloud((req) =>
        healmoApi.syncTelemetrySessions(req)
      );
      setLocalSessions(await listLocalTelemetrySessions());
      if (syncResult.sessions.length > 0) {
        const cloudRes = await healmoApi.getTelemetrySessions().catch(() => null);
        if (cloudRes?.data?.sessions) {
          setCloudSessions(cloudRes.data.sessions);
        }
      }
      setUnreadCount((c) => c + 1);
      onSessionSynced?.();
      showToast(
        "جلسه تمرینی در حافظه محلی گوشی ذخیره و با ابر همگام‌سازی شد.",
        "success"
      );
      engineRef.current = null;
      sessionStartIsoRef.current = null;
      setStreamStatus("idle");
      setSnapshot(buildInitialSnapshot(selectedMode));
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? `${err.message} (جلسه در حافظه محلی گوشی محفوظ ماند)`
          : "جلسه در حافظه محلی گوشی ذخیره شد و در اتصال بعدی همگام‌سازی می‌شود.",
        "info"
      );
      engineRef.current = null;
      setStreamStatus("idle");
    } finally {
      setSavingSession(false);
    }
  };

  const handleManualCloudSync = async () => {
    setSyncingCloud(true);
    try {
      const res = await flushPendingTelemetryToCloud((req) =>
        healmoApi.syncTelemetrySessions(req)
      );
      await refreshVaultAndCloud();
      if (res.syncedCount > 0) {
        showToast(
          `${toPersianDigits(res.syncedCount)} جلسه از حافظه گوشی به ابر منتقل شد.`,
          "success"
        );
        onSessionSynced?.();
      } else {
        showToast("تمام جلسات محلی شما همگام‌سازی شده‌اند.", "info");
      }
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? err.message
          : "همگام‌سازی ابری موقتاً در دسترس نیست.",
        "error"
      );
    } finally {
      setSyncingCloud(false);
    }
  };

  const openSosModal = (
    overrideTrigger?: "manual" | "sensor_impact" | "hr_anomaly",
    prefillDesc?: string
  ) => {
    if (!sensorsGranted) {
      showToast(
        "برای پیوست خودکار داده‌های حسگر به گزارش آسیب، ابتدا مجوز حسگرها را فعال کنید.",
        "error"
      );
      return;
    }
    setTriggerType(
      overrideTrigger ||
        (snapshot.lastAlert?.type ?? "manual")
    );
    setSosDescription(
      prefillDesc ||
        snapshot.anomalySummary ||
        `احساس درد ناگهانی حین ${modeCfg.title} (${sportInput})`
    );
    setLastDispatchedGear([]);
    setSosOpen(true);
  };

  const handleSubmitSos = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedDoctorId) {
      showToast("لطفاً یک پزشک ورزشی را انتخاب کنید.", "error");
      return;
    }
    if (!sosDescription.trim()) {
      showToast("لطفاً شرح کوتاهی از وضعیت آسیب بنویسید.", "error");
      return;
    }

    setSendingSos(true);
    const localInjId = `local-inj-${Date.now()}`;
    const payload = {
      doctor_user_id: selectedDoctorId,
      client_local_id: localInjId,
      training_mode: selectedMode,
      sport: sportInput.trim() || modeCfg.defaultSport,
      injured_area: injuredArea,
      severity,
      pain_level: painLevel,
      trigger_type: triggerType,
      description: sosDescription.trim(),
      peak_g_force: snapshot.peakGForce,
      hr_at_incident: snapshot.hr,
      gps_lat: snapshot.lat,
      gps_lng: snapshot.lng,
      attached_telemetry: {
        training_mode: selectedMode,
        avg_hr: snapshot.avgHr,
        max_hr: snapshot.maxHr,
        est_spo2: snapshot.spo2,
        peak_g_force: snapshot.peakGForce,
        duration_sec: snapshot.elapsedSec,
        vital_samples: snapshot.vitalSamples,
      },
      attached_health_snapshot: {
        age: healthProfile?.age ?? 28,
        weight_kg: healthProfile?.weight_kg ?? 74,
        resting_hr: healthProfile?.resting_hr ?? 60,
        max_hr: healthProfile?.max_hr ?? 188,
        bmi: healthProfile?.bmi ?? 23.5,
      },
    };

    try {
      await saveLocalInjuryReport(payload, localInjId, "pending_sync");
      const { data } = await healmoApi.reportInjury(payload);
      await markInjurySynced(localInjId, data.injury_report.id);
      setLastDispatchedGear(data.recommended_gear || []);
      setUnreadCount((c) => c + 1);
      await refreshVaultAndCloud();
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? err.message
          : "گزارش آسیب در حافظه گوشی ذخیره شد.",
        "info"
      );
    } finally {
      setSendingSos(false);
    }
  };

  const handleAddGearToCart = async (item: WorkoutGearItem) => {
    await addGearToCart(item, 1);
    showToast(`«${item.name}» به سبد خرید تجهیزات اضافه شد.`, "success");
  };

  const pendingSyncCount = useMemo(
    () => localSessions.filter((s) => s.sync_status === "pending_sync").length,
    [localSessions]
  );

  // Merge local & cloud telemetry history cleanly by client_local_id
  const mergedHistory = useMemo(() => {
    const byId = new Map<
      string,
      {
        id: string;
        title: string;
        sport: string;
        mode: string;
        duration_sec: number;
        avg_hr: number;
        peak_g_force: number;
        strain_score: number;
        anomaly_detected: boolean;
        synced: boolean;
      }
    >();

    for (const c of cloudSessions) {
      byId.set(c.client_local_id || `srv-${c.id}`, {
        id: c.client_local_id || `srv-${c.id}`,
        title: c.title,
        sport: c.sport,
        mode: c.training_mode,
        duration_sec: c.duration_sec,
        avg_hr: c.avg_hr,
        peak_g_force: c.peak_g_force,
        strain_score: c.strain_score,
        anomaly_detected: c.anomaly_detected,
        synced: true,
      });
    }

    for (const l of localSessions) {
      const existing = byId.get(l.client_local_id);
      if (!existing || l.sync_status === "pending_sync") {
        byId.set(l.client_local_id, {
          id: l.client_local_id,
          title: l.title,
          sport: l.sport,
          mode: l.training_mode,
          duration_sec: l.duration_sec,
          avg_hr: l.avg_hr,
          peak_g_force: l.peak_g_force,
          strain_score: l.strain_score,
          anomaly_detected: l.anomaly_detected,
          synced: l.sync_status === "synced",
        });
      }
    }

    return Array.from(byId.values()).slice(0, 6);
  }, [cloudSessions, localSessions]);

  // Live Sparkline Points
  const sparklineCoords = useMemo(() => {
    const samples =
      snapshot.vitalSamples.length >= 2
        ? snapshot.vitalSamples.slice(-24)
        : [
            { timestamp_sec: 0, hr: snapshot.hr, spo2: snapshot.spo2, g_force: snapshot.gForce },
            { timestamp_sec: 3, hr: snapshot.hr, spo2: snapshot.spo2, g_force: snapshot.gForce },
          ];
    const hrs = samples.map((s) => s.hr);
    const minHr = Math.min(...hrs, 80);
    const maxHr = Math.max(...hrs, effectiveSafeMaxHr);
    const w = 320;
    const h = 76;
    const hrPoints = samples
      .map((s, i) => {
        const x = (i / Math.max(1, samples.length - 1)) * w;
        const y =
          h - 10 - ((s.hr - minHr) / Math.max(10, maxHr - minHr)) * (h - 20);
        return `${x.toFixed(1)},${y.toFixed(1)}`;
      })
      .join(" ");
    const gPoints = samples
      .map((s, i) => {
        const x = (i / Math.max(1, samples.length - 1)) * w;
        const y = h - 8 - (Math.min(3.5, s.g_force) / 3.5) * (h - 16);
        return `${x.toFixed(1)},${y.toFixed(1)}`;
      })
      .join(" ");
    return { hrPoints, gPoints, w, h };
  }, [effectiveSafeMaxHr, snapshot.gForce, snapshot.hr, snapshot.spo2, snapshot.vitalSamples]);

  const showAnomalyBanner =
    sensorsGranted &&
    !alertDismissed &&
    (snapshot.anomalyDetected || snapshot.lastAlert !== null);

  return (
    <div className="space-y-5 healmo-fade-up">
      {/* 1. STRICT SENSOR PERMISSION GATE */}
      <section className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none">
        {!sensorsGranted ? (
          <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-5">
            <div className="space-y-3 flex-1">
              <div className="inline-flex items-center gap-1.5 rounded-full bg-amber-50 border border-amber-300 px-3 py-1 text-[11px] font-extrabold text-amber-800 dark:bg-amber-500/15 dark:border-amber-400/30 dark:text-amber-300">
                <Lock className="w-3.5 h-3.5" />
                <span>دروازه مجوز حسگرهای گوشی (پایش زنده قفل است)</span>
              </div>
              <h2 className="text-lg sm:text-xl font-extrabold text-[#0F172A] dark:text-white">
                برای پایش لحظه‌ای سلامت و تشخیص ضربه، دسترسی حسگرها را فعال کنید
              </h2>
              <p className="text-xs sm:text-sm text-[#475569] dark:text-[#9CA3AF] leading-relaxed">
                هیلمو بدون اجازه صریح شما هیچ داده‌ای از حسگرهای گوشی جمع‌آوری نمی‌کند. پس از تایید، پایش ۶ حالت تمرینی، ذخیره دوگانه گوشی + ابر و ارسال تله‌متری آسیب به پزشک باز می‌شود.
              </p>

              <div className="grid grid-cols-2 sm:grid-cols-4 gap-2 pt-1">
                {[
                  { label: "موقعیت مکانی GPS", icon: Compass },
                  { label: "شتاب‌سنج و ژیروسکوپ", icon: Activity },
                  { label: "گام‌شمار و فعالیت", icon: Footprints },
                  { label: "ضربان قلب و SpO2", icon: HeartPulse },
                ].map((item) => {
                  const Icon = item.icon;
                  return (
                    <div
                      key={item.label}
                      className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 py-2 flex items-center gap-2 text-[11px] font-bold text-[#334155] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                    >
                      <Icon className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636] shrink-0" />
                      <span className="truncate">{item.label}</span>
                    </div>
                  );
                })}
              </div>
            </div>

            <div className="shrink-0 flex flex-col items-stretch sm:items-end gap-2">
              <button
                type="button"
                data-testid="grant-sensors-btn"
                disabled={requestingPerms}
                onClick={() => void handleGrantPermissions()}
                className="h-12 px-6 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 active:scale-[0.98] transition disabled:opacity-60 inline-flex items-center justify-center gap-2"
              >
                <Unlock className="w-4 h-4" />
                <span>
                  {requestingPerms
                    ? "در حال دریافت مجوز..."
                    : "اعطای مجوز حسگرها و فعال‌سازی پایش زنده"}
                </span>
              </button>
              <span className="text-[10.5px] text-[#64748B] dark:text-[#8A909B] text-center sm:text-end">
                داده حسگر ابتدا در حافظه امن دستگاه ذخیره می‌شود
              </span>
            </div>
          </div>
        ) : (
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]">
                <ShieldCheck className="w-3.5 h-3.5" />
                <span>حسگرهای گوشی متصل و فعال</span>
              </span>
              {[
                { key: "location", label: "GPS", active: permissions.location },
                { key: "motion", label: "شتاب‌سنج", active: permissions.motion },
                { key: "activity", label: "گام‌شمار", active: permissions.activity },
                { key: "heart_rate", label: "ضربان قلب", active: permissions.heart_rate },
              ].map((s) => (
                <span
                  key={s.key}
                  className={`rounded-full px-2.5 py-0.5 text-[10.5px] font-bold border ${
                    s.active
                      ? "bg-[#F8FAFC] border-[#CBD5E1] text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/15 dark:text-white"
                      : "bg-slate-100 border-slate-200 text-slate-400 dark:bg-white/5 dark:border-white/5 dark:text-slate-500"
                  }`}
                >
                  {s.label} {s.active ? "✓" : "—"}
                </span>
              ))}
            </div>

            <button
              type="button"
              onClick={() => void handleRevokePermissions()}
              className="h-8 px-3 rounded-full border border-[#E2E8F0] text-[11px] font-bold text-[#64748B] hover:text-rose-600 hover:border-rose-300 transition dark:border-white/10 dark:text-[#9CA3AF] dark:hover:text-rose-400"
            >
              لغو مجوز حسگرها
            </button>
          </div>
        )}
      </section>

      {/* 2. 6-MODE SELECTOR + DOCTOR REHAB SAFE CAPS */}
      <section className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white">
              انتخاب حالت تمرینی هوشمند ({toPersianDigits(6)} حالت تخصصی)
            </h3>
            <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
              آستانه هشدار ضربان قلب، G-Force ضربه و تجهیزات پیشنهادی متناسب با حالت انتخابی تنظیم می‌شود.
            </p>
          </div>

          {activeRehabCase && (
            <div className="inline-flex items-center gap-2 rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2 text-xs font-extrabold text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/35 dark:text-rose-200">
              <Stethoscope className="w-4 h-4 shrink-0" />
              <span>
                محدودیت ایمن پزشک ({activeRehabCase.injured_area}): سقف ضربان{" "}
                {toPersianDigits(effectiveSafeMaxHr)} | سقف شتاب{" "}
                {formatPersianDecimal(effectiveSafeMaxG, 1)}G
              </span>
            </div>
          )}
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
          {TRAINING_MODE_CONFIGS.map((m) => {
            const active = selectedMode === m.id;
            const isRehabMode = m.id === "rehab_physio";
            return (
              <button
                key={m.id}
                type="button"
                onClick={() => handleModeSelect(m.id)}
                className={`rounded-2xl border p-3.5 text-start transition space-y-1.5 ${
                  active
                    ? "bg-[#ECFCCB]/75 border-[#65A30D] shadow-sm dark:bg-[#C7F636]/15 dark:border-[#C7F636]"
                    : "bg-[#F8FAFC] border-[#E2E8F0] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:hover:border-white/20"
                }`}
              >
                <div className="flex items-center justify-between gap-2">
                  <span
                    className={`text-xs sm:text-[13px] font-extrabold ${
                      active
                        ? "text-[#365314] dark:text-[#C7F636]"
                        : "text-[#0F172A] dark:text-white"
                    }`}
                  >
                    {m.title}
                  </span>
                  <span
                    className="w-2.5 h-2.5 rounded-full shrink-0"
                    style={{ backgroundColor: m.accentHex }}
                  />
                </div>
                <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] line-clamp-2 leading-relaxed">
                  {m.subtitle}
                </p>
                <div className="flex items-center justify-between pt-1 text-[10px] font-bold text-[#64748B] dark:text-[#8A909B]">
                  <span>{m.targetZone}</span>
                  <span>
                    سقف:{" "}
                    {toPersianDigits(
                      isRehabMode && activeRehabCase?.safe_max_hr
                        ? Math.min(m.defaultSafeMaxHr, activeRehabCase.safe_max_hr)
                        : m.defaultSafeMaxHr
                    )}{" "}
                    ضربه
                  </span>
                </div>
              </button>
            );
          })}
        </div>
      </section>

      {/* 3. AUTO IMPACT / ANOMALY ALERT BANNER */}
      {showAnomalyBanner && (
        <section
          role="alert"
          className="rounded-[24px] bg-rose-600 text-white p-4 sm:p-5 shadow-xl flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 animate-pulse"
        >
          <div className="flex items-start gap-3">
            <span className="w-10 h-10 rounded-2xl bg-white/20 flex items-center justify-center shrink-0">
              <AlertTriangle className="w-5 h-5" />
            </span>
            <div>
              <h4 className="text-sm font-black">
                هشدار ایمنی حسگر: احتمال ضربه یا فشار غیرطبیعی!
              </h4>
              <p className="text-xs text-rose-50 mt-0.5">
                {toPersianDigits(
                  snapshot.lastAlert?.message || snapshot.anomalySummary
                )}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={() =>
                openSosModal(
                  snapshot.lastAlert?.type || "sensor_impact",
                  snapshot.lastAlert?.message || snapshot.anomalySummary
                )
              }
              className="h-10 px-4 rounded-full bg-white text-rose-700 text-xs font-extrabold hover:bg-rose-50 transition"
            >
              ارسال فوری به پزشک
            </button>
            <button
              type="button"
              onClick={() => setAlertDismissed(true)}
              className="h-10 px-3 rounded-full bg-rose-700/80 text-white text-xs font-bold hover:bg-rose-800 transition"
            >
              ادامه با احتیاط
            </button>
          </div>
        </section>
      )}

      {/* 4. LIVE TRAINING TELEMETRY COCKPIT + DUAL LOCAL/CLOUD SYNC */}
      <section className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-5 relative overflow-hidden">
        {!sensorsGranted && (
          <div className="rounded-2xl bg-[#F8FAFC] border border-dashed border-[#CBD5E1] p-4 flex items-center justify-between gap-3 dark:bg-[#1A1D24] dark:border-white/15">
            <div className="flex items-center gap-2.5 text-xs font-bold text-[#475569] dark:text-[#CBD5E1]">
              <Lock className="w-4 h-4 text-amber-500 shrink-0" />
              <span>
                کاکپیت پایش زنده، تست سقوط/ضربه و دکمه SOS پس از اعطای مجوز حسگرها باز می‌شوند.
              </span>
            </div>
            <button
              type="button"
              onClick={() => void handleGrantPermissions()}
              className="shrink-0 h-8 px-3.5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-[11px] font-extrabold"
            >
              باز کردن قفل
            </button>
          </div>
        )}

        {/* Header + Session Title / Sport */}
        <div className="flex flex-col lg:flex-row lg:items-center lg:justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <span
              className={`w-9 h-9 rounded-2xl flex items-center justify-center ${
                streamStatus === "running"
                  ? "bg-[#C7F636] text-[#0B0C0E]"
                  : "bg-[#F1F5F9] text-[#475569] dark:bg-[#1A1D24] dark:text-[#C7F636]"
              }`}
            >
              <Radio
                className={`w-4 h-4 ${
                  streamStatus === "running" ? "animate-ping" : ""
                }`}
              />
            </span>
            <div>
              <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white">
                کاکپیت تله‌متری زنده: {modeCfg.title}
              </h3>
              <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF]">
                {modeCfg.sensorFocus} • سقف ایمن: {toPersianDigits(effectiveSafeMaxHr)} ضربه / {formatPersianDecimal(effectiveSafeMaxG, 1)}G
              </p>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-2 sm:w-[340px]">
            <input
              type="text"
              value={sessionTitle}
              disabled={!sensorsGranted || streamStatus === "running"}
              onChange={(e) => setSessionTitle(e.target.value)}
              placeholder="عنوان جلسه"
              className="h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] disabled:opacity-50 dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
            <input
              type="text"
              value={sportInput}
              disabled={!sensorsGranted || streamStatus === "running"}
              onChange={(e) => setSportInput(e.target.value)}
              placeholder="رشته ورزشی"
              className="h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] disabled:opacity-50 dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>
        </div>

        {/* Live Telemetry Metric Cards */}
        <div
          className={`grid grid-cols-2 sm:grid-cols-4 lg:grid-cols-7 gap-2.5 transition-opacity ${
            sensorsGranted ? "opacity-100" : "opacity-45 pointer-events-none select-none"
          }`}
        >
          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] block">
              زمان جلسه
            </span>
            <strong className="text-lg font-black text-[#0F172A] dark:text-white mt-0.5 block">
              {formatDurationClock(snapshot.elapsedSec)}
            </strong>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1">
              <HeartPulse
                className={`w-3.5 h-3.5 text-rose-500 ${
                  streamStatus === "running" ? "animate-pulse" : ""
                }`}
              />
              <span>ضربان قلب</span>
            </span>
            <strong
              className={`text-lg font-black mt-0.5 block ${
                snapshot.hr >= effectiveSafeMaxHr
                  ? "text-rose-600 dark:text-rose-400"
                  : "text-[#0F172A] dark:text-white"
              }`}
            >
              {toPersianDigits(snapshot.hr)}{" "}
              <span className="text-[10px] font-bold text-[#64748B]">BPM</span>
            </strong>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1">
              <Wind className="w-3.5 h-3.5 text-sky-500" />
              <span>اکسیژن خون</span>
            </span>
            <strong className="text-lg font-black text-[#0F172A] dark:text-white mt-0.5 block">
              {formatPersianDecimal(snapshot.spo2, 1)}٪
            </strong>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1">
              <Zap className="w-3.5 h-3.5 text-amber-500" />
              <span>شتاب (اوج)</span>
            </span>
            <strong
              className={`text-lg font-black mt-0.5 block ${
                snapshot.peakGForce >= effectiveSafeMaxG
                  ? "text-rose-600 dark:text-rose-400"
                  : "text-[#0F172A] dark:text-white"
              }`}
            >
              {formatPersianDecimal(snapshot.gForce, 2)}{" "}
              <span className="text-[10px] font-bold text-[#64748B]">
                ({formatPersianDecimal(snapshot.peakGForce, 2)}G)
              </span>
            </strong>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] block">
              ریتم ({modeCfg.cadenceUnit})
            </span>
            <strong className="text-lg font-black text-[#0F172A] dark:text-white mt-0.5 block">
              {toPersianDigits(snapshot.cadence)}
            </strong>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1">
              <Footprints className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
              <span>گام / مسافت</span>
            </span>
            <strong className="text-sm sm:text-base font-black text-[#0F172A] dark:text-white mt-1 block">
              {formatPersianNumber(snapshot.stepsCount)} •{" "}
              {formatPersianDecimal(snapshot.distanceKm, 2)} ک‌م
            </strong>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] flex items-center gap-1">
              <Flame className="w-3.5 h-3.5 text-orange-500" />
              <span>کالری / فشار</span>
            </span>
            <strong className="text-sm sm:text-base font-black text-[#0F172A] dark:text-white mt-1 block">
              {toPersianDigits(snapshot.caloriesKcal)} ک •{" "}
              {toPersianDigits(snapshot.strainScore)}/۱۰۰
            </strong>
          </div>
        </div>

        {/* Live Vital Curve Sparkline + Controls */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-center">
          <div className="lg:col-span-5 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <div className="flex items-center justify-between text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] mb-1.5">
              <span>نمودار لحظه‌ای ضربان و شتاب G</span>
              <span className="flex items-center gap-2">
                <span className="inline-flex items-center gap-1 text-rose-500">
                  <span className="w-2 h-2 rounded-full bg-rose-500" /> HR
                </span>
                <span className="inline-flex items-center gap-1 text-[#4D7C0F] dark:text-[#C7F636]">
                  <span className="w-2 h-2 rounded-full bg-[#84CC16] dark:bg-[#C7F636]" /> G
                </span>
              </span>
            </div>
            <svg
              viewBox={`0 0 ${sparklineCoords.w} ${sparklineCoords.h}`}
              className="w-full h-[76px] overflow-visible"
            >
              <polyline
                fill="none"
                stroke="#F43F5E"
                strokeWidth="2.4"
                strokeLinecap="round"
                strokeLinejoin="round"
                points={sparklineCoords.hrPoints}
              />
              <polyline
                fill="none"
                stroke="#84CC16"
                strokeWidth="2"
                strokeDasharray="4 3"
                strokeLinecap="round"
                strokeLinejoin="round"
                points={sparklineCoords.gPoints}
              />
            </svg>
          </div>

          {/* Primary Action Controls */}
          <div className="lg:col-span-7 flex flex-wrap items-center gap-2.5">
            {streamStatus === "idle" && (
              <button
                type="button"
                disabled={!sensorsGranted}
                onClick={handleStartStream}
                className="flex-1 min-w-[160px] h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-45 inline-flex items-center justify-center gap-2"
              >
                <Play className="w-4 h-4 fill-current" />
                <span>شروع پایش زنده</span>
              </button>
            )}

            {streamStatus === "running" && (
              <>
                <button
                  type="button"
                  onClick={handlePauseStream}
                  className="h-11 px-5 rounded-full bg-amber-500 text-white text-xs sm:text-sm font-extrabold hover:brightness-95 transition inline-flex items-center justify-center gap-2"
                >
                  <Pause className="w-4 h-4" />
                  <span>توقف موقت</span>
                </button>
                <button
                  type="button"
                  disabled={savingSession}
                  onClick={() => void handleSaveAndSyncSession()}
                  className="flex-1 min-w-[160px] h-11 rounded-full bg-[#0F172A] text-white text-xs sm:text-sm font-extrabold hover:opacity-95 transition disabled:opacity-50 inline-flex items-center justify-center gap-2 dark:bg-[#0066FF]"
                >
                  <Square className="w-3.5 h-3.5 fill-current" />
                  <span>
                    {savingSession
                      ? "در حال ذخیره..."
                      : "پایان و ذخیره در گوشی و ابر"}
                  </span>
                </button>
              </>
            )}

            {streamStatus === "paused" && (
              <>
                <button
                  type="button"
                  onClick={handleStartStream}
                  className="h-11 px-5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2"
                >
                  <Play className="w-4 h-4" />
                  <span>ادامه</span>
                </button>
                <button
                  type="button"
                  disabled={savingSession}
                  onClick={() => void handleSaveAndSyncSession()}
                  className="flex-1 min-w-[160px] h-11 rounded-full bg-[#0F172A] text-white text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2 dark:bg-[#0066FF]"
                >
                  <CheckCircle2 className="w-4 h-4 text-[#C7F636]" />
                  <span>ذخیره در گوشی و ابر</span>
                </button>
              </>
            )}

            <button
              type="button"
              disabled={!sensorsGranted}
              onClick={handleSimulateImpact}
              className="h-11 px-4 rounded-full border border-amber-300 bg-amber-50 text-amber-800 text-xs font-extrabold hover:bg-amber-100 transition disabled:opacity-45 inline-flex items-center gap-1.5 dark:bg-amber-500/15 dark:border-amber-400/30 dark:text-amber-300"
            >
              <Zap className="w-3.5 h-3.5" />
              <span>تست ضربه/سقوط حسگر</span>
            </button>

            <button
              type="button"
              data-testid="sos-injury-btn"
              disabled={!sensorsGranted}
              onClick={() => openSosModal()}
              className="h-11 px-4 rounded-full bg-rose-600 text-white text-xs font-extrabold hover:bg-rose-700 transition disabled:opacity-45 inline-flex items-center gap-1.5 shadow-sm"
            >
              <ShieldAlert className="w-4 h-4" />
              <span>دچار آسیب شدم — ارسال فوری به پزشک</span>
            </button>
          </div>
        </div>

        {/* Dual Local + Cloud Sync Status Strip */}
        <div className="pt-4 border-t border-[#E2E8F0] dark:border-white/[0.08] space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2.5">
            <div className="flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-3 py-1 text-[11px] font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white">
                <HardDrive className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
                <span>
                  حافظه محلی گوشی ✓ ({toPersianDigits(localSessions.length)} جلسه)
                </span>
              </span>

              <span
                className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-[11px] font-bold ${
                  pendingSyncCount > 0
                    ? "bg-amber-50 border-amber-300 text-amber-800 dark:bg-amber-500/15 dark:border-amber-400/30 dark:text-amber-300"
                    : "bg-[#ECFCCB] border-[#BEF264] text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]"
                }`}
              >
                <Cloud className="w-3.5 h-3.5" />
                <span>
                  {pendingSyncCount > 0
                    ? `در انتظار همگام‌سازی ابری (${toPersianDigits(pendingSyncCount)} مورد)`
                    : "همگام‌سازی ابری ✓"}
                </span>
              </span>
            </div>

            <button
              type="button"
              disabled={syncingCloud}
              onClick={() => void handleManualCloudSync()}
              className="h-8 px-3.5 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-[11px] font-extrabold text-[#0F172A] hover:border-[#84CC16] transition disabled:opacity-50 inline-flex items-center gap-1.5 dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
            >
              <CloudUpload className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
              <span>
                {syncingCloud ? "در حال همگام‌سازی..." : "همگام‌سازی ابری الان"}
              </span>
            </button>
          </div>

          {mergedHistory.length > 0 && (
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-2.5">
              {mergedHistory.map((item) => (
                <div
                  key={item.id}
                  className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 flex items-center justify-between gap-2 dark:bg-[#1A1D24] dark:border-white/[0.06]"
                >
                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5">
                      <span className="text-[10px] font-extrabold text-[#4D7C0F] dark:text-[#C7F636]">
                        {MODE_LABEL_MAP[item.mode] || item.mode}
                      </span>
                      {item.anomaly_detected && (
                        <span className="rounded-full bg-rose-100 text-rose-700 px-1.5 py-0.5 text-[9.5px] font-extrabold dark:bg-rose-500/20 dark:text-rose-300">
                          هشدار ضربه
                        </span>
                      )}
                    </div>
                    <h4 className="text-xs font-extrabold text-[#0F172A] dark:text-white truncate mt-0.5">
                      {item.title}
                    </h4>
                    <p className="text-[10.5px] text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
                      {formatDurationClock(item.duration_sec)} • ضربان{" "}
                      {toPersianDigits(item.avg_hr)} • اوج{" "}
                      {formatPersianDecimal(item.peak_g_force, 2)}G
                    </p>
                  </div>

                  <span
                    className={`shrink-0 rounded-full px-2 py-0.5 text-[10px] font-extrabold ${
                      item.synced
                        ? "bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/15 dark:text-[#C7F636]"
                        : "bg-amber-100 text-amber-800 dark:bg-amber-500/20 dark:text-amber-300"
                    }`}
                  >
                    {item.synced ? "ابری ✓" : "محلی"}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* 5. CONTEXTUAL WORKOUT GEAR SHELF */}
      <section className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
        <div className="flex items-center justify-between gap-3">
          <div>
            <div className="inline-flex items-center gap-1.5 text-[11px] font-extrabold text-[#3F6212] dark:text-[#C7F636]">
              <ShoppingBag className="w-3.5 h-3.5" />
              <span>تجهیزات پیشنهادی برای این حالت تمرینی</span>
            </div>
            <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white mt-0.5">
              محافظ‌ها و سنسورهای متناسب با {modeCfg.title}
            </h3>
          </div>

          <Link
            href={`/care?tab=gear&mode=${selectedMode}`}
            className="shrink-0 h-9 px-3.5 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-xs font-extrabold text-[#0F172A] hover:border-[#84CC16] inline-flex items-center gap-1.5 transition dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
          >
            <span>مشاهده فروشگاه</span>
          </Link>
        </div>

        {gearLoading ? (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            {[1, 2, 3].map((n) => (
              <div
                key={n}
                className="h-44 rounded-2xl bg-[#F8FAFC] dark:bg-[#1A1D24] animate-pulse"
              />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            {modeGear.slice(0, 3).map((item) => (
              <article
                key={item.id}
                className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 flex flex-col justify-between gap-3 dark:bg-[#1A1D24] dark:border-white/[0.07]"
              >
                <div className="flex items-start gap-3">
                  <img
                    src={resolveImageUrl(item.image_url, "activity", item.sport)}
                    alt={item.name}
                    className="w-16 h-16 rounded-xl object-cover border border-[#E2E8F0] dark:border-white/10 shrink-0"
                  />
                  <div className="min-w-0">
                    <span className="text-[10px] font-extrabold text-[#4D7C0F] dark:text-[#C7F636]">
                      {item.brand} • {item.badge_label}
                    </span>
                    <h4 className="text-xs font-extrabold text-[#0F172A] dark:text-white line-clamp-2 mt-0.5">
                      {item.name}
                    </h4>
                  </div>
                </div>

                <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] line-clamp-2 leading-relaxed">
                  {toPersianDigits(item.why_needed)}
                </p>

                <div className="flex items-center justify-between gap-2 pt-2 border-t border-[#E2E8F0] dark:border-white/[0.06]">
                  <span className="text-xs font-black text-[#0F172A] dark:text-white">
                    {toPersianDigits(item.price_label || formatToman(item.price_toman))}
                  </span>
                  <button
                    type="button"
                    onClick={() => void handleAddGearToCart(item)}
                    className="h-8 px-3 rounded-full bg-[#C7F636] text-[#0B0C0E] text-[11px] font-extrabold hover:brightness-95 transition"
                  >
                    افزودن به سبد خرید
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      {/* SOS INJURY DISPATCH MODAL */}
      {sosOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/65 backdrop-blur-sm p-0 md:p-4"
          onClick={() => setSosOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="ارسال فوری گزارش آسیب به پزشک"
        >
          <div
            className="w-full max-w-xl max-h-[90dvh] overflow-y-auto rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] shadow-2xl p-5 sm:p-6 space-y-4 dark:bg-[#14161A] dark:border-white/10"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-3">
              <div className="flex items-center gap-2.5">
                <span className="w-10 h-10 rounded-2xl bg-rose-100 text-rose-600 flex items-center justify-center dark:bg-rose-500/20 dark:text-rose-300">
                  <ShieldAlert className="w-5 h-5" />
                </span>
                <div>
                  <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white">
                    ارسال فوری گزارش آسیب به پزشک ورزشی
                  </h3>
                  <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF]">
                    ضربان {toPersianDigits(snapshot.hr)} BPM • اوج شتاب{" "}
                    {formatPersianDecimal(snapshot.peakGForce, 2)}G • پیوست خودکار تله‌متری
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSosOpen(false)}
                aria-label="بستن"
                className="w-8 h-8 rounded-full bg-[#F1F5F9] text-[#475569] flex items-center justify-center dark:bg-white/10 dark:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSubmitSos} className="space-y-3.5">
              <div>
                <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1.5">
                  انتخاب پزشک ورزشی
                </label>
                <select
                  value={selectedDoctorId}
                  onChange={(e) => setSelectedDoctorId(Number(e.target.value))}
                  className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                >
                  {doctors.map((d) => (
                    <option key={d.user_id} value={d.user_id}>
                      {d.full_name} — {d.specialty} ({d.city})
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1.5">
                  ناحیه آسیب‌دیده
                </label>
                <div className="flex flex-wrap gap-1.5">
                  {INJURED_AREAS.map((area) => (
                    <button
                      key={area}
                      type="button"
                      onClick={() => setInjuredArea(area)}
                      className={`px-3 py-1.5 rounded-full border text-xs font-bold transition ${
                        injuredArea === area
                          ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                          : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                      }`}
                    >
                      {area}
                    </button>
                  ))}
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1.5">
                    شدت آسیب
                  </label>
                  <div className="grid grid-cols-3 gap-1.5">
                    {(
                      [
                        { id: "mild", label: "خفیف" },
                        { id: "moderate", label: "متوسط" },
                        { id: "severe", label: "شدید" },
                      ] as const
                    ).map((s) => (
                      <button
                        key={s.id}
                        type="button"
                        onClick={() => setSeverity(s.id)}
                        className={`h-9 rounded-xl border text-xs font-bold transition ${
                          severity === s.id
                            ? "bg-rose-600 border-rose-500 text-white"
                            : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                        }`}
                      >
                        {s.label}
                      </button>
                    ))}
                  </div>
                </div>

                <div>
                  <div className="flex items-center justify-between text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1.5">
                    <span>سطح درد</span>
                    <span className="text-rose-600 dark:text-rose-400">
                      {toPersianDigits(painLevel)} از ۱۰
                    </span>
                  </div>
                  <input
                    type="range"
                    min={1}
                    max={10}
                    value={painLevel}
                    onChange={(e) => setPainLevel(Number(e.target.value))}
                    className="w-full accent-rose-600"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1.5">
                  شرح حادثه و علائم
                </label>
                <textarea
                  rows={3}
                  value={sosDescription}
                  onChange={(e) => setSosDescription(e.target.value)}
                  className="w-full rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                />
              </div>

              <button
                type="submit"
                disabled={sendingSos}
                className="w-full h-11 rounded-full bg-rose-600 text-white text-xs sm:text-sm font-extrabold hover:bg-rose-700 transition disabled:opacity-60 inline-flex items-center justify-center gap-2"
              >
                <Stethoscope className="w-4 h-4" />
                <span>
                  {sendingSos
                    ? "در حال ارسال به پزشک..."
                    : "ثبت و ارسال پرونده به پزشک"}
                </span>
              </button>

              {lastDispatchedGear.length > 0 && (
                <div className="rounded-2xl bg-[#ECFCCB]/70 border border-[#BEF264] p-3 space-y-2 dark:bg-[#C7F636]/10 dark:border-[#C7F636]/30">
                  <div className="flex items-center gap-1.5 text-xs font-extrabold text-[#3F6212] dark:text-[#C7F636]">
                    <Sparkles className="w-4 h-4" />
                    <span>تجهیزات محافظتی پیشنهادی برای این آسیب:</span>
                  </div>
                  <div className="space-y-1.5">
                    {lastDispatchedGear.map((g) => (
                      <div
                        key={g.id}
                        className="flex items-center justify-between gap-2 text-xs"
                      >
                        <span className="font-bold text-[#0F172A] dark:text-white truncate">
                          {g.name}
                        </span>
                        <button
                          type="button"
                          onClick={() => void handleAddGearToCart(g)}
                          className="shrink-0 px-2.5 py-1 rounded-full bg-[#C7F636] text-[#0B0C0E] text-[10.5px] font-extrabold"
                        >
                          افزودن به سبد
                        </button>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
