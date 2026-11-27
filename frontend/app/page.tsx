"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  Activity as ActivityIcon,
  ChevronDown,
  ChevronLeft,
  Copy,
  Droplets,
  Footprints,
  MapPin,
  Moon,
  Radio,
  Route,
  Search,
  ShoppingBag,
  SlidersHorizontal,
  Sparkles,
  Stethoscope,
  Tag,
  Timer,
} from "lucide-react";
import { ActivityCard } from "@/components/ActivityCard";
import { useHealmo } from "@/components/HealmoProvider";
import { HealmoLogo } from "@/components/HealmoLogo";
import { SportIcon } from "@/components/SportIcon";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import { formatPersianDecimal, formatPersianNumber, formatToman, toPersianDigits } from "@/lib/persian";
import type { Activity, CustomizedOffer, HomeResponse, PerformanceDashboardResponse } from "@/lib/types";

interface CategoryTile {
  id: string;
  label: string;
  iconSrc: string;
  href?: string;
  action?: "host";
}

const QUICK_CATEGORIES: CategoryTile[] = [
  {
    id: "activities",
    label: "فعالیت‌ها",
    iconSrc: "/images/cat-activities.svg",
    href: "/explore?tab=activities",
  },
  {
    id: "host",
    label: "میزبانی",
    iconSrc: "/images/cat-host.svg",
    action: "host",
  },
  {
    id: "venues",
    label: "مجموعه‌ها",
    iconSrc: "/images/cat-venues.svg",
    href: "/explore?tab=venues",
  },
  {
    id: "standings",
    label: "رده‌بندی",
    iconSrc: "/images/cat-standings.svg",
    href: "/standings",
  },
  {
    id: "clubs",
    label: "باشگاه‌ها",
    iconSrc: "/images/cat-clubs.svg",
    href: "/clubs",
  },
];

