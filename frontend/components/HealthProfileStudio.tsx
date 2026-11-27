"use client";

import React, { useMemo, useState } from "react";
import {
  Activity,
  CheckCircle2,
  Droplets,
  Footprints,
  HeartPulse,
  Moon,
  Plus,
  Scale,
  ShieldAlert,
  Sparkles,
} from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import {
  calculateBmi,
  calculateBmr,
  calculateKarvonenZones,
  calculateReadiness,
} from "@/lib/biometrics";
import {
  formatPersianDecimal,
  formatPersianNumber,
  toPersianDigits,
} from "@/lib/persian";
import type {
  DailyHealthLog,
  HealthProfile,
  HeartRateZone,
  LogDailyHealthResponse,
  UpdateHealthProfileResponse,
} from "@/lib/types";
import { useHealmo } from "./HealmoProvider";

const LEVEL_1_TO_5 = [1, 2, 3, 4, 5] as const;

export function HealthProfileStudio({
  profile,
  todayLog,
  onDailyLogged,
  onProfileUpdated,
}: {
  profile: HealthProfile;
  todayLog: DailyHealthLog;
  onDailyLogged: (res: LogDailyHealthResponse) => void;
  onProfileUpdated: (res: UpdateHealthProfileResponse) => void;
}) {
  const { showToast } = useHealmo();

  // Daily Check-in state
  const [sleepHours, setSleepHours] = useState<number>(todayLog.sleep_hours);
  const [sleepQuality, setSleepQuality] = useState<number>(todayLog.sleep_quality);
  const [waterMl, setWaterMl] = useState<number>(todayLog.water_ml);
  const [stepsCount, setStepsCount] = useState<number>(todayLog.steps_count);
  const [mood, setMood] = useState<number>(todayLog.mood);
  const [soreness, setSoreness] = useState<number>(todayLog.soreness);
  const [stress, setStress] = useState<number>(todayLog.stress);
  const [dailyNotes, setDailyNotes] = useState<string>(todayLog.notes || "");
  const [savingDaily, setSavingDaily] = useState<boolean>(false);

  // Baseline Body Profile state
  const [age, setAge] = useState<number>(profile.age);
  const [gender, setGender] = useState<string>(profile.gender);
  const [heightCm, setHeightCm] = useState<number>(profile.height_cm);
  const [weightKg, setWeightKg] = useState<number>(profile.weight_kg);
  const [targetWeightKg, setTargetWeightKg] = useState<number>(
    profile.target_weight_kg
  );
  const [restingHr, setRestingHr] = useState<number>(profile.resting_hr);
  const [stepsGoal, setStepsGoal] = useState<number>(profile.daily_steps_goal);
  const [waterGoal, setWaterGoal] = useState<number>(profile.daily_water_goal_ml);
  const [injuries, setInjuries] = useState<string>(profile.injuries || "");
  const [savingProfile, setSavingProfile] = useState<boolean>(false);

  // Live previews
  const liveReadiness = useMemo(
    () =>
      calculateReadiness(
        {
          sleep_hours: sleepHours,
          sleep_quality: sleepQuality,
          water_ml: waterMl,
          steps_count: stepsCount,
          mood,
          soreness,
          stress,
        },
        {
          daily_water_goal_ml: waterGoal,
          daily_steps_goal: stepsGoal,
        }
      ),
    [mood, sleepHours, sleepQuality, soreness, stepsCount, stepsGoal, stress, waterGoal, waterMl]
  );

  const liveBmi = useMemo(
    () => calculateBmi(weightKg, heightCm),
    [heightCm, weightKg]
  );
  const liveBmr = useMemo(
    () => calculateBmr(weightKg, heightCm, age, gender),
    [age, gender, heightCm, weightKg]
  );
  const liveZones: HeartRateZone[] = useMemo(
    () => calculateKarvonenZones(age, restingHr),
    [age, restingHr]
  );

  const handleSaveDaily = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingDaily(true);
    try {
      const { data } = await healmoApi.logDailyHealth({
        sleep_hours: sleepHours,
        sleep_quality: sleepQuality,
        water_ml: waterMl,
        steps_count: stepsCount,
        mood,
        soreness,
        stress,
        resting_hr: restingHr,
        weight_kg: weightKg,
        notes: dailyNotes.trim() || undefined,
      });
      onDailyLogged(data);
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "ثبت وضعیت روزانه ناموفق بود.",
        "error"
      );
    } finally {
      setSavingDaily(false);
    }
  };

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingProfile(true);
    try {
      const { data } = await healmoApi.updateHealthProfile({
        age,
        gender,
        height_cm: heightCm,
        weight_kg: weightKg,
        target_weight_kg: targetWeightKg,
        resting_hr: restingHr,
        injuries: injuries.trim(),
        daily_steps_goal: stepsGoal,
        daily_water_goal_ml: waterGoal,
      });
      onProfileUpdated(data);
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "ذخیره پروفایل بدنی ناموفق بود.",
        "error"
      );
    } finally {
      setSavingProfile(false);
    }
  };

  const waterPct = Math.min(
    100,
    Math.round((waterMl / Math.max(500, waterGoal)) * 100)
  );

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
      {/* 30-Second Daily Health Check-in */}
      <form
        onSubmit={handleSaveDaily}
        className="lg:col-span-6 rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-6 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4"
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
              <HeartPulse className="w-3.5 h-3.5" />
              <span>چک‌این ۳۰ ثانیه‌ای امروز</span>
            </span>
            <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white mt-2">
              ثبت وضعیت خواب، آب و ریکاوری
            </h2>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 py-2 text-center dark:bg-[#1A1D24] dark:border-white/[0.07]">
            <span className="text-[10px] font-bold text-[#64748B] dark:text-[#9CA3AF] block">
              آمادگی زنده
            </span>
            <strong className="text-xl font-black text-[#3F6212] dark:text-[#C7F636]">
              {toPersianDigits(liveReadiness.score)}
            </strong>
          </div>
        </div>

        {/* Sleep Hours & Quality */}
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 space-y-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <div className="flex items-center justify-between text-xs font-bold">
            <span className="inline-flex items-center gap-1.5 text-[#0F172A] dark:text-white">
              <Moon className="w-4 h-4 text-[#0066FF]" />
              <span>مدت خواب دیشب</span>
            </span>
            <span className="text-[#0066FF] dark:text-[#C7F636] font-extrabold">
              {formatPersianDecimal(sleepHours)} ساعت
            </span>
          </div>
          <input
            type="range"
            min={3}
            max={12}
            step={0.1}
            value={sleepHours}
            onChange={(e) => setSleepHours(Number(e.target.value))}
            className="w-full accent-[#0066FF]"
          />

          <div className="flex items-center justify-between gap-2 pt-1">
            <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
              کیفیت خواب (۱ تا ۵)
            </span>
            <div className="flex items-center gap-1.5">
              {LEVEL_1_TO_5.map((n) => (
                <button
                  key={n}
                  type="button"
                  onClick={() => setSleepQuality(n)}
                  className={`w-8 h-8 rounded-xl text-xs font-extrabold border transition ${
                    sleepQuality === n
                      ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                      : "bg-white border-[#E2E8F0] text-[#475569] dark:bg-[#14161A] dark:border-white/10 dark:text-[#CBD5E1]"
                  }`}
                >
                  {toPersianDigits(n)}
                </button>
              ))}
            </div>
          </div>
        </div>

        {/* Water +250ml Quick Tracker */}
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 space-y-2.5 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <div className="flex items-center justify-between gap-2">
            <span className="inline-flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-white">
              <Droplets className="w-4 h-4 text-[#0EA5E9]" />
              <span>آب دریافتی امروز</span>
            </span>
            <span className="text-xs font-extrabold text-[#0284C7] dark:text-[#38BDF8]">
              {formatPersianNumber(waterMl)} / {formatPersianNumber(waterGoal)} میلی‌لیتر
            </span>
          </div>

          <div className="h-2.5 w-full rounded-full bg-[#E2E8F0] dark:bg-white/[0.08] overflow-hidden">
            <div
              className="h-full rounded-full bg-[#0EA5E9] transition-all duration-300"
              style={{ width: `${waterPct}%` }}
            />
          </div>

          <div className="flex items-center justify-between gap-2 pt-0.5">
            <button
              type="button"
              onClick={() => setWaterMl((w) => Math.max(0, w - 250))}
              className="h-8 px-3 rounded-full border border-[#E2E8F0] bg-white text-[11px] font-bold text-[#475569] dark:bg-[#14161A] dark:border-white/10 dark:text-[#CBD5E1]"
            >
              −۲۵۰ میلی‌لیتر
            </button>
            <button
              type="button"
              onClick={() => setWaterMl((w) => Math.min(6000, w + 250))}
              className="h-8 px-3.5 rounded-full bg-[#0EA5E9] text-white text-[11px] font-extrabold inline-flex items-center gap-1 hover:brightness-95 transition"
            >
              <Plus className="w-3.5 h-3.5" />
              <span>+۲۵۰ میلی‌لیتر</span>
            </button>
          </div>
        </div>

        {/* Steps Counter */}
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 flex flex-wrap items-center justify-between gap-2 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <div className="flex items-center gap-2">
            <Footprints className="w-4 h-4 text-[#4D7C0F] dark:text-[#C7F636]" />
            <span className="text-xs font-bold text-[#0F172A] dark:text-white">
              گام‌های امروز
            </span>
          </div>
          <div className="flex items-center gap-2">
            <input
              type="number"
              min={0}
              max={60000}
              step={1}
              value={stepsCount}
              onChange={(e) => setStepsCount(Number(e.target.value) || 0)}
              className="w-28 h-9 rounded-xl bg-white border border-[#E2E8F0] px-2.5 text-xs font-extrabold text-center text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
            />
            <button
              type="button"
              onClick={() => setStepsCount((s) => s + 1000)}
              className="h-9 px-3 rounded-xl bg-[#ECFCCB] text-[#3F6212] text-[11px] font-extrabold dark:bg-[#C7F636]/15 dark:text-[#C7F636]"
            >
              +۱٬۰۰۰
            </button>
          </div>
        </div>

        {/* Mood, Soreness & Stress */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
          {[
            { label: "انرژی و خلق", value: mood, set: setMood },
            { label: "کوفتگی عضلانی", value: soreness, set: setSoreness },
            { label: "فشار و استرس", value: stress, set: setStress },
          ].map((item) => (
            <div
              key={item.label}
              className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]"
            >
              <span className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-2">
                {item.label}
              </span>
              <div className="grid grid-cols-5 gap-1">
                {LEVEL_1_TO_5.map((n) => (
                  <button
                    key={n}
                    type="button"
                    onClick={() => item.set(n)}
                    className={`h-7 rounded-lg text-[11px] font-extrabold border transition ${
                      item.value === n
                        ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                        : "bg-white border-[#E2E8F0] text-[#64748B] dark:bg-[#14161A] dark:border-white/10 dark:text-[#9CA3AF]"
                    }`}
                  >
                    {toPersianDigits(n)}
                  </button>
                ))}
              </div>
            </div>
          ))}
        </div>

        <input
          type="text"
          value={dailyNotes}
          onChange={(e) => setDailyNotes(e.target.value)}
          placeholder="یادداشت کوتاه وضعیت بدنی امروز..."
          className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
        />

        <button
          type="submit"
          disabled={savingDaily}
          className="w-full h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-60 inline-flex items-center justify-center gap-2"
        >
          <CheckCircle2 className="w-4 h-4" />
          <span>
            {savingDaily
              ? "در حال ذخیره چک‌این..."
              : "ثبت چک‌این روزانه و محاسبه آمادگی"}
          </span>
        </button>
      </form>

      {/* Baseline Body Profile & Live BMI / BMR / Karvonen Zones */}
      <form
        onSubmit={handleSaveProfile}
        className="lg:col-span-6 rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-6 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4"
      >
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-blue-50 border border-blue-200 px-3 py-1 text-[11px] font-extrabold text-[#0066FF] dark:bg-[#0066FF]/15 dark:border-[#0066FF]/35 dark:text-blue-300">
            <Scale className="w-3.5 h-3.5" />
            <span>پروفایل پایه بیومتریک</span>
          </span>
          <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white mt-2">
            مشخصات بدنی، سوخت‌وساز و مناطق ضربان قلب
          </h2>
        </div>

        {/* Live Calculated BMI, BMR, HRmax Cards */}
        <div className="grid grid-cols-3 gap-2.5">
          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-semibold text-[#64748B] dark:text-[#9CA3AF] block">
              شاخص توده بدنی (BMI)
            </span>
            <strong className="text-base font-black text-[#0F172A] dark:text-white block mt-0.5">
              {formatPersianDecimal(liveBmi.bmi)}
            </strong>
            <span className="text-[10px] font-bold text-[#3F6212] dark:text-[#C7F636]">
              {liveBmi.category}
            </span>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-semibold text-[#64748B] dark:text-[#9CA3AF] block">
              متابولیسم پایه (BMR)
            </span>
            <strong className="text-base font-black text-[#0066FF] dark:text-[#38BDF8] block mt-0.5">
              {formatPersianNumber(liveBmr)}
            </strong>
            <span className="text-[10px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
              کیلوکالری / روز
            </span>
          </div>

          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <span className="text-[10.5px] font-semibold text-[#64748B] dark:text-[#9CA3AF] block">
              حداکثر ضربان تخمینی
            </span>
            <strong className="text-base font-black text-rose-600 dark:text-rose-400 block mt-0.5">
              {toPersianDigits(Math.max(130, 220 - age))}
            </strong>
            <span className="text-[10px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
              ضربه در دقیقه
            </span>
          </div>
        </div>

        {/* Inputs Grid */}
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              سن (سال)
            </label>
            <input
              type="number"
              min={12}
              max={95}
              value={age}
              onChange={(e) => setAge(Number(e.target.value) || 25)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              جنسیت
            </label>
            <select
              value={gender}
              onChange={(e) => setGender(e.target.value)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            >
              <option value="male">مرد</option>
              <option value="female">زن</option>
              <option value="other">سایر</option>
            </select>
          </div>

          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              قد (سانتی‌متر)
            </label>
            <input
              type="number"
              min={110}
              max={235}
              value={heightCm}
              onChange={(e) => setHeightCm(Number(e.target.value) || 175)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              وزن فعلی (ک‌گ)
            </label>
            <input
              type="number"
              step={0.1}
              min={30}
              max={220}
              value={weightKg}
              onChange={(e) => setWeightKg(Number(e.target.value) || 70)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              وزن هدف (ک‌گ)
            </label>
            <input
              type="number"
              step={0.1}
              min={30}
              max={220}
              value={targetWeightKg}
              onChange={(e) => setTargetWeightKg(Number(e.target.value) || 70)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              ضربان استراحت
            </label>
            <input
              type="number"
              min={35}
              max={120}
              value={restingHr}
              onChange={(e) => setRestingHr(Number(e.target.value) || 58)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div>
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              هدف گام روزانه
            </label>
            <input
              type="number"
              step={1}
              min={1000}
              max={40000}
              value={stepsGoal}
              onChange={(e) => setStepsGoal(Number(e.target.value) || 8500)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div className="col-span-1 sm:col-span-2">
            <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
              هدف آب روزانه (میلی‌لیتر)
            </label>
            <input
              type="number"
              step={1}
              min={1000}
              max={6000}
              value={waterGoal}
              onChange={(e) => setWaterGoal(Number(e.target.value) || 2500)}
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>
        </div>

        <div>
          <label className="flex items-center gap-1.5 text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
            <ShieldAlert className="w-3.5 h-3.5 text-amber-500" />
            <span>سوابق آسیب‌دیدگی یا محدودیت حرکتی (اختیاری)</span>
          </label>
          <input
            type="text"
            value={injuries}
            onChange={(e) => setInjuries(e.target.value)}
            placeholder="مثلاً: حساسیت زانو یا کمردرد خفیف"
            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
          />
        </div>

        {/* Live 5 HR Zones Mini Pill Strip */}
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 space-y-2 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <div className="flex items-center gap-1.5 text-[11px] font-extrabold text-[#0F172A] dark:text-white">
            <Activity className="w-3.5 h-3.5 text-rose-500" />
            <span>پیش‌نمایش ۵ ناحیه ضربان قلب (کاروونن)</span>
          </div>
          <div className="grid grid-cols-5 gap-1.5">
            {liveZones.map((z) => (
              <div
                key={z.zone}
                className="rounded-xl bg-white border border-[#E2E8F0] p-1.5 text-center dark:bg-[#14161A] dark:border-white/10"
              >
                <span
                  className="inline-block px-1.5 py-0.5 rounded text-[9.5px] font-black text-[#0B0C0E]"
                  style={{ backgroundColor: z.color_hex }}
                >
                  {z.zone}
                </span>
                <span className="block text-[10px] font-bold text-[#0F172A] dark:text-white mt-1">
                  {toPersianDigits(z.min_bpm)}–{toPersianDigits(z.max_bpm)}
                </span>
              </div>
            ))}
          </div>
        </div>

        <button
          type="submit"
          disabled={savingProfile}
          className="w-full h-11 rounded-full bg-[#0F172A] text-white text-xs sm:text-sm font-extrabold hover:bg-[#1E293B] transition disabled:opacity-60 inline-flex items-center justify-center gap-2 dark:bg-[#0066FF] dark:hover:brightness-110"
        >
          <Sparkles className="w-4 h-4 text-[#C7F636]" />
          <span>
            {savingProfile
              ? "در حال ذخیره پروفایل بدنی..."
              : "ذخیره پروفایل بدنی و محاسبه نواحی ضربان"}
          </span>
        </button>
      </form>
    </div>
  );
}
