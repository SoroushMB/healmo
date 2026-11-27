import { toPersianDigits } from "./persian";
import type {
  ActivitySeriesPoint,
  ConsistencyDay,
  DailyHealthLog,
  HealthProfile,
  RoutePoint,
  TabataPreset,
  Workout,
} from "./types";

function interpolateRoute(
  waypoints: Array<{ lat: number; lng: number; ele: number; hr: number; pace: number }>,
  totalDurationSec: number,
  totalDistanceKm: number
): RoutePoint[] {
  const count = waypoints.length;
  let nextKm = 1;
  return waypoints.map((pt, idx) => {
    const progress = count > 1 ? idx / (count - 1) : 0;
    const distAtPoint = progress * totalDistanceKm;
    let kmSplit: number | undefined;
    if (distAtPoint >= nextKm) {
      kmSplit = nextKm;
      nextKm += 1;
    }
    return {
      lat: Number(pt.lat.toFixed(6)),
      lng: Number(pt.lng.toFixed(6)),
      ele: Math.round(pt.ele),
      hr: Math.round(pt.hr),
      pace_sec_per_km: Math.round(pt.pace),
      timestamp_sec: Math.round(progress * totalDurationSec),
      km_split: kmSplit,
    };
  });
}

export const INITIAL_HEALTH_PROFILE: HealthProfile = {
  user_id: 1,
  age: 29,
  gender: "male",
  height_cm: 179,
  weight_kg: 75.5,
  target_weight_kg: 73,
  resting_hr: 56,
  injuries: "حساسیت خفیف زانوی راست در شیب‌های تند",
  daily_steps_goal: 9000,
  daily_water_goal_ml: 2600,
  daily_sleep_goal_hours: 8,
};

export const INITIAL_TODAY_LOG: Omit<DailyHealthLog, "readiness_score"> = {
  id: 1,
  date: "۱۴۰۵/۰۹/۱۴",
  date_label: "امروز • ۱۴ آذر",
  sleep_hours: 7.6,
  sleep_quality: 4,
  water_ml: 1750,
  steps_count: 6840,
  mood: 4,
  soreness: 2,
  stress: 2,
  resting_hr: 56,
  weight_kg: 75.5,
  notes: "انرژی صبحگاهی خوب، آماده تمرین عصرگاهی یا دویدن سبک",
};