function OfferCard({
  offer,
  onCopyPromo,
}: {
  offer: CustomizedOffer;
  onCopyPromo: (code: string) => void;
}) {
  const matchValue = offer.match_percent || offer.match_score || 92;
  const imgSrc = resolveImageUrl(offer.image_url, "activity", offer.sport);
  const priceDisplay =
    offer.discounted_price_label ||
    offer.price_label ||
    formatToman(offer.discounted_price_toman);

  return (
    <article className="w-[84%] min-w-[280px] max-w-[330px] md:w-full md:min-w-0 md:max-w-none shrink-0 snap-start rounded-[22px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden flex flex-col justify-between transition hover:border-[#84CC16] dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none dark:hover:border-[#C7F636]/45">
      <div>
        {/* Artwork Header */}
        <div className="relative h-[126px] w-full overflow-hidden bg-slate-100 dark:bg-[#181B22]">
          <img
            src={imgSrc}
            alt={offer.title}
            className="w-full h-full object-cover"
          />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-gradient-to-t from-slate-900/80 via-slate-900/25 to-black/25 dark:from-[#14161A]/85"
          />

          <div className="absolute top-2.5 start-2.5 flex items-center gap-1.5">
            <span className="rounded-full bg-[#C7F636] text-[#0B0C0E] px-2.5 py-0.5 text-[10.5px] font-extrabold shadow-sm">
              {toPersianDigits(matchValue)}٪ تطابق
            </span>
            {offer.discount_percent > 0 && (
              <span className="rounded-full bg-white text-[#0B0C0E] px-2 py-0.5 text-[10.5px] font-extrabold shadow-sm">
                {toPersianDigits(offer.discount_percent)}٪ تخفیف
              </span>
            )}
          </div>

          <div className="absolute bottom-2.5 start-3 end-3 flex items-center justify-between gap-2 text-white">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#0B0C0E]/75 backdrop-blur-md border border-white/15 px-2.5 py-0.5 text-[10.5px] font-semibold">
              <SportIcon sport={offer.sport} className="w-3.5 h-3.5" />
              {offer.sport}
            </span>
            {(offer.badge_label || offer.badge) && (
              <span className="text-[10px] font-bold text-[#C7F636] truncate">
                {offer.badge_label || offer.badge}
              </span>
            )}
          </div>
        </div>

        {/* Body */}
        <div className="p-3.5 space-y-2">
          <div>
            <h3 className="text-[14px] font-extrabold text-[#0F172A] dark:text-white line-clamp-1">
              {offer.title}
            </h3>
            {(offer.venue_name || offer.target_name || offer.subtitle) && (
              <p className="text-[11px] font-semibold text-[#4D7C0F] dark:text-[#C7F636] mt-0.5 line-clamp-1">
                {offer.venue_name || offer.target_name || offer.subtitle}
              </p>
            )}
          </div>

          <p className="text-xs text-[#475569] dark:text-[#9CA3AF] leading-relaxed line-clamp-2">
            {toPersianDigits(offer.description)}
          </p>

          {/* Promo Code Row */}
          {offer.promo_code && (
            <div className="flex items-center justify-between gap-2 rounded-xl bg-[#F8FAFC] border border-dashed border-[#84CC16] px-2.5 py-1.5 dark:bg-[#1A1D24] dark:border-[#C7F636]/40">
              <span className="inline-flex items-center gap-1 text-[10.5px] font-semibold text-[#475569] dark:text-[#9CA3AF]">
                <Tag className="w-3 h-3 text-[#4D7C0F] dark:text-[#C7F636]" />
                <span>کد تخفیف:</span>
                <bdi
                  dir="ltr"
                  className="font-extrabold text-[#0F172A] dark:text-white"
                >
                  {offer.promo_code}
                </bdi>
              </span>
              <button
                type="button"
                onClick={() => onCopyPromo(offer.promo_code)}
                aria-label={`کپی کد ${offer.promo_code}`}
                className="inline-flex items-center gap-1 rounded-lg bg-[#ECFCCB] px-2 py-0.5 text-[10px] font-extrabold text-[#3F6212] hover:bg-[#D9F99D] transition dark:bg-[#C7F636]/15 dark:text-[#C7F636]"
              >
                <Copy className="w-3 h-3" />
                <span>کپی</span>
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Price & Action Footer */}
      <div className="px-3.5 pb-3.5 pt-2 border-t border-[#E2E8F0] dark:border-white/[0.06] flex items-center justify-between gap-2">
        <div className="min-w-0">
          {offer.original_price_toman > offer.discounted_price_toman && (
            <span className="text-[10px] text-[#94A3B8] line-through block">
              {formatToman(offer.original_price_toman)}
            </span>
          )}
          <span className="text-xs font-extrabold text-[#3F6212] dark:text-[#C7F636] truncate block">
            {toPersianDigits(priceDisplay)}
          </span>
        </div>

        <Link
          href={`/explore?tab=${
            offer.target_type === "activity" ? "activities" : "venues"
          }&sport=${encodeURIComponent(offer.sport)}`}
          className="shrink-0 h-8 px-3.5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold inline-flex items-center justify-center hover:brightness-95 active:scale-95 transition"
        >
          رزرو و بررسی
        </Link>
      </div>
    </article>
  );
}

export default function HomePage() {
  const router = useRouter();
  const {
    user,
    setUser,
    survey,
    offers,
    offersLoading,
    refreshOffers,
    openResurvey,
    activeCity,
    setUnreadCount,
    openCityPicker,
    openHostModal,
    lastHostedActivity,
    showToast,
  } = useHealmo();

  const [homeData, setHomeData] = useState<HomeResponse | null>(null);
  const [perfData, setPerfData] = useState<PerformanceDashboardResponse | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [searchTerm, setSearchTerm] = useState<string>("");
  const [joiningId, setJoiningId] = useState<number | null>(null);

  const loadHome = useCallback(async () => {
    setLoading(true);
    try {
      const cityParam =
        activeCity && activeCity !== "همه شهرها" ? activeCity : undefined;
      const [{ data }, perfRes] = await Promise.all([
        healmoApi.getHome(cityParam),
        healmoApi.getPerformanceDashboard("7d").catch(() => null),
      ]);
      setHomeData(data);
      if (perfRes?.data) {
        setPerfData(perfRes.data);
      }
      setUser(data.user);
      setUnreadCount(data.unread_count);
    } catch {
      // Handled gracefully by healmoApi fallback
    } finally {
      setLoading(false);
    }
  }, [activeCity, setUnreadCount, setUser]);

  useEffect(() => {
    void loadHome();
    if (offers.length === 0) {
      void refreshOffers();
    }
  }, [loadHome, lastHostedActivity, offers.length, refreshOffers]);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const q = searchTerm.trim();
    const params = new URLSearchParams();
    params.set("tab", "activities");
    if (q) params.set("q", q);
    router.push(`/explore?${params.toString()}`);
  };

  const handleToggleJoin = async (activity: Activity) => {
    setJoiningId(activity.id);
    try {
      const { data } = await healmoApi.toggleJoinActivity(activity.id);
      setHomeData((prev) => {
        if (!prev) return prev;
        return {
          ...prev,
          featured_activities: prev.featured_activities.map((item) =>
            item.id === activity.id ? data.activity : item
          ),
        };
      });
      setUnreadCount((c) => c + 1);
      showToast(data.message, data.joined ? "success" : "info");
    } catch (err) {
      if (err instanceof ApiError) {
        showToast(err.message, "error");
      } else {
        showToast("خطا در تغییر وضعیت عضویت.", "error");
      }
    } finally {
      setJoiningId(null);
    }
  };

  const handleCopyPromo = async (code: string) => {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(code);
      }
      showToast(`کد تخفیف ${code} کپی شد.`, "success");
    } catch {
      showToast(`کد تخفیف: ${code}`, "info");
    }
  };

  const displayName =
    homeData?.user.full_name || user?.full_name || "کاربر هیلمو";
  const featuredActivities = homeData?.featured_activities || [];
  const quickStats = homeData?.quick_stats;
  const activeOffers =
    offers.length > 0 ? offers : homeData?.offers || [];
  const preferredSports =
    survey?.favorite_sports?.length
      ? survey.favorite_sports
      : survey?.preferred_sports?.length
      ? survey.preferred_sports
      : user?.preferred_sports || [];

  return (
    <div className="flex-1 flex flex-col bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent">
      {/* MOBILE HERO (< lg) — Preserves Layout.png Left Screen */}
      <header className="lg:hidden relative h-[260px] w-full overflow-hidden shrink-0">
        <img
          src="/images/hero-court.svg"
          alt="زمین ورزشی شبانه هیلمو"
          className="w-full h-full object-cover object-center"
        />
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-b from-[#090B2A]/85 via-[#0B0C0E]/20 to-[#0B0C0E]/50"
        />

        {/* Hero Top Row: Official Logo + Greeting (Start) & Location Pill (End) */}
        <div className="absolute inset-x-0 top-0 pt-4 px-4 flex items-start justify-between gap-2">
          <div className="space-y-1 min-w-0">
            <HealmoLogo variant="full" onDarkBanner className="mb-1" />
            <p className="text-xs font-normal text-white/90 leading-snug pt-0.5">
              صبح بخیر،
            </p>
            <h1 className="text-xl font-extrabold text-white leading-snug truncate">
              {displayName}
            </h1>
          </div>

          <button
            type="button"
            onClick={openCityPicker}
            className="mt-1 shrink-0 inline-flex items-center gap-1.5 rounded-full bg-[#101216]/75 backdrop-blur-md border border-white/15 px-3 py-1.5 text-xs font-medium text-white hover:bg-[#101216]/90 transition active:scale-95"
          >
            <MapPin className="w-3.5 h-3.5 text-[#C7F636] shrink-0" />
            <span className="max-w-[132px] truncate">{activeCity}</span>
            <ChevronDown className="w-3.5 h-3.5 text-white/70 shrink-0" />
          </button>
        </div>
      </header>

      {/* Main Content Container (Overlapping Sheet on Mobile, Wide Desktop Grid on lg:) */}
      <div className="relative z-10 -mt-7 lg:mt-0 rounded-t-[28px] lg:rounded-none bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent px-4 lg:px-8 pt-5 lg:pt-7 pb-28 lg:pb-12 flex-1 w-full max-w-6xl mx-auto space-y-6 lg:space-y-8">
        {/* DESKTOP SPLIT HERO (lg:) */}
        <section className="hidden lg:grid lg:grid-cols-12 lg:gap-6 lg:items-stretch">
          <div className="lg:col-span-7 rounded-[28px] bg-white border border-[#E2E8F0] shadow-cardLight p-6 flex flex-col justify-between gap-5 dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none">
            <div className="flex items-start justify-between gap-4">
              <div>
                <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>همراه ورزشی هوشمند شما</span>
                </span>
                <h1 className="text-2xl font-extrabold text-[#0F172A] dark:text-white mt-2.5">
                  صبح بخیر، {displayName}
                </h1>
                <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1">
                  آماده بازی بعدی هستید؟ سانس، هم‌تیمی و باشگاه مناسب را همین حالا پیدا کنید.
                </p>
              </div>

              <button
                type="button"
                onClick={openCityPicker}
                className="shrink-0 inline-flex items-center gap-1.5 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 py-2 text-xs font-bold text-[#0F172A] hover:border-[#84CC16] transition dark:bg-[#1A1D24] dark:border-white/10 dark:text-white dark:hover:border-[#C7F636]/50"
              >
                <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                <span>{activeCity}</span>
                <ChevronDown className="w-3.5 h-3.5 text-[#64748B]" />
              </button>
            </div>

            {/* Desktop Search Pill */}
            <form onSubmit={handleSearchSubmit}>
              <div className="h-12 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-4 flex items-center gap-2.5 focus-within:border-[#65A30D] focus-within:ring-2 focus-within:ring-[#C7F636]/30 transition dark:bg-[#1A1D24] dark:border-white/[0.08] dark:focus-within:border-[#C7F636]/55">
                <Search className="w-[18px] h-[18px] text-[#64748B] dark:text-[#8A909B] shrink-0" />
                <input
                  type="search"
                  value={searchTerm}
                  onChange={(e) => setSearchTerm(e.target.value)}
                  placeholder="فعالیت بعدی خود را پیدا کنید (پدل، تنیس، فوتسال، یوگا...)"
                  aria-label="جست‌وجوی فعالیت"
                  className="w-full bg-transparent text-sm text-[#0F172A] dark:text-white placeholder:text-[#64748B] dark:placeholder:text-[#8A909B] focus:outline-none"
                />
                <button
                  type="submit"
                  className="shrink-0 rounded-full bg-[#C7F636] text-[#0B0C0E] px-4 py-1.5 text-xs font-extrabold hover:brightness-95 transition"
                >
                  جست‌وجو
                </button>
              </div>
            </form>

            {/* Desktop 5 Quick-Action Tiles */}
            <div className="grid grid-cols-5 gap-3">
              {QUICK_CATEGORIES.map((cat) => {
                const tile = (
                  <div className="group flex flex-col items-center">
                    <div className="w-14 h-14 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-1.5 flex items-center justify-center transition group-hover:border-[#84CC16] group-hover:-translate-y-0.5 dark:bg-[#1A1D24] dark:border-white/[0.07] dark:group-hover:border-[#C7F636]/45">
                      <img
                        src={cat.iconSrc}
                        alt={cat.label}
                        className="w-full h-full object-contain"
                      />
                    </div>
                    <span className="mt-1.5 text-xs font-bold text-[#334155] group-hover:text-[#0F172A] dark:text-[#D1D5DB] dark:group-hover:text-white text-center whitespace-nowrap">
                      {cat.label}
                    </span>
                  </div>
                );
                if (cat.action === "host") {
                  return (
                    <button
                      key={cat.id}
                      type="button"
                      onClick={openHostModal}
                      className="focus:outline-none"
                    >
                      {tile}
                    </button>
                  );
                }
                return (
                  <Link key={cat.id} href={cat.href || "/"} className="focus:outline-none">
                    {tile}
                  </Link>
                );
              })}
            </div>
          </div>

          {/* Desktop End Visual Court Card + Ecosystem Pulse */}
          <div className="lg:col-span-5 rounded-[28px] overflow-hidden relative min-h-[270px] border border-[#E2E8F0] dark:border-white/[0.08] shadow-cardLight">
            <img
              src="/images/hero-court.svg"
              alt="زمین ورزشی هیلمو"
              className="w-full h-full object-cover"
            />
            <div
              aria-hidden="true"
              className="absolute inset-0 bg-gradient-to-t from-[#090B2A]/95 via-[#090B2A]/35 to-transparent"
            />

            <div className="absolute top-4 end-4">
              <HealmoLogo variant="small" onDarkBanner />
            </div>

            <div className="absolute bottom-4 start-4 end-4 space-y-3">
              <div className="text-white">
                <p className="text-xs text-slate-200">نبض زنده اکوسیستم هیلمو</p>
                <h2 className="text-lg font-extrabold">
                  همین الان در {activeCity} فعال است
                </h2>
              </div>

              {quickStats && (
                <div className="grid grid-cols-3 gap-2">
                  <Link
                    href="/explore?tab=activities"
                    className="rounded-2xl bg-white/15 backdrop-blur-md border border-white/20 p-2.5 text-white hover:bg-white/20 transition"
                  >
                    <span className="text-base font-extrabold text-[#C7F636] block">
                      {toPersianDigits(quickStats.upcoming_activities)}
                    </span>
                    <span className="text-[10.5px] text-slate-100">رویداد فعال</span>
                  </Link>
                  <Link
                    href="/explore?tab=venues"
                    className="rounded-2xl bg-white/15 backdrop-blur-md border border-white/20 p-2.5 text-white hover:bg-white/20 transition"
                  >
                    <span className="text-base font-extrabold text-white block">
                      {toPersianDigits(quickStats.available_venues)}
                    </span>
                    <span className="text-[10.5px] text-slate-100">مجموعه ورزشی</span>
                  </Link>
                  <Link
                    href="/clubs"
                    className="rounded-2xl bg-white/15 backdrop-blur-md border border-white/20 p-2.5 text-white hover:bg-white/20 transition"
                  >
                    <span className="text-base font-extrabold text-white block">
                      {toPersianDigits(quickStats.active_clubs)}
                    </span>
                    <span className="text-[10.5px] text-slate-100">باشگاه فعال</span>
                  </Link>
                </div>
              )}
            </div>
          </div>
        </section>

        {/* MOBILE SEARCH & QUICK TILES (< lg) */}
        <div className="lg:hidden space-y-5">
          <form onSubmit={handleSearchSubmit}>
            <div className="h-12 rounded-full bg-white border border-[#E2E8F0] shadow-sm px-4 flex items-center gap-2.5 focus-within:border-[#65A30D] transition dark:bg-[#16181D] dark:border-white/[0.08] dark:focus-within:border-[#C7F636]/55">
              <Search className="w-[18px] h-[18px] text-[#64748B] dark:text-[#8A909B] shrink-0" />
              <input
                type="search"
                value={searchTerm}
                onChange={(e) => setSearchTerm(e.target.value)}
                placeholder="فعالیت بعدی خود را پیدا کنید"
                aria-label="جست‌وجوی فعالیت"
                className="w-full bg-transparent text-sm text-[#0F172A] dark:text-white placeholder:text-[#64748B] dark:placeholder:text-[#8A909B] focus:outline-none"
              />
              {searchTerm.trim() && (
                <button
                  type="submit"
                  className="shrink-0 rounded-full bg-[#C7F636] text-[#0B0C0E] px-3 py-1 text-[11px] font-bold"
                >
                  جست‌وجو
                </button>
              )}
            </div>
          </form>

          <section aria-label="دسترسی سریع">
            <div className="grid grid-cols-5 gap-1.5">
              {QUICK_CATEGORIES.map((cat) => {
                const tileContent = (
                  <div className="group flex flex-col items-center">
                    <div className="w-[54px] h-[54px] rounded-2xl bg-white border border-[#E2E8F0] shadow-sm p-1.5 flex items-center justify-center transition group-hover:border-[#84CC16] group-active:scale-95 dark:bg-[#15171D] dark:border-white/[0.06] dark:group-hover:border-[#C7F636]/40">
                      <img
                        src={cat.iconSrc}
                        alt={cat.label}
                        className="w-full h-full object-contain"
                      />
                    </div>
                    <span className="mt-1.5 text-[11.5px] font-semibold text-[#334155] group-hover:text-[#0F172A] dark:text-[#D1D5DB] dark:group-hover:text-white text-center whitespace-nowrap">
                      {cat.label}
                    </span>
                  </div>
                );

                if (cat.action === "host") {
                  return (
                    <button
                      key={cat.id}
                      type="button"
                      onClick={openHostModal}
                      className="focus:outline-none"
                    >
                      {tileContent}
                    </button>
                  );
                }

                return (
                  <Link
                    key={cat.id}
                    href={cat.href || "/"}
                    className="focus:outline-none"
                  >
                    {tileContent}
                  </Link>
                );
              })}
            </div>
          </section>
        </div>

        {/* «آمادگی بدنی و تحلیل امروز» Compact Teaser Card */}
        <section aria-label="آمادگی بدنی و تحلیل امروز">
          <div className="rounded-[24px] bg-white border border-[#E2E8F0] shadow-cardLight p-4 sm:p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
            <div className="flex items-center gap-3.5 min-w-0">
              <div className="w-14 h-14 rounded-2xl bg-[#ECFCCB] border border-[#BEF264] flex flex-col items-center justify-center shrink-0 dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35">
                <span className="text-lg font-black text-[#3F6212] dark:text-[#C7F636] leading-none">
                  {toPersianDigits(perfData?.readiness_score ?? 82)}
                </span>
                <span className="text-[9.5px] font-bold text-[#4D7C0F] dark:text-[#D1D5DB] mt-0.5">
                  از ۱۰۰
                </span>
              </div>

              <div className="min-w-0 space-y-1">
                <div className="flex items-center gap-2">
                  <ActivityIcon className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636] shrink-0" />
                  <h2 className="text-sm sm:text-base font-extrabold text-[#0F172A] dark:text-white truncate">
                    آمادگی بدنی و تحلیل امروز
                  </h2>
                  {perfData?.readiness_label && (
                    <span className="hidden sm:inline-flex rounded-full bg-[#F1F5F9] dark:bg-[#1A1D24] px-2.5 py-0.5 text-[10.5px] font-bold text-[#3F6212] dark:text-[#C7F636]">
                      {perfData.readiness_label}
                    </span>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-3 text-[11px] font-semibold text-[#64748B] dark:text-[#9CA3AF]">
                  <span className="inline-flex items-center gap-1">
                    <Moon className="w-3.5 h-3.5 text-[#0066FF]" />
                    <span>
                      خواب:{" "}
                      {formatPersianDecimal(
                        perfData?.today_log?.sleep_hours ?? 7.6
                      )}{" "}
                      ساعت
                    </span>
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Droplets className="w-3.5 h-3.5 text-[#0EA5E9]" />
                    <span>
                      آب:{" "}
                      {formatPersianNumber(
                        perfData?.today_log?.water_ml ?? 1750
                      )}{" "}
                      میلی‌لیتر
                    </span>
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Footprints className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                    <span>
                      گام:{" "}
                      {formatPersianNumber(
                        perfData?.today_log?.steps_count ?? 6840
                      )}
                    </span>
                  </span>
                </div>
              </div>
            </div>

            <div className="flex flex-wrap items-center gap-2 shrink-0">
              <Link
                href="/performance?tab=routes"
                className="h-9 px-3 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-[11px] font-bold text-[#0F172A] hover:border-[#84CC16] inline-flex items-center gap-1.5 transition dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
              >
                <Route className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
                <span>نقشه سه‌بعدی</span>
              </Link>
              <Link
                href="/performance?tab=tabata"
                className="h-9 px-3 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-[11px] font-bold text-[#0F172A] hover:border-[#84CC16] inline-flex items-center gap-1.5 transition dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
              >
                <Timer className="w-3.5 h-3.5 text-[#F97316]" />
                <span>تایمر تاباتا</span>
              </Link>
              <Link
                href="/performance"
                className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold hover:brightness-95 active:scale-95 transition inline-flex items-center gap-1"
              >
                <span>داشبورد عملکرد</span>
                <ChevronLeft className="w-3.5 h-3.5" />
              </Link>
            </div>
          </div>
        </section>

        {/* Quick-Access Strip: Sensor Live Tracking & Medical Care / Gear Store */}
        <section aria-label="پایش حسگرها، پزشک ورزشی و تجهیزات">
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
            <Link
              href="/performance"
              className="group rounded-[22px] bg-white border border-[#E2E8F0] shadow-cardLight p-4 flex items-center justify-between gap-3 hover:border-[#84CC16] transition dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none dark:hover:border-[#C7F636]/45"
            >
              <div className="flex items-center gap-3 min-w-0">
                <span className="w-11 h-11 rounded-2xl bg-[#ECFCCB] border border-[#BEF264] text-[#3F6212] flex items-center justify-center shrink-0 dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
                  <Radio className="w-5 h-5" />
                </span>
                <div className="min-w-0">
                  <h3 className="text-xs sm:text-sm font-extrabold text-[#0F172A] dark:text-white truncate">
                    پایش زنده حسگرهای گوشی ({toPersianDigits(6)} حالت تمرینی)
                  </h3>
                  <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] truncate mt-0.5">
                    ضربان قلب، شتاب G، ذخیره دوگانه گوشی و ابر و هشدار ضربه
                  </p>
                </div>
              </div>
              <ChevronLeft className="w-4 h-4 text-[#64748B] group-hover:text-[#0F172A] dark:text-[#9CA3AF] dark:group-hover:text-[#C7F636] shrink-0" />
            </Link>

            <Link
              href="/care"
              className="group rounded-[22px] bg-white border border-[#E2E8F0] shadow-cardLight p-4 flex items-center justify-between gap-3 hover:border-[#84CC16] transition dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none dark:hover:border-[#C7F636]/45"
            >
              <div className="flex items-center gap-3 min-w-0">
                <span className="w-11 h-11 rounded-2xl bg-rose-50 border border-rose-200 text-rose-600 flex items-center justify-center shrink-0 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-300">
                  <Stethoscope className="w-5 h-5" />
                </span>
                <div className="min-w-0">
                  <h3 className="text-xs sm:text-sm font-extrabold text-[#0F172A] dark:text-white truncate">
                    پزشک ورزشی، پیگیری آسیب و فروشگاه تجهیزات
                  </h3>
                  <p className="text-[11px] text-[#64748B] dark:text-[#9CA3AF] truncate mt-0.5">
                    ارسال تله‌متری به پزشک تاییدشده، نسخه بازتوانی و خرید تجهیزات
                  </p>
                </div>
              </div>
              <span className="shrink-0 inline-flex items-center gap-1 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 py-1 text-[10.5px] font-bold text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white">
                <ShoppingBag className="w-3 h-3 text-[#4D7C0F] dark:text-[#C7F636]" />
                <span>فروشگاه</span>
              </span>
            </Link>
          </div>
        </section>

        {/* «پیشنهادهای اختصاصی برای شما» (Customized Offers from Survey) */}
        <section aria-label="پیشنهادهای اختصاصی برای شما">
          <div className="flex items-center justify-between gap-3 mb-3.5">
            <div>
              <div className="flex items-center gap-2">
                <span className="w-6 h-6 rounded-lg bg-[#ECFCCB] text-[#3F6212] flex items-center justify-center dark:bg-[#C7F636]/15 dark:text-[#C7F636]">
                  <Sparkles className="w-3.5 h-3.5" />
                </span>
                <h2 className="text-[16px] lg:text-lg font-extrabold text-[#0F172A] dark:text-white">
                  پیشنهادهای اختصاصی برای شما
                </h2>
              </div>
              {preferredSports.length > 0 && (
                <p className="text-[11.5px] text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
                  شخصی‌سازی‌شده بر اساس علاقه به {preferredSports.slice(0, 3).join("، ")}
                </p>
              )}
            </div>

            <button
              type="button"
              onClick={openResurvey}
              className="shrink-0 inline-flex items-center gap-1 rounded-full bg-white border border-[#E2E8F0] px-3 py-1.5 text-[11px] font-bold text-[#3F6212] hover:border-[#84CC16] transition dark:bg-[#14161A] dark:border-white/10 dark:text-[#C7F636]"
            >
              <SlidersHorizontal className="w-3 h-3" />
              <span>تنظیم علایق</span>
            </button>
          </div>

          {offersLoading && activeOffers.length === 0 ? (
            <div className="flex md:grid md:grid-cols-2 xl:grid-cols-3 gap-3.5 overflow-hidden -mx-4 px-4 md:mx-0 md:px-0">
              {[1, 2, 3].map((s) => (
                <div
                  key={s}
                  className="w-[84%] min-w-[280px] md:w-full md:min-w-0 h-[270px] rounded-[22px] bg-white border border-[#E2E8F0] animate-pulse shrink-0 dark:bg-[#14161A] dark:border-white/[0.06]"
                />
              ))}
            </div>
          ) : activeOffers.length > 0 ? (
            <div className="flex md:grid md:grid-cols-2 xl:grid-cols-3 gap-3.5 overflow-x-auto md:overflow-visible snap-x snap-mandatory pb-2 md:pb-0 no-scrollbar -mx-4 px-4 md:mx-0 md:px-0">
              {activeOffers.map((offer) => (
                <OfferCard
                  key={offer.id}
                  offer={offer}
                  onCopyPromo={handleCopyPromo}
                />
              ))}
            </div>
          ) : null}
        </section>

        {/* «رویداد پیشِ رو» Section */}
        <section>
          <div className="flex items-center justify-between mb-3.5">
            <h2 className="text-[16px] lg:text-lg font-extrabold text-[#0F172A] dark:text-white">
              رویداد پیشِ رو
            </h2>
            <Link
              href="/explore?tab=activities"
              className="inline-flex items-center gap-0.5 text-xs font-extrabold text-[#3F6212] hover:underline dark:text-[#C7F636]"
            >
              <span>مشاهده همه</span>
              <ChevronLeft className="w-3.5 h-3.5" />
            </Link>
          </div>

          {loading ? (
            <div className="flex md:grid md:grid-cols-2 xl:grid-cols-3 gap-3.5 overflow-hidden -mx-4 px-4 md:mx-0 md:px-0">
              {[1, 2, 3].map((skeleton) => (
                <div
                  key={skeleton}
                  className="w-[80%] min-w-[274px] md:w-full md:min-w-0 h-[278px] rounded-[22px] bg-white border border-[#E2E8F0] animate-pulse shrink-0 dark:bg-[#14161A] dark:border-white/[0.06]"
                />
              ))}
            </div>
          ) : featuredActivities.length === 0 ? (
            <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-6 text-center space-y-2.5 dark:bg-[#14161A] dark:border-white/[0.07]">
              <p className="text-sm font-bold text-[#0F172A] dark:text-white">
                هنوز رویدادی در این محدوده ثبت نشده است
              </p>
              <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
                می‌توانید شهر را تغییر دهید یا اولین میزبان در این محله باشید.
              </p>
              <button
                type="button"
                onClick={openHostModal}
                className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold"
              >
                میزبانی اولین رویداد
              </button>
            </div>
          ) : (
            <div className="flex md:grid md:grid-cols-2 xl:grid-cols-3 gap-3.5 overflow-x-auto md:overflow-visible snap-x snap-mandatory pb-2 md:pb-0 no-scrollbar -mx-4 px-4 md:mx-0 md:px-0">
              {featuredActivities.map((activity) => (
                <ActivityCard
                  key={activity.id}
                  activity={activity}
                  onToggleJoin={handleToggleJoin}
                  joining={joiningId === activity.id}
                  variant="carousel"
                />
              ))}
            </div>
          )}
        </section>

        {/* Mobile Live Ecosystem Pulse Strip */}
        {quickStats && (
          <section className="lg:hidden grid grid-cols-3 gap-2.5">
            <Link
              href="/explore?tab=activities"
              className="rounded-2xl bg-white border border-[#E2E8F0] p-3 shadow-sm hover:border-[#84CC16] transition dark:bg-[#14161A] dark:border-white/[0.06] dark:hover:border-white/15"
            >
              <span className="text-base font-extrabold text-[#3F6212] dark:text-[#C7F636] block">
                {toPersianDigits(quickStats.upcoming_activities)}
              </span>
              <span className="text-[11px] text-[#475569] dark:text-[#9CA3AF]">
                رویداد فعال
              </span>
            </Link>
            <Link
              href="/explore?tab=venues"
              className="rounded-2xl bg-white border border-[#E2E8F0] p-3 shadow-sm hover:border-[#84CC16] transition dark:bg-[#14161A] dark:border-white/[0.06] dark:hover:border-white/15"
            >
              <span className="text-base font-extrabold text-[#0F172A] dark:text-white block">
                {toPersianDigits(quickStats.available_venues)}
              </span>
              <span className="text-[11px] text-[#475569] dark:text-[#9CA3AF]">
                مجموعه ورزشی
              </span>
            </Link>
            <Link
              href="/clubs"
              className="rounded-2xl bg-white border border-[#E2E8F0] p-3 shadow-sm hover:border-[#84CC16] transition dark:bg-[#14161A] dark:border-white/[0.06] dark:hover:border-white/15"
            >
              <span className="text-base font-extrabold text-[#0F172A] dark:text-white block">
                {toPersianDigits(quickStats.active_clubs)}
              </span>
              <span className="text-[11px] text-[#475569] dark:text-[#9CA3AF]">
                باشگاه فعال
              </span>
            </Link>
          </section>
        )}
      </div>
    </div>
  );
}
