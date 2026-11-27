"use client";

import React, { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import {
  ArrowRight,
  Award,
  Check,
  CheckCircle2,
  Clock,
  Compass,
  Eye,
  Flame,
  KeyRound,
  Mail,
  MailOpen,
  MapPin,
  RefreshCw,
  ShieldCheck,
  Sparkles,
  Stethoscope,
  Target,
  User as UserIcon,
  Users,
  X,
} from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import {
  CITY_OPTIONS,
  SURVEY_GOAL_OPTIONS,
  SURVEY_LEVEL_OPTIONS,
  SURVEY_SPORT_OPTIONS,
  SURVEY_TIME_OPTIONS,
  toEnglishDigits,
  toPersianDigits,
} from "@/lib/persian";
import { useHealmo } from "./HealmoProvider";
import { HealmoLogo } from "./HealmoLogo";
import { SportIcon } from "./SportIcon";
import { ThemeToggle } from "./ThemeToggle";

type AuthStage = "email" | "otp" | "survey";

function formatCountdown(seconds: number): string {
  const safe = Math.max(0, seconds);
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  const padded = `${String(mins).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
  return toPersianDigits(padded);
}

function buildClientFallbackEmailHtml(email: string, otpCode: string): string {
  const digitBoxes = otpCode
    .split("")
    .map(
      (d) =>
        `<span style="display:inline-block;width:44px;height:52px;line-height:52px;margin:0 4px;border-radius:12px;background:#FFFFFF;border:1px solid #CBD5E1;font-size:24px;font-weight:900;color:#0F172A;text-align:center;">${toPersianDigits(
          d
        )}</span>`
    )
    .join("");
  return `<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
<meta charset="utf-8" />
<style>
  body { margin: 0; padding: 20px; background: #F1F5F9; font-family: Tahoma, sans-serif; color: #0F172A; direction: rtl; }
  .card { max-width: 460px; margin: 0 auto; background: #FFFFFF; border-radius: 20px; border: 1px solid #E2E8F0; overflow: hidden; }
  .head { background: #0F172A; color: #FFFFFF; padding: 20px; text-align: center; }
  .logo { display: inline-block; background: #FFFFFF; color: #0066FF; padding: 6px 14px; border-radius: 12px; font-weight: 800; }
  .body { padding: 24px; line-height: 1.8; font-size: 13px; text-align: start; }
  .code { margin: 16px 0; padding: 16px; border-radius: 16px; background: #F8FAFC; border: 2px dashed #84CC16; text-align: center; direction: ltr; }
</style>
</head>
<body>
  <div class="card">
    <div class="head"><span class="logo">HEALMO • هیلمو</span></div>
    <div class="body">
      <p>کد تایید ورود برای ایمیل <bdi dir="ltr"><strong>${email}</strong></bdi>:</p>
      <div class="code">${digitBoxes}</div>
      <p style="color:#64748B;margin:0;">این کد تا ۱۰ دقیقه معتبر است.</p>
    </div>
  </div>
</body>
</html>`;
}

export function AuthExperience({
  forceSurveyMode = false,
}: {
  forceSurveyMode?: boolean;
}) {
  const router = useRouter();
  const {
    user,
    survey,
    resurveyOpen,
    closeResurvey,
    completeOtpLogin,
    completeSurvey,
    showToast,
  } = useHealmo();

  const initialStage: AuthStage = forceSurveyMode ? "survey" : "email";
  const [stage, setStage] = useState<AuthStage>(initialStage);

  // Email + OTP state
  const [email, setEmail] = useState<string>(user?.email || "");
  const [otpDigits, setOtpDigits] = useState<string[]>(["", "", "", ""]);
  const [countdown, setCountdown] = useState<number>(60);
  const [requestingOtp, setRequestingOtp] = useState<boolean>(false);
  const [verifyingOtp, setVerifyingOtp] = useState<boolean>(false);
  const [authError, setAuthError] = useState<string | null>(null);
  const [devOtp, setDevOtp] = useState<string | null>(null);
  const [emailPreviewHtml, setEmailPreviewHtml] = useState<string | null>(null);
  const [previewModalOpen, setPreviewModalOpen] = useState<boolean>(false);

  const otpInputRefs = useRef<(HTMLInputElement | null)[]>([]);
  const verifyingLockRef = useRef<boolean>(false);
  const lastSubmittedOtpRef = useRef<string>("");

  // Onboarding Survey state (Steps 1..4)
  const [surveyStep, setSurveyStep] = useState<1 | 2 | 3 | 4>(1);
  const [fullName, setFullName] = useState<string>(
    user?.full_name && user.full_name !== "کاربر هیلمو" ? user.full_name : ""
  );
  const [roleChoice, setRoleChoice] = useState<"athlete" | "doctor">(
    user?.role === "doctor" ? "doctor" : "athlete"
  );
  const [medicalCouncilCode, setMedicalCouncilCode] = useState<string>(
    user?.doctor_profile?.medical_council_code || ""
  );
  const [doctorSpecialty, setDoctorSpecialty] = useState<string>(
    user?.doctor_profile?.specialty || ""
  );
  const [doctorClinicName, setDoctorClinicName] = useState<string>(
    user?.doctor_profile?.clinic_name || ""
  );
  const [selectedCity, setSelectedCity] = useState<string>(
    survey?.city || user?.city || CITY_OPTIONS[0]
  );
  const [favoriteSports, setFavoriteSports] = useState<string[]>(
    survey?.favorite_sports?.length
      ? survey.favorite_sports
      : survey?.preferred_sports?.length
      ? survey.preferred_sports
      : user?.preferred_sports?.length
      ? user.preferred_sports
      : ["پدل"]
  );
  const [goal, setGoal] = useState<string>(
    survey?.goal || user?.goal || SURVEY_GOAL_OPTIONS[0].id
  );
  const [preferredTime, setPreferredTime] = useState<string>(
    survey?.preferred_time || user?.preferred_time || SURVEY_TIME_OPTIONS[1]
  );
  const [skillLevel, setSkillLevel] = useState<string>(
    survey?.skill_level ||
      survey?.level_label ||
      user?.level_label ||
      SURVEY_LEVEL_OPTIONS[1]
  );
  // Optional Step 4 Biometrics
  const [bioAge, setBioAge] = useState<string>(
    survey?.age ? String(survey.age) : "29"
  );
  const [bioGender, setBioGender] = useState<string>(
    survey?.gender || "male"
  );
  const [bioHeight, setBioHeight] = useState<string>(
    survey?.height_cm ? String(survey.height_cm) : "178"
  );
  const [bioWeight, setBioWeight] = useState<string>(
    survey?.weight_kg ? String(survey.weight_kg) : "74"
  );
  const [bioRestingHr, setBioRestingHr] = useState<string>(
    survey?.resting_hr ? String(survey.resting_hr) : "58"
  );
  const [bioStepsGoal, setBioStepsGoal] = useState<string>(
    survey?.daily_steps_goal ? String(survey.daily_steps_goal) : "9000"
  );
  const [bioWaterGoal, setBioWaterGoal] = useState<string>(
    survey?.daily_water_goal_ml ? String(survey.daily_water_goal_ml) : "2500"
  );
  const [bioInjuries, setBioInjuries] = useState<string>(
    survey?.injuries || ""
  );
  const [submittingSurvey, setSubmittingSurvey] = useState<boolean>(false);
  const [surveyError, setSurveyError] = useState<string | null>(null);

  useEffect(() => {
    if (forceSurveyMode) {
      setStage("survey");
      setSurveyStep(1);
      if (user?.full_name && user.full_name !== "کاربر هیلمو") {
        setFullName(user.full_name);
      }
      if (survey?.city || user?.city) {
        setSelectedCity(survey?.city || user?.city || CITY_OPTIONS[0]);
      }
      const sportsList =
        survey?.favorite_sports?.length
          ? survey.favorite_sports
          : survey?.preferred_sports?.length
          ? survey.preferred_sports
          : user?.preferred_sports;
      if (sportsList?.length) {
        setFavoriteSports(sportsList);
      }
      if (survey?.goal || user?.goal) setGoal(survey?.goal || user?.goal || "");
      if (survey?.preferred_time || user?.preferred_time) {
        setPreferredTime(survey?.preferred_time || user?.preferred_time || "");
      }
      if (survey?.skill_level || survey?.level_label || user?.level_label) {
        setSkillLevel(
          survey?.skill_level || survey?.level_label || user?.level_label || ""
        );
      }
    }
  }, [forceSurveyMode, survey, user]);

  // Countdown timer on OTP stage
  useEffect(() => {
    if (stage !== "otp" || countdown <= 0) return;
    const timer = window.setInterval(() => {
      setCountdown((prev) => (prev <= 1 ? 0 : prev - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [stage, countdown]);

  // Focus first OTP box smoothly when entering OTP stage
  useEffect(() => {
    if (stage === "otp") {
      const t = window.setTimeout(() => {
        otpInputRefs.current[0]?.focus();
      }, 120);
      return () => window.clearTimeout(t);
    }
  }, [stage]);

  const handleRequestOtp = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    setAuthError(null);

    const normalizedEmail = email.trim().toLowerCase();
    const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailPattern.test(normalizedEmail)) {
      setAuthError("لطفاً یک نشانی ایمیل معتبر وارد کنید.");
      return;
    }

    setRequestingOtp(true);
    try {
      const { data } = await healmoApi.requestOtp({ email: normalizedEmail });
      setEmail(normalizedEmail);
      const otpHint = data.dev_otp || data.otp || null;
      const preview =
        data.email_preview_html ||
        data.preview_html ||
        (otpHint ? buildClientFallbackEmailHtml(normalizedEmail, otpHint) : null);

      setDevOtp(otpHint);
      setEmailPreviewHtml(preview);
      setOtpDigits(["", "", "", ""]);
      lastSubmittedOtpRef.current = "";
      setCountdown(Math.min(60, data.expires_in_seconds || 60));
      setStage("otp");
      showToast(data.message || "کد تایید به ایمیل شما ارسال شد.", "success");
    } catch (err) {
      if (err instanceof ApiError) {
        setAuthError(err.message);
      } else {
        setAuthError("ارسال کد تایید انجام نشد. دوباره تلاش کنید.");
      }
    } finally {
      setRequestingOtp(false);
    }
  };

  const triggerVerifyOtp = useCallback(
    async (codeToVerify: string) => {
      const cleanCode = toEnglishDigits(codeToVerify).replace(/[^0-9]/g, "");
      if (cleanCode.length !== 4 || verifyingLockRef.current) return;

      verifyingLockRef.current = true;
      lastSubmittedOtpRef.current = cleanCode;
      setVerifyingOtp(true);
      setAuthError(null);

      try {
        const { data } = await healmoApi.verifyOtp({
          email: email.trim().toLowerCase(),
          code: cleanCode,
        });

        await completeOtpLogin(data);

        if (data.needs_survey) {
          setStage("survey");
          setSurveyStep(1);
          showToast("ورود تایید شد. پروفایل ورزشی خود را شخصی‌سازی کنید.", "info");
        } else {
          showToast(data.message || "خوش آمدید!", "success");
          router.replace("/");
        }
      } catch (err) {
        if (err instanceof ApiError) {
          setAuthError(err.message);
        } else {
          setAuthError("کد تایید معتبر نیست. دوباره بررسی کنید.");
        }
      } finally {
        verifyingLockRef.current = false;
        setVerifyingOtp(false);
      }
    },
    [completeOtpLogin, email, router, showToast]
  );

  // Auto-submit as soon as all 4 digits are filled
  useEffect(() => {
    if (stage !== "otp") return;
    const joined = otpDigits.join("");
    if (
      joined.length === 4 &&
      otpDigits.every((d) => /^[0-9]$/.test(d)) &&
      lastSubmittedOtpRef.current !== joined
    ) {
      void triggerVerifyOtp(joined);
    }
  }, [otpDigits, stage, triggerVerifyOtp]);

  const handleOtpChange = (index: number, rawValue: string) => {
    setAuthError(null);
    lastSubmittedOtpRef.current = "";

    const normalized = toEnglishDigits(rawValue).replace(/[^0-9]/g, "");
    if (!normalized) {
      setOtpDigits((prev) => {
        const next = [...prev];
        next[index] = "";
        return next;
      });
      return;
    }

    // Handle multi-digit input (e.g. mobile SMS/email autofill)
    if (normalized.length > 1) {
      const chars = normalized.slice(0, 4 - index).split("");
      setOtpDigits((prev) => {
        const next = [...prev];
        chars.forEach((ch, offset) => {
          next[index + offset] = ch;
        });
        return next;
      });
      const targetIdx = Math.min(3, index + chars.length);
      otpInputRefs.current[targetIdx]?.focus();
      return;
    }

    setOtpDigits((prev) => {
      const next = [...prev];
      next[index] = normalized;
      return next;
    });

    if (index < 3) {
      otpInputRefs.current[index + 1]?.focus();
    }
  };

  const handleOtpKeyDown = (
    index: number,
    e: React.KeyboardEvent<HTMLInputElement>
  ) => {
    if (e.key === "Backspace") {
      setAuthError(null);
      lastSubmittedOtpRef.current = "";
      if (otpDigits[index]) {
        e.preventDefault();
        setOtpDigits((prev) => {
          const next = [...prev];
          next[index] = "";
          return next;
        });
      } else if (index > 0) {
        e.preventDefault();
        setOtpDigits((prev) => {
          const next = [...prev];
          next[index - 1] = "";
          return next;
        });
        otpInputRefs.current[index - 1]?.focus();
      }
      return;
    }

    if (e.key === "ArrowLeft" && index > 0) {
      e.preventDefault();
      otpInputRefs.current[index - 1]?.focus();
    } else if (e.key === "ArrowRight" && index < 3) {
      e.preventDefault();
      otpInputRefs.current[index + 1]?.focus();
    }
  };

  const handleOtpPaste = (e: React.ClipboardEvent<HTMLInputElement>) => {
    e.preventDefault();
    const pastedRaw = e.clipboardData.getData("text");
    const digits = toEnglishDigits(pastedRaw).replace(/[^0-9]/g, "").slice(0, 4);
    if (!digits) return;

    setAuthError(null);
    lastSubmittedOtpRef.current = "";
    const filled = ["", "", "", ""];
    for (let i = 0; i < digits.length; i += 1) {
      filled[i] = digits[i];
    }
    setOtpDigits(filled);
    otpInputRefs.current[Math.min(3, digits.length - 1)]?.focus();
  };

  const handleQuickFillOtp = (code: string) => {
    const clean = toEnglishDigits(code).replace(/[^0-9]/g, "").slice(0, 4);
    if (clean.length !== 4) return;
    setAuthError(null);
    lastSubmittedOtpRef.current = "";
    setOtpDigits(clean.split(""));
    setPreviewModalOpen(false);
    otpInputRefs.current[3]?.focus();
  };

  const toggleFavoriteSport = (sport: string) => {
    setSurveyError(null);
    setFavoriteSports((prev) =>
      prev.includes(sport)
        ? prev.filter((item) => item !== sport)
        : [...prev, sport]
    );
  };

  const handleNextSurveyStep = () => {
    setSurveyError(null);
    if (surveyStep === 1) {
      if (!fullName.trim()) {
        setSurveyError("لطفاً نام و نام خانوادگی خود را وارد کنید.");
        return;
      }
      if (!selectedCity.trim()) {
        setSurveyError("لطفاً شهر و محدوده مکانی را انتخاب کنید.");
        return;
      }
      if (roleChoice === "doctor") {
        if (
          !medicalCouncilCode.trim() ||
          !doctorSpecialty.trim() ||
          !doctorClinicName.trim()
        ) {
          setSurveyError(
            "برای حساب پزشک ورزشی، کد نظام پزشکی، تخصص و نام کلینیک الزامی است."
          );
          return;
        }
      }
      setSurveyStep(2);
      return;
    }
    if (surveyStep === 2) {
      if (favoriteSports.length === 0) {
        setSurveyError("لطفاً حداقل یک رشته ورزشی مورد علاقه انتخاب کنید.");
        return;
      }
      setSurveyStep(3);
      return;
    }
    if (surveyStep === 3) {
      setSurveyStep(4);
    }
  };

  const finalizeSurveySubmit = async (includeBiometrics: boolean) => {
    setSurveyError(null);

    if (!fullName.trim()) {
      setSurveyStep(1);
      setSurveyError("نام و نام خانوادگی الزامی است.");
      return;
    }
    if (favoriteSports.length === 0) {
      setSurveyStep(2);
      setSurveyError("حداقل یک رشته ورزشی انتخاب کنید.");
      return;
    }

    setSubmittingSurvey(true);
    try {
      const payload = {
        full_name: fullName.trim(),
        city: selectedCity,
        role: roleChoice,
        ...(roleChoice === "doctor"
          ? {
              medical_council_code: medicalCouncilCode.trim(),
              specialty: doctorSpecialty.trim(),
              clinic_name: doctorClinicName.trim(),
              supported_sports: favoriteSports,
              accepts_emergency: true,
            }
          : {}),
        preferred_sports: favoriteSports,
        favorite_sports: favoriteSports,
        goal,
        preferred_time: preferredTime,
        level_label: skillLevel,
        skill_level: skillLevel,
        weekly_frequency: 3,
        ...(includeBiometrics
          ? {
              age: Number(toEnglishDigits(bioAge)) || undefined,
              gender: bioGender || undefined,
              height_cm: Number(toEnglishDigits(bioHeight)) || undefined,
              weight_kg: Number(toEnglishDigits(bioWeight)) || undefined,
              resting_hr: Number(toEnglishDigits(bioRestingHr)) || undefined,
              daily_steps_goal: Number(toEnglishDigits(bioStepsGoal)) || undefined,
              daily_water_goal_ml: Number(toEnglishDigits(bioWaterGoal)) || undefined,
              injuries: bioInjuries.trim() || undefined,
            }
          : {}),
      };

      const { data } = await healmoApi.submitSurvey(payload);

      await completeSurvey(data);
      showToast(
        data.message || "پیشنهادهای اختصاصی شما بر اساس علایق آماده شد.",
        "success"
      );
      router.replace("/");
    } catch (err) {
      if (err instanceof ApiError) {
        setSurveyError(err.message);
      } else {
        setSurveyError("ذخیره نظرسنجی با خطا مواجه شد. دوباره تلاش کنید.");
      }
    } finally {
      setSubmittingSurvey(false);
    }
  };

  const handleSubmitSurvey = async (e: React.FormEvent) => {
    e.preventDefault();
    if (surveyStep < 4) {
      handleNextSurveyStep();
      return;
    }
    await finalizeSurveySubmit(true);
  };

  const progressPercent = surveyStep * 25;

  return (
    <div className="min-h-[100dvh] bg-[#F6F8FB] text-[#0F172A] dark:bg-[#050608] dark:text-white flex flex-col transition-colors duration-200">
      {/* Subtle Ambient Accent Glow */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 overflow-hidden"
      >
        <div className="absolute -top-36 start-1/4 w-[520px] h-[340px] rounded-full bg-[#0066FF]/[0.07] dark:bg-[#2432A8]/20 blur-[130px]" />
        <div className="absolute bottom-0 end-1/4 w-[460px] h-[320px] rounded-full bg-[#C7F636]/[0.16] dark:bg-[#C7F636]/[0.06] blur-[140px]" />
      </div>

      {/* Top Auth Header with Official Healmo Logo & Theme Switcher */}
      <header className="relative z-10 w-full max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 pt-4 sm:pt-6 flex items-center justify-between gap-3">
        <HealmoLogo variant="full" />

        <div className="flex items-center gap-2">
          {resurveyOpen && (
            <button
              type="button"
              onClick={closeResurvey}
              className="h-9 rounded-full border border-[#E2E8F0] bg-white px-3.5 text-xs font-bold text-[#475569] hover:text-[#0F172A] transition dark:border-white/10 dark:bg-[#14161D] dark:text-[#CBD5E1] dark:hover:text-white"
            >
              بازگشت به پروفایل
            </button>
          )}
          <ThemeToggle variant="pill" />
        </div>
      </header>

      {/* Main Responsive Container (Desktop Split + Mobile Centered) */}
      <main className="relative z-10 flex-1 w-full max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 py-6 lg:py-10 flex items-center">
        <div className="w-full grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-10 items-center">
          {/* Interactive Auth / OTP / Survey Card */}
          <div className="lg:col-span-6 w-full max-w-[460px] mx-auto lg:max-w-none">
            {/* Mobile Compact Court Strip */}
            <div className="lg:hidden relative h-32 rounded-3xl overflow-hidden mb-4 border border-[#E2E8F0] dark:border-white/10 shadow-sm">
              <img
                src="/images/hero-court.svg"
                alt="زمین ورزشی هیلمو"
                className="w-full h-full object-cover"
              />
              <div
                aria-hidden="true"
                className="absolute inset-0 bg-gradient-to-t from-[#090B2A]/85 via-[#090B2A]/35 to-transparent"
              />
              <div className="absolute bottom-3 start-4 end-4 flex items-end justify-between gap-2 text-white">
                <div>
                  <span className="inline-flex items-center gap-1 rounded-full bg-[#C7F636] text-[#0B0C0E] px-2.5 py-0.5 text-[10.5px] font-extrabold">
                    <Sparkles className="w-3 h-3" />
                    باشگاه و رزرو زمین
                  </span>
                  <p className="text-xs font-bold mt-1">
                    هم‌تیمی پیدا کن، بازی کن، رتبه بگیر
                  </p>
                </div>
              </div>
            </div>

            <div className="rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 sm:p-8 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-2xl transition-colors">
              {/* STAGE 1: EMAIL INPUT */}
              {stage === "email" && (
                <form onSubmit={handleRequestOtp} className="space-y-5">
                  <div className="space-y-1.5">
                    <div className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
                      <KeyRound className="w-3.5 h-3.5" />
                      <span>ورود و عضویت سریع با کد تایید</span>
                    </div>
                    <h1 className="text-xl sm:text-2xl font-extrabold text-[#0F172A] dark:text-white pt-1">
                      به هیلمو خوش آمدید
                    </h1>
                    <p className="text-xs sm:text-sm text-[#475569] dark:text-[#9CA3AF] leading-relaxed">
                      نشانی ایمیل خود را وارد کنید. کد تایید ۴ رقمی برای ورود یا
                      ساخت حساب جدید ارسال می‌شود.
                    </p>
                  </div>

                  {authError && (
                    <div className="rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs font-medium text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-200">
                      {authError}
                    </div>
                  )}

                  <div>
                    <label
                      htmlFor="healmo-email-input"
                      className="block text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2"
                    >
                      نشانی ایمیل
                    </label>
                    <div className="relative flex items-center">
                      <Mail className="w-4 h-4 text-[#64748B] dark:text-[#8A909B] absolute start-3.5 pointer-events-none" />
                      <input
                        id="healmo-email-input"
                        type="email"
                        dir="ltr"
                        autoComplete="email"
                        required
                        value={email}
                        onChange={(e) => {
                          setEmail(e.target.value);
                          setAuthError(null);
                        }}
                        placeholder="you@example.com"
                        className="w-full h-12 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] ps-10 pe-4 text-sm text-[#0F172A] placeholder:text-[#94A3B8] focus:outline-none focus:border-[#65A30D] focus:ring-2 focus:ring-[#C7F636]/40 transition dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:placeholder:text-[#6B7280] dark:focus:border-[#C7F636]/70"
                      />
                    </div>
                  </div>

                  <button
                    type="submit"
                    disabled={requestingOtp}
                    className="w-full h-12 rounded-full bg-[#C7F636] text-[#0B0C0E] font-extrabold text-sm shadow-lime hover:brightness-95 active:scale-[0.98] transition disabled:opacity-60 flex items-center justify-center gap-2"
                  >
                    <span>
                      {requestingOtp ? "در حال ارسال کد تایید..." : "ارسال کد تایید"}
                    </span>
                    <ArrowRight className="w-4 h-4 rtl:rotate-180" />
                  </button>

                  <div className="pt-2 border-t border-[#E2E8F0] dark:border-white/[0.06] flex items-center justify-between text-[11px] text-[#64748B] dark:text-[#8A909B]">
                    <span className="inline-flex items-center gap-1">
                      <ShieldCheck className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                      ورود امن بدون نیاز به رمز عبور
                    </span>
                    <span>تایید فوری ایمیل</span>
                  </div>
                </form>
              )}

              {/* STAGE 2: 4-DIGIT INLINE OTP + COUNTDOWN + EMAIL PREVIEW */}
              {stage === "otp" && (
                <div className="space-y-5">
                  <div className="flex items-start justify-between gap-2">
                    <div className="space-y-1">
                      <h1 className="text-xl font-extrabold text-[#0F172A] dark:text-white">
                        کد تایید ۴ رقمی را وارد کنید
                      </h1>
                      <p className="text-xs text-[#475569] dark:text-[#9CA3AF]">
                        کد یک‌بارمصرف به{" "}
                        <bdi
                          dir="ltr"
                          className="font-bold text-[#0F172A] dark:text-white"
                        >
                          {email}
                        </bdi>{" "}
                        ارسال شد.
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => {
                        setStage("email");
                        setAuthError(null);
                      }}
                      className="shrink-0 rounded-full bg-[#F1F5F9] border border-[#E2E8F0] px-3 py-1.5 text-[11px] font-bold text-[#475569] hover:text-[#0F172A] transition dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-[#D1D5DB] dark:hover:text-white"
                    >
                      ویرایش ایمیل
                    </button>
                  </div>

                  {authError && (
                    <div className="rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs font-medium text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-200">
                      {authError}
                    </div>
                  )}

                  {/* 4 Inline Single-Digit OTP Boxes (LTR order) */}
                  <div>
                    <div
                      dir="ltr"
                      className="flex items-center justify-center gap-3 sm:gap-4"
                    >
                      {otpDigits.map((digit, idx) => (
                        <input
                          key={idx}
                          ref={(el) => {
                            otpInputRefs.current[idx] = el;
                          }}
                          type="text"
                          inputMode="numeric"
                          autoComplete={idx === 0 ? "one-time-code" : "off"}
                          maxLength={1}
                          aria-label={`رقم ${toPersianDigits(idx + 1)} کد تایید`}
                          value={digit ? toPersianDigits(digit) : ""}
                          onChange={(e) => handleOtpChange(idx, e.target.value)}
                          onKeyDown={(e) => handleOtpKeyDown(idx, e)}
                          onPaste={handleOtpPaste}
                          disabled={verifyingOtp}
                          className={`w-14 h-16 sm:w-16 sm:h-[68px] rounded-2xl text-center text-2xl font-black transition focus:outline-none ${
                            digit
                              ? "bg-[#ECFCCB]/60 border-2 border-[#65A30D] text-[#0F172A] dark:bg-[#C7F636]/15 dark:border-[#C7F636] dark:text-[#C7F636]"
                              : "bg-[#F8FAFC] border-2 border-[#E2E8F0] text-[#0F172A] focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white dark:focus:border-[#C7F636]"
                          }`}
                        />
                      ))}
                    </div>
                    <p className="text-center text-[11px] text-[#64748B] dark:text-[#8A909B] mt-2.5">
                      با وارد کردن رقم چهارم، تایید به صورت خودکار انجام می‌شود.
                    </p>
                  </div>

                  {/* Countdown & Resend Row */}
                  <div className="flex items-center justify-between gap-2 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-4 py-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
                    <div className="flex items-center gap-2 text-xs text-[#475569] dark:text-[#D1D5DB]">
                      <Clock className="w-4 h-4 text-[#4D7C0F] dark:text-[#C7F636]" />
                      {countdown > 0 ? (
                        <span>
                          امکان ارسال مجدد تا{" "}
                          <strong className="text-[#0F172A] dark:text-white">
                            {formatCountdown(countdown)}
                          </strong>
                        </span>
                      ) : (
                        <span>کد را دریافت نکردید؟</span>
                      )}
                    </div>

                    <button
                      type="button"
                      disabled={countdown > 0 || requestingOtp}
                      onClick={() => void handleRequestOtp()}
                      className="inline-flex items-center gap-1 text-xs font-extrabold text-[#3F6212] hover:underline disabled:opacity-40 disabled:no-underline dark:text-[#C7F636]"
                    >
                      <RefreshCw
                        className={`w-3.5 h-3.5 ${
                          requestingOtp ? "animate-spin" : ""
                        }`}
                      />
                      <span>ارسال مجدد</span>
                    </button>
                  </div>

                  {/* Nice Email Template Preview Panel */}
                  {(emailPreviewHtml || devOtp) && (
                    <div className="rounded-2xl bg-[#ECFCCB]/60 border border-[#BEF264] p-3.5 space-y-2.5 dark:bg-[#C7F636]/10 dark:border-[#C7F636]/30">
                      <div className="flex items-center justify-between gap-2">
                        <div className="flex items-center gap-2">
                          <span className="w-8 h-8 rounded-xl bg-white text-[#3F6212] flex items-center justify-center shadow-sm dark:bg-[#0B0C0E] dark:text-[#C7F636]">
                            <MailOpen className="w-4 h-4" />
                          </span>
                          <div>
                            <div className="text-xs font-extrabold text-[#365314] dark:text-[#C7F636]">
                              پیش‌نمایش ایمیل ارسالی (محیط توسعه)
                            </div>
                            {devOtp && (
                              <div className="text-[11px] text-[#4D7C0F] dark:text-[#D1D5DB]">
                                کد تایید تولیدشده:{" "}
                                <strong className="font-black">
                                  {toPersianDigits(devOtp)}
                                </strong>
                              </div>
                            )}
                          </div>
                        </div>

                        {devOtp && (
                          <button
                            type="button"
                            onClick={() => handleQuickFillOtp(devOtp)}
                            className="shrink-0 h-8 rounded-full bg-[#C7F636] text-[#0B0C0E] px-3 text-[11px] font-extrabold shadow-sm hover:brightness-95 active:scale-95 transition"
                          >
                            درج خودکار کد
                          </button>
                        )}
                      </div>

                      {emailPreviewHtml && (
                        <button
                          type="button"
                          onClick={() => setPreviewModalOpen(true)}
                          className="w-full h-9 rounded-xl bg-white border border-[#D9F99D] text-xs font-bold text-[#3F6212] hover:bg-[#F7FEE7] transition inline-flex items-center justify-center gap-1.5 dark:bg-[#0B0C0E]/70 dark:border-[#C7F636]/25 dark:text-[#C7F636] dark:hover:bg-[#0B0C0E]"
                        >
                          <Eye className="w-3.5 h-3.5" />
                          <span>مشاهده ایمیل ارسالی (پیش‌نمایش قالب)</span>
                        </button>
                      )}
                    </div>
                  )}

                  <button
                    type="button"
                    disabled={verifyingOtp || otpDigits.join("").length < 4}
                    onClick={() => void triggerVerifyOtp(otpDigits.join(""))}
                    className="w-full h-12 rounded-full bg-[#C7F636] text-[#0B0C0E] font-extrabold text-sm shadow-lime hover:brightness-95 active:scale-[0.98] transition disabled:opacity-50"
                  >
                    {verifyingOtp ? "در حال بررسی کد..." : "تایید و ادامه"}
                  </button>
                </div>
              )}

              {/* STAGE 3: ONBOARDING CUSTOMIZATION SURVEY */}
              {stage === "survey" && (
                <form onSubmit={handleSubmitSurvey} className="space-y-5">
                  {/* Survey Progress Header */}
                  <div className="space-y-2.5">
                    <div className="flex items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
                        <Sparkles className="w-3.5 h-3.5" />
                        <span>شخصی‌سازی تجربه هیلمو</span>
                      </span>
                      <span className="text-xs font-bold text-[#475569] dark:text-[#9CA3AF]">
                        گام {toPersianDigits(surveyStep)} از {toPersianDigits(4)}
                      </span>
                    </div>

                    <div className="h-2 w-full rounded-full bg-[#F1F5F9] overflow-hidden dark:bg-[#1E222D]">
                      <div
                        className="h-full rounded-full bg-[#84CC16] dark:bg-[#C7F636] transition-all duration-300"
                        style={{ width: `${progressPercent}%` }}
                      />
                    </div>
                  </div>

                  {surveyError && (
                    <div className="rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs font-medium text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-200">
                      {surveyError}
                    </div>
                  )}

                  {/* STEP A: Full Name + City */}
                  {surveyStep === 1 && (
                    <div className="space-y-4">
                      <div>
                        <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white">
                          نام و محدوده ورزشی شما
                        </h2>
                        <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1">
                          تا رویدادها و مجموعه‌های نزدیک محله شما را اولویت‌بندی کنیم.
                        </p>
                      </div>

                      <div>
                        <label
                          htmlFor="survey-fullname"
                          className="flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-1.5"
                        >
                          <UserIcon className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                          <span>نام و نام خانوادگی</span>
                        </label>
                        <input
                          id="survey-fullname"
                          type="text"
                          value={fullName}
                          onChange={(e) => {
                            setFullName(e.target.value);
                            setSurveyError(null);
                          }}
                          placeholder="مثلاً: آرمان کاظمی"
                          className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-sm text-[#0F172A] placeholder:text-[#94A3B8] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/70"
                        />
                      </div>

                      {/* Role Selection Pill */}
                      <div>
                        <label className="flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2">
                          <Stethoscope className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                          <span>نقش کاربری شما در هیلمو</span>
                        </label>
                        <div className="grid grid-cols-2 gap-2">
                          <button
                            type="button"
                            onClick={() => {
                              setRoleChoice("athlete");
                              setSurveyError(null);
                            }}
                            className={`h-10 rounded-2xl border text-xs font-extrabold transition ${
                              roleChoice === "athlete"
                                ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                                : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                            }`}
                          >
                            ورزشکار
                          </button>
                          <button
                            type="button"
                            onClick={() => {
                              setRoleChoice("doctor");
                              setSurveyError(null);
                            }}
                            className={`h-10 rounded-2xl border text-xs font-extrabold transition ${
                              roleChoice === "doctor"
                                ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
                                : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                            }`}
                          >
                            پزشک ورزشی و بازتوانی
                          </button>
                        </div>

                        {roleChoice === "doctor" && (
                          <div className="mt-3 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 space-y-2.5 dark:bg-[#1A1D24] dark:border-white/[0.08]">
                            <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                              <input
                                type="text"
                                value={medicalCouncilCode}
                                onChange={(e) => {
                                  setMedicalCouncilCode(e.target.value);
                                  setSurveyError(null);
                                }}
                                placeholder="کد نظام پزشکی (مثلاً IRMC-24590)"
                                className="w-full h-10 rounded-xl bg-white border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                              />
                              <input
                                type="text"
                                value={doctorSpecialty}
                                onChange={(e) => {
                                  setDoctorSpecialty(e.target.value);
                                  setSurveyError(null);
                                }}
                                placeholder="تخصص (مثلاً طب ورزشی)"
                                className="w-full h-10 rounded-xl bg-white border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                              />
                            </div>
                            <input
                              type="text"
                              value={doctorClinicName}
                              onChange={(e) => {
                                setDoctorClinicName(e.target.value);
                                setSurveyError(null);
                              }}
                              placeholder="نام کلینیک یا مطب"
                              className="w-full h-10 rounded-xl bg-white border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#14161A] dark:border-white/10 dark:text-white"
                            />
                          </div>
                        )}
                      </div>

                      <div>
                        <label className="flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2">
                          <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                          <span>انتخاب شهر و محله</span>
                        </label>
                        <div className="grid grid-cols-2 gap-2">
                          {CITY_OPTIONS.map((cityOption) => {
                            const active = selectedCity === cityOption;
                            return (
                              <button
                                key={cityOption}
                                type="button"
                                onClick={() => setSelectedCity(cityOption)}
                                className={`px-3 py-2.5 rounded-2xl border text-xs font-semibold text-start flex items-center justify-between gap-1.5 transition active:scale-[0.98] ${
                                  active
                                    ? "bg-[#ECFCCB] border-[#65A30D] text-[#365314] font-bold dark:bg-[#C7F636]/15 dark:border-[#C7F636] dark:text-[#C7F636]"
                                    : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                                }`}
                              >
                                <span className="truncate">{cityOption}</span>
                                {active && (
                                  <Check className="w-3.5 h-3.5 shrink-0" />
                                )}
                              </button>
                            );
                          })}
                        </div>
                      </div>
                    </div>
                  )}

                  {/* STEP B: Favorite Sports */}
                  {surveyStep === 2 && (
                    <div className="space-y-4">
                      <div>
                        <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white">
                          ورزش‌ها و فعالیت‌های مورد علاقه
                        </h2>
                        <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1">
                          یک یا چند رشته را انتخاب کنید تا پیشنهادهای متناسب برایتان بسازیم.
                        </p>
                      </div>

                      <div className="grid grid-cols-2 gap-2.5">
                        {SURVEY_SPORT_OPTIONS.map((sport) => {
                          const selected = favoriteSports.includes(sport);
                          return (
                            <button
                              key={sport}
                              type="button"
                              onClick={() => toggleFavoriteSport(sport)}
                              className={`p-3 rounded-2xl border text-start flex items-center justify-between gap-2 transition active:scale-[0.98] ${
                                selected
                                  ? "bg-[#ECFCCB] border-[#65A30D] text-[#365314] dark:bg-[#C7F636]/15 dark:border-[#C7F636] dark:text-[#C7F636]"
                                  : "bg-[#F8FAFC] border-[#E2E8F0] text-[#334155] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                              }`}
                            >
                              <div className="flex items-center gap-2 min-w-0">
                                <SportIcon
                                  sport={sport}
                                  className="w-5 h-5 shrink-0"
                                />
                                <span className="text-xs font-bold truncate">
                                  {sport}
                                </span>
                              </div>
                              <span
                                className={`w-5 h-5 rounded-full flex items-center justify-center shrink-0 ${
                                  selected
                                    ? "bg-[#C7F636] text-[#0B0C0E]"
                                    : "bg-white border border-[#E2E8F0] dark:bg-white/5 dark:border-white/15"
                                }`}
                              >
                                {selected && (
                                  <Check className="w-3 h-3" strokeWidth={3} />
                                )}
                              </span>
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  )}

                  {/* STEP C: Goal, Preferred Time & Skill Level */}
                  {surveyStep === 3 && (
                    <div className="space-y-4">
                      <div>
                        <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white">
                          هدف و سبک بازی شما
                        </h2>
                        <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1">
                          آخرین قدم برای دریافت پیشنهادهای اختصاصی و کد تخفیف ویژه.
                        </p>
                      </div>

                      <div>
                        <label className="flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2">
                          <Target className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                          <span>هدف اصلی شما در هیلمو</span>
                        </label>
                        <div className="space-y-2">
                          {SURVEY_GOAL_OPTIONS.map((opt) => {
                            const active = goal === opt.id;
                            return (
                              <button
                                key={opt.id}
                                type="button"
                                onClick={() => setGoal(opt.id)}
                                className={`w-full p-3 rounded-2xl border text-start flex items-center justify-between gap-2 transition ${
                                  active
                                    ? "bg-[#ECFCCB] border-[#65A30D] dark:bg-[#C7F636]/15 dark:border-[#C7F636]"
                                    : "bg-[#F8FAFC] border-[#E2E8F0] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07]"
                                }`}
                              >
                                <div>
                                  <div
                                    className={`text-xs font-bold ${
                                      active
                                        ? "text-[#365314] dark:text-[#C7F636]"
                                        : "text-[#0F172A] dark:text-white"
                                    }`}
                                  >
                                    {opt.label}
                                  </div>
                                  <div className="text-[11px] text-[#64748B] dark:text-[#8A909B] mt-0.5">
                                    {opt.hint}
                                  </div>
                                </div>
                                {active && (
                                  <span className="w-6 h-6 rounded-full bg-[#C7F636] text-[#0B0C0E] flex items-center justify-center shrink-0">
                                    <Check className="w-3.5 h-3.5" strokeWidth={2.8} />
                                  </span>
                                )}
                              </button>
                            );
                          })}
                        </div>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                        <div>
                          <label className="flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2">
                            <Clock className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                            <span>زمان ترجیحی</span>
                          </label>
                          <div className="grid grid-cols-2 gap-1.5">
                            {SURVEY_TIME_OPTIONS.map((t) => (
                              <button
                                key={t}
                                type="button"
                                onClick={() => setPreferredTime(t)}
                                className={`h-9 rounded-xl border text-xs font-semibold transition ${
                                  preferredTime === t
                                    ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E] font-bold"
                                    : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                                }`}
                              >
                                {t}
                              </button>
                            ))}
                          </div>
                        </div>

                        <div>
                          <label className="flex items-center gap-1.5 text-xs font-bold text-[#0F172A] dark:text-[#D1D5DB] mb-2">
                            <Flame className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                            <span>سطح مهارت</span>
                          </label>
                          <div className="grid grid-cols-3 gap-1.5">
                            {SURVEY_LEVEL_OPTIONS.map((lvl) => (
                              <button
                                key={lvl}
                                type="button"
                                onClick={() => setSkillLevel(lvl)}
                                className={`h-9 rounded-xl border text-xs font-semibold transition ${
                                  skillLevel === lvl
                                    ? "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E] font-bold"
                                    : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-[#D1D5DB]"
                                }`}
                              >
                                {lvl}
                              </button>
                            ))}
                          </div>
                        </div>
                      </div>
                    </div>
                  )}

                  {/* STEP D: Optional Body Metrics & Health Goals */}
                  {surveyStep === 4 && (
                    <div className="space-y-4">
                      <div>
                        <span className="inline-flex items-center gap-1 rounded-full bg-[#F1F5F9] dark:bg-[#1A1D24] px-2.5 py-0.5 text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] mb-1">
                          مرحله اختیاری
                        </span>
                        <h2 className="text-lg font-extrabold text-[#0F172A] dark:text-white">
                          شاخص‌های بدنی و اهداف سلامت
                        </h2>
                        <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1">
                          برای محاسبه دقیق کالری، نواحی ضربان قلب و شاخص آمادگی روزانه.
                        </p>
                      </div>

                      <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                        <div>
                          <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                            سن
                          </label>
                          <input
                            type="number"
                            min={12}
                            max={95}
                            value={bioAge}
                            onChange={(e) => setBioAge(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
                          />
                        </div>

                        <div>
                          <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                            جنسیت
                          </label>
                          <select
                            value={bioGender}
                            onChange={(e) => setBioGender(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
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
                            value={bioHeight}
                            onChange={(e) => setBioHeight(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
                          />
                        </div>

                        <div>
                          <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                            وزن (کیلوگرم)
                          </label>
                          <input
                            type="number"
                            step="any"
                            min={30}
                            max={220}
                            value={bioWeight}
                            onChange={(e) => setBioWeight(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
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
                            value={bioRestingHr}
                            onChange={(e) => setBioRestingHr(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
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
                            value={bioStepsGoal}
                            onChange={(e) => setBioStepsGoal(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
                          />
                        </div>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                        <div>
                          <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                            هدف آب روزانه (میلی‌لیتر)
                          </label>
                          <input
                            type="number"
                            step={1}
                            min={1000}
                            max={6000}
                            value={bioWaterGoal}
                            onChange={(e) => setBioWaterGoal(e.target.value)}
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
                          />
                        </div>
                        <div>
                          <label className="block text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] mb-1">
                            آسیب‌دیدگی یا ملاحظه پزشکی
                          </label>
                          <input
                            type="text"
                            value={bioInjuries}
                            onChange={(e) => setBioInjuries(e.target.value)}
                            placeholder="مثلاً: حساسیت زانو (اختیاری)"
                            className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white"
                          />
                        </div>
                      </div>
                    </div>
                  )}

                  {/* Survey Footer Actions */}
                  <div className="pt-2 flex flex-wrap items-center gap-2.5">
                    {surveyStep > 1 && (
                      <button
                        type="button"
                        onClick={() =>
                          setSurveyStep((s) =>
                            s === 4 ? 3 : s === 3 ? 2 : 1
                          )
                        }
                        className="h-11 px-4 rounded-full border border-[#E2E8F0] bg-[#F8FAFC] text-xs font-bold text-[#475569] hover:text-[#0F172A] transition dark:border-white/10 dark:bg-[#1A1D24] dark:text-[#D1D5DB]"
                      >
                        مرحله قبل
                      </button>
                    )}

                    {surveyStep < 4 ? (
                      <button
                        key="survey-next-btn"
                        type="button"
                        onClick={handleNextSurveyStep}
                        className="flex-1 h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-sm font-extrabold shadow-lime hover:brightness-95 active:scale-[0.98] transition"
                      >
                        ادامه
                      </button>
                    ) : (
                      <>
                        <button
                          key="survey-skip-btn"
                          type="button"
                          disabled={submittingSurvey}
                          onClick={() => void finalizeSurveySubmit(false)}
                          className="h-11 px-4 rounded-full border border-[#E2E8F0] bg-white text-xs font-bold text-[#475569] hover:text-[#0F172A] transition disabled:opacity-50 dark:border-white/10 dark:bg-[#1A1D24] dark:text-[#CBD5E1]"
                        >
                          رد کردن این مرحله
                        </button>
                        <button
                          key="survey-submit-btn"
                          type="submit"
                          disabled={submittingSurvey}
                          className="flex-1 h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] text-sm font-extrabold shadow-lime hover:brightness-95 active:scale-[0.98] transition disabled:opacity-60 inline-flex items-center justify-center gap-2"
                        >
                          <CheckCircle2 className="w-4 h-4" />
                          <span>
                            {submittingSurvey
                              ? "در حال آماده‌سازی..."
                              : "ثبت و ادامه"}
                          </span>
                        </button>
                      </>
                    )}
                  </div>
                </form>
              )}
            </div>
          </div>

          {/* Desktop Branded Court Illustration & Feature Showcase */}
          <div className="hidden lg:block lg:col-span-6">
            <div className="rounded-[32px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 space-y-5 dark:bg-[#12141A] dark:border-white/[0.08]">
              <div className="relative h-[280px] rounded-[24px] overflow-hidden">
                <img
                  src="/images/hero-court.svg"
                  alt="فضای ورزشی هیلمو"
                  className="w-full h-full object-cover"
                />
                <div
                  aria-hidden="true"
                  className="absolute inset-0 bg-gradient-to-t from-[#090B2A]/90 via-[#090B2A]/25 to-transparent"
                />

                <div className="absolute top-4 start-4">
                  <HealmoLogo variant="small" onDarkBanner />
                </div>

                <div className="absolute bottom-4 start-4 end-4 text-white flex items-end justify-between gap-3">
                  <div>
                    <span className="inline-flex items-center gap-1 rounded-full bg-[#C7F636] text-[#0B0C0E] px-2.5 py-0.5 text-[11px] font-extrabold">
                      پلتفرم جامع ورزش شهری
                    </span>
                    <h2 className="text-xl font-extrabold mt-2 leading-snug">
                      از پیدا کردن هم‌تیمی تا رزرو آنلاین زمین
                    </h2>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 dark:bg-[#181B23] dark:border-white/[0.06]">
                  <span className="w-8 h-8 rounded-xl bg-[#ECFCCB] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                    <Compass className="w-4 h-4" />
                  </span>
                  <h3 className="text-xs font-extrabold text-[#0F172A] dark:text-white mt-2.5">
                    پیشنهادهای هوشمند
                  </h3>
                  <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] mt-1 leading-relaxed">
                    سانس‌ها و دورهمی‌های ورزشی دقیقاً مطابق سطح و محله شما
                  </p>
                </div>

                <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 dark:bg-[#181B23] dark:border-white/[0.06]">
                  <span className="w-8 h-8 rounded-xl bg-[#ECFCCB] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                    <Users className="w-4 h-4" />
                  </span>
                  <h3 className="text-xs font-extrabold text-[#0F172A] dark:text-white mt-2.5">
                    باشگاه‌ها و هم‌تیمی‌ها
                  </h3>
                  <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] mt-1 leading-relaxed">
                    عضویت در حلقه‌های پدل، تنیس، فوتسال و تمرینات گروهی
                  </p>
                </div>

                <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 dark:bg-[#181B23] dark:border-white/[0.06]">
                  <span className="w-8 h-8 rounded-xl bg-[#ECFCCB] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                    <Award className="w-4 h-4" />
                  </span>
                  <h3 className="text-xs font-extrabold text-[#0F172A] dark:text-white mt-2.5">
                    رده‌بندی و نشان‌ها
                  </h3>
                  <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] mt-1 leading-relaxed">
                    ثبت حضور به‌موقع، استمرار هفتگی و ارتقا در جدول فصل
                  </p>
                </div>

                <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 dark:bg-[#181B23] dark:border-white/[0.06]">
                  <span className="w-8 h-8 rounded-xl bg-[#ECFCCB] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                    <Sparkles className="w-4 h-4" />
                  </span>
                  <h3 className="text-xs font-extrabold text-[#0F172A] dark:text-white mt-2.5">
                    تخفیف‌های اختصاصی
                  </h3>
                  <p className="text-[11px] text-[#475569] dark:text-[#9CA3AF] mt-1 leading-relaxed">
                    دریافت کد تخفیف فوری روی مجموعه‌های منتخب شهر شما
                  </p>
                </div>
              </div>
            </div>
          </div>
        </div>
      </main>

      {/* Sandboxed Email Template Preview Modal */}
      {previewModalOpen && emailPreviewHtml && (
        <div
          className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/65 backdrop-blur-sm p-0 md:p-4"
          onClick={() => setPreviewModalOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="پیش‌نمایش ایمیل کد تایید"
        >
          <div
            className="w-full max-w-xl rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] shadow-2xl overflow-hidden dark:bg-[#14161A] dark:border-white/10"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="px-5 py-4 border-b border-[#E2E8F0] dark:border-white/[0.08] flex items-center justify-between gap-2">
              <div className="flex items-center gap-2.5">
                <span className="w-9 h-9 rounded-xl bg-[#ECFCCB] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                  <MailOpen className="w-4 h-4" />
                </span>
                <div>
                  <h3 className="text-sm font-extrabold text-[#0F172A] dark:text-white">
                    پیش‌نمایش ایمیل ارسالی هیلمو
                  </h3>
                  <p className="text-[11px] text-[#64748B] dark:text-[#8A909B]">
                    گیرنده: <bdi dir="ltr">{email}</bdi>
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setPreviewModalOpen(false)}
                aria-label="بستن پیش‌نمایش"
                className="w-8 h-8 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center dark:bg-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="p-4 bg-[#F1F5F9] dark:bg-[#0B0C0E]">
              <iframe
                title="قالب ایمیل کد تایید هیلمو"
                sandbox=""
                srcDoc={emailPreviewHtml}
                className="w-full h-[380px] rounded-2xl border border-[#E2E8F0] bg-white dark:border-white/10"
              />
            </div>

            <div className="px-5 py-3.5 border-t border-[#E2E8F0] dark:border-white/[0.08] flex items-center justify-between gap-3">
              {devOtp ? (
                <button
                  type="button"
                  onClick={() => handleQuickFillOtp(devOtp)}
                  className="flex-1 h-10 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-sm hover:brightness-95 transition"
                >
                  درج خودکار کد ({toPersianDigits(devOtp)}) و تایید
                </button>
              ) : (
                <span className="text-xs text-[#64748B] dark:text-[#8A909B]">
                  کد موجود در ایمیل را در کادر تایید وارد کنید.
                </span>
              )}
              <button
                type="button"
                onClick={() => setPreviewModalOpen(false)}
                className="h-10 px-4 rounded-full border border-[#E2E8F0] text-xs font-bold text-[#475569] hover:bg-[#F8FAFC] dark:border-white/10 dark:text-[#D1D5DB] dark:hover:bg-white/5"
              >
                بستن
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
