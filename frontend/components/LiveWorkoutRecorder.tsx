"use client";

import React, { useEffect, useRef, useState } from "react";
import {
  CheckCircle2,
  Compass,
  Navigation,
  Pause,
  Play,
  Radio,
  Square,
} from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import { TEHRAN_SIMULATED_TRAIL } from "@/lib/performance-seed";
import {
  formatDurationClock,
  formatPace,
  formatPersianDecimal,
  toPersianDigits,
} from "@/lib/persian";
import type { RoutePoint, Workout } from "@/lib/types";
import { useHealmo } from "./HealmoProvider";

function haversineKm(a: RoutePoint, b: RoutePoint): number {
  const R = 6371;
  const dLat = ((b.lat - a.lat) * Math.PI) / 180;
  const dLng = ((b.lng - a.lng) * Math.PI) / 180;
  const sinLat = Math.sin(dLat / 2);
  const sinLng = Math.sin(dLng / 2);
  const h =
    sinLat * sinLat +
    Math.cos((a.lat * Math.PI) / 180) *
      Math.cos((b.lat * Math.PI) / 180) *
      sinLng *
      sinLng;
  return 2 * R * Math.atan2(Math.sqrt(h), Math.sqrt(1 - h));
}

const SPORT_CHOICES = ["دویدن", "دوچرخه‌سواری", "کوهپیمایی", "پدل", "پیاده‌روی"];
const FEELING_CHOICES = ["عالی", "پرقدرت", "متعادل", "خسته"];