export const INITIAL_WORKOUTS: Workout[] = [
  {
    id: 101,
    user_id: 1,
    title: "صعود و تریل‌رانینگ بام تهران تا ایستگاه ۱ توچال",
    sport: "دویدن",
    workout_type: "outdoor_gps",
    date_label: "امروز • ۰۷:۱۰",
    start_time_label: "۰۷:۱۰",
    duration_sec: 2490,
    distance_km: 5.4,
    elevation_gain_m: 385,
    calories: 512,
    avg_hr: 158,
    max_hr: 179,
    avg_pace_sec_per_km: 461,
    rpe: 8,
    feeling: "پرقدرت",
    gear: "کفش تریل سالومون Speedcross",
    notes: "هوای خنک کوهستان، شیب منظم از پارکینگ بام تا ایستگاه اول و برگشت با گام کنترل‌شده.",
    city: "تهران، ولنجک و توچال",
    route_name: "بام تهران ← چشمه ← ایستگاه ۱ توچال",
    kudos_count: 14,
    has_kudos: true,
    training_load: 86,
    route_points: interpolateRoute(
      [
        { lat: 35.8048, lng: 51.4012, ele: 1795, hr: 122, pace: 480 },
        { lat: 35.8064, lng: 51.4005, ele: 1818, hr: 135, pace: 495 },
        { lat: 35.8082, lng: 51.3997, ele: 1846, hr: 146, pace: 510 },
        { lat: 35.8101, lng: 51.3988, ele: 1882, hr: 154, pace: 525 },
        { lat: 35.8122, lng: 51.3992, ele: 1924, hr: 161, pace: 540 },
        { lat: 35.8141, lng: 51.4004, ele: 1968, hr: 166, pace: 548 },
        { lat: 35.8162, lng: 51.3999, ele: 2012, hr: 170, pace: 552 },
        { lat: 35.8185, lng: 51.3989, ele: 2064, hr: 174, pace: 560 },
        { lat: 35.8206, lng: 51.3996, ele: 2116, hr: 177, pace: 568 },
        { lat: 35.8229, lng: 51.4008, ele: 2158, hr: 179, pace: 540 },
        { lat: 35.8248, lng: 51.4015, ele: 2180, hr: 175, pace: 495 },
        { lat: 35.8225, lng: 51.4024, ele: 2135, hr: 164, pace: 420 },
        { lat: 35.8194, lng: 51.4029, ele: 2050, hr: 156, pace: 398 },
        { lat: 35.8158, lng: 51.4026, ele: 1965, hr: 150, pace: 390 },
        { lat: 35.8118, lng: 51.4021, ele: 1890, hr: 147, pace: 402 },
        { lat: 35.8081, lng: 51.4018, ele: 1835, hr: 142, pace: 415 },
        { lat: 35.8051, lng: 51.4015, ele: 1798, hr: 134, pace: 430 },
      ],
      2490,
      5.4
    ),
  },
  {
    id: 102,
    user_id: 1,
    title: "تمپو ران صبحگاهی در حلقه پارک ملت",
    sport: "دویدن",
    workout_type: "outdoor_gps",
    date_label: "دیروز • ۰۶:۴۵",
    start_time_label: "۰۶:۴۵",
    duration_sec: 1320,
    distance_km: 4.2,
    elevation_gain_m: 44,
    calories: 325,
    avg_hr: 152,
    max_hr: 168,
    avg_pace_sec_per_km: 314,
    rpe: 7,
    feeling: "عالی",
    gear: "نایکی Pegasus 41",
    notes: "دو دور کامل پارک ملت با حفظ ریتم هوازی یکنواخت و شتاب‌گیری در ۵۰۰ متر پایانی.",
    city: "تهران، ولیعصر",
    route_name: "حلقه پارک ملت و خیابان ولیعصر",
    kudos_count: 9,
    has_kudos: false,
    training_load: 64,
    route_points: interpolateRoute(
      [
        { lat: 35.7758, lng: 51.4098, ele: 1488, hr: 118, pace: 345 },
        { lat: 35.7776, lng: 51.4092, ele: 1495, hr: 136, pace: 332 },
        { lat: 35.7798, lng: 51.4086, ele: 1506, hr: 148, pace: 320 },
        { lat: 35.7822, lng: 51.4088, ele: 1516, hr: 154, pace: 315 },
        { lat: 35.7846, lng: 51.4096, ele: 1524, hr: 159, pace: 310 },
        { lat: 35.7859, lng: 51.4114, ele: 1521, hr: 162, pace: 306 },
        { lat: 35.7848, lng: 51.4132, ele: 1512, hr: 157, pace: 312 },
        { lat: 35.7826, lng: 51.4136, ele: 1504, hr: 155, pace: 315 },
        { lat: 35.7801, lng: 51.4131, ele: 1496, hr: 153, pace: 318 },
        { lat: 35.7778, lng: 51.4122, ele: 1491, hr: 158, pace: 304 },
        { lat: 35.7762, lng: 51.4109, ele: 1489, hr: 166, pace: 288 },
        { lat: 35.7759, lng: 51.4099, ele: 1488, hr: 144, pace: 310 },
      ],
      1320,
      4.2
    ),
  },
  {
    id: 103,
    user_id: 1,
    title: "تاباتا چربی‌سوزی انفجاری + آمادگی پدل",
    sport: "تناسب اندام و HIIT",
    workout_type: "tabata_hiit",
    date_label: "۲ روز پیش • ۱۹:۳۰",
    start_time_label: "۱۹:۳۰",
    duration_sec: 960,
    distance_km: 0,
    elevation_gain_m: 0,
    calories: 215,
    avg_hr: 164,
    max_hr: 182,
    rpe: 9,
    feeling: "پرقدرت",
    gear: "مت ورزشی + کش مقاومتی",
    notes: "دو چرخه کامل ۸ رانده تاباتا شامل برپی، اسکات پرشی، کوهنورد و پلانک چرخشی.",
    city: "تهران، سعادت‌آباد",
    route_name: "تمرین تناوبی استودیو",
    kudos_count: 11,
    has_kudos: true,
    training_load: 72,
    route_points: [],
    tabata_summary: {
      rounds: 8,
      cycles: 2,
      work_sec: 20,
      rest_sec: 10,
      preset_name: "آمادگی انفجاری پدل و تنیس",
    },
  },
  {
    id: 104,
    user_id: 1,
    title: "دوچرخه و پیست دور دریاچه چیتگر",
    sport: "دوچرخه‌سواری",
    workout_type: "outdoor_gps",
    date_label: "۴ روز پیش • ۱۶:۴۵",
    start_time_label: "۱۶:۴۵",
    duration_sec: 1680,
    distance_km: 6.8,
    elevation_gain_m: 38,
    calories: 284,
    avg_hr: 138,
    max_hr: 159,
    avg_pace_sec_per_km: 247,
    rpe: 6,
    feeling: "متعادل",
    gear: "دوچرخه شهری جاینت Escape",
    notes: "مسیر پیوسته حاشیه دریاچه شهدای خلیج فارس در غروب آفتاب.",
    city: "تهران، چیتگر",
    route_name: "حلقه پیرامون دریاچه چیتگر",
    kudos_count: 7,
    has_kudos: false,
    training_load: 52,
    route_points: interpolateRoute(
      [
        { lat: 35.7445, lng: 51.2082, ele: 1272, hr: 118, pace: 265 },
        { lat: 35.7468, lng: 51.2098, ele: 1276, hr: 128, pace: 255 },
        { lat: 35.7495, lng: 51.2124, ele: 1282, hr: 136, pace: 245 },
        { lat: 35.7512, lng: 51.2162, ele: 1288, hr: 144, pace: 240 },
        { lat: 35.7506, lng: 51.2206, ele: 1286, hr: 148, pace: 235 },
        { lat: 35.7481, lng: 51.2238, ele: 1280, hr: 152, pace: 238 },
        { lat: 35.7452, lng: 51.2232, ele: 1274, hr: 146, pace: 242 },
        { lat: 35.7429, lng: 51.2201, ele: 1270, hr: 139, pace: 248 },
        { lat: 35.7422, lng: 51.2158, ele: 1268, hr: 135, pace: 252 },
        { lat: 35.7431, lng: 51.2116, ele: 1270, hr: 132, pace: 256 },
        { lat: 35.7444, lng: 51.2084, ele: 1272, hr: 129, pace: 260 },
      ],
      1680,
      6.8
    ),
  },
  {
    id: 105,
    user_id: 1,
    title: "دویدن غروب از پارک آب‌وآتش روی پل طبیعت",
    sport: "دویدن",
    workout_type: "outdoor_gps",
    date_label: "۶ روز پیش • ۱۷:۲۰",
    start_time_label: "۱۷:۲۰",
    duration_sec: 1180,
    distance_km: 3.6,
    elevation_gain_m: 62,
    calories: 278,
    avg_hr: 149,
    max_hr: 165,
    avg_pace_sec_per_km: 327,
    rpe: 7,
    feeling: "عالی",
    gear: "نایکی Pegasus 41",
    notes: "شروع از بوستان آب‌وآتش، عبور از پل طبیعت به سمت پارک طالقانی و برگشت.",
    city: "تهران، اراضی عباس‌آباد",
    route_name: "آب‌وآتش ← پل طبیعت ← بوستان طالقانی",
    kudos_count: 16,
    has_kudos: true,
    training_load: 58,
    route_points: interpolateRoute(
      [
        { lat: 35.7544, lng: 51.4162, ele: 1418, hr: 124, pace: 345 },
        { lat: 35.7549, lng: 51.4188, ele: 1432, hr: 140, pace: 335 },
        { lat: 35.7556, lng: 51.4214, ele: 1446, hr: 152, pace: 325 },
        { lat: 35.7562, lng: 51.4239, ele: 1458, hr: 158, pace: 322 },
        { lat: 35.7568, lng: 51.4264, ele: 1464, hr: 162, pace: 330 },
        { lat: 35.7552, lng: 51.4258, ele: 1452, hr: 154, pace: 324 },
        { lat: 35.7541, lng: 51.4232, ele: 1440, hr: 150, pace: 318 },
        { lat: 35.7536, lng: 51.4202, ele: 1428, hr: 148, pace: 315 },
        { lat: 35.7541, lng: 51.4172, ele: 1420, hr: 142, pace: 322 },
      ],
      1180,
      3.6
    ),
  },
];

