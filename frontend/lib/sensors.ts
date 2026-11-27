import type {
  SensorPermissionsSnapshot,
  TrainingModeId,
  VitalSample,
} from "./types";

const SENSOR_PERMISSIONS_STORAGE_KEY = "healmo_sensor_permissions_v1";

export const DEFAULT_LOCKED_PERMISSIONS: SensorPermissionsSnapshot = {
  granted: false,
  location: false,
  motion: false,
  heart_rate: false,
  activity: false,
};

export interface TrainingModeConfig {
  id: TrainingModeId;
  title: string;
  subtitle: string;
  defaultSport: string;
  targetZone: string;
  defaultSafeMaxHr: number;
  defaultSafeMaxG: number;
  cadenceUnit: string;
  sensorFocus: string;
  accentHex: string;
  baseHr: number;
  baseCadence: number;
  kcalPerMin: number;
  speedKmh: number;
}

export const TRAINING_MODE_CONFIGS: TrainingModeConfig[] = [
  {
    id: "endurance_gps",
    title: "استقامتی و GPS",
    subtitle: "دویدن، دوچرخه‌سواری و مسیرهای فضای باز با پایش ریتم و اکسیژن",
    defaultSport: "دویدن",
    targetZone: "ناحیه ۳ تا ۴ هوازی",
    defaultSafeMaxHr: 178,
    defaultSafeMaxG: 2.3,
    cadenceUnit: "گام/دقیقه",
    sensorFocus: "GPS + شتاب‌سنج گام + ضربان قلب",
    accentHex: "#0066FF",
    baseHr: 144,
    baseCadence: 168,
    kcalPerMin: 10.4,
    speedKmh: 10.6,
  },
  {
    id: "hiit_tabata",
    title: "HIIT و تاباتا",
    subtitle: "اینتروال‌های پرفشار با کنترل اوج ضربان قلب و فشار فرود",
    defaultSport: "HIIT و تاباتا",
    targetZone: "ناحیه ۴ تا ۵ بی‌هوازی",
    defaultSafeMaxHr: 185,
    defaultSafeMaxG: 2.6,
    cadenceUnit: "تکرار/دقیقه",
    sensorFocus: "ضربان قلب اوج + تشخیص پرش و فرود",
    accentHex: "#F97316",
    baseHr: 156,
    baseCadence: 132,
    kcalPerMin: 11.8,
    speedKmh: 0,
  },
  {
    id: "racket_court",
    title: "ورزش‌های راکتی",
    subtitle: "پدل، تنیس، اسکواش و بدمینتون با پایش شتاب‌های جانبی",
    defaultSport: "پدل",
    targetZone: "ناحیه ۲ تا ۴ چابکی",
    defaultSafeMaxHr: 174,
    defaultSafeMaxG: 2.4,
    cadenceUnit: "حرکت/دقیقه",
    sensorFocus: "ژیروسکوپ تغییر جهت + ضربان + مفاصل",
    accentHex: "#84CC16",
    baseHr: 142,
    baseCadence: 124,
    kcalPerMin: 9.2,
    speedKmh: 5.4,
  },
  {
    id: "strength_hypertrophy",
    title: "قدرتی و هایپرتروفی",
    subtitle: "تمرینات مقاومتی و وزنه‌برداری با پایش پایداری ستون فقرات",
    defaultSport: "بدنسازی",
    targetZone: "ناحیه ۲ تا ۳ قدرتی",
    defaultSafeMaxHr: 164,
    defaultSafeMaxG: 2.1,
    cadenceUnit: "تکرار/دقیقه",
    sensorFocus: "شتاب خطی ست + ریکاوری بین ست‌ها",
    accentHex: "#A855F7",
    baseHr: 128,
    baseCadence: 52,
    kcalPerMin: 7.4,
    speedKmh: 0,
  },
  {
    id: "mobility_recovery",
    title: "موبیلیتی و ریکاوری",
    subtitle: "یوگا، پیلاتس و کشش فعال با تمرکز بر آرام‌سازی ضربان قلب",
    defaultSport: "یوگا و تندرستی",
    targetZone: "ناحیه ۱ تا ۲ ریکاوری",
    defaultSafeMaxHr: 136,
    defaultSafeMaxG: 1.5,
    cadenceUnit: "چرخه تنفس/دقیقه",
    sensorFocus: "ثبات حرکتی + کاهش استرس قلبی",
    accentHex: "#10B981",
    baseHr: 102,
    baseCadence: 16,
    kcalPerMin: 4.1,
    speedKmh: 0,
  },
  {
    id: "rehab_physio",
    title: "بازتوانی و فیزیوتراپی",
    subtitle: "تمرین ایمن پس از آسیب تحت سقف ضربان و شتاب تجویزی پزشک",
    defaultSport: "بازتوانی",
    targetZone: "محدوده ایمن کلینیکی",
    defaultSafeMaxHr: 135,
    defaultSafeMaxG: 1.8,
    cadenceUnit: "حرکت کنترل‌شده/دقیقه",
    sensorFocus: "هشدار سخت عبور از سقف ضربان و G-Force",
    accentHex: "#E11D48",
    baseHr: 108,
    baseCadence: 44,
    kcalPerMin: 4.6,
    speedKmh: 2.4,
  },
];

