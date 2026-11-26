"use client";

import React, { Suspense, useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import {
  ArrowUpDown,
  Check,
  ChevronDown,
  ChevronLeft,
  MapPin,
  Plus,
  Search,
  SlidersHorizontal,
  Star,
  X,
} from "lucide-react";
import { ActivityCard } from "@/components/ActivityCard";
import { useHealmo } from "@/components/HealmoProvider";
import { SportIcon } from "@/components/SportIcon";
import { VenueBookingSheet } from "@/components/VenueBookingSheet";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import {
  CITY_OPTIONS,
  SPORT_FILTER_OPTIONS,
  formatCompactToman,
  formatPersianDecimal,
  toPersianDigits,
} from "@/lib/persian";
import type { Activity, Venue } from "@/lib/types";

type ExploreMode = "venues" | "activities";
type SortOption = "distance" | "rating" | "price_asc" | "price_desc";

const SORT_OPTIONS: { value: SortOption; label: string; hint: string }[] = [
  { value: "distance", label: "نزدیک‌ترین", hint: "بر اساس فاصله از شما" },
  { value: "rating", label: "بیشترین امتیاز", hint: "محبوب‌ترین مجموعه‌ها" },
  { value: "price_asc", label: "ارزان‌ترین", hint: "شروع از کمترین تعرفه" },
  { value: "price_desc", label: "گران‌ترین", hint: "مجموعه‌های لوکس و ویژه" },
];

const VENUE_CITY_CHIPS = ["همه", "تهران", "کرج", ...CITY_OPTIONS];

function ExploreContent() {
  const searchParams = useSearchParams();
  const initialTab =
    searchParams.get("tab") === "activities" ? "activities" : "venues";
  const initialQuery = searchParams.get("q") || "";
  const initialSport = searchParams.get("sport") || "همه";

  const {
    activeCity,
    openCityPicker,
    openHostModal,
    lastHostedActivity,
    setUnreadCount,
    showToast,
  } = useHealmo();

  const [mode, setMode] = useState<ExploreMode>(initialTab);
  const [modeMenuOpen, setModeMenuOpen] = useState<boolean>(false);
  const [query, setQuery] = useState<string>(initialQuery);
  const [debouncedQuery, setDebouncedQuery] = useState<string>(initialQuery);
  const [sportFilter, setSportFilter] = useState<string>(initialSport);
  const [cityFilter, setCityFilter] = useState<string>("همه");
  const [sortBy, setSortBy] = useState<SortOption>("distance");

  const [featuredVenues, setFeaturedVenues] = useState<Venue[]>([]);
  const [venues, setVenues] = useState<Venue[]>([]);
  const [activities, setActivities] = useState<Activity[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [joiningId, setJoiningId] = useState<number | null>(null);

  const [selectedVenue, setSelectedVenue] = useState<Venue | null>(null);
  const [filterSheetOpen, setFilterSheetOpen] = useState<boolean>(false);
  const [sortSheetOpen, setSortSheetOpen] = useState<boolean>(false);

  // Sync URL query params if user navigates via Home search/offers/category tiles
  useEffect(() => {
    const tabParam = searchParams.get("tab");
    const qParam = searchParams.get("q") || "";
    const sportParam = searchParams.get("sport") || "";
    if (tabParam === "activities" || tabParam === "venues") {
      setMode(tabParam);
    }
    if (qParam) {
      setQuery(qParam);
      setDebouncedQuery(qParam);
    }
    if (sportParam) {
      setSportFilter(sportParam);
    }
  }, [searchParams]);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedQuery(query.trim());
    }, 220);
    return () => window.clearTimeout(timer);
  }, [query]);

  const loadExploreData = useCallback(async () => {
    setLoading(true);
    try {
      const effectiveSport = sportFilter === "همه" ? undefined : sportFilter;
      const effectiveCity = cityFilter === "همه" ? undefined : cityFilter;

      if (mode === "venues") {
        const [featuredRes, allRes] = await Promise.all([
          healmoApi.getVenues({
            featured: "true",
            q: debouncedQuery || undefined,
            sport: effectiveSport,
            city: effectiveCity,
          }),
          healmoApi.getVenues({
            q: debouncedQuery || undefined,
            sport: effectiveSport,
            city: effectiveCity,
            sort: sortBy,
          }),
        ]);
        setFeaturedVenues(featuredRes.data.venues);
        setVenues(allRes.data.venues);
      } else {
        const { data } = await healmoApi.getActivities({
          q: debouncedQuery || undefined,
          sport: effectiveSport,
          city: effectiveCity,
        });
        setActivities(data.activities);
      }
    } catch {
      // Offline fallback handled inside healmoApi
    } finally {
      setLoading(false);
    }
  }, [mode, debouncedQuery, sportFilter, cityFilter, sortBy]);

  useEffect(() => {
    void loadExploreData();
  }, [loadExploreData, lastHostedActivity]);

  const handleToggleJoinActivity = async (activity: Activity) => {
    setJoiningId(activity.id);
    try {
      const { data } = await healmoApi.toggleJoinActivity(activity.id);
      setActivities((prev) =>
        prev.map((item) => (item.id === activity.id ? data.activity : item))
      );
      setUnreadCount((c) => c + 1);
      showToast(data.message, data.joined ? "success" : "info");
    } catch (err) {
      if (err instanceof ApiError) {
        showToast(err.message, "error");
      } else {
        showToast("خطا در ثبت وضعیت فعالیت.", "error");
      }
    } finally {
      setJoiningId(null);
    }
  };

  const hasActiveFilters = sportFilter !== "همه" || cityFilter !== "همه";

  return (
    <div className="flex-1 flex flex-col bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent pb-36 lg:pb-12">
      {/* Sticky Top Header */}
      <header className="sticky top-0 z-30 bg-[#F6F8FB]/95 dark:bg-[#0B0C0E]/95 lg:bg-transparent lg:dark:bg-transparent lg:static backdrop-blur-xl lg:backdrop-blur-none px-4 lg:px-8 pt-5 lg:pt-7 pb-3 border-b border-[#E2E8F0] dark:border-white/[0.05] lg:border-b-0">
        <div className="max-w-6xl mx-auto">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5 min-w-0">
              <Link
                href="/"
                aria-label="بازگشت به خانه"
                className="lg:hidden w-8 h-8 rounded-full bg-white border border-[#E2E8F0] hover:bg-slate-50 flex items-center justify-center text-[#0F172A] shrink-0 transition dark:bg-white/[0.05] dark:border-white/10 dark:text-white dark:hover:bg-white/[0.1]"
              >
                <ChevronLeft className="w-5 h-5 rtl:-scale-x-100" />
              </Link>
              <div>
                <h1 className="text-lg lg:text-2xl font-extrabold text-[#0F172A] dark:text-white truncate">
                  کاوش و رزرو
                </h1>
                <p className="hidden lg:block text-xs text-[#64748B] dark:text-[#8A909B] mt-0.5">
                  مجموعه‌های ورزشی را مقایسه کنید یا به رویدادهای فعال بپیوندید
                </p>
              </div>
            </div>

            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={openCityPicker}
                className="shrink-0 inline-flex items-center gap-1.5 rounded-full bg-white border border-[#E2E8F0] px-3 py-1.5 text-xs font-bold text-[#0F172A] hover:border-[#84CC16] transition dark:bg-[#15171D] dark:border-[#C7F636]/25 dark:text-white dark:hover:border-[#C7F636]/55"
              >
                <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                <span className="max-w-[132px] truncate">{activeCity}</span>
                <ChevronDown className="w-3.5 h-3.5 text-[#64748B] dark:text-white/70 shrink-0" />
              </button>

              <button
                type="button"
                onClick={openHostModal}
                className="hidden lg:inline-flex h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold items-center gap-1.5 shadow-sm hover:brightness-95 transition"
              >
                <Plus className="w-3.5 h-3.5" strokeWidth={2.6} />
                <span>میزبانی رویداد</span>
              </button>
            </div>
          </div>

          {/* Search Pill with Embedded Mode Switcher */}
          <div className="relative mt-3.5">
            <div className="h-12 rounded-full bg-white border border-[#E2E8F0] shadow-sm p-1.5 ps-4 flex items-center gap-2 focus-within:border-[#65A30D] transition dark:bg-[#15171C] dark:border-white/[0.08] dark:focus-within:border-[#C7F636]/55">
              <Search className="w-[18px] h-[18px] text-[#64748B] dark:text-[#8A909B] shrink-0" />
              <input
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder={
                  mode === "venues"
                    ? "جست‌وجوی مجموعه، محله یا رشته ورزشی..."
                    : "جست‌وجوی رویداد، ورزش یا محله..."
                }
                aria-label="عبارت جست‌وجو"
                className="w-full bg-transparent text-xs sm:text-sm text-[#0F172A] dark:text-white placeholder:text-[#64748B] dark:placeholder:text-[#8A909B] focus:outline-none"
              />
              {query && (
                <button
                  type="button"
                  onClick={() => setQuery("")}
                  aria-label="پاک کردن جست‌وجو"
                  className="w-6 h-6 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center shrink-0 dark:bg-white/[0.07] dark:text-[#9CA3AF] dark:hover:text-white"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              )}

              {/* Embedded Mode Dropdown Pill */}
              <button
                type="button"
                onClick={() => setModeMenuOpen((open) => !open)}
                className="shrink-0 h-9 rounded-full bg-[#0F172A] text-white px-3.5 text-xs font-extrabold flex items-center gap-1.5 shadow-sm hover:opacity-90 transition dark:bg-white dark:text-[#0B0C0E]"
              >
                <span>{mode === "venues" ? "مجموعه‌ها" : "فعالیت‌ها"}</span>
                <ChevronDown
                  className={`w-3.5 h-3.5 transition-transform ${
                    modeMenuOpen ? "rotate-180" : ""
                  }`}
                />
              </button>
            </div>

            {modeMenuOpen && (
              <div className="absolute end-1.5 top-14 z-40 w-44 rounded-2xl bg-white border border-[#E2E8F0] p-1.5 shadow-2xl dark:bg-[#191C24] dark:border-white/10">
                {(
                  [
                    { key: "venues", label: "مجموعه‌ها" },
                    { key: "activities", label: "فعالیت‌ها" },
                  ] as const
                ).map((opt) => (
                  <button
                    key={opt.key}
                    type="button"
                    onClick={() => {
                      setMode(opt.key);
                      setModeMenuOpen(false);
                    }}
                    className={`w-full flex items-center justify-between px-3 py-2 rounded-xl text-xs font-semibold transition ${
                      mode === opt.key
                        ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                        : "text-[#0F172A] hover:bg-[#F1F5F9] dark:text-white dark:hover:bg-white/[0.06]"
                    }`}
                  >
                    <span>{opt.label}</span>
                    {mode === opt.key && <Check className="w-3.5 h-3.5" />}
                  </button>
                ))}
              </div>
            )}
          </div>

          {/* Active Filter Chips */}
          {hasActiveFilters && (
            <div className="flex flex-wrap items-center gap-1.5 mt-2.5">
              {sportFilter !== "همه" && (
                <button
                  type="button"
                  onClick={() => setSportFilter("همه")}
                  className="inline-flex items-center gap-1 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-2.5 py-1 text-[11px] font-bold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]"
                >
                  <span>ورزش: {sportFilter}</span>
                  <X className="w-3 h-3" />
                </button>
              )}
              {cityFilter !== "همه" && (
                <button
                  type="button"
                  onClick={() => setCityFilter("همه")}
                  className="inline-flex items-center gap-1 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-2.5 py-1 text-[11px] font-bold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]"
                >
                  <span>محدوده: {cityFilter}</span>
                  <X className="w-3 h-3" />
                </button>
              )}
            </div>
          )}
        </div>
      </header>

      {/* Main Content (2-Column Split on Desktop lg:, Single Column on Mobile) */}
      <div className="w-full max-w-6xl mx-auto px-4 lg:px-8 pt-4 lg:pt-3">
        <div className="lg:grid lg:grid-cols-12 lg:gap-6 lg:items-start">
          {/* Desktop Sticky Filter & Sort Sidebar Panel */}
          <aside className="hidden lg:block lg:col-span-4 xl:col-span-3 lg:sticky lg:top-6 space-y-4">
            <div className="rounded-[24px] bg-white border border-[#E2E8F0] shadow-cardLight p-4 space-y-5 dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none">
              <div className="flex items-center justify-between">
                <h2 className="text-sm font-extrabold text-[#0F172A] dark:text-white flex items-center gap-1.5">
                  <SlidersHorizontal className="w-4 h-4 text-[#4D7C0F] dark:text-[#C7F636]" />
                  <span>فیلتر و مرتب‌سازی</span>
                </h2>
                {hasActiveFilters && (
                  <button
                    type="button"
                    onClick={() => {
                      setSportFilter("همه");
                      setCityFilter("همه");
                    }}
                    className="text-[11px] font-bold text-[#3F6212] hover:underline dark:text-[#C7F636]"
                  >
                    بازنشانی
                  </button>
                )}
              </div>

              {mode === "venues" && (
                <div>
                  <h3 className="text-xs font-bold text-[#334155] dark:text-[#D1D5DB] mb-2">
                    مرتب‌سازی
                  </h3>
                  <div className="space-y-1.5">
                    {SORT_OPTIONS.map((opt) => {
                      const selected = sortBy === opt.value;
                      return (
                        <button
                          key={opt.value}
                          type="button"
                          onClick={() => setSortBy(opt.value)}
                          className={`w-full flex items-center justify-between px-3 py-2 rounded-xl border text-start text-xs transition ${
                            selected
                              ? "bg-[#ECFCCB] border-[#84CC16] text-[#365314] font-bold dark:bg-[#C7F636]/15 dark:border-[#C7F636]/45 dark:text-[#C7F636]"
                              : "bg-[#F8FAFC] border-[#E2E8F0] text-[#475569] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#D1D5DB]"
                          }`}
                        >
                          <span>{opt.label}</span>
                          {selected && <Check className="w-3.5 h-3.5" />}
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              <div>
                <h3 className="text-xs font-bold text-[#334155] dark:text-[#D1D5DB] mb-2">
                  رشته ورزشی
                </h3>
                <div className="flex flex-wrap gap-1.5">
                  {SPORT_FILTER_OPTIONS.map((sport) => (
                    <button
                      key={sport}
                      type="button"
                      onClick={() => setSportFilter(sport)}
                      className={`px-2.5 py-1 rounded-full text-[11px] font-semibold transition ${
                        sportFilter === sport
                          ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                          : "bg-[#F1F5F9] border border-[#E2E8F0] text-[#475569] hover:text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
                      }`}
                    >
                      {sport}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <h3 className="text-xs font-bold text-[#334155] dark:text-[#D1D5DB] mb-2">
                  شهر و محله
                </h3>
                <div className="flex flex-wrap gap-1.5">
                  {VENUE_CITY_CHIPS.map((city) => (
                    <button
                      key={city}
                      type="button"
                      onClick={() => setCityFilter(city)}
                      className={`px-2.5 py-1 rounded-full text-[11px] font-semibold transition ${
                        cityFilter === city
                          ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                          : "bg-[#F1F5F9] border border-[#E2E8F0] text-[#475569] hover:text-[#0F172A] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
                      }`}
                    >
                      {city}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </aside>

          {/* Main Results Column */}
          <div className="lg:col-span-8 xl:col-span-9 space-y-6">
            {mode === "venues" ? (
              <>
                {/* «مجموعه‌های ویژه» */}
                {featuredVenues.length > 0 && (
                  <section>
                    <h2 className="text-[15px] lg:text-base font-extrabold text-[#0F172A] dark:text-white mb-3">
                      مجموعه‌های ویژه
                    </h2>
                    <div className="flex md:grid md:grid-cols-2 xl:grid-cols-3 gap-3.5 overflow-x-auto md:overflow-visible snap-x snap-mandatory no-scrollbar -mx-4 px-4 md:mx-0 md:px-0 pb-1">
                      {featuredVenues.map((venue) => (
                        <button
                          key={venue.id}
                          type="button"
                          onClick={() => setSelectedVenue(venue)}
                          className="w-[48%] min-w-[178px] md:w-full md:min-w-0 shrink-0 snap-start rounded-[20px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden text-start hover:border-[#84CC16] transition group dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none dark:hover:border-[#C7F636]/40"
                        >
                          <div className="h-[112px] w-full overflow-hidden bg-slate-100 dark:bg-[#191D26]">
                            <img
                              src={resolveImageUrl(venue.image_url, "venue")}
                              alt={venue.name}
                              className="w-full h-full object-cover group-hover:scale-[1.03] transition-transform duration-300"
                            />
                          </div>
                          <div className="p-3">
                            <h3 className="text-[13px] font-bold text-[#0F172A] dark:text-white line-clamp-1">
                              {venue.name}
                            </h3>
                            <span className="text-[10.5px] text-[#64748B] dark:text-[#8A909B] block mt-1.5">
                              شروع از
                            </span>
                            <div className="flex items-center justify-between gap-1.5 mt-0.5">
                              <span className="text-[11.5px] font-extrabold text-[#3F6212] dark:text-[#C7F636] truncate">
                                {formatCompactToman(
                                  venue.price_from_toman,
                                  "/ساعت"
                                )}
                              </span>
                              <span className="shrink-0 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-2 py-0.5 text-[10.5px] font-bold text-[#0F172A] flex items-center gap-1 dark:bg-[#1E2128] dark:border-white/[0.06] dark:text-white">
                                <Star className="w-3 h-3 text-[#FACC15] fill-[#FACC15]" />
                                {formatPersianDecimal(venue.rating)}
                              </span>
                            </div>
                          </div>
                        </button>
                      ))}
                    </div>
                  </section>
                )}

                {/* «نمایش N مجموعه در نزدیکی شما» */}
                <section>
                  <div className="flex items-center justify-between mb-3">
                    <h2 className="text-[15px] lg:text-base font-extrabold text-[#0F172A] dark:text-white">
                      نمایش {toPersianDigits(venues.length)} مجموعه در نزدیکی شما
                    </h2>
                  </div>

                  {loading ? (
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                      {[1, 2, 3, 4].map((item) => (
                        <div
                          key={item}
                          className="h-64 rounded-[22px] bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.06]"
                        />
                      ))}
                    </div>
                  ) : venues.length === 0 ? (
                    <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-6 text-center space-y-2.5 dark:bg-[#14161A] dark:border-white/[0.07]">
                      <p className="text-sm font-bold text-[#0F172A] dark:text-white">
                        مجموعه‌ای با این فیلترها پیدا نشد
                      </p>
                      <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
                        عبارت جست‌وجو یا فیلتر ورزش و محله را تغییر دهید.
                      </p>
                      <button
                        type="button"
                        onClick={() => {
                          setQuery("");
                          setSportFilter("همه");
                          setCityFilter("همه");
                        }}
                        className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold"
                      >
                        پاک کردن فیلترها
                      </button>
                    </div>
                  ) : (
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                      {venues.map((venue) => (
                        <button
                          key={venue.id}
                          type="button"
                          onClick={() => setSelectedVenue(venue)}
                          className="w-full rounded-[22px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden text-start hover:border-[#84CC16] transition group dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none dark:hover:border-[#C7F636]/40"
                        >
                          <div className="relative h-[168px] w-full overflow-hidden bg-slate-100 dark:bg-[#191D26]">
                            <img
                              src={resolveImageUrl(venue.image_url, "venue")}
                              alt={venue.name}
                              className="w-full h-full object-cover group-hover:scale-[1.02] transition-transform duration-300"
                            />
                            <div
                              aria-hidden="true"
                              className="absolute inset-0 bg-gradient-to-t from-slate-900/75 via-transparent to-black/25 dark:from-[#14161A]/80"
                            />

                            {/* Rating pill */}
                            <span className="absolute top-3 end-3 rounded-full bg-[#0B0C0E]/80 backdrop-blur-md border border-white/15 px-2.5 py-1 text-xs font-bold text-white flex items-center gap-1">
                              <Star className="w-3.5 h-3.5 text-[#FACC15] fill-[#FACC15]" />
                              {formatPersianDecimal(venue.rating)}
                            </span>

                            {/* Price pill */}
                            <span className="absolute bottom-3 start-3 rounded-full bg-white text-[#0B0C0E] px-3 py-1 text-[11px] font-extrabold shadow-md dark:bg-[#0B0C0E]/85 dark:border dark:border-[#C7F636]/30 dark:text-[#C7F636]">
                              {toPersianDigits(venue.price_label)}
                            </span>
                          </div>

                          <div className="p-3.5">
                            <h3 className="text-[15px] font-bold text-[#0F172A] dark:text-white">
                              {venue.name}
                            </h3>
                            <p className="text-xs text-[#64748B] dark:text-[#8A909B] mt-1">
                              {venue.neighborhood} •{" "}
                              {toPersianDigits(venue.distance_label)}
                            </p>

                            <div className="mt-2.5 flex flex-wrap items-center gap-x-2 gap-y-1.5 text-[11.5px] text-[#475569] dark:text-[#A1A7B3]">
                              {venue.sports.map((sport, index) => (
                                <React.Fragment key={sport}>
                                  <span className="inline-flex items-center gap-1.5">
                                    <SportIcon
                                      sport={sport}
                                      className="w-4 h-4 shrink-0"
                                    />
                                    <span>{sport}</span>
                                  </span>
                                  {index < venue.sports.length - 1 && (
                                    <span className="text-[#CBD5E1] dark:text-[#4B5563]">
                                      •
                                    </span>
                                  )}
                                </React.Fragment>
                              ))}
                            </div>
                          </div>
                        </button>
                      ))}
                    </div>
                  )}
                </section>
              </>
            ) : (
              /* Activities Search & Join Mode */
              <section className="space-y-4">
                <div className="flex items-center justify-between gap-2">
                  <h2 className="text-[15px] lg:text-base font-extrabold text-[#0F172A] dark:text-white">
                    {toPersianDigits(activities.length)} رویداد ورزشی فعال
                  </h2>
                  <button
                    type="button"
                    onClick={openHostModal}
                    className="lg:hidden h-8 px-3.5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold inline-flex items-center gap-1 shadow-sm"
                  >
                    <Plus className="w-3.5 h-3.5" strokeWidth={2.6} />
                    <span>میزبانی رویداد</span>
                  </button>
                </div>

                <div className="flex lg:hidden gap-1.5 overflow-x-auto no-scrollbar pb-1 -mx-4 px-4">
                  {SPORT_FILTER_OPTIONS.slice(0, 7).map((sport) => (
                    <button
                      key={sport}
                      type="button"
                      onClick={() => setSportFilter(sport)}
                      className={`shrink-0 h-8 px-3.5 rounded-full text-xs font-semibold transition ${
                        sportFilter === sport
                          ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                          : "bg-white border border-[#E2E8F0] text-[#475569] dark:bg-[#15171D] dark:border-white/[0.06] dark:text-[#9CA3AF]"
                      }`}
                    >
                      {sport}
                    </button>
                  ))}
                </div>

                {loading ? (
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                    {[1, 2, 3, 4].map((s) => (
                      <div
                        key={s}
                        className="h-64 rounded-[22px] bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.06]"
                      />
                    ))}
                  </div>
                ) : activities.length === 0 ? (
                  <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-6 text-center space-y-2.5 dark:bg-[#14161A] dark:border-white/[0.07]">
                    <p className="text-sm font-bold text-[#0F172A] dark:text-white">
                      رویدادی مطابق جست‌وجوی شما یافت نشد
                    </p>
                    <button
                      type="button"
                      onClick={openHostModal}
                      className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold"
                    >
                      خودتان میزبان شوید
                    </button>
                  </div>
                ) : (
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                    {activities.map((activity) => (
                      <ActivityCard
                        key={activity.id}
                        activity={activity}
                        onToggleJoin={handleToggleJoinActivity}
                        joining={joiningId === activity.id}
                        variant="list"
                      />
                    ))}
                  </div>
                )}
              </section>
            )}
          </div>
        </div>
      </div>

      {/* Mobile Sticky Floating Dual-Pill Bar above Bottom Nav */}
      <div className="lg:hidden fixed bottom-[78px] inset-x-0 z-30 max-w-[480px] mx-auto flex justify-center pointer-events-none">
        <div className="pointer-events-auto flex items-center gap-2.5">
          <button
            type="button"
            onClick={() => setFilterSheetOpen(true)}
            className="h-10 px-5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-lime flex items-center gap-2 hover:brightness-95 active:scale-95 transition"
          >
            <SlidersHorizontal className="w-3.5 h-3.5" strokeWidth={2.4} />
            <span>فیلتر</span>
            {hasActiveFilters && (
              <span className="w-2 h-2 rounded-full bg-[#0B0C0E]" />
            )}
          </button>

          <button
            type="button"
            onClick={() => setSortSheetOpen(true)}
            className="h-10 px-5 rounded-full bg-white/95 backdrop-blur-md border border-[#E2E8F0] text-[#0F172A] text-xs font-bold shadow-lg flex items-center gap-2 hover:bg-slate-50 active:scale-95 transition dark:bg-[#191C22]/95 dark:border-white/10 dark:text-white dark:hover:bg-[#22262E]"
          >
            <ArrowUpDown className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
            <span>مرتب‌سازی</span>
          </button>
        </div>
      </div>

      {/* Mobile Filter Bottom Sheet */}
      {filterSheetOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 backdrop-blur-sm"
          onClick={() => setFilterSheetOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="فیلتر نتایج"
        >
          <div
            className="w-full max-w-[480px] rounded-t-[28px] bg-white border-t border-[#E2E8F0] p-5 pb-8 space-y-5 shadow-2xl dark:bg-[#13151A] dark:border-white/10"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="w-10 h-1 rounded-full bg-slate-200 dark:bg-white/15 mx-auto" />
            <div className="flex items-center justify-between">
              <h2 className="text-base font-bold text-[#0F172A] dark:text-white">
                فیلتر پیشرفته
              </h2>
              <button
                type="button"
                onClick={() => {
                  setSportFilter("همه");
                  setCityFilter("همه");
                }}
                className="text-xs font-bold text-[#3F6212] dark:text-[#C7F636]"
              >
                بازنشانی همه
              </button>
            </div>

            <div>
              <h3 className="text-xs font-bold text-[#334155] dark:text-[#D1D5DB] mb-2">
                رشته ورزشی
              </h3>
              <div className="flex flex-wrap gap-1.5">
                {SPORT_FILTER_OPTIONS.map((sport) => (
                  <button
                    key={sport}
                    type="button"
                    onClick={() => setSportFilter(sport)}
                    className={`px-3 py-1.5 rounded-full text-xs font-semibold transition ${
                      sportFilter === sport
                        ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                        : "bg-[#F1F5F9] border border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#9CA3AF]"
                    }`}
                  >
                    {sport}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <h3 className="text-xs font-bold text-[#334155] dark:text-[#D1D5DB] mb-2">
                شهر و محله
              </h3>
              <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto">
                {VENUE_CITY_CHIPS.map((city) => (
                  <button
                    key={city}
                    type="button"
                    onClick={() => setCityFilter(city)}
                    className={`px-3 py-1.5 rounded-full text-xs font-semibold transition ${
                      cityFilter === city
                        ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                        : "bg-[#F1F5F9] border border-[#E2E8F0] text-[#475569] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#9CA3AF]"
                    }`}
                  >
                    {city}
                  </button>
                ))}
              </div>
            </div>

            <button
              type="button"
              onClick={() => setFilterSheetOpen(false)}
              className="w-full h-11 rounded-full bg-[#C7F636] text-[#0B0C0E] font-extrabold text-sm"
            >
              اعمال فیلتر
            </button>
          </div>
        </div>
      )}

      {/* Mobile Sort Bottom Sheet */}
      {sortSheetOpen && (
        <div
          className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 backdrop-blur-sm"
          onClick={() => setSortSheetOpen(false)}
          role="dialog"
          aria-modal="true"
          aria-label="مرتب‌سازی مجموعه‌ها"
        >
          <div
            className="w-full max-w-[480px] rounded-t-[28px] bg-white border-t border-[#E2E8F0] p-5 pb-8 space-y-3 shadow-2xl dark:bg-[#13151A] dark:border-white/10"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="w-10 h-1 rounded-full bg-slate-200 dark:bg-white/15 mx-auto mb-2" />
            <h2 className="text-base font-bold text-[#0F172A] dark:text-white mb-2">
              مرتب‌سازی نتایج
            </h2>

            <div className="space-y-2">
              {SORT_OPTIONS.map((opt) => {
                const selected = sortBy === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => {
                      setSortBy(opt.value);
                      setSortSheetOpen(false);
                    }}
                    className={`w-full flex items-center justify-between px-4 py-3 rounded-2xl border text-start transition ${
                      selected
                        ? "bg-[#ECFCCB] border-[#84CC16] text-[#365314] dark:bg-[#C7F636]/[0.12] dark:border-[#C7F636]/45 dark:text-white"
                        : "bg-[#F8FAFC] border-[#E2E8F0] text-[#334155] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#D1D5DB]"
                    }`}
                  >
                    <div>
                      <div className="text-sm font-bold">{opt.label}</div>
                      <div className="text-[11px] text-[#64748B] dark:text-[#8A909B]">
                        {opt.hint}
                      </div>
                    </div>
                    {selected && (
                      <span className="w-6 h-6 rounded-full bg-[#C7F636] text-[#0B0C0E] flex items-center justify-center">
                        <Check className="w-3.5 h-3.5" strokeWidth={2.6} />
                      </span>
                    )}
                  </button>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* Venue Detail & Slot Booking Modal/Sheet */}
      <VenueBookingSheet
        venue={selectedVenue}
        onClose={() => setSelectedVenue(null)}
      />
    </div>
  );
}

export default function ExplorePage() {
  return (
    <Suspense
      fallback={
        <div className="flex-1 bg-[#F6F8FB] dark:bg-[#0B0C0E] p-4 space-y-4">
          <div className="h-12 rounded-full bg-white dark:bg-[#15171C] animate-pulse" />
          <div className="h-44 rounded-[22px] bg-white dark:bg-[#14161A] animate-pulse" />
          <div className="h-56 rounded-[22px] bg-white dark:bg-[#14161A] animate-pulse" />
        </div>
      }
    >
      <ExploreContent />
    </Suspense>
  );
}