export const INITIAL_TABATA_PRESETS: TabataPreset[] = [
  {
    id: "tabata-classic",
    name: "تاباتای کلاسیک ۴ دقیقه‌ای",
    description: "پروتکل استاندارد دکتر ایزومی تاباتا برای چربی‌سوزی سریع و ارتقای VO2max",
    prepare_sec: 10,
    work_sec: 20,
    rest_sec: 10,
    rounds: 8,
    cycles: 1,
    cycle_rest_sec: 45,
    met_value: 10.5,
    exercises: [
      "جامپینگ جک سریع",
      "اسکات پرشی",
      "شنا سوئدی انفجاری",
      "کوهنورد (Mountain Climber)",
      "زانو بلند سریع",
      "لانج متناوب پرشی",
      "برپی کامل",
      "اسپرینت درجا",
    ],
  },
  {
    id: "tabata-padel",
    name: "آمادگی انفجاری پدل و تنیس",
    description: "تمرکز بر چابکی جانبی، شتاب کوتاه و ثبات هسته بدن برای ورزش‌های راکتی",
    prepare_sec: 10,
    work_sec: 25,
    rest_sec: 15,
    rounds: 6,
    cycles: 2,
    cycle_rest_sec: 60,
    met_value: 9.8,
    exercises: [
      "اسکیت جانبی (Lateral Skater)",
      "چرخش تنیسی با کش یا وزن بدن",
      "اسپلیت اسکات پویا",
      "پلانک لمس شانه",
      "شفل سریع پهلو",
      "برپی بدون شنا",
    ],
  },
  {
    id: "tabata-core",
    name: "شکم و هسته بدن (Core HIIT)",
    description: "فشار متمرکز روی عضلات مرکزی، فیله کمر و تعادل بدون نیاز به تجهیزات",
    prepare_sec: 10,
    work_sec: 30,
    rest_sec: 15,
    rounds: 6,
    cycles: 2,
    cycle_rest_sec: 45,
    met_value: 7.5,
    exercises: [
      "کرانچ دوچرخه کنترل‌شده",
      "هالو هولد (Hollow Hold)",
      "کوهنورد مورب",
      "پلانک ساید چپ و راست",
      "لگ ریز آرام",
      "سوپرمن کمر",
    ],
  },
  {
    id: "tabata-recovery",
    name: "موبیلیتی و ریکاوری فعال",
    description: "بازکردن دامنه حرکتی مفاصل، رهاسازی عضلات و تنظیم تنفس پس از تمرین سنگین",
    prepare_sec: 5,
    work_sec: 35,
    rest_sec: 10,
    rounds: 6,
    cycles: 1,
    cycle_rest_sec: 30,
    met_value: 4.2,
    exercises: [
      "گربه و شتر (Cat-Cow)",
      "بازکردن لگن ۹۰/۹۰",
      "چرخش ستون فقرات (World's Greatest Stretch)",
      "داگ سر به پایین پویا",
      "اسکات عمیق استراحت",
      "تنفس دیافراگمی جعبه‌ای",
    ],
  },
];