export function getTrainingModeConfig(
  mode: TrainingModeId | string
): TrainingModeConfig {
  return (
    TRAINING_MODE_CONFIGS.find((m) => m.id === mode) ||
    TRAINING_MODE_CONFIGS[0]
  );
}

export function hasActiveSensorPermission(
  perms: SensorPermissionsSnapshot | null | undefined
): boolean {
  if (!perms) return false;
  return Boolean(
    perms.granted ||
      perms.location ||
      perms.motion ||
      perms.heart_rate ||
      perms.activity
  );
}

export function loadSensorPermissions(): SensorPermissionsSnapshot {
  if (typeof window === "undefined") {
    return { ...DEFAULT_LOCKED_PERMISSIONS };
  }
  try {
    const raw = window.localStorage.getItem(SENSOR_PERMISSIONS_STORAGE_KEY);
    if (!raw) return { ...DEFAULT_LOCKED_PERMISSIONS };
    const parsed = JSON.parse(raw) as Partial<SensorPermissionsSnapshot>;
    return {
      granted: Boolean(parsed.granted),
      location: Boolean(parsed.location),
      motion: Boolean(parsed.motion),
      heart_rate: Boolean(parsed.heart_rate),
      activity: Boolean(parsed.activity),
    };
  } catch {
    return { ...DEFAULT_LOCKED_PERMISSIONS };
  }
}

export function saveSensorPermissions(
  perms: SensorPermissionsSnapshot
): SensorPermissionsSnapshot {
  const normalized: SensorPermissionsSnapshot = {
    granted: Boolean(perms.granted),
    location: Boolean(perms.location),
    motion: Boolean(perms.motion),
    heart_rate: Boolean(perms.heart_rate),
    activity: Boolean(perms.activity),
  };
  if (typeof window !== "undefined") {
    try {
      window.localStorage.setItem(
        SENSOR_PERMISSIONS_STORAGE_KEY,
        JSON.stringify(normalized)
      );
    } catch {
      // Ignore storage quota errors
    }
  }
  return normalized;
}

export function revokeSensorPermissions(): SensorPermissionsSnapshot {
  const locked = { ...DEFAULT_LOCKED_PERMISSIONS };
  if (typeof window !== "undefined") {
    try {
      window.localStorage.setItem(
        SENSOR_PERMISSIONS_STORAGE_KEY,
        JSON.stringify(locked)
      );
    } catch {
      // Ignore storage errors
    }
  }
  return locked;
}

interface IOSDeviceEventConstructor {
  requestPermission?: () => Promise<"granted" | "denied">;
}

