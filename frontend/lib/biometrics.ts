import type { DailyHealthLog, HealthProfile, HeartRateZone } from "./types";

export function calculateBmi(weightKg: number, heightCm: number): {
  bmi: number;
  category: string;
} {
  const hM = Math.max(1.0, heightCm / 100);
  const bmi = Number((weightKg / (hM * hM)).toFixed(1));
  let category = "نرمال";
  if (bmi < 18.5) category = "کمبود وزن";
  else if (bmi < 25) category = "محدوده نرمال";
  else if (bmi < 30) category = "اضافه‌وزن";
  else category = "چاقی";
  return { bmi, category };
}

export function calculateBmr(
  weightKg: number,
  heightCm: number,
  age: number,
  gender: string
): number {
  const base = 10 * weightKg + 6.25 * heightCm - 5 * age;
  if (gender === "female") return Math.round(base - 161);
  if (gender === "other") return Math.round(base - 78);
  return Math.round(base + 5);
}

export function calculateKarvonenZones(
  age: number,
  restingHr: number,
  zoneMinutes?: number[]
): HeartRateZone[] {
  const maxHr = Math.max(130, 220 - Math.max(10, Math.min(90, age)));
  const rhr = Math.max(38, Math.min(110, restingHr));
  const hrr = Math.max(40, maxHr - rhr);

  const defs = [
    {
      zone: "Z1",
      label: "گرم‌کردن و ریکاوری",
      description: "۵۰ تا ۶۰٪ ذخیره ضربان قلب",
      low: 0.5,
      high: 0.6,
      defaultMin: 42,
      color: "#38BDF8",
    },
    {
      zone: "Z2",
      label: "استقامت و چربی‌سوزی",
      description: "۶۰ تا ۷۰٪ ذخیره ضربان قلب",
      low: 0.6,
      high: 0.7,
      defaultMin: 88,
      color: "#22C55E",
    },
    {
      zone: "Z3",
      label: "هوازی تمپو",
      description: "۷۰ تا ۸۰٪ ذخیره ضربان قلب",
      low: 0.7,
      high: 0.8,
      defaultMin: 64,
      color: "#C7F636",
    },
    {
      zone: "Z4",
      label: "آستانه لاکتات",
      description: "۸۰ تا ۹۰٪ ذخیره ضربان قلب",
      low: 0.8,
      high: 0.9,
      defaultMin: 36,
      color: "#F59E0B",
    },
    {
      zone: "Z5",
      label: "حداکثر توان و HIIT",
      description: "۹۰ تا ۱۰۰٪ ذخیره ضربان قلب",
      low: 0.9,
      high: 1.0,
      defaultMin: 18,
      color: "#F43F5E",
    },
  ];

  const mins = defs.map((d, i) => zoneMinutes?.[i] ?? d.defaultMin);
  const totalMin = Math.max(1, mins.reduce((a, b) => a + b, 0));

  return defs.map((d, idx) => ({
    zone: d.zone,
    label: d.label,
    description: d.description,
    min_bpm: Math.round(rhr + hrr * d.low),
    max_bpm: Math.round(rhr + hrr * d.high),
    minutes: mins[idx],
    percent: Math.round((mins[idx] / totalMin) * 100),
    color_hex: d.color,
  }));
}

export function enrichHealthProfile(profile: HealthProfile): HealthProfile {
  const { bmi, category } = calculateBmi(profile.weight_kg, profile.height_cm);
  const bmr = calculateBmr(
    profile.weight_kg,
    profile.height_cm,
    profile.age,
    profile.gender
  );
  const maxHr = Math.max(130, 220 - profile.age);
  return {
    ...profile,
    bmi,
    bmi_category: category,
    bmr,
    max_hr: maxHr,
  };
}

export function calculateReadiness(
  log: Pick<
    DailyHealthLog,
    | "sleep_hours"
    | "sleep_quality"
    | "water_ml"
    | "steps_count"
    | "mood"
    | "soreness"
    | "stress"
  >,
  profile: Pick<HealthProfile, "daily_water_goal_ml" | "daily_steps_goal">
): {
  score: number;
  label: string;
  advice: string;
} {
  const sleepScore = Math.min(1, log.sleep_hours / 8) * 30;
  const qualityScore = (Math.max(1, Math.min(5, log.sleep_quality)) / 5) * 15;
  const waterGoal = Math.max(1000, profile.daily_water_goal_ml || 2500);
  const waterScore = Math.min(1, log.water_ml / waterGoal) * 15;
  const stepsGoal = Math.max(2000, profile.daily_steps_goal || 8500);
  const stepsScore = Math.min(1, log.steps_count / stepsGoal) * 10;
  const moodScore = (Math.max(1, Math.min(5, log.mood)) / 5) * 12;
  const sorenessPenalty = ((Math.max(1, Math.min(5, log.soreness)) - 1) / 4) * 9;
  const stressPenalty = ((Math.max(1, Math.min(5, log.stress)) - 1) / 4) * 9;

  const raw =
    sleepScore +
    qualityScore +
    waterScore +
    stepsScore +
    moodScore +
    (18 - sorenessPenalty - stressPenalty);

  const score = Math.max(15, Math.min(99, Math.round(raw)));

  if (score >= 82) {
    return {
      score,
      label: "آمادگی اوج",
      advice:
        "بدن شما در وضعیت ایده‌آل است؛ امروز برای تمرینات پرفشار تاباتا یا مسابقه پدل سنگین کاملاً آماده هستید.",
    };
  }
  if (score >= 64) {
    return {
      score,
      label: "آمادگی خوب",
      advice:
        "تعادل ریکاوری مناسب است؛ یک دویدن هوازی یا تمرین فنی با شدت متوسط بهترین بازده را خواهد داشت.",
    };
  }
  if (score >= 45) {
    return {
      score,
      label: "نیازمند ریکاوری فعال",
      advice:
        "خواب یا سطح خستگی کمی فشار نشان می‌دهد؛ تمرین سبک موبیلیتی، پیاده‌روی یا یوگا و هیدراتاسیون بیشتر پیشنهاد می‌شود.",
    };
  }
  return {
    score,
    label: "اولویت با استراحت",
    advice:
      "شاخص فشار یا کم‌خوابی بالاست؛ امروز تمرکز را روی خواب باکیفیت، نوشیدن آب و ریکاوری کامل بگذارید.",
  };
}
