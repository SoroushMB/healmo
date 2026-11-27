"use client";

import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  BookmarkPlus,
  CheckCircle2,
  Flame,
  Pause,
  Play,
  RotateCcw,
  SkipForward,
  Sparkles,
  Timer,
  Volume2,
  VolumeX,
} from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import { formatDurationClock, toPersianDigits } from "@/lib/persian";
import type { TabataPreset, Workout } from "@/lib/types";
import { useHealmo } from "./HealmoProvider";

type TimerPhase = "idle" | "prepare" | "work" | "rest" | "cycle_rest" | "done";

const PHASE_META: Record<
  TimerPhase,
  { label: string; color: string; badgeBg: string; textClass: string }
> = {
  idle: {
    label: "آماده شروع",
    color: "#84CC16",
    badgeBg: "bg-[#ECFCCB] border-[#BEF264] text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]",
    textClass: "text-[#3F6212] dark:text-[#C7F636]",
  },
  prepare: {
    label: "آماده‌سازی",
    color: "#F59E0B",
    badgeBg: "bg-amber-50 border-amber-300 text-amber-800 dark:bg-amber-500/15 dark:border-amber-400/35 dark:text-amber-300",
    textClass: "text-amber-600 dark:text-amber-400",
  },
  work: {
    label: "تمرین پرفشار",
    color: "#C7F636",
    badgeBg: "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]",
    textClass: "text-[#3F6212] dark:text-[#C7F636]",
  },
  rest: {
    label: "استراحت کوتاه",
    color: "#0066FF",
    badgeBg: "bg-blue-50 border-blue-300 text-blue-700 dark:bg-[#0066FF]/20 dark:border-[#0066FF]/45 dark:text-blue-300",
    textClass: "text-[#0066FF] dark:text-blue-400",
  },
  cycle_rest: {
    label: "استراحت بین چرخه‌ها",
    color: "#0066FF",
    badgeBg: "bg-blue-50 border-blue-300 text-blue-700 dark:bg-[#0066FF]/20 dark:border-[#0066FF]/45 dark:text-blue-300",
    textClass: "text-[#0066FF] dark:text-blue-400",
  },
  done: {
    label: "تمرین کامل شد!",
    color: "#22C55E",
    badgeBg: "bg-emerald-50 border-emerald-300 text-emerald-800 dark:bg-emerald-500/15 dark:border-emerald-400/35 dark:text-emerald-300",
    textClass: "text-emerald-600 dark:text-emerald-400",
  },
};