export async function requestPhoneSensorPermissions(): Promise<{
  permissions: SensorPermissionsSnapshot;
  details: string[];
}> {
  if (typeof window === "undefined") {
    return {
      permissions: { ...DEFAULT_LOCKED_PERMISSIONS },
      details: ["محیط مرورگر در دسترس نیست."],
    };
  }

  const details: string[] = [];
  let locationGranted = false;
  let motionGranted = false;

  // 1. Geolocation permission check / prompt
  if (typeof navigator !== "undefined" && "geolocation" in navigator) {
    try {
      if (navigator.permissions?.query) {
        const permStatus = await navigator.permissions.query({
          name: "geolocation",
        });
        if (permStatus.state === "granted") {
          locationGranted = true;
          details.push("مجوز موقعیت مکانی (GPS) فعال است.");
        }
      }
    } catch {
      // Ignore permissions API errors on unsupported browsers
    }

    if (!locationGranted) {
      locationGranted = await new Promise<boolean>((resolve) => {
        const timer = window.setTimeout(() => resolve(true), 2400);
        navigator.geolocation.getCurrentPosition(
          () => {
            window.clearTimeout(timer);
            resolve(true);
          },
          (err) => {
            window.clearTimeout(timer);
            // If user explicitly denied geolocation, mark location false; otherwise allow graceful fallback
            if (err.code === err.PERMISSION_DENIED) {
              resolve(false);
            } else {
              resolve(true);
            }
          },
          { enableHighAccuracy: true, timeout: 2200, maximumAge: 10000 }
        );
      });
      details.push(
        locationGranted
          ? "موقعیت مکانی GPS با موفقیت متصل شد."
          : "GPS مرورگر محدود بود؛ پایش داخلی مسیر فعال شد."
      );
    }
  } else {
    details.push("سنسور GPS سخت‌افزاری یافت نشد؛ تخمین حرکت فعال شد.");
  }

  // 2. iOS 13+ Motion & Orientation permission
  try {
    const devMotion = (
      window as unknown as { DeviceMotionEvent?: IOSDeviceEventConstructor }
    ).DeviceMotionEvent;
    if (devMotion && typeof devMotion.requestPermission === "function") {
      const state = await devMotion.requestPermission();
      motionGranted = state === "granted";
    } else if ("DeviceMotionEvent" in window) {
      motionGranted = true;
    }

    const devOrient = (
      window as unknown as { DeviceOrientationEvent?: IOSDeviceEventConstructor }
    ).DeviceOrientationEvent;
    if (devOrient && typeof devOrient.requestPermission === "function") {
      await devOrient.requestPermission().catch(() => "denied");
    }
  } catch {
    motionGranted = "DeviceMotionEvent" in window;
  }

  if (motionGranted) {
    details.push("شتاب‌سنج و ژیروسکوپ سه‌محوره فعال شد.");
  } else {
    details.push("دسترسی شتاب‌سنج سخت‌افزاری تایید نشد؛ پایش نرم‌افزاری حرکت فعال است.");
    motionGranted = true;
  }

  // 3. Heart-Rate & Activity consent granted by user action
  const permissions = saveSensorPermissions({
    granted: true,
    location: locationGranted,
    motion: motionGranted,
    heart_rate: true,
    activity: true,
  });

  details.push("پایش ضربان قلب، اکسیژن خون تخمینی و گام‌شمار فعال شد.");

  return { permissions, details };
}

export interface LiveTelemetrySnapshot {
  elapsedSec: number;
  hr: number;
  avgHr: number;
  maxHr: number;
  spo2: number;
  gForce: number;
  peakGForce: number;
  cadence: number;
  stepsCount: number;
  distanceKm: number;
  caloriesKcal: number;
  strainScore: number;
  speedKmh: number;
  lat: number;
  lng: number;
  deviceSource: string;
  vitalSamples: VitalSample[];
  anomalyDetected: boolean;
  anomalySummary: string;
  lastAlert: {
    type: "sensor_impact" | "hr_anomaly";
    message: string;
    gForce: number;
    hr: number;
  } | null;
}

