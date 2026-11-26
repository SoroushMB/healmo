"use client";

import React, { useCallback, useEffect, useState } from "react";
import {
  Award,
  CalendarX,
  Check,
  Clock,
  Flame,
  Hourglass,
  Lock,
  LogOut,
  MapPin,
  Share2,
  ShieldCheck,
  SlidersHorizontal,
  Sparkles,
  Sun,
  Trophy,
  Users,
  X,
} from "lucide-react";
import { useHealmo } from "@/components/HealmoProvider";
import { ThemeToggle } from "@/components/ThemeToggle";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveBadgeImage, resolveImageUrl } from "@/lib/assets";
import { CITY_OPTIONS, toPersianDigits } from "@/lib/persian";
import type { Badge, ProfileResponse } from "@/lib/types";

function BadgeFallbackIcon({ iconName }: { iconName: string }) {
  const cls = "w-7 h-7";
  switch (iconName) {
    case "flame":
      return <Flame className={`${cls} text-orange-500 dark:text-orange-400`} />;
    case "sun":
      return <Sun className={`${cls} text-amber-500 dark:text-amber-300`} />;
    case "shield-check":
      return (
        <ShieldCheck className={`${cls} text-purple-600 dark:text-purple-300`} />
      );
    case "trophy":
      return <Trophy className={`${cls} text-[#4D7C0F] dark:text-[#C7F636]`} />;
    case "users":
      return <Users className={`${cls} text-sky-600 dark:text-sky-400`} />;
    default:
      return <Sparkles className={`${cls} text-pink-500 dark:text-pink-400`} />;
  }
}

