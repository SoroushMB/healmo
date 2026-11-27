"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Activity,
  BadgeCheck,
  Check,
  CheckCircle2,
  ClipboardList,
  HeartPulse,
  Minus,
  PackageCheck,
  Plus,
  Search,
  ShieldAlert,
  ShoppingBag,
  ShoppingCart,
  Sparkles,
  Star,
  Stethoscope,
  Trash2,
  Truck,
} from "lucide-react";
import { useHealmo } from "@/components/HealmoProvider";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import {
  clearGearCart,
  listLocalInjuryReports,
  listLocalTelemetrySessions,
  loadGearCart,
  markInjurySynced,
  saveGearCart,
  saveLocalInjuryReport,
} from "@/lib/local-vault";
import {
  CITY_OPTIONS,
  formatDurationClock,
  formatPersianDecimal,
  formatToman,
  SURVEY_SPORT_OPTIONS,
  toEnglishDigits,
  toPersianDigits,
} from "@/lib/persian";
import { TRAINING_MODE_CONFIGS } from "@/lib/sensors";
import type {
  CartItem,
  DoctorProfile,
  GearOrder,
  InjuryCaseStatus,
  InjuryReport,
  InjurySeverity,
  LocalInjuryReport,
  LocalTelemetrySession,
  TelemetrySession,
  TrainingModeId,
  VitalSample,
  WorkoutGearItem,
} from "@/lib/types";

type CareTab = "injuries" | "gear" | "doctor";

const INJURED_AREAS = [
  "زانو",
  "مچ پا",
  "شانه و آرنج",
  "کمر",
  "همسترینگ",
  "سایر",
] as const;

const INJURY_FILTER_TAGS = [
  "همه",
  "زانو",
  "مچ پا",
  "شانه و آرنج",
  "کمر",
  "پایش ضربان",
] as const;

const MODE_LABEL_MAP: Record<string, string> = Object.fromEntries(
  TRAINING_MODE_CONFIGS.map((m) => [m.id, m.title])
);

const STATUS_BADGE: Record<
  string,
  { label: string; cls: string }
> = {
  pending_review: {
    label: "در انتظار بررسی پزشک",
    cls: "bg-amber-50 border-amber-300 text-amber-800 dark:bg-amber-500/15 dark:border-amber-400/30 dark:text-amber-300",
  },
  in_rehab: {
    label: "در حال بازتوانی ایمن",
    cls: "bg-[#ECFCCB] border-[#BEF264] text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]",
  },
  urgent_visit: {
    label: "مراجعه حضوری فوری",
    cls: "bg-rose-50 border-rose-300 text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/35 dark:text-rose-300",
  },
  resolved: {
    label: "بهبودیافته",
    cls: "bg-emerald-50 border-emerald-300 text-emerald-700 dark:bg-emerald-500/15 dark:border-emerald-500/35 dark:text-emerald-300",
  },
};

const SEVERITY_LABEL: Record<string, string> = {
  mild: "خفیف",
  moderate: "متوسط",
  severe: "شدید",
};

const TRIGGER_LABEL: Record<string, string> = {
  manual: "ثبت دستی ورزشکار",
  sensor_impact: "تشخیص ضربه حسگر",
  hr_anomaly: "هشدار ضربان قلب",
};