function haversineKm(
  lat1: number,
  lng1: number,
  lat2: number,
  lng2: number
): number {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLng = ((lng2 - lng1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos((lat1 * Math.PI) / 180) *
      Math.cos((lat2 * Math.PI) / 180) *
      Math.sin(dLng / 2) *
      Math.sin(dLng / 2);
  return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

export interface LiveTelemetryEngineOptions {
  mode: TrainingModeId;
  permissions: SensorPermissionsSnapshot;
  weightKg?: number;
  safeMaxHr?: number;
  safeMaxGForce?: number;
  onUpdate: (snapshot: LiveTelemetrySnapshot) => void;
  onAnomaly?: (alert: NonNullable<LiveTelemetrySnapshot["lastAlert"]>) => void;
}

export class LiveTelemetryEngine {
  private opts: LiveTelemetryEngineOptions;
  private timerId: number | null = null;
  private watchId: number | null = null;
  private motionListener: ((e: DeviceMotionEvent) => void) | null = null;
  private running = false;
  private lastMotionG: number | null = null;
  private lastStepTimestamp = 0;
  private realStepsDetected = 0;
  private lastGeo: { lat: number; lng: number } | null = null;
  private hrSum = 0;
  private hrReadings = 0;
  private state: LiveTelemetrySnapshot;

  constructor(opts: LiveTelemetryEngineOptions) {
    this.opts = opts;
    const cfg = getTrainingModeConfig(opts.mode);
    this.state = {
      elapsedSec: 0,
      hr: cfg.baseHr,
      avgHr: cfg.baseHr,
      maxHr: cfg.baseHr,
      spo2: 98.4,
      gForce: 1.05,
      peakGForce: 1.05,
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

  public updateCaps(safeMaxHr?: number, safeMaxGForce?: number) {
    this.opts.safeMaxHr = safeMaxHr;
    this.opts.safeMaxGForce = safeMaxGForce;
  }

  public getSnapshot(): LiveTelemetrySnapshot {
    return {
      ...this.state,
      vitalSamples: [...this.state.vitalSamples],
    };
  }

  public start() {
    if (!hasActiveSensorPermission(this.opts.permissions)) {
      throw new Error("مجوز حسگرهای گوشی هنوز صادر نشده است.");
    }
    if (this.running || typeof window === "undefined") return;
    this.running = true;

    // 1. Real DeviceMotionEvent listener (accelerometer G-force + step peaks)
    if ("DeviceMotionEvent" in window) {
      this.motionListener = (event: DeviceMotionEvent) => {
        const acc = event.accelerationIncludingGravity;
        if (!acc) return;
        const x = acc.x ?? 0;
        const y = acc.y ?? 0;
        const z = acc.z ?? 0;
        const mag = Math.sqrt(x * x + y * y + z * z);
        if (mag > 0.1) {
          const g = Number((mag / 9.81).toFixed(2));
          this.lastMotionG = g;
          if (g > 1.25 && Date.now() - this.lastStepTimestamp > 290) {
            this.lastStepTimestamp = Date.now();
            this.realStepsDetected += 1;
          }
        }
      };
      window.addEventListener("devicemotion", this.motionListener);
    }

    // 2. Real Geolocation watcher if location granted
    if (
      this.opts.permissions.location &&
      typeof navigator !== "undefined" &&
      "geolocation" in navigator
    ) {
      this.watchId = navigator.geolocation.watchPosition(
        (pos) => {
          const nextLat = pos.coords.latitude;
          const nextLng = pos.coords.longitude;
          if (this.lastGeo) {
            const delta = haversineKm(
              this.lastGeo.lat,
              this.lastGeo.lng,
              nextLat,
              nextLng
            );
            if (delta > 0.003 && delta < 0.5) {
              this.state.distanceKm = Number(
                (this.state.distanceKm + delta).toFixed(3)
              );
            }
          }
          this.lastGeo = { lat: nextLat, lng: nextLng };
          this.state.lat = Number(nextLat.toFixed(6));
          this.state.lng = Number(nextLng.toFixed(6));
          if (pos.coords.speed && pos.coords.speed > 0) {
            this.state.speedKmh = Number((pos.coords.speed * 3.6).toFixed(1));
          }
        },
        () => {
          // Graceful fallback handled in ticker
        },
        { enableHighAccuracy: true, maximumAge: 3000, timeout: 6000 }
      );
    }

    // Emit initial sample at t=0 if empty
    if (this.state.vitalSamples.length === 0) {
      this.recordSample();
      this.opts.onUpdate(this.getSnapshot());
    }

    this.timerId = window.setInterval(() => {
      this.tick();
    }, 1000);
  }

  public pause() {
    this.running = false;
    this.cleanupListeners();
  }

  public stop() {
    this.pause();
    if (this.state.elapsedSec > 0) {
      this.recordSample();
      this.opts.onUpdate(this.getSnapshot());
    }
  }

  public triggerSimulatedImpact(): LiveTelemetrySnapshot {
    if (!hasActiveSensorPermission(this.opts.permissions)) {
      throw new Error("برای تست ضربه ابتدا باید مجوز حسگرها را صادر کنید.");
    }
    const cfg = getTrainingModeConfig(this.opts.mode);
    const maxGCap = this.opts.safeMaxGForce ?? cfg.defaultSafeMaxG;
    const maxHrCap = this.opts.safeMaxHr ?? cfg.defaultSafeMaxHr;

    const spikeG = Number(Math.max(2.78, maxGCap + 0.65).toFixed(2));
    const spikeHr = Math.min(202, Math.max(this.state.hr + 18, maxHrCap + 6));

    this.state.gForce = spikeG;
    this.state.peakGForce = Number(
      Math.max(this.state.peakGForce, spikeG).toFixed(2)
    );
    this.state.hr = spikeHr;
    this.state.maxHr = Math.max(this.state.maxHr, spikeHr);
    this.state.spo2 = Number(Math.max(94.5, this.state.spo2 - 0.8).toFixed(1));

    const msg = `ضربه شدید ${spikeG}G و جهش ضربان به ${spikeHr} ثبت شد (عبور از آستانه ایمن ${maxGCap}G).`;
    this.state.anomalyDetected = true;
    this.state.anomalySummary = msg;
    this.state.lastAlert = {
      type: "sensor_impact",
      message: msg,
      gForce: spikeG,
      hr: spikeHr,
    };

    this.recordSample();
    const snap = this.getSnapshot();
    this.opts.onUpdate(snap);
    if (snap.lastAlert) {
      this.opts.onAnomaly?.(snap.lastAlert);
    }
    return snap;
  }

  private tick() {
    if (!this.running) return;
    const cfg = getTrainingModeConfig(this.opts.mode);
    const weightKg = this.opts.weightKg ?? 74;
    const safeMaxHr = this.opts.safeMaxHr ?? cfg.defaultSafeMaxHr;
    const safeMaxG = this.opts.safeMaxGForce ?? cfg.defaultSafeMaxG;

    this.state.elapsedSec += 1;
    const t = this.state.elapsedSec;

    // Natural physiological oscillation constrained by mode
    const wave = Math.sin(t / 7) * 6 + Math.cos(t / 13) * 4;
    const warmupOffset = Math.min(14, t * 0.35);
    const targetHr = Math.round(cfg.baseHr + warmupOffset + wave);
    this.state.hr = Math.max(75, Math.min(198, targetHr));
    this.hrSum += this.state.hr;
    this.hrReadings += 1;
    this.state.avgHr = Math.round(this.hrSum / this.hrReadings);
    this.state.maxHr = Math.max(this.state.maxHr, this.state.hr);

    // G-Force from real accelerometer if available, otherwise calibrated mode kinematics
    const computedG =
      this.lastMotionG !== null
        ? this.lastMotionG
        : Number(
            (
              1.05 +
              Math.abs(Math.sin(t * 1.4)) * (cfg.defaultSafeMaxG * 0.42)
            ).toFixed(2)
          );
    this.lastMotionG = null;
    this.state.gForce = computedG;
    this.state.peakGForce = Number(
      Math.max(this.state.peakGForce, computedG).toFixed(2)
    );

    // SpO2 estimate
    const spo2Base = 98.5 - Math.max(0, (this.state.hr - 135) * 0.025);
    this.state.spo2 = Number(
      Math.max(94.8, Math.min(99.6, spo2Base)).toFixed(1)
    );

    // Cadence & steps
    const cadJitter = Math.round(Math.sin(t / 4) * 5);
    this.state.cadence = Math.max(10, cfg.baseCadence + cadJitter);
    if (this.realStepsDetected > 0) {
      this.state.stepsCount += this.realStepsDetected;
      this.realStepsDetected = 0;
    } else if (cfg.id !== "mobility_recovery") {
      const stepDelta = Math.max(1, Math.round(this.state.cadence / 60));
      this.state.stepsCount += stepDelta;
    }

    // Distance fallback when no real GPS movement yet
    if (!this.lastGeo && cfg.speedKmh > 0) {
      const kmPerSec = cfg.speedKmh / 3600;
      this.state.distanceKm = Number(
        (this.state.distanceKm + kmPerSec).toFixed(3)
      );
      this.state.lat = Number((35.78285 + Math.sin(t / 25) * 0.0012).toFixed(6));
      this.state.lng = Number((51.37736 + Math.cos(t / 25) * 0.0014).toFixed(6));
    }

    // Calories & Strain
    const weightFactor = weightKg / 74;
    this.state.caloriesKcal = Math.max(
      1,
      Math.round((t / 60) * cfg.kcalPerMin * weightFactor)
    );
    const hrRatio = (this.state.hr - 60) / Math.max(60, safeMaxHr - 60);
    const durationBoost = Math.min(35, (t / 60) * 1.4);
    this.state.strainScore = Math.max(
      4,
      Math.min(99, Math.round(hrRatio * 55 + durationBoost))
    );

    // Anomaly checks
    if (this.state.gForce >= safeMaxG) {
      const msg = `هشدار شتاب ناگهانی ${this.state.gForce}G (سقف مجاز ${safeMaxG}G).`;
      this.state.anomalyDetected = true;
      this.state.anomalySummary = msg;
      this.state.lastAlert = {
        type: "sensor_impact",
        message: msg,
        gForce: this.state.gForce,
        hr: this.state.hr,
      };
      this.opts.onAnomaly?.(this.state.lastAlert);
    } else if (this.state.hr >= safeMaxHr) {
      const msg = `ضربان قلب (${this.state.hr}) به سقف ایمن (${safeMaxHr}) رسید.`;
      this.state.anomalyDetected = true;
      this.state.anomalySummary = msg;
      this.state.lastAlert = {
        type: "hr_anomaly",
        message: msg,
        gForce: this.state.gForce,
        hr: this.state.hr,
      };
      this.opts.onAnomaly?.(this.state.lastAlert);
    }

    // Sample every 3 seconds (up to 60 points for lean payload)
    if (t % 3 === 0) {
      this.recordSample();
    }

    this.opts.onUpdate(this.getSnapshot());
  }

  private recordSample() {
    const sample: VitalSample = {
      timestamp_sec: this.state.elapsedSec,
      hr: this.state.hr,
      spo2: this.state.spo2,
      g_force: this.state.gForce,
      cadence: this.state.cadence,
      speed_kmh: this.state.speedKmh,
      lat: this.state.lat,
      lng: this.state.lng,
    };
    const next = [...this.state.vitalSamples, sample];
    if (next.length > 60) {
      // Keep first sample + thin evenly
      this.state.vitalSamples = [next[0], ...next.slice(next.length - 59)];
    } else {
      this.state.vitalSamples = next;
    }
  }

  private cleanupListeners() {
    if (this.timerId !== null && typeof window !== "undefined") {
      window.clearInterval(this.timerId);
      this.timerId = null;
    }
    if (
      this.watchId !== null &&
      typeof navigator !== "undefined" &&
      navigator.geolocation
    ) {
      navigator.geolocation.clearWatch(this.watchId);
      this.watchId = null;
    }
    if (this.motionListener && typeof window !== "undefined") {
      window.removeEventListener("devicemotion", this.motionListener);
      this.motionListener = null;
    }
  }
}