export const INITIAL_DAILY_SERIES_14D: ActivitySeriesPoint[] = [
  { date: "۱۴۰۵/۰۹/۰۱", label: "۱ آذر", distance_km: 3.2, calories: 290, active_minutes: 34, training_load: 48, workouts_count: 1, sleep_hours: 7.1, weight_kg: 76.4, readiness_score: 71, water_ml: 2100, steps_count: 7400 },
  { date: "۱۴۰۵/۰۹/۰۲", label: "۲ آذر", distance_km: 0, calories: 165, active_minutes: 20, training_load: 22, workouts_count: 0, sleep_hours: 6.5, weight_kg: 76.3, readiness_score: 64, water_ml: 1850, steps_count: 6100 },
  { date: "۱۴۰۵/۰۹/۰۳", label: "۳ آذر", distance_km: 4.5, calories: 410, active_minutes: 48, training_load: 68, workouts_count: 1, sleep_hours: 7.8, weight_kg: 76.2, readiness_score: 79, water_ml: 2450, steps_count: 9300 },
  { date: "۱۴۰۵/۰۹/۰۴", label: "۴ آذر", distance_km: 1.8, calories: 340, active_minutes: 62, training_load: 66, workouts_count: 1, sleep_hours: 7.4, weight_kg: 76.1, readiness_score: 76, water_ml: 2300, steps_count: 8400 },
  { date: "۱۴۰۵/۰۹/۰۵", label: "۵ آذر", distance_km: 0, calories: 140, active_minutes: 18, training_load: 19, workouts_count: 0, sleep_hours: 8.1, weight_kg: 76.0, readiness_score: 84, water_ml: 2500, steps_count: 6900 },
  { date: "۱۴۰۵/۰۹/۰۶", label: "۶ آذر", distance_km: 5.1, calories: 470, active_minutes: 54, training_load: 76, workouts_count: 1, sleep_hours: 7.5, weight_kg: 75.9, readiness_score: 78, water_ml: 2400, steps_count: 10200 },
  { date: "۱۴۰۵/۰۹/۰۷", label: "۷ آذر", distance_km: 2.4, calories: 380, active_minutes: 68, training_load: 72, workouts_count: 1, sleep_hours: 6.9, weight_kg: 75.9, readiness_score: 70, water_ml: 2200, steps_count: 8900 },
  { date: "۱۴۰۵/۰۹/۰۸", label: "۸ آذر", distance_km: 3.6, calories: 278, active_minutes: 28, training_load: 58, workouts_count: 1, sleep_hours: 7.7, weight_kg: 75.8, readiness_score: 80, water_ml: 2550, steps_count: 9100 },
  { date: "۱۴۰۵/۰۹/۰۹", label: "۹ آذر", distance_km: 0, calories: 245, active_minutes: 45, training_load: 46, workouts_count: 1, sleep_hours: 7.2, weight_kg: 75.7, readiness_score: 74, water_ml: 2300, steps_count: 7800 },
  { date: "۱۴۰۵/۰۹/۱۰", label: "۱۰ آذر", distance_km: 6.8, calories: 284, active_minutes: 42, training_load: 52, workouts_count: 1, sleep_hours: 8.0, weight_kg: 75.7, readiness_score: 85, water_ml: 2650, steps_count: 9600 },
  { date: "۱۴۰۵/۰۹/۱۱", label: "۱۱ آذر", distance_km: 1.4, calories: 310, active_minutes: 56, training_load: 60, workouts_count: 1, sleep_hours: 7.3, weight_kg: 75.6, readiness_score: 76, water_ml: 2400, steps_count: 8500 },
  { date: "۱۴۰۵/۰۹/۱۲", label: "۱۲ آذر", distance_km: 0.6, calories: 215, active_minutes: 24, training_load: 72, workouts_count: 1, sleep_hours: 6.8, weight_kg: 75.6, readiness_score: 69, water_ml: 2100, steps_count: 7200 },
  { date: "۱۴۰۵/۰۹/۱۳", label: "۱۳ آذر", distance_km: 4.2, calories: 325, active_minutes: 32, training_load: 64, workouts_count: 1, sleep_hours: 7.9, weight_kg: 75.5, readiness_score: 83, water_ml: 2500, steps_count: 10450 },
  { date: "۱۴۰۵/۰۹/۱۴", label: "امروز", distance_km: 5.4, calories: 512, active_minutes: 42, training_load: 86, workouts_count: 1, sleep_hours: 7.6, weight_kg: 75.5, readiness_score: 82, water_ml: 1750, steps_count: 6840 },
];