function PreInjuryTelemetryMiniChart({
  attachedTelemetry,
  peakGForce,
  hrAtIncident,
}: {
  attachedTelemetry: Record<string, unknown>;
  peakGForce: number;
  hrAtIncident: number;
}) {
  const rawSamples = Array.isArray(attachedTelemetry?.vital_samples)
    ? (attachedTelemetry.vital_samples as VitalSample[])
    : [];

  const samples: VitalSample[] =
    rawSamples.length >= 2
      ? rawSamples
      : [
          {
            timestamp_sec: 0,
            hr: Math.max(90, hrAtIncident - 24),
            spo2: 98.4,
            g_force: 1.15,
          },
          {
            timestamp_sec: 300,
            hr: Math.max(100, hrAtIncident - 10),
            spo2: 98.0,
            g_force: Math.max(1.3, Number((peakGForce * 0.72).toFixed(2))),
          },
          {
            timestamp_sec: 600,
            hr: hrAtIncident || 156,
            spo2: 97.4,
            g_force: peakGForce || 2.1,
          },
          {
            timestamp_sec: 900,
            hr: Math.max(95, (hrAtIncident || 156) - 18),
            spo2: 98.1,
            g_force: 1.2,
          },
        ];

  const [activeIdx, setActiveIdx] = useState<number>(
    Math.min(samples.length - 1, Math.max(0, samples.length - 2))
  );

  const width = 340;
  const height = 104;
  const hrs = samples.map((s) => s.hr || 120);
  const minHr = Math.min(...hrs, 80);
  const maxHr = Math.max(...hrs, 185);

  const hrCoords = samples.map((s, i) => {
    const x = 14 + (i / Math.max(1, samples.length - 1)) * (width - 28);
    const y =
      height -
      16 -
      (((s.hr || 120) - minHr) / Math.max(12, maxHr - minHr)) * (height - 32);
    return { x, y, sample: s };
  });

  const gCoords = samples.map((s, i) => {
    const x = 14 + (i / Math.max(1, samples.length - 1)) * (width - 28);
    const y =
      height - 14 - (Math.min(3.5, s.g_force || 1) / 3.5) * (height - 28);
    return { x, y };
  });

  const activePoint = hrCoords[activeIdx] || hrCoords[0];

  return (
    <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 space-y-2.5 dark:bg-[#1A1D24] dark:border-white/[0.08]">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <span className="text-[11px] font-extrabold text-[#0F172A] dark:text-white flex items-center gap-1.5">
          <Activity className="w-3.5 h-3.5 text-rose-500" />
          <span>نمودار تله‌متری پیش از آسیب (ضربان + شتاب G)</span>
        </span>
        {activePoint && (
          <span className="text-[10.5px] font-bold text-[#475569] dark:text-[#CBD5E1]">
            ثانیه {toPersianDigits(activePoint.sample.timestamp_sec)}: ضربان{" "}
            <strong className="text-rose-600 dark:text-rose-400">
              {toPersianDigits(activePoint.sample.hr)}
            </strong>{" "}
            | شتاب{" "}
            <strong className="text-[#3F6212] dark:text-[#C7F636]">
              {formatPersianDecimal(activePoint.sample.g_force, 2)}G
            </strong>{" "}
            | اکسیژن {formatPersianDecimal(activePoint.sample.spo2 || 98, 1)}٪
          </span>
        )}
      </div>

      <svg
        viewBox={`0 0 ${width} ${height}`}
        className="w-full h-[104px] overflow-visible"
      >
        <polyline
          fill="none"
          stroke="#F43F5E"
          strokeWidth="2.4"
          strokeLinecap="round"
          strokeLinejoin="round"
          points={hrCoords.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(" ")}
        />
        <polyline
          fill="none"
          stroke="#84CC16"
          strokeWidth="2"
          strokeDasharray="4 3"
          strokeLinecap="round"
          strokeLinejoin="round"
          points={gCoords.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(" ")}
        />
        {hrCoords.map((pt, idx) => (
          <g key={idx}>
            <circle
              cx={pt.x}
              cy={pt.y}
              r={idx === activeIdx ? 5.5 : 3.5}
              fill={idx === activeIdx ? "#F43F5E" : "#FFFFFF"}
              stroke="#F43F5E"
              strokeWidth="2"
              className="cursor-pointer"
              onClick={() => setActiveIdx(idx)}
            />
          </g>
        ))}
      </svg>

      <div className="flex items-center justify-between text-[10px] font-semibold text-[#64748B] dark:text-[#9CA3AF]">
        <span>برای مشاهده جزئیات روی نقاط نمودار ضربه بزنید</span>
        <span className="flex items-center gap-3">
          <span className="inline-flex items-center gap-1 text-rose-500">
            <span className="w-2 h-2 rounded-full bg-rose-500" /> ضربان قلب (BPM)
          </span>
          <span className="inline-flex items-center gap-1 text-[#4D7C0F] dark:text-[#C7F636]">
            <span className="w-2 h-2 rounded-full bg-[#84CC16] dark:bg-[#C7F636]" /> شتاب G-Force
          </span>
        </span>
      </div>
    </div>
  );
}

export default function CarePage() {
  const router = useRouter();
  const {
    user,
    activeCity,
    cartCount,
    updateUserState,
    refreshUser,
    setUnreadCount,
    showToast,
  } = useHealmo();

  const [activeTab, setActiveTab] = useState<CareTab>("injuries");
  const [loading, setLoading] = useState<boolean>(true);

  // Shared catalogs & histories
  const [doctors, setDoctors] = useState<DoctorProfile[]>([]);
  const [injuries, setInjuries] = useState<InjuryReport[]>([]);
  const [localInjuries, setLocalInjuries] = useState<LocalInjuryReport[]>([]);
  const [telemetryOptions, setTelemetryOptions] = useState<
    Array<{
      key: string;
      serverId?: number | null;
      clientLocalId?: string;
      title: string;
      trainingMode: string;
      sport: string;
      peakGForce: number;
      avgHr: number;
      maxHr: number;
      estSpo2: number;
      durationSec: number;
      vitalSamples: VitalSample[];
    }>
  >([]);

  // Tab 1: Injury Report Form + Doctor Filters
  const [docCityFilter, setDocCityFilter] = useState<string>("همه");
  const [docSportFilter, setDocSportFilter] = useState<string>("همه");
  const [selectedDoctorId, setSelectedDoctorId] = useState<number>(0);
  const [selectedTelemetryKey, setSelectedTelemetryKey] = useState<string>("");
  const [reportMode, setReportMode] = useState<TrainingModeId>("racket_court");
  const [reportSport, setReportSport] = useState<string>("پدل");
  const [injuredArea, setInjuredArea] = useState<string>("زانو");
  const [severity, setSeverity] = useState<InjurySeverity>("moderate");
  const [painLevel, setPainLevel] = useState<number>(5);
  const [description, setDescription] = useState<string>("");
  const [submittingReport, setSubmittingReport] = useState<boolean>(false);
  const [latestRecommendedGear, setLatestRecommendedGear] = useState<
    WorkoutGearItem[]
  >([]);

  // Tab 2: Gear Store + Cart + Orders
  const [gearItems, setGearItems] = useState<WorkoutGearItem[]>([]);
  const [allGearCatalog, setAllGearCatalog] = useState<WorkoutGearItem[]>([]);
  const [gearModeFilter, setGearModeFilter] = useState<string>("");
  const [gearInjuryFilter, setGearInjuryFilter] = useState<string>("همه");
  const [gearQuery, setGearQuery] = useState<string>("");
  const [gearLoading, setGearLoading] = useState<boolean>(false);
  const [cart, setCart] = useState<CartItem[]>([]);
  const [orders, setOrders] = useState<GearOrder[]>([]);
  const [checkoutCity, setCheckoutCity] = useState<string>(
    activeCity || CITY_OPTIONS[0]
  );
  const [shippingAddress, setShippingAddress] = useState<string>("");
  const [orderNotes, setOrderNotes] = useState<string>("");
  const [placingOrder, setPlacingOrder] = useState<boolean>(false);

  // Tab 3: Doctor Registration & Clinical Cases
  const [doctorCases, setDoctorCases] = useState<InjuryReport[]>([]);
  const [isDoctorServer, setIsDoctorServer] = useState<boolean>(false);
  const [docRegName, setDocRegName] = useState<string>(user?.full_name || "");
  const [docRegCode, setDocRegCode] = useState<string>("");
  const [docRegSpecialty, setDocRegSpecialty] = useState<string>(
    "متخصص طب ورزشی و توان‌بخشی"
  );
  const [docRegClinic, setDocRegClinic] = useState<string>("");
  const [docRegCity, setDocRegCity] = useState<string>(
    activeCity || CITY_OPTIONS[0]
  );
  const [docRegSports, setDocRegSports] = useState<string[]>([
    "پدل",
    "دویدن",
  ]);
  const [docRegYears, setDocRegYears] = useState<string>("8");
  const [docRegFee, setDocRegFee] = useState<string>("520000");
  const [docRegEmergency, setDocRegEmergency] = useState<boolean>(true);
  const [docRegBio, setDocRegBio] = useState<string>("");
  const [registeringDoctor, setRegisteringDoctor] = useState<boolean>(false);

  // Per-case doctor response drafts
  const [caseDrafts, setCaseDrafts] = useState<
    Record<
      number,
      {
        status: InjuryCaseStatus;
        doctor_diagnosis: string;
        doctor_rehab_plan: string;
        rest_days: number;
        safe_max_hr: number;
        safe_max_g_force: number;
        recommended_gear_ids: number[];
      }
    >
  >({});
  const [respondingCaseId, setRespondingCaseId] = useState<number | null>(null);

  // Sync URL query params (?tab=injuries|gear|doctor&mode=...)
  useEffect(() => {
    if (typeof window === "undefined") return;
    const sp = new URLSearchParams(window.location.search);
    const tabParam = sp.get("tab");
    const modeParam = sp.get("mode");
    if (
      tabParam === "injuries" ||
      tabParam === "gear" ||
      tabParam === "doctor"
    ) {
      setActiveTab(tabParam);
    }
    if (modeParam) {
      setGearModeFilter(modeParam);
    }
  }, []);

  useEffect(() => {
    if (user?.full_name && !docRegName) {
      setDocRegName(user.full_name);
    }
  }, [docRegName, user?.full_name]);

  useEffect(() => {
    if (activeCity) {
      setCheckoutCity(activeCity);
      setDocRegCity(activeCity);
    }
  }, [activeCity]);

  const loadAllCareData = useCallback(async () => {
    setLoading(true);
    try {
      const [
        docRes,
        injRes,
        localInjList,
        cloudTelRes,
        localTelList,
        gearRes,
        ordersRes,
        cartItems,
        docCasesRes,
      ] = await Promise.all([
        healmoApi.getDoctors().catch(() => null),
        healmoApi.getInjuries().catch(() => null),
        listLocalInjuryReports(),
        healmoApi.getTelemetrySessions().catch(() => null),
        listLocalTelemetrySessions(),
        healmoApi.getGear().catch(() => null),
        healmoApi.getGearOrders().catch(() => null),
        loadGearCart(),
        healmoApi.getDoctorCases().catch(() => null),
      ]);

      if (docRes?.data?.doctors) {
        setDoctors(docRes.data.doctors);
        setSelectedDoctorId((prev) => prev || docRes.data.doctors[0]?.user_id || 0);
      }
      if (injRes?.data?.injuries) {
        setInjuries(injRes.data.injuries);
      }
      setLocalInjuries(localInjList);

      // Merge cloud + local telemetry sessions
      const mergedTel = new Map<
        string,
        {
          key: string;
          serverId?: number | null;
          clientLocalId?: string;
          title: string;
          trainingMode: string;
          sport: string;
          peakGForce: number;
          avgHr: number;
          maxHr: number;
          estSpo2: number;
          durationSec: number;
          vitalSamples: VitalSample[];
        }
      >();

      for (const s of (cloudTelRes?.data?.sessions || []) as TelemetrySession[]) {
        const k = s.client_local_id || `srv-${s.id}`;
        mergedTel.set(k, {
          key: k,
          serverId: s.id,
          clientLocalId: s.client_local_id,
          title: `${s.title} (ابری)`,
          trainingMode: s.training_mode,
          sport: s.sport,
          peakGForce: s.peak_g_force,
          avgHr: s.avg_hr,
          maxHr: s.max_hr,
          estSpo2: s.est_spo2,
          durationSec: s.duration_sec,
          vitalSamples: s.vital_samples || [],
        });
      }
      for (const l of localTelList as LocalTelemetrySession[]) {
        if (!mergedTel.has(l.client_local_id)) {
          mergedTel.set(l.client_local_id, {
            key: l.client_local_id,
            serverId: l.server_id ?? null,
            clientLocalId: l.client_local_id,
            title: `${l.title} (حافظه گوشی)`,
            trainingMode: l.training_mode,
            sport: l.sport,
            peakGForce: l.peak_g_force,
            avgHr: l.avg_hr,
            maxHr: l.max_hr,
            estSpo2: l.est_spo2,
            durationSec: l.duration_sec,
            vitalSamples: l.vital_samples || [],
          });
        }
      }
      const telArr = Array.from(mergedTel.values());
      setTelemetryOptions(telArr);
      setSelectedTelemetryKey((prev) => prev || telArr[0]?.key || "");

      if (gearRes?.data?.items) {
        setAllGearCatalog(gearRes.data.items);
        setGearItems((prev) => (prev.length === 0 ? gearRes.data.items : prev));
      }
      if (ordersRes?.data?.orders) {
        setOrders(ordersRes.data.orders);
      }
      setCart(cartItems);

      if (docCasesRes?.data) {
        setIsDoctorServer(Boolean(docCasesRes.data.is_doctor));
        setDoctorCases(docCasesRes.data.cases || []);
        const nextDrafts: typeof caseDrafts = {};
        for (const c of docCasesRes.data.cases || []) {
          nextDrafts[c.id] = {
            status:
              c.status && c.status !== "pending_review"
                ? (c.status as InjuryCaseStatus)
                : "in_rehab",
            doctor_diagnosis: c.doctor_diagnosis || "",
            doctor_rehab_plan: c.doctor_rehab_plan || "",
            rest_days: c.rest_days || 5,
            safe_max_hr: c.safe_max_hr || 135,
            safe_max_g_force: c.safe_max_g_force || 1.8,
            recommended_gear_ids: c.recommended_gear_ids || [],
          };
        }
        setCaseDrafts(nextDrafts);
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadAllCareData();
  }, [loadAllCareData]);

  // Filtered Gear Query
  const loadFilteredGear = useCallback(async () => {
    setGearLoading(true);
    try {
      const { data } = await healmoApi.getGear({
        training_mode: gearModeFilter || undefined,
        injury_tag: gearInjuryFilter !== "همه" ? gearInjuryFilter : undefined,
        q: gearQuery.trim() || undefined,
      });
      setGearItems(data.items || []);
    } catch {
      // Handled by fallback
    } finally {
      setGearLoading(false);
    }
  }, [gearInjuryFilter, gearModeFilter, gearQuery]);

  useEffect(() => {
    void loadFilteredGear();
  }, [loadFilteredGear]);

  const selectedTelemetry = useMemo(
    () =>
      telemetryOptions.find((t) => t.key === selectedTelemetryKey) || null,
    [selectedTelemetryKey, telemetryOptions]
  );

  // Sync mode/sport when telemetry selection changes
  const handleTelemetrySelection = (key: string) => {
    setSelectedTelemetryKey(key);
    const found = telemetryOptions.find((t) => t.key === key);
    if (found) {
      setReportMode((found.trainingMode as TrainingModeId) || "racket_court");
      setReportSport(found.sport);
    }
  };

  const filteredDoctors = useMemo(() => {
    return doctors.filter((d) => {
      if (docCityFilter !== "همه") {
        const root = docCityFilter.split("،")[0].trim();
        if (!d.city.includes(root) && !d.city.includes(docCityFilter)) {
          return false;
        }
      }
      if (docSportFilter !== "همه") {
        if (
          !d.supported_sports.some((s) => s.includes(docSportFilter)) &&
          !d.specialty.includes(docSportFilter)
        ) {
          return false;
        }
      }
      return true;
    });
  }, [docCityFilter, docSportFilter, doctors]);

  const handleSubmitInjuryReport = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedDoctorId) {
      showToast("لطفاً یک پزشک ورزشی انتخاب کنید.", "error");
      return;
    }
    if (!description.trim()) {
      showToast("لطفاً شرح وضعیت آسیب را وارد کنید.", "error");
      return;
    }

    setSubmittingReport(true);
    const localId = `local-inj-${Date.now()}`;
    const payload = {
      doctor_user_id: selectedDoctorId,
      telemetry_session_id: selectedTelemetry?.serverId ?? null,
      client_local_id: selectedTelemetry?.clientLocalId || localId,
      training_mode: reportMode,
      sport: reportSport.trim() || "پدل",
      injured_area: injuredArea,
      severity,
      pain_level: painLevel,
      trigger_type:
        (selectedTelemetry?.peakGForce ?? 0) >= 2.3
          ? ("sensor_impact" as const)
          : ("manual" as const),
      description: description.trim(),
      peak_g_force: selectedTelemetry?.peakGForce ?? 1.45,
      hr_at_incident: selectedTelemetry?.maxHr ?? 154,
      gps_lat: 35.78285,
      gps_lng: 51.37736,
      attached_telemetry: selectedTelemetry
        ? {
            session_id: selectedTelemetry.serverId,
            training_mode: selectedTelemetry.trainingMode,
            avg_hr: selectedTelemetry.avgHr,
            max_hr: selectedTelemetry.maxHr,
            est_spo2: selectedTelemetry.estSpo2,
            peak_g_force: selectedTelemetry.peakGForce,
            duration_sec: selectedTelemetry.durationSec,
            vital_samples: selectedTelemetry.vitalSamples,
          }
        : {},
      attached_health_snapshot: {
        city: activeCity,
        submitted_from: "care_portal",
      },
    };

    try {
      await saveLocalInjuryReport(payload, localId, "pending_sync");
      const { data } = await healmoApi.reportInjury(payload);
      await markInjurySynced(localId, data.injury_report.id);
      setLatestRecommendedGear(data.recommended_gear || []);
      setDescription("");
      setUnreadCount((c) => c + 1);
      await loadAllCareData();
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? err.message
          : "گزارش در حافظه گوشی ذخیره شد.",
        "info"
      );
    } finally {
      setSubmittingReport(false);
    }
  };

  const handleAddToCart = async (gear: WorkoutGearItem) => {
    const idx = cart.findIndex((c) => c.gear.id === gear.id);
    const next =
      idx >= 0
        ? cart.map((c, i) =>
            i === idx ? { ...c, quantity: c.quantity + 1 } : c
          )
        : [...cart, { gear, quantity: 1 }];
    setCart(next);
    await saveGearCart(next);
    showToast(`«${gear.name}» به سبد خرید اضافه شد.`, "success");
  };

  const handleBuyRehabGearList = async (items: WorkoutGearItem[]) => {
    if (!items || items.length === 0) return;
    let next = [...cart];
    for (const gear of items) {
      const idx = next.findIndex((c) => c.gear.id === gear.id);
      if (idx >= 0) {
        next = next.map((c, i) =>
          i === idx ? { ...c, quantity: c.quantity + 1 } : c
        );
      } else {
        next.push({ gear, quantity: 1 });
      }
    }
    setCart(next);
    await saveGearCart(next);
    setActiveTab("gear");
    showToast("تجهیزات بازتوانی به سبد خرید شما اضافه شد.", "success");
  };

  const handleUpdateCartQty = async (gearId: number, delta: number) => {
    const next = cart
      .map((item) =>
        item.gear.id === gearId
          ? { ...item, quantity: item.quantity + delta }
          : item
      )
      .filter((item) => item.quantity > 0);
    setCart(next);
    await saveGearCart(next);
  };

  const cartSubtotal = useMemo(
    () =>
      cart.reduce((sum, item) => sum + item.gear.price_toman * item.quantity, 0),
    [cart]
  );

  const handlePlaceGearOrder = async (e: React.FormEvent) => {
    e.preventDefault();
    if (cart.length === 0) {
      showToast("سبد خرید تجهیزات خالی است.", "error");
      return;
    }
    if (!shippingAddress.trim()) {
      showToast("لطفاً نشانی دقیق ارسال را وارد کنید.", "error");
      return;
    }

    setPlacingOrder(true);
    try {
      const { data } = await healmoApi.createGearOrder({
        training_mode: gearModeFilter || undefined,
        city: checkoutCity,
        shipping_address: shippingAddress.trim(),
        notes: orderNotes.trim() || undefined,
        items: cart.map((c) => ({ gear_id: c.gear.id, quantity: c.quantity })),
      });
      await clearGearCart();
      setCart([]);
      setShippingAddress("");
      setOrderNotes("");
      setOrders((prev) => [data.order, ...prev]);
      setUnreadCount((c) => c + 1);
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "ثبت سفارش با خطا مواجه شد.",
        "error"
      );
    } finally {
      setPlacingOrder(false);
    }
  };

  const toggleDocRegSport = (sport: string) => {
    setDocRegSports((prev) =>
      prev.includes(sport) ? prev.filter((s) => s !== sport) : [...prev, sport]
    );
  };

  const handleRegisterDoctor = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!docRegCode.trim() || !docRegSpecialty.trim() || !docRegClinic.trim()) {
      showToast("کد نظام پزشکی، تخصص و نام کلینیک الزامی است.", "error");
      return;
    }

    setRegisteringDoctor(true);
    try {
      const { data } = await healmoApi.registerDoctor({
        full_name: docRegName.trim() || undefined,
        medical_council_code: docRegCode.trim(),
        specialty: docRegSpecialty.trim(),
        clinic_name: docRegClinic.trim(),
        city: docRegCity,
        bio:
          docRegBio.trim() ||
          `${docRegSpecialty.trim()} در ${docRegClinic.trim()}`,
        supported_sports:
          docRegSports.length > 0 ? docRegSports : ["پدل", "دویدن"],
        years_experience: Number(toEnglishDigits(docRegYears)) || 5,
        consultation_fee_toman: Number(toEnglishDigits(docRegFee)) || 480000,
        accepts_emergency: docRegEmergency,
      });
      updateUserState(data.user);
      await refreshUser();
      setIsDoctorServer(true);
      await loadAllCareData();
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? err.message
          : "ثبت‌نام پزشک با خطا مواجه شد.",
        "error"
      );
    } finally {
      setRegisteringDoctor(false);
    }
  };

  const handleRespondToCase = async (caseId: number) => {
    const draft = caseDrafts[caseId];
    if (!draft) return;
    if (!draft.doctor_diagnosis.trim() || !draft.doctor_rehab_plan.trim()) {
      showToast("لطفاً تشخیص پزشکی و برنامه بازتوانی را تکمیل کنید.", "error");
      return;
    }

    setRespondingCaseId(caseId);
    try {
      const { data } = await healmoApi.respondToDoctorCase(caseId, draft);
      setDoctorCases((prev) =>
        prev.map((c) => (c.id === caseId ? data.case : c))
      );
      await loadAllCareData();
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError
          ? err.message
          : "ثبت تشخیص پزشک ناموفق بود.",
        "error"
      );
    } finally {
      setRespondingCaseId(null);
    }
  };

  const isDoctor = user?.role === "doctor" || isDoctorServer;
  const unsyncedLocalInjuries = useMemo(
    () => localInjuries.filter((l) => l.sync_status === "pending_sync"),
    [localInjuries]
  );

  return (
    <div className="flex-1 px-4 lg:px-8 pt-5 lg:pt-7 pb-28 lg:pb-12 max-w-6xl w-full mx-auto space-y-6">
      {/* Header */}
      <header className="rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-6 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div className="space-y-1.5">
          <div className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
            <Stethoscope className="w-3.5 h-3.5" />
            <span>کلینیک هوشمند ورزش، بازتوانی و تجهیزات تخصصی</span>
          </div>
          <h1 className="text-xl sm:text-2xl font-extrabold text-[#0F172A] dark:text-white">
            پزشک ورزشی، پیگیری آسیب و فروشگاه تجهیزات
          </h1>
          <p className="text-xs sm:text-sm text-[#475569] dark:text-[#9CA3AF]">
            ارسال مستقیم تله‌متری حسگر به پزشکان تاییدشده، دریافت نسخه بازتوانی با سقف ایمن و تهیه تجهیزات محافظتی.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5 shrink-0">
          <Link
            href="/performance?mode=rehab_physio"
            className="h-10 px-4 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-xs font-extrabold text-[#0F172A] hover:border-[#84CC16] inline-flex items-center gap-1.5 transition dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
          >
            <HeartPulse className="w-4 h-4 text-rose-500" />
            <span>تمرین بازتوانی ایمن</span>
          </Link>
          <button
            type="button"
            onClick={() => setActiveTab("gear")}
            className="h-10 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-lime inline-flex items-center gap-1.5"
          >
            <ShoppingCart className="w-4 h-4" />
            <span>سبد تجهیزات ({toPersianDigits(cartCount)})</span>
          </button>
        </div>
      </header>

      {/* 3 Main Tabs */}
      <nav
        aria-label="تب‌های پزشک و تجهیزات"
        className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1"
      >
        {(
          [
            {
              id: "injuries",
              label: "آسیب‌دیدگی و پزشک ورزشی",
              icon: ShieldAlert,
            },
            {
              id: "gear",
              label: "فروشگاه تجهیزات تمرین",
              icon: ShoppingBag,
            },
            {
              id: "doctor",
              label: "پنل پزشکان (ثبت‌نام و درمان)",
              icon: Stethoscope,
            },
          ] as const
        ).map((tab) => {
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

      {/* ==================================================================== */}
      {/* TAB 1: INJURIES & REGISTERED DOCTORS                                 */}
      {/* ==================================================================== */}
      {activeTab === "injuries" && (
        <div className="space-y-6 healmo-fade-up">
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
            {/* Quick Injury Dispatch Form */}
            <form
              onSubmit={handleSubmitInjuryReport}
              className="lg:col-span-7 rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none"
            >
              <div className="flex items-center justify-between gap-2">
                <div>
                  <h2 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
                    <ShieldAlert className="w-4 h-4 text-rose-500" />
                    <span>ثبت و ارسال سریع گزارش آسیب به پزشک</span>
                  </h2>
                  <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
                    داده‌های حسگر آخرین تمرین شما به‌صورت خودکار ضمیمه پرونده می‌شود.
                  </p>
                </div>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                    پزشک دریافت‌کننده
                  </label>
                  <select
                    value={selectedDoctorId}
                    onChange={(e) => setSelectedDoctorId(Number(e.target.value))}
                    className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  >
                    {doctors.map((d) => (
                      <option key={d.user_id} value={d.user_id}>
                        {d.full_name} — {d.city}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                    جلسه تله‌متری پیوست (گوشی / ابر)
                  </label>
                  <select
                    value={selectedTelemetryKey}
                    onChange={(e) => handleTelemetrySelection(e.target.value)}
                    className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  >
                    <option value="">بدون پیوست جلسه</option>
                    {telemetryOptions.map((t) => (
                      <option key={t.key} value={t.key}>
                        {t.title} ({formatPersianDecimal(t.peakGForce, 2)}G)
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              {selectedTelemetry && (
                <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 flex flex-wrap items-center justify-between gap-2 text-[11px] font-bold text-[#334155] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#CBD5E1]">
                  <span>
                    پیش‌نمایش تله‌متری: اوج شتاب{" "}
                    <strong className="text-rose-600 dark:text-rose-400">
                      {formatPersianDecimal(selectedTelemetry.peakGForce, 2)}G
                    </strong>
                  </span>
                  <span>
                    حداکثر ضربان: {toPersianDigits(selectedTelemetry.maxHr)} BPM
                  </span>
                  <span>
                    اکسیژن خون: {formatPersianDecimal(selectedTelemetry.estSpo2, 1)}٪
                  </span>
                  <span>
                    مدت: {formatDurationClock(selectedTelemetry.durationSec)}
                  </span>
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                    حالت تمرینی هنگام آسیب
                  </label>
                  <select
                    value={reportMode}
                    onChange={(e) =>
                      setReportMode(e.target.value as TrainingModeId)
                    }
                    className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  >
                    {TRAINING_MODE_CONFIGS.map((m) => (
                      <option key={m.id} value={m.id}>
                        {m.title}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                    رشته ورزشی
                  </label>
                  <input
                    type="text"
                    value={reportSport}
                    onChange={(e) => setReportSport(e.target.value)}
                    className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1.5">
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
                  <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1.5">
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
                  <div className="flex items-center justify-between text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1.5">
                    <span>شدت درد</span>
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
                <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                  توضیح لحظه آسیب و علائم
                </label>
                <textarea
                  rows={3}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="مثلاً: هنگام تغییر جهت ناگهانی در زمین پدل، درد تیز در زانوی راست حس شد..."
                  className="w-full rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-xs text-[#0F172A] placeholder:text-[#94A3B8] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                />
              </div>

              <button
                type="submit"
                disabled={submittingReport}
                className="w-full h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-60 inline-flex items-center justify-center gap-2"
              >
                <Stethoscope className="w-4 h-4" />
                <span>
                  {submittingReport
                    ? "در حال ارسال گزارش..."
                    : "ارسال پرونده آسیب به پزشک"}
                </span>
              </button>

              {latestRecommendedGear.length > 0 && (
                <div className="rounded-2xl bg-[#ECFCCB]/75 border border-[#BEF264] p-3.5 space-y-2 dark:bg-[#C7F636]/10 dark:border-[#C7F636]/30">
                  <div className="text-xs font-extrabold text-[#3F6212] dark:text-[#C7F636] flex items-center gap-1.5">
                    <Sparkles className="w-4 h-4" />
                    <span>تجهیزات پیشنهادی فوری بر اساس آسیب شما:</span>
                  </div>
                  <div className="flex flex-wrap gap-2">
                    {latestRecommendedGear.map((g) => (
                      <button
                        key={g.id}
                        type="button"
                        onClick={() => void handleAddToCart(g)}
                        className="rounded-full bg-white border border-[#84CC16] px-3 py-1 text-[11px] font-extrabold text-[#365314] hover:bg-[#F7FEE7] dark:bg-[#0B0C0E] dark:text-[#C7F636]"
                      >
                        + {g.name} ({toPersianDigits(g.price_label)})
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </form>

            {/* Registered Sports Doctors Directory */}
            <div className="lg:col-span-5 rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none">
              <div className="flex items-center justify-between gap-2">
                <h2 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
                  <BadgeCheck className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
                  <span>پزشکان ورزشی تاییدشده</span>
                </h2>
                <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
                  {toPersianDigits(filteredDoctors.length)} پزشک
                </span>
              </div>

              <div className="grid grid-cols-2 gap-2">
                <select
                  value={docCityFilter}
                  onChange={(e) => setDocCityFilter(e.target.value)}
                  aria-label="فیلتر شهر پزشکان"
                  className="h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 text-[11px] font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                >
                  <option value="همه">همه شهرها</option>
                  <option value="تهران">تهران</option>
                  <option value="کرج">کرج</option>
                </select>
                <select
                  value={docSportFilter}
                  onChange={(e) => setDocSportFilter(e.target.value)}
                  aria-label="فیلتر رشته پزشکان"
                  className="h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 text-[11px] font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                >
                  <option value="همه">همه رشته‌ها</option>
                  {SURVEY_SPORT_OPTIONS.map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
              </div>

              <div className="space-y-3 max-h-[540px] overflow-y-auto pe-1">
                {filteredDoctors.map((doc) => {
                  const selected = selectedDoctorId === doc.user_id;
                  return (
                    <article
                      key={doc.user_id}
                      className={`rounded-2xl border p-3.5 space-y-2.5 transition ${
                        selected
                          ? "bg-[#ECFCCB]/50 border-[#65A30D] dark:bg-[#C7F636]/10 dark:border-[#C7F636]"
                          : "bg-[#F8FAFC] border-[#E2E8F0] dark:bg-[#1A1D24] dark:border-white/[0.07]"
                      }`}
                    >
                      <div className="flex items-start justify-between gap-2.5">
                        <div className="flex items-center gap-2.5 min-w-0">
                          <img
                            src={resolveImageUrl(doc.avatar_url, "avatar")}
                            alt={doc.full_name || "پزشک"}
                            className="w-11 h-11 rounded-full object-cover border border-[#E2E8F0] dark:border-white/15 shrink-0"
                          />
                          <div className="min-w-0">
                            <div className="flex items-center gap-1.5">
                              <h3 className="text-xs sm:text-[13px] font-extrabold text-[#0F172A] dark:text-white truncate">
                                {doc.full_name}
                              </h3>
                              {doc.is_verified && (
                                <BadgeCheck className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636] shrink-0" />
                              )}
                            </div>
                            <p className="text-[11px] font-semibold text-[#475569] dark:text-[#CBD5E1] line-clamp-1">
                              {doc.specialty}
                            </p>
                          </div>
                        </div>

                        {doc.accepts_emergency && (
                          <span className="shrink-0 rounded-full bg-rose-100 text-rose-700 px-2 py-0.5 text-[10px] font-extrabold dark:bg-rose-500/20 dark:text-rose-300">
                            اورژانسی ✓
                          </span>
                        )}
                      </div>

                      <div className="flex flex-wrap items-center gap-2 text-[10.5px] text-[#64748B] dark:text-[#9CA3AF]">
                        <span>{doc.clinic_name}</span>
                        <span>•</span>
                        <span>کد نظام: {toPersianDigits(doc.medical_council_code)}</span>
                        <span>•</span>
                        <span className="inline-flex items-center gap-0.5 text-amber-600 dark:text-amber-300 font-bold">
                          <Star className="w-3 h-3 fill-current" />
                          {formatPersianDecimal(doc.rating, 1)}
                        </span>
                      </div>

                      <div className="flex items-center justify-between gap-2 pt-1.5 border-t border-[#E2E8F0] dark:border-white/[0.06]">
                        <span className="text-xs font-black text-[#0F172A] dark:text-white">
                          {toPersianDigits(
                            doc.consultation_fee_label ||
                              formatToman(doc.consultation_fee_toman)
                          )}
                        </span>
                        <button
                          type="button"
                          onClick={() => {
                            setSelectedDoctorId(doc.user_id);
                            showToast(
                              `${doc.full_name} برای دریافت گزارش انتخاب شد.`,
                              "info"
                            );
                          }}
                          className={`h-8 px-3 rounded-full text-[11px] font-extrabold transition ${
                            selected
                              ? "bg-[#C7F636] text-[#0B0C0E]"
                              : "bg-white border border-[#E2E8F0] text-[#0F172A] hover:border-[#84CC16] dark:bg-[#14161A] dark:border-white/15 dark:text-white"
                          }`}
                        >
                          {selected ? "انتخاب‌شده ✓" : "انتخاب برای ارسال گزارش"}
                        </button>
                      </div>
                    </article>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Athlete's Injury Case Timeline */}
          <section className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none">
            <div className="flex items-center justify-between gap-2">
              <h2 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
                <ClipboardList className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
                <span>پرونده‌های آسیب‌دیدگی و نسخه‌های بازتوانی من</span>
              </h2>
              <span className="text-xs font-bold text-[#64748B] dark:text-[#9CA3AF]">
                {toPersianDigits(injuries.length + unsyncedLocalInjuries.length)} پرونده
              </span>
            </div>

            {loading && injuries.length === 0 ? (
              <div className="h-36 rounded-2xl bg-[#F8FAFC] dark:bg-[#1A1D24] animate-pulse" />
            ) : injuries.length === 0 && unsyncedLocalInjuries.length === 0 ? (
              <div className="rounded-2xl bg-[#F8FAFC] border border-dashed border-[#CBD5E1] p-6 text-center text-xs font-bold text-[#64748B] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#9CA3AF]">
                هنوز هیچ پرونده آسیب‌دیدگی ثبت نکرده‌اید.
              </div>
            ) : (
              <div className="space-y-4">
                {unsyncedLocalInjuries.map((loc) => (
                  <article
                    key={loc.local_id}
                    className="rounded-2xl bg-amber-50/70 border border-amber-300 p-4 space-y-2 dark:bg-amber-500/10 dark:border-amber-400/30"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-extrabold text-[#0F172A] dark:text-white">
                        آسیب {loc.injured_area} ({loc.sport})
                      </span>
                      <span className="rounded-full bg-amber-200 text-amber-900 px-2.5 py-0.5 text-[10px] font-extrabold">
                        ذخیره محلی • در انتظار ارسال
                      </span>
                    </div>
                    <p className="text-xs text-[#475569] dark:text-[#CBD5E1]">
                      {loc.description}
                    </p>
                  </article>
                ))}

                {injuries.map((inj) => {
                  const statusCfg =
                    STATUS_BADGE[inj.status] || STATUS_BADGE.pending_review;
                  return (
                    <article
                      key={inj.id}
                      className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-4 sm:p-5 space-y-3.5 dark:bg-[#1A1D24] dark:border-white/[0.07]"
                    >
                      <div className="flex flex-wrap items-start justify-between gap-2">
                        <div>
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="text-sm font-black text-[#0F172A] dark:text-white">
                              آسیب {inj.injured_area} • {inj.sport}
                            </span>
                            <span
                              className={`rounded-full border px-2.5 py-0.5 text-[10.5px] font-extrabold ${statusCfg.cls}`}
                            >
                              {statusCfg.label}
                            </span>
                            <span className="rounded-full bg-white border border-[#E2E8F0] px-2.5 py-0.5 text-[10px] font-bold text-[#475569] dark:bg-[#14161A] dark:border-white/10 dark:text-[#CBD5E1]">
                              شدت: {SEVERITY_LABEL[inj.severity] || inj.severity} • درد{" "}
                              {toPersianDigits(inj.pain_level)}/۱۰
                            </span>
                          </div>
                          <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] mt-1">
                            پزشک معالج: {inj.doctor_name || "پزشک ورزشی"} (
                            {inj.clinic_name || "کلینیک ورزشی"}) •{" "}
                            {inj.created_at || "اخیر"}
                          </p>
                        </div>

                        <div className="text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1]">
                          اوج ضربه:{" "}
                          <strong className="text-rose-600 dark:text-rose-400">
                            {formatPersianDecimal(inj.peak_g_force, 2)}G
                          </strong>{" "}
                          | ضربان:{" "}
                          <strong>{toPersianDigits(inj.hr_at_incident)} BPM</strong>
                        </div>
                      </div>

                      <p className="text-xs text-[#334155] dark:text-[#CBD5E1] leading-relaxed">
                        {toPersianDigits(inj.description)}
                      </p>

                      {(inj.doctor_diagnosis || inj.doctor_rehab_plan) && (
                        <div className="rounded-2xl bg-white border border-[#E2E8F0] p-4 space-y-2.5 dark:bg-[#14161A] dark:border-white/10">
                          {inj.doctor_diagnosis && (
                            <div>
                              <span className="text-[11px] font-extrabold text-[#3F6212] dark:text-[#C7F636] block">
                                تشخیص پزشک:
                              </span>
                              <p className="text-xs font-bold text-[#0F172A] dark:text-white mt-0.5">
                                {toPersianDigits(inj.doctor_diagnosis)}
                              </p>
                            </div>
                          )}
                          {inj.doctor_rehab_plan && (
                            <div>
                              <span className="text-[11px] font-extrabold text-[#0066FF] dark:text-sky-400 block">
                                برنامه بازتوانی تجویزی:
                              </span>
                              <p className="text-xs text-[#334155] dark:text-[#D1D5DB] mt-0.5 leading-relaxed">
                                {toPersianDigits(inj.doctor_rehab_plan)}
                              </p>
                            </div>
                          )}

                          <div className="flex flex-wrap items-center gap-2 pt-1">
                            {inj.rest_days > 0 && (
                              <span className="rounded-full bg-[#F1F5F9] px-2.5 py-1 text-[10.5px] font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:text-white">
                                استراحت نسبی: {toPersianDigits(inj.rest_days)} روز
                              </span>
                            )}
                            {inj.safe_max_hr > 0 && (
                              <span className="rounded-full bg-rose-50 border border-rose-200 px-2.5 py-1 text-[10.5px] font-extrabold text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-300">
                                سقف ضربان ایمن: {toPersianDigits(inj.safe_max_hr)} BPM
                              </span>
                            )}
                            {inj.safe_max_g_force > 0 && (
                              <span className="rounded-full bg-amber-50 border border-amber-200 px-2.5 py-1 text-[10.5px] font-extrabold text-amber-800 dark:bg-amber-500/15 dark:border-amber-400/30 dark:text-amber-300">
                                سقف شتاب مجاز:{" "}
                                {formatPersianDecimal(inj.safe_max_g_force, 1)}G
                              </span>
                            )}
                          </div>

                          <div className="flex flex-wrap items-center gap-2 pt-2">
                            <button
                              type="button"
                              onClick={() =>
                                router.push("/performance?mode=rehab_physio")
                              }
                              className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold hover:brightness-95 transition inline-flex items-center gap-1.5"
                            >
                              <HeartPulse className="w-3.5 h-3.5" />
                              <span>شروع تمرین بازتوانی با محدودیت ایمن</span>
                            </button>

                            {inj.recommended_gear &&
                              inj.recommended_gear.length > 0 && (
                                <button
                                  type="button"
                                  onClick={() =>
                                    void handleBuyRehabGearList(
                                      inj.recommended_gear || []
                                    )
                                  }
                                  className="h-9 px-4 rounded-full bg-[#0F172A] text-white text-xs font-extrabold hover:opacity-90 transition inline-flex items-center gap-1.5 dark:bg-[#0066FF]"
                                >
                                  <ShoppingBag className="w-3.5 h-3.5" />
                                  <span>
                                    خرید تجهیزات بازتوانی (
                                    {toPersianDigits(inj.recommended_gear.length)})
                                  </span>
                                </button>
                              )}
                          </div>
                        </div>
                      )}
                    </article>
                  );
                })}
              </div>
            )}
          </section>
        </div>
      )}

      {/* ==================================================================== */}
      {/* TAB 2: WORKOUT GEAR STORE & CART / CHECKOUT                          */}
      {/* ==================================================================== */}
      {activeTab === "gear" && (
        <div className="space-y-6 healmo-fade-up">
          {/* Filters */}
          <section className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none">
            <div className="flex flex-col md:flex-row md:items-center gap-3">
              <div className="relative flex-1 flex items-center">
                <Search className="w-4 h-4 text-[#64748B] absolute start-3.5 pointer-events-none" />
                <input
                  type="search"
                  value={gearQuery}
                  onChange={(e) => setGearQuery(e.target.value)}
                  placeholder="جست‌وجوی زانوبند، سنسور ضربان قلب، کفش دویدن، کش فیزیوتراپی..."
                  className="w-full h-11 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] ps-10 pe-4 text-xs sm:text-sm text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                />
              </div>

              <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
                {INJURY_FILTER_TAGS.map((tag) => (
                  <button
                    key={tag}
                    type="button"
                    onClick={() => setGearInjuryFilter(tag)}
                    className={`shrink-0 h-9 px-3.5 rounded-full border text-xs font-bold transition ${
                      gearInjuryFilter === tag
                        ? "bg-[#0F172A] border-[#0F172A] text-white dark:bg-[#C7F636] dark:border-[#C7F636] dark:text-[#0B0C0E]"
                        : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                    }`}
                  >
                    {tag}
                  </button>
                ))}
              </div>
            </div>

            <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1">
              <button
                type="button"
                onClick={() => setGearModeFilter("")}
                className={`shrink-0 h-8 px-3 rounded-full border text-[11px] font-extrabold transition ${
                  gearModeFilter === ""
                    ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                    : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                }`}
              >
                همه حالت‌های تمرینی
              </button>
              {TRAINING_MODE_CONFIGS.map((m) => (
                <button
                  key={m.id}
                  type="button"
                  onClick={() => setGearModeFilter(m.id)}
                  className={`shrink-0 h-8 px-3 rounded-full border text-[11px] font-extrabold transition ${
                    gearModeFilter === m.id
                      ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                      : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                  }`}
                >
                  {m.title}
                </button>
              ))}
            </div>
          </section>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            {/* Gear Catalog Grid */}
            <div className="lg:col-span-8">
              {gearLoading ? (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  {[1, 2, 3, 4].map((n) => (
                    <div
                      key={n}
                      className="h-72 rounded-[24px] bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.08]"
                    />
                  ))}
                </div>
              ) : gearItems.length === 0 ? (
                <div className="rounded-[24px] bg-white border border-[#E2E8F0] p-8 text-center text-xs font-bold text-[#64748B] dark:bg-[#14161A] dark:border-white/[0.08] dark:text-[#9CA3AF]">
                  تجهیزی با این فیلتر یافت نشد.
                </div>
              ) : (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  {gearItems.map((item) => (
                    <article
                      key={item.id}
                      className="rounded-[24px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden flex flex-col justify-between dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none"
                    >
                      <div>
                        <div className="relative h-40 w-full overflow-hidden bg-slate-100 dark:bg-[#1A1D24]">
                          <img
                            src={resolveImageUrl(
                              item.image_url,
                              "activity",
                              item.sport
                            )}
                            alt={item.name}
                            className="w-full h-full object-cover"
                          />
                          <div
                            aria-hidden="true"
                            className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/15 to-transparent"
                          />
                          <div className="absolute top-3 start-3 flex items-center gap-1.5">
                            <span className="rounded-full bg-[#C7F636] text-[#0B0C0E] px-2.5 py-0.5 text-[10px] font-extrabold">
                              {item.badge_label}
                            </span>
                          </div>
                          <div className="absolute bottom-2.5 start-3 end-3 flex items-center justify-between text-white text-[11px] font-bold">
                            <span>
                              {item.brand} • {item.category}
                            </span>
                            <span className="inline-flex items-center gap-1 text-amber-300">
                              <Star className="w-3 h-3 fill-current" />
                              {formatPersianDecimal(item.rating, 1)}
                            </span>
                          </div>
                        </div>

                        <div className="p-4 space-y-2.5">
                          <h3 className="text-sm font-extrabold text-[#0F172A] dark:text-white line-clamp-2">
                            {item.name}
                          </h3>
                          <p className="text-xs text-[#475569] dark:text-[#9CA3AF] leading-relaxed line-clamp-2">
                            {toPersianDigits(item.why_needed)}
                          </p>
                          <div className="flex flex-wrap gap-1">
                            {item.injury_tags.map((tag) => (
                              <span
                                key={tag}
                                className="rounded-full bg-[#F1F5F9] px-2 py-0.5 text-[10px] font-bold text-[#475569] dark:bg-[#1A1D24] dark:text-[#CBD5E1]"
                              >
                                {tag}
                              </span>
                            ))}
                            <span className="rounded-full bg-[#ECFCCB] px-2 py-0.5 text-[10px] font-bold text-[#3F6212] dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                              موجودی: {toPersianDigits(item.stock_count)}
                            </span>
                          </div>
                        </div>
                      </div>

                      <div className="px-4 pb-4 pt-2.5 border-t border-[#E2E8F0] dark:border-white/[0.06] flex items-center justify-between gap-2">
                        <div>
                          {item.original_price_toman > item.price_toman && (
                            <span className="text-[10.5px] text-[#94A3B8] line-through block">
                              {formatToman(item.original_price_toman)}
                            </span>
                          )}
                          <strong className="text-sm font-black text-[#0F172A] dark:text-[#C7F636]">
                            {toPersianDigits(
                              item.price_label || formatToman(item.price_toman)
                            )}
                          </strong>
                        </div>

                        <button
                          type="button"
                          onClick={() => void handleAddToCart(item)}
                          className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold hover:brightness-95 active:scale-95 transition"
                        >
                          افزودن به سبد
                        </button>
                      </div>
                    </article>
                  ))}
                </div>
              )}
            </div>

            {/* Persistent Cart & Checkout Sidebar + Order History */}
            <div className="lg:col-span-4 space-y-5">
              <form
                onSubmit={handlePlaceGearOrder}
                className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none"
              >
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
                    <ShoppingCart className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
                    <span>سبد خرید تجهیزات</span>
                  </h2>
                  <span className="rounded-full bg-[#ECFCCB] px-2.5 py-0.5 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                    {toPersianDigits(cartCount)} قلم
                  </span>
                </div>

                {cart.length === 0 ? (
                  <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] py-4 text-center">
                    سبد خرید شما خالی است. تجهیزات موردنیاز خود را اضافه کنید.
                  </p>
                ) : (
                  <div className="space-y-2.5 max-h-60 overflow-y-auto pe-1">
                    {cart.map((c) => (
                      <div
                        key={c.gear.id}
                        className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-2.5 flex items-center justify-between gap-2 dark:bg-[#1A1D24] dark:border-white/[0.06]"
                      >
                        <div className="min-w-0">
                          <h4 className="text-xs font-extrabold text-[#0F172A] dark:text-white truncate">
                            {c.gear.name}
                          </h4>
                          <span className="text-[10.5px] font-bold text-[#4D7C0F] dark:text-[#C7F636]">
                            {formatToman(c.gear.price_toman * c.quantity)}
                          </span>
                        </div>

                        <div className="flex items-center gap-1 shrink-0">
                          <button
                            type="button"
                            onClick={() => void handleUpdateCartQty(c.gear.id, -1)}
                            aria-label="کاهش تعداد"
                            className="w-7 h-7 rounded-full bg-white border border-[#E2E8F0] flex items-center justify-center text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                          >
                            {c.quantity === 1 ? (
                              <Trash2 className="w-3 h-3 text-rose-500" />
                            ) : (
                              <Minus className="w-3 h-3" />
                            )}
                          </button>
                          <span className="w-6 text-center text-xs font-black text-[#0F172A] dark:text-white">
                            {toPersianDigits(c.quantity)}
                          </span>
                          <button
                            type="button"
                            onClick={() => void handleUpdateCartQty(c.gear.id, 1)}
                            aria-label="افزایش تعداد"
                            className="w-7 h-7 rounded-full bg-white border border-[#E2E8F0] flex items-center justify-center text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                          >
                            <Plus className="w-3 h-3" />
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}

                <div className="pt-3 border-t border-[#E2E8F0] dark:border-white/[0.08] space-y-3">
                  <div className="flex items-center justify-between text-xs font-extrabold">
                    <span className="text-[#475569] dark:text-[#9CA3AF]">
                      جمع قابل پرداخت:
                    </span>
                    <span className="text-sm font-black text-[#0F172A] dark:text-[#C7F636]">
                      {formatToman(cartSubtotal)}
                    </span>
                  </div>

                  <div>
                    <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                      شهر / محدوده ارسال
                    </label>
                    <select
                      value={checkoutCity}
                      onChange={(e) => setCheckoutCity(e.target.value)}
                      className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-semibold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                    >
                      {CITY_OPTIONS.map((c) => (
                        <option key={c} value={c}>
                          {c}
                        </option>
                      ))}
                    </select>
                  </div>

                  <div>
                    <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                      نشانی دقیق پستی
                    </label>
                    <textarea
                      rows={2}
                      value={shippingAddress}
                      onChange={(e) => setShippingAddress(e.target.value)}
                      placeholder="خیابان، کوچه، پلاک، واحد..."
                      className="w-full rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-2.5 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                    />
                  </div>

                  <div>
                    <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                      یادداشت سفارش (اختیاری)
                    </label>
                    <input
                      type="text"
                      value={orderNotes}
                      onChange={(e) => setOrderNotes(e.target.value)}
                      placeholder="سایز، زمان تحویل..."
                      className="w-full h-9 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                    />
                  </div>

                  <button
                    type="submit"
                    disabled={placingOrder || cart.length === 0}
                    className="w-full h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-50 inline-flex items-center justify-center gap-2"
                  >
                    <Truck className="w-4 h-4" />
                    <span>
                      {placingOrder ? "در حال ثبت سفارش..." : "ثبت سفارش تجهیزات"}
                    </span>
                  </button>
                </div>
              </form>

              {/* Order History */}
              <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-3 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none">
                <h3 className="text-sm font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
                  <PackageCheck className="w-4 h-4 text-[#4D7C0F] dark:text-[#C7F636]" />
                  <span>سفارش‌های ثبت‌شده ({toPersianDigits(orders.length)})</span>
                </h3>

                {orders.length === 0 ? (
                  <p className="text-xs text-[#64748B] dark:text-[#9CA3AF]">
                    هنوز سفارشی ثبت نشده است.
                  </p>
                ) : (
                  <div className="space-y-2.5 max-h-72 overflow-y-auto pe-1">
                    {orders.map((ord) => (
                      <div
                        key={ord.id}
                        className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 space-y-1.5 dark:bg-[#1A1D24] dark:border-white/[0.06]"
                      >
                        <div className="flex items-center justify-between text-xs font-extrabold">
                          <span className="text-[#0F172A] dark:text-white">
                            سفارش #{toPersianDigits(ord.id)}
                          </span>
                          <span className="rounded-full bg-[#ECFCCB] text-[#3F6212] px-2 py-0.5 text-[10px] dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                            ثبت‌شده
                          </span>
                        </div>
                        <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF]">
                          {ord.city} — {ord.shipping_address}
                        </p>
                        <div className="text-xs font-black text-[#3F6212] dark:text-[#C7F636]">
                          {toPersianDigits(
                            ord.total_label || formatToman(ord.total_toman)
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* ==================================================================== */}
      {/* TAB 3: DOCTOR REGISTRATION & CLINICAL TREATMENT PANEL                */}
      {/* ==================================================================== */}
      {activeTab === "doctor" && (
        <div className="space-y-6 healmo-fade-up">
          {!isDoctor ? (
            <form
              onSubmit={handleRegisterDoctor}
              className="rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-7 max-w-3xl mx-auto space-y-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none"
            >
              <div className="space-y-1.5">
                <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
                  <Stethoscope className="w-3.5 h-3.5" />
                  <span>پورتال پزشکان ورزشی و توان‌بخشی هیلمو</span>
                </span>
                <h2 className="text-lg sm:text-xl font-extrabold text-[#0F172A] dark:text-white">
                  ثبت‌نام به‌عنوان پزشک ورزشی و توان‌بخشی
                </h2>
                <p className="text-xs sm:text-sm text-[#475569] dark:text-[#9CA3AF]">
                  پس از تایید اطلاعات نظام پزشکی، پرونده‌های آسیب ورزشکاران همراه با نمودار تله‌متری لحظه‌ای در پنل شما نمایش داده می‌شوند.
                </p>
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                <div>
                  <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                    نام و نام خانوادگی پزشک
                  </label>
                  <input
                    type="text"
                    required
                    value={docRegName}
                    onChange={(e) => setDocRegName(e.target.value)}
                    placeholder="مثلاً: دکتر سارا شریفی"
                    className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs sm:text-sm text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                    کد نظام پزشکی
                  </label>
                  <input
                    type="text"
                    required
                    value={docRegCode}
                    onChange={(e) => setDocRegCode(e.target.value)}
                    placeholder="مثلاً: IRMC-24590"
                    className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs sm:text-sm text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                    تخصص پزشکی
                  </label>
                  <input
                    type="text"
                    required
                    value={docRegSpecialty}
                    onChange={(e) => setDocRegSpecialty(e.target.value)}
                    className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs sm:text-sm text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                    نام کلینیک یا مطب
                  </label>
                  <input
                    type="text"
                    required
                    value={docRegClinic}
                    onChange={(e) => setDocRegClinic(e.target.value)}
                    placeholder="مثلاً: کلینیک طب ورزش ونک"
                    className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs sm:text-sm text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                    شهر / محدوده مطب
                  </label>
                  <select
                    value={docRegCity}
                    onChange={(e) => setDocRegCity(e.target.value)}
                    className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs sm:text-sm text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                  >
                    {CITY_OPTIONS.map((c) => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="grid grid-cols-2 gap-2.5">
                  <div>
                    <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                      سابقه (سال)
                    </label>
                    <input
                      type="number"
                      min={0}
                      max={60}
                      value={docRegYears}
                      onChange={(e) => setDocRegYears(e.target.value)}
                      className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                      تعرفه ویزیت (تومان)
                    </label>
                    <input
                      type="number"
                      min={0}
                      step={10000}
                      value={docRegFee}
                      onChange={(e) => setDocRegFee(e.target.value)}
                      className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                    />
                  </div>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2">
                  رشته‌های ورزشی تحت پوشش
                </label>
                <div className="flex flex-wrap gap-2">
                  {SURVEY_SPORT_OPTIONS.map((s) => {
                    const active = docRegSports.includes(s);
                    return (
                      <button
                        key={s}
                        type="button"
                        onClick={() => toggleDocRegSport(s)}
                        className={`px-3 py-1.5 rounded-full border text-xs font-bold transition ${
                          active
                            ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                            : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                        }`}
                      >
                        {s}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1">
                  توضیحات تخصصی و بیوگرافی کوتاه
                </label>
                <textarea
                  rows={3}
                  value={docRegBio}
                  onChange={(e) => setDocRegBio(e.target.value)}
                  placeholder="تجربه بالینی در درمان آسیب‌های مفصلی و بازتوانی ورزشکاران..."
                  className="w-full rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                />
              </div>

              <label className="flex items-center gap-2.5 text-xs font-bold text-[#0F172A] dark:text-white cursor-pointer">
                <input
                  type="checkbox"
                  checked={docRegEmergency}
                  onChange={(e) => setDocRegEmergency(e.target.checked)}
                  className="w-4 h-4 accent-[#84CC16]"
                />
                <span>پذیرش گزارش‌های اضطراری ضربه و هشدار ضربان قلب</span>
              </label>

              <button
                type="submit"
                disabled={registeringDoctor}
                className="w-full h-12 rounded-full bg-[#C7F636] text-[#0B0C0E] text-sm font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-60 inline-flex items-center justify-center gap-2"
              >
                <BadgeCheck className="w-4 h-4" />
                <span>
                  {registeringDoctor
                    ? "در حال ثبت پروفایل پزشکی..."
                    : "ثبت و فعال‌سازی پنل پزشک ورزشی"}
                </span>
              </button>
            </form>
          ) : (
            <div className="space-y-5">
              {/* Doctor Profile Header */}
              <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 flex flex-wrap items-center justify-between gap-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none">
                <div className="flex items-center gap-3.5">
                  <div className="w-12 h-12 rounded-2xl bg-[#ECFCCB] border border-[#BEF264] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]">
                    <Stethoscope className="w-6 h-6" />
                  </div>
                  <div>
                    <div className="flex items-center gap-2">
                      <h2 className="text-base font-extrabold text-[#0F172A] dark:text-white">
                        {user?.full_name || "پزشک تاییدشده هیلمو"}
                      </h2>
                      <span className="inline-flex items-center gap-1 rounded-full bg-[#ECFCCB] text-[#3F6212] px-2.5 py-0.5 text-[10.5px] font-extrabold dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                        <BadgeCheck className="w-3 h-3" />
                        <span>پزشک تاییدشده</span>
                      </span>
                    </div>
                    <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
                      {user?.doctor_profile?.specialty || "متخصص طب ورزشی"} •{" "}
                      {user?.doctor_profile?.clinic_name || "کلینیک هیلمو"} • کد:{" "}
                      {toPersianDigits(
                        user?.doctor_profile?.medical_council_code || "ثبت‌شده"
                      )}
                    </p>
                  </div>
                </div>

                <span className="rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 py-1.5 text-xs font-extrabold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white">
                  {toPersianDigits(doctorCases.length)} پرونده ارجاع‌شده
                </span>
              </div>

              {/* Incoming Athlete Injury Cases */}
              {doctorCases.length === 0 ? (
                <div className="rounded-[26px] bg-white border border-[#E2E8F0] p-8 text-center space-y-2 dark:bg-[#14161A] dark:border-white/[0.08]">
                  <ClipboardList className="w-8 h-8 mx-auto text-[#4D7C0F] dark:text-[#C7F636]" />
                  <p className="text-sm font-extrabold text-[#0F172A] dark:text-white">
                    هنوز پرونده آسیب‌دیدگی برای شما ارسال نشده است
                  </p>
                  <p className="text-xs text-[#64748B] dark:text-[#9CA3AF]">
                    می‌توانید از تب «آسیب‌دیدگی و پزشک ورزشی» یک گزارش آزمایشی به نام خودتان ارسال و اینجا بررسی و درمان کنید.
                  </p>
                </div>
              ) : (
                <div className="space-y-5">
                  {doctorCases.map((c) => {
                    const draft = caseDrafts[c.id] || {
                      status: "in_rehab" as InjuryCaseStatus,
                      doctor_diagnosis: c.doctor_diagnosis || "",
                      doctor_rehab_plan: c.doctor_rehab_plan || "",
                      rest_days: c.rest_days || 5,
                      safe_max_hr: c.safe_max_hr || 135,
                      safe_max_g_force: c.safe_max_g_force || 1.8,
                      recommended_gear_ids: c.recommended_gear_ids || [],
                    };
                    const statusCfg =
                      STATUS_BADGE[c.status] || STATUS_BADGE.pending_review;
                    const snap = c.attached_health_snapshot || {};

                    return (
                      <article
                        key={c.id}
                        className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-4 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none"
                      >
                        <div className="flex flex-wrap items-start justify-between gap-3">
                          <div>
                            <div className="flex flex-wrap items-center gap-2">
                              <h3 className="text-sm sm:text-base font-extrabold text-[#0F172A] dark:text-white">
                                پرونده #{toPersianDigits(c.id)} —{" "}
                                {c.athlete_name || "ورزشکار"} ({c.injured_area})
                              </h3>
                              <span
                                className={`rounded-full border px-2.5 py-0.5 text-[10.5px] font-extrabold ${statusCfg.cls}`}
                              >
                                {statusCfg.label}
                              </span>
                            </div>
                            <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] mt-1">
                              {c.sport} • {MODE_LABEL_MAP[c.training_mode] || c.training_mode} •{" "}
                              {TRIGGER_LABEL[c.trigger_type] || c.trigger_type} • درد{" "}
                              {toPersianDigits(c.pain_level)}/۱۰
                            </p>
                          </div>

                          <div className="flex flex-wrap items-center gap-2 text-[11px] font-bold">
                            {Boolean(snap.age) && (
                              <span className="rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 py-1 dark:bg-[#1A1D24] dark:border-white/10">
                                سن: {toPersianDigits(String(snap.age))}
                              </span>
                            )}
                            {Boolean(snap.weight_kg) && (
                              <span className="rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 py-1 dark:bg-[#1A1D24] dark:border-white/10">
                                وزن: {toPersianDigits(String(snap.weight_kg))} ک‌گ
                              </span>
                            )}
                            {Boolean(snap.resting_hr) && (
                              <span className="rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 py-1 dark:bg-[#1A1D24] dark:border-white/10">
                                استراحت: {toPersianDigits(String(snap.resting_hr))} BPM
                              </span>
                            )}
                          </div>
                        </div>

                        <p className="text-xs text-[#334155] dark:text-[#D1D5DB] leading-relaxed">
                          {toPersianDigits(c.description)}
                        </p>

                        {/* Pre-Injury Telemetry Mini-Chart */}
                        <PreInjuryTelemetryMiniChart
                          attachedTelemetry={c.attached_telemetry || {}}
                          peakGForce={c.peak_g_force}
                          hrAtIncident={c.hr_at_incident}
                        />

                        {/* Doctor Clinical Response Form */}
                        <div className="pt-3 border-t border-[#E2E8F0] dark:border-white/[0.08] space-y-3">
                          <div className="grid grid-cols-1 sm:grid-cols-4 gap-2.5">
                            <div>
                              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                                وضعیت پرونده
                              </label>
                              <select
                                value={draft.status}
                                onChange={(e) =>
                                  setCaseDrafts((prev) => ({
                                    ...prev,
                                    [c.id]: {
                                      ...draft,
                                      status: e.target.value as InjuryCaseStatus,
                                    },
                                  }))
                                }
                                className="w-full h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 text-xs font-semibold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                              >
                                <option value="pending_review">در انتظار بررسی</option>
                                <option value="in_rehab">شروع بازتوانی ایمن</option>
                                <option value="urgent_visit">مراجعه حضوری فوری</option>
                                <option value="resolved">بهبودیافته</option>
                              </select>
                            </div>

                            <div>
                              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                                روز استراحت نسبی
                              </label>
                              <input
                                type="number"
                                min={0}
                                max={90}
                                value={draft.rest_days}
                                onChange={(e) =>
                                  setCaseDrafts((prev) => ({
                                    ...prev,
                                    [c.id]: {
                                      ...draft,
                                      rest_days: Number(e.target.value),
                                    },
                                  }))
                                }
                                className="w-full h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                              />
                            </div>

                            <div>
                              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                                سقف ضربان ایمن (BPM)
                              </label>
                              <input
                                type="number"
                                min={90}
                                max={200}
                                value={draft.safe_max_hr}
                                onChange={(e) =>
                                  setCaseDrafts((prev) => ({
                                    ...prev,
                                    [c.id]: {
                                      ...draft,
                                      safe_max_hr: Number(e.target.value),
                                    },
                                  }))
                                }
                                className="w-full h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                              />
                            </div>

                            <div>
                              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                                سقف شتاب مجاز (G)
                              </label>
                              <input
                                type="number"
                                step="0.1"
                                min={1}
                                max={4}
                                value={draft.safe_max_g_force}
                                onChange={(e) =>
                                  setCaseDrafts((prev) => ({
                                    ...prev,
                                    [c.id]: {
                                      ...draft,
                                      safe_max_g_force: Number(e.target.value),
                                    },
                                  }))
                                }
                                className="w-full h-9 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                              />
                            </div>
                          </div>

                          <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                            <div>
                              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                                تشخیص بالینی پزشک
                              </label>
                              <input
                                type="text"
                                value={draft.doctor_diagnosis}
                                onChange={(e) =>
                                  setCaseDrafts((prev) => ({
                                    ...prev,
                                    [c.id]: {
                                      ...draft,
                                      doctor_diagnosis: e.target.value,
                                    },
                                  }))
                                }
                                placeholder="مثلاً: التهاب خفیف تاندون کشکک زانو"
                                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                              />
                            </div>
                            <div>
                              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                                پروتکل و برنامه بازتوانی
                              </label>
                              <input
                                type="text"
                                value={draft.doctor_rehab_plan}
                                onChange={(e) =>
                                  setCaseDrafts((prev) => ({
                                    ...prev,
                                    [c.id]: {
                                      ...draft,
                                      doctor_rehab_plan: e.target.value,
                                    },
                                  }))
                                }
                                placeholder="تمرین ایزومتریک، استفاده از زانوبند و کنترل ضربان..."
                                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
                              />
                            </div>
                          </div>

                          <div>
                            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1.5">
                              تجهیزات بازتوانی تجویزی (چندانتخابی)
                            </label>
                            <div className="flex flex-wrap gap-1.5">
                              {allGearCatalog.slice(0, 8).map((g) => {
                                const selected =
                                  draft.recommended_gear_ids.includes(g.id);
                                return (
                                  <button
                                    key={g.id}
                                    type="button"
                                    onClick={() => {
                                      const nextIds = selected
                                        ? draft.recommended_gear_ids.filter(
                                            (id) => id !== g.id
                                          )
                                        : [...draft.recommended_gear_ids, g.id];
                                      setCaseDrafts((prev) => ({
                                        ...prev,
                                        [c.id]: {
                                          ...draft,
                                          recommended_gear_ids: nextIds,
                                        },
                                      }));
                                    }}
                                    className={`px-2.5 py-1 rounded-full border text-[10.5px] font-bold transition inline-flex items-center gap-1 ${
                                      selected
                                        ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                                        : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
                                    }`}
                                  >
                                    {selected && <Check className="w-3 h-3" />}
                                    <span>{g.name}</span>
                                  </button>
                                );
                              })}
                            </div>
                          </div>

                          <div className="flex justify-end">
                            <button
                              type="button"
                              disabled={respondingCaseId === c.id}
                              onClick={() => void handleRespondToCase(c.id)}
                              className="h-10 px-5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-60 inline-flex items-center gap-1.5"
                            >
                              <CheckCircle2 className="w-4 h-4" />
                              <span>
                                {respondingCaseId === c.id
                                  ? "در حال ثبت نسخه..."
                                  : "ثبت تشخیص و ارسال نسخه به ورزشکار"}
                              </span>
                            </button>
                          </div>
                        </div>
                      </article>
                    );
                  })}
                </div>
              )}
            </div>
          )}
        </div>
      )}
    </div>
  );
}