export default function ProfilePage() {
  const {
    user: globalUser,
    setUser: setGlobalUser,
    survey: globalSurvey,
    setActiveCity,
    openResurvey,
    logout,
    showToast,
  } = useHealmo();

  const [profile, setProfile] = useState<ProfileResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);

  const [editOpen, setEditOpen] = useState<boolean>(false);
  const [editName, setEditName] = useState<string>("");
  const [editCity, setEditCity] = useState<string>("");
  const [editBio, setEditBio] = useState<string>("");
  const [saving, setSaving] = useState<boolean>(false);
  const [editError, setEditError] = useState<string | null>(null);

  const [badgesModalOpen, setBadgesModalOpen] = useState<boolean>(false);
  const [allBadges, setAllBadges] = useState<Badge[]>([]);
  const [badgesSummary, setBadgesSummary] = useState<{
    earned: number;
    total: number;
  }>({ earned: 0, total: 0 });
  const [loadingBadges, setLoadingBadges] = useState<boolean>(false);

  const loadProfile = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await healmoApi.getProfile();
      setProfile(data);
      setGlobalUser(data.user);
    } catch {
      // Handled via healmoApi fallback
    } finally {
      setLoading(false);
    }
  }, [setGlobalUser]);

  useEffect(() => {
    void loadProfile();
  }, [loadProfile]);

  const openEditModal = () => {
    if (!profile) return;
    setEditName(profile.user.full_name);
    setEditCity(profile.user.city);
    setEditBio(profile.user.bio);
    setEditError(null);
    setEditOpen(true);
  };

  const handleSaveProfile = async (e: React.FormEvent) => {
    e.preventDefault();
    setEditError(null);

    if (!editName.trim()) {
      setEditError("نام کامل نمی‌تواند خالی باشد.");
      return;
    }
    if (!editCity.trim()) {
      setEditError("انتخاب شهر الزامی است.");
      return;
    }

    setSaving(true);
    try {
      const { data } = await healmoApi.updateProfile({
        full_name: editName.trim(),
        city: editCity.trim(),
        bio: editBio.trim(),
      });

      setProfile((prev) => (prev ? { ...prev, user: data.user } : prev));
      setGlobalUser(data.user);
      setActiveCity(data.user.city);
      setEditOpen(false);
      showToast(data.message || "پروفایل با موفقیت به‌روزرسانی شد.", "success");
    } catch (err) {
      if (err instanceof ApiError) {
        setEditError(err.message);
      } else {
        setEditError("ذخیره تغییرات با خطا مواجه شد.");
      }
    } finally {
      setSaving(false);
    }
  };

  const handleShareStats = async () => {
    if (!profile) return;
    const summaryText = `آمار فصل من در هیلمو (${profile.user.full_name}، ${profile.user.city}):
• بازی‌های انجام‌شده: ${toPersianDigits(profile.stats.matches_played)}
• زمان حضور در زمین: ${toPersianDigits(profile.stats.hours_on_court)} ساعت
• حضور به‌موقع: ${toPersianDigits(profile.stats.on_time_rate)}٪
• نرخ عدم حضور: ${toPersianDigits(profile.stats.no_show_rate)}٪`;

    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        await navigator.clipboard.writeText(summaryText);
      } else {
        const ta = document.createElement("textarea");
        ta.value = summaryText;
        ta.style.position = "fixed";
        ta.style.opacity = "0";
        document.body.appendChild(ta);
        ta.select();
        document.execCommand("copy");
        document.body.removeChild(ta);
      }
      showToast("خلاصه آمار ورزشی شما کپی شد!", "success");
    } catch {
      showToast("آمار ورزشی شما آماده اشتراک‌گذاری است.", "info");
    }
  };

  const openBadgesModal = async () => {
    setBadgesModalOpen(true);
    setLoadingBadges(true);
    try {
      const { data } = await healmoApi.getBadges();
      setAllBadges(data.badges);
      setBadgesSummary({ earned: data.earned_count, total: data.total });
    } catch {
      if (profile) {
        setAllBadges(profile.badges);
        setBadgesSummary({
          earned: profile.badges.filter((b) => b.earned).length,
          total: profile.badges.length,
        });
      }
    } finally {
      setLoadingBadges(false);
    }
  };

  const user = profile?.user || globalUser;
  const stats = profile?.stats;
  const activeSurvey = profile?.survey || globalSurvey;
  const topBadges = (profile?.badges || []).slice(0, 3);
  const surveySports =
    activeSurvey?.favorite_sports?.length
      ? activeSurvey.favorite_sports
      : activeSurvey?.preferred_sports?.length
      ? activeSurvey.preferred_sports
      : user?.preferred_sports || [];

  return (
    <div className="flex-1 flex flex-col bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent pb-28 lg:pb-12">
      {/* MOBILE PROFILE HERO (< lg) — Preserves Right Screen in Layout.png */}
      <div className="lg:hidden">
        <div className="relative h-[168px] w-full overflow-hidden shrink-0">
          <img
            src={resolveImageUrl(user?.banner_url, "banner")}
            alt="پس‌زمینه پروفایل هیلمو"
            className="w-full h-full object-cover object-center"
          />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-gradient-to-b from-[#090B2A]/45 via-transparent to-[#F6F8FB] dark:to-[#0B0C0E]"
          />
          <div className="absolute top-3.5 end-3.5">
            <ThemeToggle variant="pill" />
          </div>
        </div>

        <div className="relative z-10 -mt-14 flex justify-center">
          <div className="w-[100px] h-[100px] rounded-full overflow-hidden ring-[5px] ring-[#F6F8FB] dark:ring-[#0B0C0E] bg-slate-200 dark:bg-[#1E2450] shadow-xl">
            <img
              src={resolveImageUrl(user?.avatar_url, "avatar")}
              alt={user?.full_name || "پروفایل کاربر"}
              className="w-full h-full object-cover"
            />
          </div>
        </div>

        <div className="px-5 pt-3 text-center">
          {loading ? (
            <div className="space-y-2 max-w-[240px] mx-auto">
              <div className="h-6 rounded-full bg-white dark:bg-[#181B22] animate-pulse" />
              <div className="h-4 rounded-full bg-white dark:bg-[#181B22] w-2/3 mx-auto animate-pulse" />
            </div>
          ) : (
            <>
              <h1 className="text-xl font-extrabold text-[#0F172A] dark:text-white">
                {user?.full_name || "کاربر هیلمو"}
              </h1>
              {user?.email && (
                <p className="text-xs text-[#64748B] dark:text-[#8A909B] mt-0.5">
                  <bdi dir="ltr">{user.email}</bdi>
                </p>
              )}
              <p className="inline-flex items-center justify-center gap-1.5 text-xs text-[#475569] dark:text-[#9CA3AF] mt-1">
                <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#8A909B]" />
                <span>{user?.city || "تهران، سعادت‌آباد"}</span>
              </p>
              <p className="text-xs text-[#475569] dark:text-[#9CA3AF] leading-relaxed mt-2 max-w-[330px] mx-auto">
                {user?.bio}
              </p>
            </>
          )}

          <div className="flex items-center justify-center gap-2.5 mt-4 px-2">
            <button
              type="button"
              onClick={openEditModal}
              className="flex-1 max-w-[162px] h-10 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-lime hover:brightness-95 active:scale-95 transition"
            >
              ویرایش پروفایل
            </button>
            <button
              type="button"
              onClick={handleShareStats}
              className="flex-1 max-w-[162px] h-10 rounded-full bg-white border border-[#E2E8F0] text-[#0F172A] text-xs font-bold inline-flex items-center justify-center gap-1.5 hover:bg-slate-50 active:scale-95 transition dark:bg-[#16181E] dark:border-white/[0.08] dark:text-white dark:hover:bg-[#1E222B]"
            >
              <Share2 className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
              <span>اشتراک‌گذاری آمار</span>
            </button>
          </div>
        </div>
      </div>

      {/* Main Content Container */}
      <div className="w-full max-w-6xl mx-auto px-4 lg:px-8 pt-6 lg:pt-7 space-y-6">
        {/* DESKTOP WIDE SKYLINE BANNER & HORIZONTAL SUMMARY BAR (lg:) */}
        <section className="hidden lg:block rounded-[28px] overflow-hidden bg-white border border-[#E2E8F0] shadow-cardLight dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none">
          <div className="relative h-[184px] w-full overflow-hidden">
            <img
              src={resolveImageUrl(user?.banner_url, "banner")}
              alt="پس‌زمینه پروفایل هیلمو"
              className="w-full h-full object-cover object-center"
            />
            <div
              aria-hidden="true"
              className="absolute inset-0 bg-gradient-to-t from-slate-900/60 via-transparent to-black/25 dark:from-[#14161A]/85"
            />
            <div className="absolute top-4 end-4">
              <ThemeToggle variant="pill" />
            </div>
          </div>

          <div className="px-6 pb-6 flex items-end justify-between gap-6">
            <div className="flex items-end gap-5 min-w-0">
              <div className="relative z-10 -mt-14 w-28 h-28 rounded-full overflow-hidden ring-[5px] ring-white dark:ring-[#14161A] bg-slate-200 dark:bg-[#1E2450] shadow-xl shrink-0">
                <img
                  src={resolveImageUrl(user?.avatar_url, "avatar")}
                  alt={user?.full_name || "پروفایل کاربر"}
                  className="w-full h-full object-cover"
                />
              </div>

              <div className="pt-3 min-w-0">
                <div className="flex items-center gap-2.5 flex-wrap">
                  <h1 className="text-2xl font-extrabold text-[#0F172A] dark:text-white">
                    {user?.full_name || "کاربر هیلمو"}
                  </h1>
                  {user?.email && (
                    <span className="rounded-full bg-[#F1F5F9] border border-[#E2E8F0] px-2.5 py-0.5 text-[11px] font-semibold text-[#475569] dark:bg-white/[0.06] dark:border-white/10 dark:text-[#D1D5DB]">
                      <bdi dir="ltr">{user.email}</bdi>
                    </span>
                  )}
                </div>
                <p className="inline-flex items-center gap-1.5 text-xs text-[#64748B] dark:text-[#9CA3AF] mt-1">
                  <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                  <span>{user?.city || "تهران، سعادت‌آباد"}</span>
                </p>
                {user?.bio && (
                  <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1.5 max-w-2xl">
                    {user.bio}
                  </p>
                )}
              </div>
            </div>

            <div className="flex items-center gap-2.5 shrink-0">
              <button
                type="button"
                onClick={openEditModal}
                className="h-10 px-5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-lime hover:brightness-95 active:scale-95 transition"
              >
                ویرایش پروفایل
              </button>
              <button
                type="button"
                onClick={handleShareStats}
                className="h-10 px-4 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-[#0F172A] text-xs font-bold inline-flex items-center gap-1.5 hover:bg-slate-100 active:scale-95 transition dark:bg-[#1B1F2A] dark:border-white/[0.08] dark:text-white dark:hover:bg-[#232836]"
              >
                <Share2 className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                <span>اشتراک‌گذاری آمار</span>
              </button>
            </div>
          </div>
        </section>

        {/* «خلاصه فصل» — 4-Column on Desktop (lg:), 2x2 on Mobile */}
        <section>
          <h2 className="text-[15px] lg:text-base font-extrabold text-[#0F172A] dark:text-white mb-3">
            خلاصه فصل
          </h2>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-3 lg:gap-4">
            <div className="rounded-2xl bg-white border border-[#E2E8F0] shadow-cardLight p-4 text-start dark:bg-[#13151A] dark:border-white/[0.07] dark:shadow-none">
              <span className="w-9 h-9 rounded-xl bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/[0.12] dark:text-[#C7F636] flex items-center justify-center">
                <Trophy className="w-[18px] h-[18px]" />
              </span>
              <div className="text-xl font-extrabold text-[#0F172A] dark:text-white mt-3">
                {toPersianDigits(stats?.matches_played ?? 18)}
              </div>
              <div className="text-xs text-[#64748B] dark:text-[#8A909B] mt-0.5">
                بازی‌های انجام‌شده
              </div>
            </div>

            <div className="rounded-2xl bg-white border border-[#E2E8F0] shadow-cardLight p-4 text-start dark:bg-[#13151A] dark:border-white/[0.07] dark:shadow-none">
              <span className="w-9 h-9 rounded-xl bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/[0.12] dark:text-[#C7F636] flex items-center justify-center">
                <Hourglass className="w-[18px] h-[18px]" />
              </span>
              <div className="text-xl font-extrabold text-[#0F172A] dark:text-white mt-3">
                {toPersianDigits(stats?.hours_on_court ?? 27)} ساعت
              </div>
              <div className="text-xs text-[#64748B] dark:text-[#8A909B] mt-0.5">
                زمان حضور در زمین
              </div>
            </div>

            <div className="rounded-2xl bg-white border border-[#E2E8F0] shadow-cardLight p-4 text-start dark:bg-[#13151A] dark:border-white/[0.07] dark:shadow-none">
              <span className="w-9 h-9 rounded-xl bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/[0.12] dark:text-[#C7F636] flex items-center justify-center">
                <Clock className="w-[18px] h-[18px]" />
              </span>
              <div className="text-xl font-extrabold text-[#0F172A] dark:text-white mt-3">
                {toPersianDigits(stats?.on_time_rate ?? 92)}٪
              </div>
              <div className="text-xs text-[#64748B] dark:text-[#8A909B] mt-0.5">
                حضور به‌موقع
              </div>
            </div>

            <div className="rounded-2xl bg-white border border-[#E2E8F0] shadow-cardLight p-4 text-start dark:bg-[#13151A] dark:border-white/[0.07] dark:shadow-none">
              <span className="w-9 h-9 rounded-xl bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/[0.12] dark:text-[#C7F636] flex items-center justify-center">
                <CalendarX className="w-[18px] h-[18px]" />
              </span>
              <div className="text-xl font-extrabold text-[#0F172A] dark:text-white mt-3">
                {toPersianDigits(stats?.no_show_rate ?? 1)}٪
              </div>
              <div className="text-xs text-[#64748B] dark:text-[#8A909B] mt-0.5">
                نرخ عدم حضور
              </div>
            </div>
          </div>
        </section>

        {/* Lower Split: Badges Showcase + Survey Preferences & Account Settings */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
          {/* «نشان‌ها» Showcase */}
          <section className="lg:col-span-7">
            <div className="flex items-center justify-between mb-3">
              <h2 className="text-[15px] lg:text-base font-extrabold text-[#0F172A] dark:text-white">
                نشان‌ها
              </h2>
              <button
                type="button"
                onClick={openBadgesModal}
                className="text-xs font-extrabold text-[#3F6212] hover:underline dark:text-[#C7F636]"
              >
                مشاهده همه
              </button>
            </div>

            <div className="grid grid-cols-3 gap-3">
              {topBadges.map((badge) => {
                const artSrc = resolveBadgeImage(badge.slug);
                return (
                  <button
                    key={badge.id}
                    type="button"
                    onClick={openBadgesModal}
                    className="rounded-2xl bg-white border border-[#E2E8F0] shadow-cardLight py-4 px-2 flex flex-col items-center text-center hover:border-[#84CC16] transition dark:bg-[#13151A] dark:border-white/[0.07] dark:shadow-none dark:hover:border-[#C7F636]/35"
                  >
                    <div className="w-14 h-14 flex items-center justify-center">
                      {artSrc ? (
                        <img
                          src={artSrc}
                          alt={badge.title}
                          className="w-full h-full object-contain"
                        />
                      ) : (
                        <BadgeFallbackIcon iconName={badge.icon_name} />
                      )}
                    </div>
                    <span className="mt-2 text-[11.5px] font-bold text-[#0F172A] dark:text-white line-clamp-1">
                      {toPersianDigits(badge.title)}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>

          {/* Survey Preferences & Account Card */}
          <section className="lg:col-span-5">
            <h2 className="text-[15px] lg:text-base font-extrabold text-[#0F172A] dark:text-white mb-3">
              تنظیمات و اولویت‌های پیشنهاد
            </h2>

            <div className="rounded-[24px] bg-white border border-[#E2E8F0] shadow-cardLight p-4 space-y-4 dark:bg-[#13151A] dark:border-white/[0.07] dark:shadow-none">
              <div className="space-y-2.5">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-bold text-[#475569] dark:text-[#9CA3AF]">
                    ورزش‌های انتخابی
                  </span>
                  <span className="text-xs font-extrabold text-[#3F6212] dark:text-[#C7F636]">
                    {surveySports.length > 0
                      ? surveySports.join("، ")
                      : "ثبت نشده"}
                  </span>
                </div>

                {(activeSurvey?.goal || user?.goal) && (
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold text-[#475569] dark:text-[#9CA3AF]">
                      هدف ورزشی
                    </span>
                    <span className="text-xs font-semibold text-[#0F172A] dark:text-white">
                      {activeSurvey?.goal || user?.goal}
                    </span>
                  </div>
                )}

                {(activeSurvey?.preferred_time || user?.preferred_time) && (
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-bold text-[#475569] dark:text-[#9CA3AF]">
                      زمان ترجیحی
                    </span>
                    <span className="text-xs font-semibold text-[#0F172A] dark:text-white">
                      {activeSurvey?.preferred_time || user?.preferred_time} •{" "}
                      {activeSurvey?.skill_level ||
                        activeSurvey?.level_label ||
                        user?.level_label ||
                        "متوسط"}
                    </span>
                  </div>
                )}
              </div>

              <button
                type="button"
                onClick={openResurvey}
                className="w-full h-10 rounded-2xl bg-[#ECFCCB] border border-[#BEF264] text-xs font-extrabold text-[#365314] hover:bg-[#D9F99D] transition inline-flex items-center justify-center gap-1.5 dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636] dark:hover:bg-[#C7F636]/25"
              >
                <SlidersHorizontal className="w-3.5 h-3.5" />
                <span>تنظیم مجدد نظرسنجی پیشنهادها</span>
              </button>

              <div className="pt-2 border-t border-[#E2E8F0] dark:border-white/[0.06] space-y-2.5">
                <div className="flex items-center justify-between gap-3">
                  <span className="text-xs font-bold text-[#334155] dark:text-[#D1D5DB]">
                    حالت نمایش (روشن / تیره)
                  </span>
                  <div className="w-36">
                    <ThemeToggle variant="segmented" />
                  </div>
                </div>

                <button
                  type="button"
                  onClick={() => void logout()}
                  className="w-full h-10 rounded-2xl border border-rose-200 bg-rose-50 text-xs font-extrabold text-rose-700 hover:bg-rose-100 transition inline-flex items-center justify-center gap-1.5 dark:border-rose-500/30 dark:bg-rose-500/10 dark:text-rose-300 dark:hover:bg-rose-500/20"
                >
                  <LogOut className="w-3.5 h-3.5" />
                  <span>خروج از حساب</span>
                </button>
              </div>
            </div>
          </section>
        </div>
      </div>

      {/* Edit Profile Modal */}
      {editOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/65 backdrop-blur-sm md:p-4"
          onClick={() => setEditOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="ویرایش پروفایل"
        >
          <div
            className="w-full max-w-[480px] rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] p-5 pb-8 md:pb-6 shadow-2xl dark:bg-[#13151A] dark:border-white/10"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="w-10 h-1 rounded-full bg-slate-200 dark:bg-white/15 mx-auto mb-4 md:hidden" />
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-base font-bold text-[#0F172A] dark:text-white">
                ویرایش پروفایل
              </h2>
              <button
                type="button"
                onClick={() => setEditOpen(false)}
                aria-label="بستن"
                className="w-8 h-8 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center dark:bg-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleSaveProfile} className="space-y-3.5">
              {editError && (
                <div className="rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-200">
                  {editError}
                </div>
              )}

              <div>
                <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                  نام و نام خانوادگی
                </label>
                <input
                  type="text"
                  value={editName}
                  onChange={(e) => setEditName(e.target.value)}
                  className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-sm text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                  شهر و محله
                </label>
                <select
                  value={editCity}
                  onChange={(e) => setEditCity(e.target.value)}
                  className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-sm text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
                >
                  {CITY_OPTIONS.map((c) => (
                    <option key={c} value={c}>
                      {c}
                    </option>
                  ))}
                  {!CITY_OPTIONS.includes(editCity) && editCity && (
                    <option value={editCity}>{editCity}</option>
                  )}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                  معرفی کوتاه
                </label>
                <textarea
                  rows={3}
                  value={editBio}
                  onChange={(e) => setEditBio(e.target.value)}
                  className="w-full rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 text-xs text-[#0F172A] leading-relaxed focus:outline-none focus:border-[#65A30D] resize-none dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
                />
              </div>

              <button
                type="submit"
                disabled={saving}
                className="w-full h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] font-extrabold text-sm shadow-lime hover:brightness-95 disabled:opacity-60 transition"
              >
                {saving ? "در حال ذخیره..." : "ذخیره تغییرات"}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Full Badges Modal */}
      {badgesModalOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/65 backdrop-blur-sm md:p-4"
          onClick={() => setBadgesModalOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="همه نشان‌ها"
        >
          <div
            className="w-full max-w-[520px] max-h-[85dvh] overflow-y-auto rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] p-5 pb-8 md:pb-6 shadow-2xl dark:bg-[#13151A] dark:border-white/10"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="w-10 h-1 rounded-full bg-slate-200 dark:bg-white/15 mx-auto mb-4 md:hidden" />
            <div className="flex items-center justify-between mb-4">
              <div className="flex items-center gap-2">
                <span className="w-8 h-8 rounded-full bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/15 dark:text-[#C7F636] flex items-center justify-center">
                  <Award className="w-4 h-4" />
                </span>
                <div>
                  <h2 className="text-base font-bold text-[#0F172A] dark:text-white">
                    نشان‌های هیلمو
                  </h2>
                  <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
                    {toPersianDigits(badgesSummary.earned)} از{" "}
                    {toPersianDigits(badgesSummary.total)} نشان کسب شده
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setBadgesModalOpen(false)}
                aria-label="بستن"
                className="w-8 h-8 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center dark:bg-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            {loadingBadges ? (
              <div className="space-y-3">
                {[1, 2, 3].map((s) => (
                  <div
                    key={s}
                    className="h-20 rounded-2xl bg-[#F1F5F9] dark:bg-[#1A1D24] animate-pulse"
                  />
                ))}
              </div>
            ) : (
              <div className="space-y-2.5">
                {allBadges.map((badge) => {
                  const artSrc = resolveBadgeImage(badge.slug);
                  return (
                    <div
                      key={badge.id}
                      className={`rounded-2xl p-3.5 border flex items-center gap-3 ${
                        badge.earned
                          ? "bg-[#F8FAFC] border-[#BEF264] dark:bg-[#181B22] dark:border-[#C7F636]/30"
                          : "bg-slate-50 border-[#E2E8F0] opacity-70 dark:bg-[#121419] dark:border-white/[0.05] dark:opacity-65"
                      }`}
                    >
                      <div className="w-12 h-12 rounded-2xl bg-white border border-[#E2E8F0] p-1.5 flex items-center justify-center shrink-0 dark:bg-[#0B0C0E]/60 dark:border-transparent">
                        {artSrc ? (
                          <img
                            src={artSrc}
                            alt={badge.title}
                            className={`w-full h-full object-contain ${
                              badge.earned ? "" : "grayscale"
                            }`}
                          />
                        ) : (
                          <BadgeFallbackIcon iconName={badge.icon_name} />
                        )}
                      </div>

                      <div className="flex-1 min-w-0">
                        <div className="flex items-center justify-between gap-2">
                          <h3 className="text-sm font-bold text-[#0F172A] dark:text-white">
                            {toPersianDigits(badge.title)}
                          </h3>
                          {badge.earned ? (
                            <span className="inline-flex items-center gap-1 rounded-full bg-[#ECFCCB] text-[#3F6212] px-2 py-0.5 text-[10px] font-bold shrink-0 dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                              <Check className="w-3 h-3" />
                              کسب‌شده
                            </span>
                          ) : (
                            <span className="inline-flex items-center gap-1 rounded-full bg-slate-200/70 text-[#475569] px-2 py-0.5 text-[10px] shrink-0 dark:bg-white/[0.06] dark:text-[#9CA3AF]">
                              <Lock className="w-3 h-3" />
                              قفل
                            </span>
                          )}
                        </div>
                        <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1 leading-relaxed">
                          {toPersianDigits(badge.description)}
                        </p>
                        <p className="text-[10.5px] text-[#64748B] dark:text-[#6B7280] mt-1">
                          {badge.earned && badge.earned_at
                            ? `تاریخ دریافت: ${toPersianDigits(badge.earned_at)}`
                            : `شرط دریافت: ${toPersianDigits(badge.requirement)}`}
                        </p>
                      </div>
                    </div>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