export function buildSeriesForRange(
  recent14: ActivitySeriesPoint[],
  range: "7d" | "30d" | "90d"
): ActivitySeriesPoint[] {
  if (range === "7d") {
    return recent14.slice(-7);
  }
  const targetLen = range === "30d" ? 30 : 90;
  const padded: ActivitySeriesPoint[] = [];
  const earlierDays = targetLen - recent14.length;

  for (let i = 0; i < earlierDays; i++) {
    const template = recent14[i % recent14.length];
    const wave = Math.sin((i + 2) * 0.65);
    const activeDay = (i + 1) % 4 !== 0;
    const dayNum = i + 1;
    const dist = activeDay ? Number(Math.max(1.2, template.distance_km * (0.78 + 0.25 * wave)).toFixed(1)) : 0;
    const mins = activeDay ? Math.round(template.active_minutes * (0.85 + 0.2 * wave)) : 16;
    const cals = activeDay ? Math.round(template.calories * (0.82 + 0.22 * wave)) : 135;
    const load = activeDay ? Math.round(template.training_load * (0.84 + 0.2 * wave)) : 18;
    const weight = Number((77.4 - (i / targetLen) * 1.1).toFixed(1));
    const sleep = Number(Math.min(8.6, Math.max(6.2, 7.2 + 0.6 * Math.cos(i * 0.5))).toFixed(1));
    const readiness = Math.round(Math.min(94, Math.max(58, 74 + 10 * Math.sin(i * 0.45))));

    padded.push({
      date: `روز ${toPersianDigits(dayNum)}`,
      label: range === "30d" ? `${toPersianDigits(dayNum)}` : `ر${toPersianDigits(dayNum)}`,
      distance_km: dist,
      calories: cals,
      active_minutes: mins,
      training_load: load,
      workouts_count: activeDay ? 1 : 0,
      sleep_hours: sleep,
      weight_kg: weight,
      readiness_score: readiness,
      water_ml: Math.round(2000 + 450 * Math.abs(Math.sin(i * 0.4))),
      steps_count: Math.round(6800 + 2800 * Math.abs(Math.cos(i * 0.35))),
    });
  }

  return [...padded, ...recent14];
}