export function LiveWorkoutRecorder({
  weightKg,
  onWorkoutSaved,
  onLivePointsChange,
}: {
  weightKg: number;
  onWorkoutSaved: (workout: Workout) => void;
  onLivePointsChange?: (points: RoutePoint[]) => void;
}) {
  const { activeCity, showToast } = useHealmo();

  const [mode, setMode] = useState<"gps" | "simulated">("simulated");
  const [status, setStatus] = useState<"idle" | "recording" | "paused" | "review">(
    "idle"
  );
  const [elapsedSec, setElapsedSec] = useState<number>(0);
  const [points, setPoints] = useState<RoutePoint[]>([]);
  const [distanceKm, setDistanceKm] = useState<number>(0);
  const [elevationGainM, setElevationGainM] = useState<number>(0);

  // Post-run save fields
  const [title, setTitle] = useState<string>("دویدن مسیر زنده تهران");
  const [sport, setSport] = useState<string>("دویدن");
  const [rpe, setRpe] = useState<number>(7);
  const [feeling, setFeeling] = useState<string>("عالی");
  const [gear, setGear] = useState<string>("کفش تمرینی روزانه");
  const [notes, setNotes] = useState<string>("");
  const [saving, setSaving] = useState<boolean>(false);

  const watchIdRef = useRef<number | null>(null);
  const simIdxRef = useRef<number>(0);
  const nextKmSplitRef = useRef<number>(1);

  const appendPoint = React.useCallback(
    (rawPt: RoutePoint) => {
      setPoints((prev) => {
        const last = prev[prev.length - 1];
        let addedKm = 0;
        let addedEle = 0;
        if (last) {
          addedKm = haversineKm(last, rawPt);
          const eleDiff = (rawPt.ele ?? 1500) - (last.ele ?? 1500);
          if (eleDiff > 0) addedEle = eleDiff;
        }
        if (last && addedKm < 0.005 && prev.length > 0) {
          return prev;
        }

        let kmSplit: number | undefined;
        setDistanceKm((prevDist) => {
          const updatedDist = prevDist + addedKm;
          if (updatedDist >= nextKmSplitRef.current) {
            kmSplit = nextKmSplitRef.current;
            nextKmSplitRef.current += 1;
          }
          return updatedDist;
        });

        if (addedEle > 0) {
          setElevationGainM((e) => e + Math.round(addedEle));
        }

        const nextPts = [
          ...prev,
          {
            ...rawPt,
            km_split: kmSplit ?? rawPt.km_split,
          },
        ];
        onLivePointsChange?.(nextPts);
        return nextPts;
      });
    },
    [onLivePointsChange]
  );

  // Elapsed timer
  useEffect(() => {
    if (status !== "recording") return;
    const t = window.setInterval(() => {
      setElapsedSec((s) => s + 1);
    }, 1000);
    return () => window.clearInterval(t);
  }, [status]);

  // GPS / Simulated tracking
  useEffect(() => {
    if (status !== "recording") {
      if (watchIdRef.current !== null && typeof navigator !== "undefined" && navigator.geolocation) {
        navigator.geolocation.clearWatch(watchIdRef.current);
        watchIdRef.current = null;
      }
      return;
    }

    if (mode === "simulated") {
      if (points.length === 0) {
        simIdxRef.current = 0;
        appendPoint({ ...TEHRAN_SIMULATED_TRAIL[0], timestamp_sec: 0 });
      }
      const simTimer = window.setInterval(() => {
        simIdxRef.current =
          (simIdxRef.current + 1) % TEHRAN_SIMULATED_TRAIL.length;
        const base = TEHRAN_SIMULATED_TRAIL[simIdxRef.current];
        appendPoint({
          ...base,
          timestamp_sec: elapsedSec + 2,
        });
      }, 1400);
      return () => window.clearInterval(simTimer);
    }

    if (typeof navigator === "undefined" || !navigator.geolocation) {
      showToast("دسترسی GPS در این مرورگر فعال نیست؛ حالت شبیه‌سازی فعال شد.", "info");
      setMode("simulated");
      return;
    }

    watchIdRef.current = navigator.geolocation.watchPosition(
      (pos) => {
        appendPoint({
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
          ele: pos.coords.altitude ? Math.round(pos.coords.altitude) : 1480,
          hr: 146,
          pace_sec_per_km: 330,
          timestamp_sec: elapsedSec,
        });
      },
      () => {
        showToast("سیگنال GPS دریافت نشد؛ می‌توانید از مسیر آزمایشی تهران استفاده کنید.", "info");
        setMode("simulated");
      },
      { enableHighAccuracy: true, maximumAge: 3000, timeout: 8000 }
    );

    return () => {
      if (watchIdRef.current !== null && navigator.geolocation) {
        navigator.geolocation.clearWatch(watchIdRef.current);
        watchIdRef.current = null;
      }
    };
  }, [appendPoint, elapsedSec, mode, points.length, showToast, status]);

  const handleStart = () => {
    if (status === "idle") {
      setPoints([]);
      setDistanceKm(0);
      setElevationGainM(0);
      setElapsedSec(0);
      nextKmSplitRef.current = 1;
    }
    setStatus("recording");
  };

  const handleStopToReview = () => {
    setStatus("review");
  };

  const handleDiscard = () => {
    setStatus("idle");
    setPoints([]);
    setDistanceKm(0);
    setElevationGainM(0);
    setElapsedSec(0);
    nextKmSplitRef.current = 1;
    onLivePointsChange?.([]);
  };

  const estimatedCalories = Math.max(
    12,
    Math.round(distanceKm * weightKg * 1.03 + (elapsedSec / 60) * 4.5)
  );
  const avgPace =
    distanceKm > 0.05 ? Math.round(elapsedSec / distanceKm) : 330;

  const handleSaveWorkout = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) {
      showToast("لطفاً عنوان تمرین را وارد کنید.", "error");
      return;
    }

    setSaving(true);
    try {
      const routePts =
        points.length >= 2
          ? points
          : TEHRAN_SIMULATED_TRAIL.slice(0, 6);
      const finalDist =
        distanceKm > 0.05 ? Number(distanceKm.toFixed(2)) : 1.4;

      const { data } = await healmoApi.createWorkout({
        title: title.trim(),
        sport,
        workout_type: "outdoor_gps",
        duration_sec: Math.max(30, elapsedSec),
        distance_km: finalDist,
        elevation_gain_m: elevationGainM,
        calories: estimatedCalories,
        avg_hr: 152,
        max_hr: 171,
        avg_pace_sec_per_km: avgPace,
        rpe,
        feeling,
        gear: gear.trim() || undefined,
        notes: notes.trim() || undefined,
        city: activeCity,
        route_name: `مسیر ثبت‌شده در ${activeCity}`,
        route_points: routePts,
      });

      onWorkoutSaved(data.workout);
      showToast(data.message, "success");
      handleDiscard();
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "ثبت مسیر تمرینی انجام نشد.",
        "error"
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-2.5 py-0.5 text-[10.5px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
            <Radio
              className={`w-3 h-3 ${status === "recording" ? "animate-ping" : ""}`}
            />
            <span>ضبط زنده تمرین و مسیر GPS</span>
          </span>
          <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white mt-1.5">
            ثبت مسیر فضای باز (به سبک Strava)
          </h3>
        </div>

        {/* GPS vs Desktop Simulation Mode Toggle */}
        <div className="inline-flex rounded-full bg-[#F1F5F9] p-1 border border-[#E2E8F0] dark:bg-[#1A1D24] dark:border-white/[0.08]">
          <button
            type="button"
            disabled={status === "recording"}
            onClick={() => setMode("simulated")}
            className={`px-2.5 py-1 rounded-full text-[10.5px] font-extrabold transition ${
              mode === "simulated"
                ? "bg-[#C7F636] text-[#0B0C0E]"
                : "text-[#64748B] dark:text-[#9CA3AF]"
            }`}
          >
            مسیر آزمایشی تهران
          </button>
          <button
            type="button"
            disabled={status === "recording"}
            onClick={() => setMode("gps")}
            className={`px-2.5 py-1 rounded-full text-[10.5px] font-extrabold transition ${
              mode === "gps"
                ? "bg-[#0066FF] text-white"
                : "text-[#64748B] dark:text-[#9CA3AF]"
            }`}
          >
            GPS واقعی
          </button>
        </div>
      </div>

      {/* Live Metrics Grid */}
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <span className="text-[10.5px] text-[#64748B] dark:text-[#9CA3AF] block">
            زمان کل
          </span>
          <strong className="text-lg font-black text-[#0F172A] dark:text-white">
            {formatDurationClock(elapsedSec)}
          </strong>
        </div>
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <span className="text-[10.5px] text-[#64748B] dark:text-[#9CA3AF] block">
            مسافت
          </span>
          <strong className="text-lg font-black text-[#0066FF] dark:text-[#C7F636]">
            {formatPersianDecimal(distanceKm, 2)} ک‌م
          </strong>
        </div>
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <span className="text-[10.5px] text-[#64748B] dark:text-[#9CA3AF] block">
            صعود ارتفاع
          </span>
          <strong className="text-lg font-black text-[#0F172A] dark:text-white">
            {toPersianDigits(elevationGainM)} متر
          </strong>
        </div>
        <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
          <span className="text-[10.5px] text-[#64748B] dark:text-[#9CA3AF] block">
            ریتم لحظه‌ای
          </span>
          <strong className="text-lg font-black text-[#0F172A] dark:text-white">
            {distanceKm > 0.05 ? formatPace(avgPace) : "—"}
          </strong>
        </div>
      </div>

      {/* Controls */}
      {status !== "review" ? (
        <div className="flex flex-wrap items-center gap-2.5">
          {status === "idle" && (
            <button
              type="button"
              onClick={handleStart}
              className="flex-1 h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 transition inline-flex items-center justify-center gap-2"
            >
              <Navigation className="w-4 h-4" />
              <span>شروع ضبط مسیر و کرنومتر</span>
            </button>
          )}

          {status === "recording" && (
            <>
              <button
                type="button"
                onClick={() => setStatus("paused")}
                className="flex-1 h-11 rounded-full bg-amber-500 text-white text-xs sm:text-sm font-extrabold hover:brightness-95 transition inline-flex items-center justify-center gap-2"
              >
                <Pause className="w-4 h-4" />
                <span>توقف موقت</span>
              </button>
              <button
                type="button"
                onClick={handleStopToReview}
                className="h-11 px-5 rounded-full bg-[#0F172A] text-white text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2 dark:bg-[#0066FF]"
              >
                <Square className="w-3.5 h-3.5 fill-current" />
                <span>پایان و ثبت</span>
              </button>
            </>
          )}

          {status === "paused" && (
            <>
              <button
                type="button"
                onClick={() => setStatus("recording")}
                className="flex-1 h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2"
              >
                <Play className="w-4 h-4" />
                <span>ادامه ضبط</span>
              </button>
              <button
                type="button"
                onClick={handleStopToReview}
                className="h-11 px-5 rounded-full bg-[#0F172A] text-white text-xs sm:text-sm font-extrabold inline-flex items-center justify-center gap-2 dark:bg-[#0066FF]"
              >
                <CheckCircle2 className="w-4 h-4 text-[#C7F636]" />
                <span>اتمام و ذخیره</span>
              </button>
            </>
          )}

          {points.length > 0 && (
            <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF] inline-flex items-center gap-1">
              <Compass className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
              <span>{toPersianDigits(points.length)} نقطه GPS ثبت شد</span>
            </span>
          )}
        </div>
      ) : (
        /* Review & Save Form (RPE, Feeling, Gear, Notes) */
        <form
          onSubmit={handleSaveWorkout}
          className="pt-3 border-t border-[#E2E8F0] dark:border-white/[0.08] space-y-3"
        >
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                عنوان فعالیت
              </label>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
              />
            </div>

            <div>
              <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                رشته ورزشی
              </label>
              <select
                value={sport}
                onChange={(e) => setSport(e.target.value)}
                className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
              >
                {SPORT_CHOICES.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
              <div className="flex items-center justify-between text-xs font-bold mb-1.5">
                <span className="text-[#0F172A] dark:text-white">
                  شدت درک‌شده (RPE)
                </span>
                <span className="text-[#3F6212] dark:text-[#C7F636]">
                  {toPersianDigits(rpe)} از ۱۰
                </span>
              </div>
              <input
                type="range"
                min={1}
                max={10}
                value={rpe}
                onChange={(e) => setRpe(Number(e.target.value))}
                className="w-full accent-[#84CC16]"
              />
            </div>

            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
              <span className="block text-xs font-bold text-[#0F172A] dark:text-white mb-1.5">
                حس بدنی در تمرین
              </span>
              <div className="grid grid-cols-4 gap-1.5">
                {FEELING_CHOICES.map((f) => (
                  <button
                    key={f}
                    type="button"
                    onClick={() => setFeeling(f)}
                    className={`h-7 rounded-xl text-[11px] font-bold border transition ${
                      feeling === f
                        ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                        : "bg-white border-[#E2E8F0] text-[#475569] dark:bg-[#14161A] dark:border-white/10 dark:text-[#CBD5E1]"
                    }`}
                  >
                    {f}
                  </button>
                ))}
              </div>
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input
              type="text"
              value={gear}
              onChange={(e) => setGear(e.target.value)}
              placeholder="کفش یا تجهیزات (اختیاری)"
              className="h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
            <input
              type="text"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="یادداشت کوتاه درباره حس و مسیر تمرین..."
              className="h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
          </div>

          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={handleDiscard}
              className="h-10 px-4 rounded-full border border-[#E2E8F0] text-xs font-bold text-rose-600 dark:border-white/10 dark:text-rose-400"
            >
              لغو
            </button>
            <button
              type="submit"
              disabled={saving}
              className="flex-1 h-10 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs sm:text-sm font-extrabold shadow-lime hover:brightness-95 transition disabled:opacity-60 inline-flex items-center justify-center gap-1.5"
            >
              <CheckCircle2 className="w-4 h-4" />
              <span>
                {saving
                  ? "در حال ثبت در کارنامه..."
                  : `ذخیره تمرین (${toPersianDigits(estimatedCalories)} کالری)`}
              </span>
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
