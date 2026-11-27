const PERSIAN_DIGITS = ["۰", "۱", "۲", "۳", "۴", "۵", "۶", "۷", "۸", "۹"] as const;

export function toPersianDigits(input: string | number | null | undefined): string {
  if (input === null || input === undefined) {
    return "";
  }
  const str = String(input);
  return str
    .replace(/[0-9]/g, (d) => PERSIAN_DIGITS[Number(d)])
    .replace(/[٠-٩]/g, (d) => PERSIAN_DIGITS[d.charCodeAt(0) - 0x0660]);
}

export function toEnglishDigits(input: string | number | null | undefined): string {
  if (input === null || input === undefined) {
    return "";
  }
  return String(input)
    .replace(/[۰-۹]/g, (d) => String(d.charCodeAt(0) - 0x06f0))
    .replace(/[٠-٩]/g, (d) => String(d.charCodeAt(0) - 0x0660));
}

export function formatPersianNumber(value: number): string {
  const rounded = Math.round(value);
  const absFormatted = Math.abs(rounded)
    .toString()
    .replace(/\B(?=(\d{3})+(?!\d))/g, "٬");
  const persian = toPersianDigits(absFormatted);
  return rounded < 0 ? `−${persian}` : persian;
}

export function formatPersianDecimal(value: number, fractionDigits = 1): string {
  const fixed = value.toFixed(fractionDigits).replace(".", "٫");
  return toPersianDigits(fixed);
}

export function formatToman(amount: number, suffix = ""): string {
  if (!amount || amount <= 0) {
    return "رایگان";
  }
  return `${formatPersianNumber(amount)} تومان${suffix}`;
}

export function formatCompactToman(amount: number, suffix = ""): string {
  if (!amount || amount <= 0) {
    return "رایگان";
  }
  return `${formatPersianNumber(amount)} ت${suffix}`;
}

export function formatDurationClock(totalSeconds: number): string {
  const safe = Math.max(0, Math.round(totalSeconds));
  const hours = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  const secs = safe % 60;
  if (hours > 0) {
    return toPersianDigits(
      `${String(hours).padStart(2, "0")}:${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`
    );
  }
  return toPersianDigits(
    `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`
  );
}

export function formatPace(secPerKm: number): string {
  if (!secPerKm || secPerKm <= 0 || !Number.isFinite(secPerKm)) {
    return "—";
  }
  const mins = Math.floor(secPerKm / 60);
  const secs = Math.round(secPerKm % 60);
  return toPersianDigits(`${mins}:${String(secs).padStart(2, "0")}`);
}

export function normalizePersianText(input: string): string {
  return input
    .trim()
    .replace(/\u064a/g, "\u06cc") // Arabic ي -> Persian ی
    .replace(/\u0643/g, "\u06a9"); // Arabic ك -> Persian ک
}

export const CITY_OPTIONS: string[] = [
  "تهران، سعادت‌آباد",
  "تهران، شهرک غرب",
  "تهران، ونک",
  "تهران، سئول",
  "تهران، الهیه",
  "تهران، نیاوران",
  "تهران، فرمانیه",
  "کرج، مهرشهر",
];

export const SPORT_FILTER_OPTIONS: string[] = [
  "همه",
  "پدل",
  "تنیس",
  "فوتسال",
  "یوگا و تندرستی",
  "پیلاتس",
  "بسکتبال",
  "والیبال",
  "بدمینتون",
  "اسکواش",
  "دویدن",
];

export const SURVEY_SPORT_OPTIONS: string[] = [
  "پدل",
  "تنیس",
  "فوتسال",
  "یوگا و تندرستی",
  "پیلاتس",
  "دویدن",
  "بسکتبال",
  "اسکواش",
];

export const SURVEY_GOAL_OPTIONS: {
  id: string;
  label: string;
  hint: string;
}[] = [
  {
    id: "تناسب اندام و انرژی روزانه",
    label: "تناسب اندام و انرژی روزانه",
    hint: "برنامه‌های مستمر، تمرینات هوازی و حفظ شادابی",
  },
  {
    id: "کاهش استرس و ریکاوری",
    label: "کاهش استرس و ریکاوری",
    hint: "جلسات آرامش‌بخش، یوگا، پیلاتس و حرکات اصلاحی",
  },
  {
    id: "ورزش گروهی و پیدا کردن هم‌تیمی",
    label: "ورزش گروهی و پیدا کردن هم‌تیمی",
    hint: "بازی‌های دونفره و تیمی با افراد هم‌سطح در محله شما",
  },
  {
    id: "رقابت و ارتقای رده‌بندی",
    label: "رقابت و ارتقای رده‌بندی",
    hint: "مسابقات چالش‌برانگیز، تورنمنت‌ها و کسب امتیاز جدول",
  },
];

export const SURVEY_TIME_OPTIONS: string[] = [
  "صبحگاهی",
  "عصرگاهی",
  "شبانه",
  "آخر هفته",
];

export const SURVEY_LEVEL_OPTIONS: string[] = [
  "مقدماتی",
  "متوسط",
  "پیشرفته",
];

export interface BookingDateOption {
  value: string;
  shortLabel: string;
  dayName: string;
}

export const BOOKING_DATE_OPTIONS: BookingDateOption[] = [
  { value: "۱۴۰۵/۰۹/۱۲", shortLabel: "۱۲ آذر", dayName: "دوشنبه" },
  { value: "۱۴۰۵/۰۹/۱۳", shortLabel: "۱۳ آذر", dayName: "سه‌شنبه" },
  { value: "۱۴۰۵/۰۹/۱۴", shortLabel: "۱۴ آذر", dayName: "چهارشنبه" },
  { value: "۱۴۰۵/۰۹/۱۵", shortLabel: "۱۵ آذر", dayName: "پنج‌شنبه" },
];