export function buildConsistencyHeatmap(series30: ActivitySeriesPoint[]): ConsistencyDay[] {
  const days = series30.slice(-28);
  return days.map((d) => {
    let intensity: 0 | 1 | 2 | 3 | 4 = 0;
    if (d.active_minutes >= 55 || d.training_load >= 75) intensity = 4;
    else if (d.active_minutes >= 40 || d.training_load >= 60) intensity = 3;
    else if (d.active_minutes >= 25 || d.workouts_count > 0) intensity = 2;
    else if (d.active_minutes >= 15) intensity = 1;
    return {
      date: d.date,
      label: d.label,
      active_minutes: d.active_minutes,
      intensity,
    };
  });
}

export const TEHRAN_SIMULATED_TRAIL: RoutePoint[] = interpolateRoute(
  [
    { lat: 35.7924, lng: 51.3752, ele: 1620, hr: 118, pace: 355 },
    { lat: 35.7938, lng: 51.3765, ele: 1632, hr: 132, pace: 342 },
    { lat: 35.7955, lng: 51.3782, ele: 1648, hr: 145, pace: 332 },
    { lat: 35.7972, lng: 51.3801, ele: 1665, hr: 152, pace: 325 },
    { lat: 35.7988, lng: 51.3819, ele: 1678, hr: 158, pace: 318 },
    { lat: 35.8004, lng: 51.3834, ele: 1692, hr: 162, pace: 314 },
    { lat: 35.8019, lng: 51.3849, ele: 1705, hr: 166, pace: 310 },
    { lat: 35.8031, lng: 51.3868, ele: 1698, hr: 159, pace: 302 },
    { lat: 35.8022, lng: 51.3886, ele: 1682, hr: 154, pace: 298 },
    { lat: 35.8005, lng: 51.3892, ele: 1664, hr: 148, pace: 305 },
  ],
  900,
  2.8
);