export function TabataTimerStudio({
  presets,
  weightKg,
  onPresetCreated,
  onWorkoutLogged,
}: {
  presets: TabataPreset[];
  weightKg: number;
  onPresetCreated: (preset: TabataPreset) => void;
  onWorkoutLogged: (workout: Workout) => void;
}) {
  const { showToast, activeCity } = useHealmo();

  const [selectedPresetId, setSelectedPresetId] = useState<string | number>(
    presets[0]?.id ?? "tabata-classic"
  );

  // Interval Config (editable custom builder)
  const [presetName, setPresetName] = useState<string>(
    presets[0]?.name || "تاباتای کلاسیک ۴ دقیقه‌ای"
  );
  const [prepareSec, setPrepareSec] = useState<number>(presets[0]?.prepare_sec ?? 10);
  const [workSec, setWorkSec] = useState<number>(presets[0]?.work_sec ?? 20);
  const [restSec, setRestSec] = useState<number>(presets[0]?.rest_sec ?? 10);
  const [rounds, setRounds] = useState<number>(presets[0]?.rounds ?? 8);
  const [cycles, setCycles] = useState<number>(presets[0]?.cycles ?? 1);
  const [cycleRestSec, setCycleRestSec] = useState<number>(
    presets[0]?.cycle_rest_sec ?? 45
  );
  const [exercises, setExercises] = useState<string[]>(
    presets[0]?.exercises || ["برپی کامل", "اسکات پرشی", "کوهنورد", "زانو بلند"]
  );
  const [metValue, setMetValue] = useState<number>(presets[0]?.met_value ?? 10.5);

  // Timer runtime state
  const [phase, setPhase] = useState<TimerPhase>("idle");
  const [isRunning, setIsRunning] = useState<boolean>(false);
  const [muted, setMuted] = useState<boolean>(false);
  const [currentCycle, setCurrentCycle] = useState<number>(1);
  const [currentRound, setCurrentRound] = useState<number>(1);
  const [phaseRemaining, setPhaseRemaining] = useState<number>(prepareSec);
  const [phaseTotal, setPhaseTotal] = useState<number>(prepareSec);
  const [elapsedSec, setElapsedSec] = useState<number>(0);

  // Save preset & workout logging state
  const [customTitle, setCustomTitle] = useState<string>("");
  const [savingPreset, setSavingPreset] = useState<boolean>(false);
  const [loggingWorkout, setLoggingWorkout] = useState<boolean>(false);
  const [rpe, setRpe] = useState<number>(8);

  const audioCtxRef = useRef<AudioContext | null>(null);

  const playTone = useCallback(
    (freq: number, durationMs: number, gainLevel = 0.08) => {
      if (muted || typeof window === "undefined") return;
      try {
        const AudioCtor =
          window.AudioContext ||
          (window as unknown as { webkitAudioContext?: typeof AudioContext })
            .webkitAudioContext;
        if (!AudioCtor) return;
        if (!audioCtxRef.current) {
          audioCtxRef.current = new AudioCtor();
        }
        const ctx = audioCtxRef.current;
        if (ctx.state === "suspended") {
          void ctx.resume();
        }
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = "sine";
        osc.frequency.setValueAtTime(freq, ctx.currentTime);
        gain.gain.setValueAtTime(gainLevel, ctx.currentTime);
        gain.gain.exponentialRampToValueAtTime(
          0.001,
          ctx.currentTime + durationMs / 1000
        );
        osc.connect(gain);
        gain.connect(ctx.destination);
        osc.start();
        osc.stop(ctx.currentTime + durationMs / 1000);
      } catch {
        // Ignore audio blocked errors
      }
    },
    [muted]
  );

  const applyPreset = (preset: TabataPreset) => {
    setSelectedPresetId(preset.id);
    setPresetName(preset.name);
    setPrepareSec(preset.prepare_sec);
    setWorkSec(preset.work_sec);
    setRestSec(preset.rest_sec);
    setRounds(preset.rounds);
    setCycles(preset.cycles);
    setCycleRestSec(preset.cycle_rest_sec);
    setExercises(
      preset.exercises?.length ? preset.exercises : ["حرکت تناوبی"]
    );
    setMetValue(preset.met_value ?? 9.5);
    setIsRunning(false);
    setPhase("idle");
    setCurrentCycle(1);
    setCurrentRound(1);
    setPhaseRemaining(preset.prepare_sec);
    setPhaseTotal(preset.prepare_sec);
    setElapsedSec(0);
  };

  const totalPlannedSec = useMemo(() => {
    const oneCycle = rounds * workSec + Math.max(0, rounds - 1) * restSec;
    return (
      prepareSec +
      cycles * oneCycle +
      Math.max(0, cycles - 1) * cycleRestSec
    );
  }, [cycleRestSec, cycles, prepareSec, restSec, rounds, workSec]);

  // Live MET calorie estimation: kcal/min = MET * 3.5 * weight(kg) / 200
  const liveCalories = useMemo(() => {
    const activeFactor = phase === "work" ? 1 : 0.72;
    const kcalPerSec = ((metValue * activeFactor * 3.5 * Math.max(40, weightKg)) / 200) / 60;
    return Math.max(0, Math.round(elapsedSec * kcalPerSec));
  }, [elapsedSec, metValue, phase, weightKg]);

  const advancePhase = useCallback(() => {
    if (phase === "idle") {
      setPhase("prepare");
      setCurrentCycle(1);
      setCurrentRound(1);
      setPhaseRemaining(prepareSec);
      setPhaseTotal(prepareSec);
      playTone(580, 140);
      return;
    }

    if (phase === "prepare") {
      setPhase("work");
      setPhaseRemaining(workSec);
      setPhaseTotal(workSec);
      playTone(880, 220, 0.11);
      return;
    }

    if (phase === "work") {
      if (currentRound < rounds) {
        setPhase("rest");
        setPhaseRemaining(restSec);
        setPhaseTotal(restSec);
        playTone(520, 180, 0.09);
      } else if (currentCycle < cycles) {
        setPhase("cycle_rest");
        setPhaseRemaining(cycleRestSec);
        setPhaseTotal(cycleRestSec);
        playTone(460, 220, 0.09);
      } else {
        setPhase("done");
        setIsRunning(false);
        setPhaseRemaining(0);
        playTone(980, 360, 0.12);
      }
      return;
    }

    if (phase === "rest") {
      setCurrentRound((r) => r + 1);
      setPhase("work");
      setPhaseRemaining(workSec);
      setPhaseTotal(workSec);
      playTone(880, 220, 0.11);
      return;
    }

    if (phase === "cycle_rest") {
      setCurrentCycle((c) => c + 1);
      setCurrentRound(1);
      setPhase("work");
      setPhaseRemaining(workSec);
      setPhaseTotal(workSec);
      playTone(880, 240, 0.11);
    }
  }, [
    currentCycle,
    currentRound,
    cycleRestSec,
    cycles,
    phase,
    playTone,
    prepareSec,
    restSec,
    rounds,
    workSec,
  ]);

  useEffect(() => {
    if (!isRunning || phase === "idle" || phase === "done") return;

    const timer = window.setInterval(() => {
      setElapsedSec((e) => e + 1);
      setPhaseRemaining((prev) => {
        if (prev <= 1) {
          advancePhase();
          return 0;
        }
        const nextVal = prev - 1;
        if (nextVal <= 3 && nextVal >= 1) {
          playTone(nextVal === 1 ? 740 : 620, 90, 0.06);
        }
        return nextVal;
      });
    }, 1000);

    return () => window.clearInterval(timer);
  }, [advancePhase, isRunning, phase, playTone]);

  const handleStartPause = () => {
    if (phase === "done") {
      setPhase("prepare");
      setCurrentCycle(1);
      setCurrentRound(1);
      setPhaseRemaining(prepareSec);
      setPhaseTotal(prepareSec);
      setElapsedSec(0);
      setIsRunning(true);
      playTone(660, 160);
      return;
    }

    if (phase === "idle") {
      setPhase("prepare");
      setCurrentCycle(1);
      setCurrentRound(1);
      setPhaseRemaining(prepareSec);
      setPhaseTotal(prepareSec);
      setIsRunning(true);
      playTone(660, 160);
      return;
    }

    setIsRunning((r) => !r);
  };

  const handleReset = () => {
    setIsRunning(false);
    setPhase("idle");
    setCurrentCycle(1);
    setCurrentRound(1);
    setPhaseRemaining(prepareSec);
    setPhaseTotal(prepareSec);
    setElapsedSec(0);
  };

  const handleSaveCustomPreset = async (e: React.FormEvent) => {
    e.preventDefault();
    const title = customTitle.trim() || `تاباتای سفارشی ${toPersianDigits(workSec)}/${toPersianDigits(restSec)}`;
    setSavingPreset(true);
    try {
      const { data } = await healmoApi.createTabataPreset({
        name: title,
        prepare_sec: prepareSec,
        work_sec: workSec,
        rest_sec: restSec,
        rounds,
        cycles,
        cycle_rest_sec: cycleRestSec,
        exercises,
      });
      onPresetCreated(data.preset);
      setSelectedPresetId(data.preset.id);
      setPresetName(data.preset.name);
      setCustomTitle("");
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "ذخیره برنامه ناموفق بود.",
        "error"
      );
    } finally {
      setSavingPreset(false);
    }
  };

  const handleLogWorkout = async () => {
    const durationToSave = Math.max(
      15,
      elapsedSec > 10 ? elapsedSec : totalPlannedSec
    );
    const estCalories = Math.max(
      18,
      liveCalories > 10
        ? liveCalories
        : Math.round(((metValue * 3.5 * weightKg) / 200) * (durationToSave / 60))
    );

    setLoggingWorkout(true);
    try {
      const { data } = await healmoApi.createWorkout({
        title: `تمرین ${presetName}`,
        sport: "تناسب اندام و HIIT",
        workout_type: "tabata_hiit",
        duration_sec: durationToSave,
        distance_km: 0,
        elevation_gain_m: 0,
        calories: estCalories,
        avg_hr: 162,
        max_hr: 181,
        rpe,
        feeling: rpe >= 8 ? "پرقدرت" : "عالی",
        city: activeCity,
        route_name: "استودیو تاباتا و HIIT هیلمو",
        notes: `${toPersianDigits(cycles)} چرخه × ${toPersianDigits(rounds)} راند (${toPersianDigits(workSec)} ثانیه تمرین / ${toPersianDigits(restSec)} ثانیه استراحت)`,
        tabata_summary: {
          rounds,
          cycles,
          work_sec: workSec,
          rest_sec: restSec,
          preset_name: presetName,
        },
      });
      onWorkoutLogged(data.workout);
      showToast(data.message, "success");
    } catch (err) {
      showToast(
        err instanceof ApiError ? err.message : "خطا در ثبت تمرین تاباتا.",
        "error"
      );
    } finally {
      setLoggingWorkout(false);
    }
  };

  const phaseInfo = PHASE_META[phase];
  const radius = 104;
  const circ = 2 * Math.PI * radius;
  const progressRatio =
    phase === "idle"
      ? 1
      : phase === "done"
      ? 0
      : Math.max(0, Math.min(1, phaseRemaining / Math.max(1, phaseTotal)));
  const dashOffset = circ * (1 - progressRatio);

  const currentExercise =
    exercises[(currentRound - 1) % Math.max(1, exercises.length)] ||
    "حرکت تناوبی";
  const nextExercise =
    exercises[currentRound % Math.max(1, exercises.length)] || "حرکت بعدی";

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
      {/* LEFT/START: Giant Animated SVG Countdown Studio */}
      <div className="lg:col-span-7 rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-6 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-5">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-extrabold ${phaseInfo.badgeBg}`}
            >
              <Timer className="w-3.5 h-3.5" />
              <span>{phaseInfo.label}</span>
            </span>
            <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white mt-2">
              {presetName}
            </h2>
          </div>

          <button
            type="button"
            onClick={() => setMuted((m) => !m)}
            aria-label={muted ? "فعال‌سازی صدا" : "بی‌صدا کردن بوق"}
            className="h-9 px-3 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-xs font-bold text-[#475569] hover:text-[#0F172A] inline-flex items-center gap-1.5 dark:bg-[#1A1D24] dark:border-white/10 dark:text-[#CBD5E1]"
          >
            {muted ? (
              <>
                <VolumeX className="w-4 h-4 text-rose-500" />
                <span>بی‌صدا</span>
              </>
            ) : (
              <>
                <Volume2 className="w-4 h-4 text-[#4D7C0F] dark:text-[#C7F636]" />
                <span>بوق راهنما</span>
              </>
            )}
          </button>
        </div>

        {/* Giant SVG Countdown Ring */}
        <div className="flex flex-col items-center justify-center py-2">
          <div className="relative w-[248px] h-[248px] sm:w-[272px] sm:h-[272px]">
            <svg viewBox="0 0 248 248" className="w-full h-full -rotate-90">
              <circle
                cx="124"
                cy="124"
                r={radius}
                fill="none"
                stroke="currentColor"
                className="text-[#E2E8F0] dark:text-white/[0.08]"
                strokeWidth="15"
              />
              <circle
                cx="124"
                cy="124"
                r={radius}
                fill="none"
                stroke={phaseInfo.color}
                strokeWidth="15"
                strokeLinecap="round"
                strokeDasharray={circ}
                strokeDashoffset={dashOffset}
                style={{
                  transition:
                    "stroke-dashoffset 320ms linear, stroke 300ms ease",
                }}
              />
            </svg>

            <div className="absolute inset-0 flex flex-col items-center justify-center text-center px-6">
              <span className={`text-xs font-extrabold ${phaseInfo.textClass}`}>
                {phase === "done" ? "تبریک!" : phaseInfo.label}
              </span>
              <span className="text-5xl sm:text-6xl font-black text-[#0F172A] dark:text-white leading-none my-2">
                {toPersianDigits(
                  phase === "idle"
                    ? prepareSec
                    : phase === "done"
                    ? "۰۰"
                    : String(phaseRemaining).padStart(2, "0")
                )}
              </span>
              <span className="text-xs font-extrabold text-[#0F172A] dark:text-white line-clamp-1">
                {phase === "done" ? "جلسه کامل شد" : currentExercise}
              </span>
              {phase !== "done" && (
                <span className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] mt-1">
                  بعدی: {nextExercise}
                </span>
              )}
            </div>
          </div>

          {/* Round / Cycle / Calorie Telemetry Strip */}
          <div className="w-full grid grid-cols-3 gap-2.5 mt-4">
            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-center dark:bg-[#1A1D24] dark:border-white/[0.06]">
              <span className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] block">
                راند / چرخه
              </span>
              <strong className="text-sm font-extrabold text-[#0F172A] dark:text-white mt-0.5 block">
                {toPersianDigits(currentRound)}/{toPersianDigits(rounds)} •{" "}
                {toPersianDigits(currentCycle)}/{toPersianDigits(cycles)}
              </strong>
            </div>

            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-center dark:bg-[#1A1D24] dark:border-white/[0.06]">
              <span className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] block">
                زمان سپری‌شده
              </span>
              <strong className="text-sm font-extrabold text-[#0F172A] dark:text-white mt-0.5 block">
                {formatDurationClock(elapsedSec)} /{" "}
                {formatDurationClock(totalPlannedSec)}
              </strong>
            </div>

            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-center dark:bg-[#1A1D24] dark:border-white/[0.06]">
              <span className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] flex items-center justify-center gap-1">
                <Flame className="w-3 h-3 text-[#F97316]" />
                <span>کالری زنده</span>
              </span>
              <strong className="text-sm font-extrabold text-[#3F6212] dark:text-[#C7F636] mt-0.5 block">
                {toPersianDigits(liveCalories)} کیلوکالری
              </strong>
            </div>
          </div>

          {/* Playback Controls */}
          <div className="w-full flex flex-wrap items-center justify-center gap-2.5 mt-5">
            <button
              type="button"
              onClick={handleReset}
              className="h-11 px-4 rounded-full border border-[#E2E8F0] bg-[#F8FAFC] text-xs font-bold text-[#475569] hover:text-[#0F172A] inline-flex items-center gap-1.5 dark:border-white/10 dark:bg-[#1A1D24] dark:text-[#CBD5E1]"
            >
              <RotateCcw className="w-4 h-4" />
              <span>بازنشانی</span>
            </button>

            <button
              type="button"
              onClick={handleStartPause}
              className="flex-1 min-w-[160px] max-w-[240px] h-12 rounded-full bg-[#C7F636] text-[#0B0C0E] text-sm font-extrabold shadow-lime hover:brightness-95 active:scale-[0.98] transition inline-flex items-center justify-center gap-2"
            >
              {isRunning ? (
                <>
                  <Pause className="w-4 h-4" />
                  <span>توقف موقت</span>
                </>
              ) : (
                <>
                  <Play className="w-4 h-4" />
                  <span>
                    {phase === "idle"
                      ? "شروع تایمر تاباتا"
                      : phase === "done"
                      ? "اجرای دوباره"
                      : "ادامه تمرین"}
                  </span>
                </>
              )}
            </button>

            <button
              type="button"
              onClick={advancePhase}
              disabled={phase === "done"}
              className="h-11 px-4 rounded-full border border-[#E2E8F0] bg-[#F8FAFC] text-xs font-bold text-[#475569] hover:text-[#0F172A] disabled:opacity-45 inline-flex items-center gap-1.5 dark:border-white/10 dark:bg-[#1A1D24] dark:text-[#CBD5E1]"
            >
              <SkipForward className="w-4 h-4" />
              <span>مرحله بعد</span>
            </button>
          </div>
        </div>

        {/* Log Completed Tabata Session */}
        <div className="pt-4 border-t border-[#E2E8F0] dark:border-white/[0.07] space-y-3">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <label
              htmlFor="tabata-rpe"
              className="text-xs font-bold text-[#0F172A] dark:text-white"
            >
              شدت درک‌شده (RPE):{" "}
              <span className="text-[#3F6212] dark:text-[#C7F636]">
                {toPersianDigits(rpe)} از ۱۰
              </span>
            </label>
            <input
              id="tabata-rpe"
              type="range"
              min={1}
              max={10}
              value={rpe}
              onChange={(e) => setRpe(Number(e.target.value))}
              className="w-44 accent-[#84CC16]"
            />
          </div>

          <button
            type="button"
            onClick={() => void handleLogWorkout()}
            disabled={loggingWorkout}
            className="w-full h-11 rounded-full bg-[#0F172A] text-white text-xs sm:text-sm font-extrabold hover:bg-[#1E293B] transition disabled:opacity-60 inline-flex items-center justify-center gap-2 dark:bg-[#0066FF] dark:hover:brightness-110"
          >
            <CheckCircle2 className="w-4 h-4 text-[#C7F636]" />
            <span>
              {loggingWorkout
                ? "در حال ثبت در کارنامه..."
                : "ثبت در کارنامه تمرینی"}
            </span>
          </button>
        </div>
      </div>

      {/* RIGHT/END: Preset Selector & Custom Interval Builder */}
      <div className="lg:col-span-5 space-y-5">
        {/* Preset Selector */}
        <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-3">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-sm font-extrabold text-[#0F172A] dark:text-white flex items-center gap-1.5">
              <Sparkles className="w-4 h-4 text-[#4D7C0F] dark:text-[#C7F636]" />
              <span>برنامه‌های آماده تاباتا</span>
            </h3>
            <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
              {toPersianDigits(presets.length)} برنامه
            </span>
          </div>

          <div className="space-y-2 max-h-[280px] overflow-y-auto pe-1">
            {presets.map((preset) => {
              const active = selectedPresetId === preset.id;
              return (
                <button
                  key={preset.id}
                  type="button"
                  onClick={() => applyPreset(preset)}
                  className={`w-full rounded-2xl p-3 border text-start transition ${
                    active
                      ? "bg-[#ECFCCB]/75 border-[#65A30D] dark:bg-[#C7F636]/15 dark:border-[#C7F636]"
                      : "bg-[#F8FAFC] border-[#E2E8F0] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07]"
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-extrabold text-[#0F172A] dark:text-white">
                      {preset.name}
                    </span>
                    <span className="rounded-full bg-white dark:bg-[#0B0C0E] px-2 py-0.5 text-[10px] font-bold text-[#3F6212] dark:text-[#C7F636] shrink-0">
                      {toPersianDigits(preset.work_sec)}/
                      {toPersianDigits(preset.rest_sec)} ثانیه
                    </span>
                  </div>
                  {preset.description && (
                    <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] mt-1 line-clamp-2">
                      {preset.description}
                    </p>
                  )}
                </button>
              );
            })}
          </div>
        </div>

        {/* Custom Interval Builder */}
        <form
          onSubmit={handleSaveCustomPreset}
          className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-3.5"
        >
          <h3 className="text-sm font-extrabold text-[#0F172A] dark:text-white">
            ساخت و شخصی‌سازی بازه‌های زمانی
          </h3>

          <div className="grid grid-cols-2 gap-2.5">
            {[
              {
                label: "آماده‌سازی (ثانیه)",
                value: prepareSec,
                min: 3,
                max: 60,
                onChange: setPrepareSec,
              },
              {
                label: "تمرین (ثانیه)",
                value: workSec,
                min: 5,
                max: 180,
                onChange: setWorkSec,
              },
              {
                label: "استراحت (ثانیه)",
                value: restSec,
                min: 3,
                max: 120,
                onChange: setRestSec,
              },
              {
                label: "تعداد راند",
                value: rounds,
                min: 1,
                max: 24,
                onChange: setRounds,
              },
              {
                label: "تعداد چرخه",
                value: cycles,
                min: 1,
                max: 8,
                onChange: setCycles,
              },
              {
                label: "استراحت بین چرخه‌ها",
                value: cycleRestSec,
                min: 10,
                max: 180,
                onChange: setCycleRestSec,
              },
            ].map((field) => (
              <div
                key={field.label}
                className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-2.5 dark:bg-[#1A1D24] dark:border-white/[0.07]"
              >
                <span className="block text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] mb-1.5">
                  {field.label}
                </span>
                <div className="flex items-center justify-between gap-1.5">
                  <button
                    type="button"
                    onClick={() => {
                      field.onChange(Math.max(field.min, field.value - 1));
                    }}
                    className="w-7 h-7 rounded-lg bg-white border border-[#E2E8F0] text-sm font-black text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                  >
                    −
                  </button>
                  <span className="text-sm font-black text-[#0F172A] dark:text-white">
                    {toPersianDigits(field.value)}
                  </span>
                  <button
                    type="button"
                    onClick={() => {
                      field.onChange(Math.min(field.max, field.value + 1));
                    }}
                    className="w-7 h-7 rounded-lg bg-white border border-[#E2E8F0] text-sm font-black text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                  >
                    +
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="flex items-center gap-2 pt-1">
            <input
              type="text"
              value={customTitle}
              onChange={(e) => setCustomTitle(e.target.value)}
              placeholder="نام برنامه سفارشی (مثلاً: تاباتای چابکی)"
              className="flex-1 h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] placeholder:text-[#94A3B8] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
            />
            <button
              type="submit"
              disabled={savingPreset}
              className="shrink-0 h-10 px-3.5 rounded-2xl bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold hover:brightness-95 transition inline-flex items-center gap-1.5 disabled:opacity-60"
            >
              <BookmarkPlus className="w-4 h-4" />
              <span>{savingPreset ? "ذخیره..." : "ذخیره برنامه"}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
