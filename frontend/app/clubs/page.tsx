"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  Calendar,
  Check,
  ChevronLeft,
  MapPin,
  Search,
  Users,
  X,
} from "lucide-react";
import { useHealmo } from "@/components/HealmoProvider";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import { toPersianDigits } from "@/lib/persian";
import type { Club } from "@/lib/types";

const CLUB_SPORTS = ["همه", "پدل", "دویدن", "فوتسال", "یوگا و تندرستی", "تنیس"];

export default function ClubsPage() {
  const { showToast } = useHealmo();

  const [query, setQuery] = useState<string>("");
  const [debouncedQuery, setDebouncedQuery] = useState<string>("");
  const [sport, setSport] = useState<string>("همه");
  const [clubs, setClubs] = useState<Club[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [togglingId, setTogglingId] = useState<number | null>(null);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setDebouncedQuery(query.trim());
    }, 220);
    return () => window.clearTimeout(timer);
  }, [query]);

  const loadClubs = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await healmoApi.getClubs({
        q: debouncedQuery || undefined,
        sport: sport === "همه" ? undefined : sport,
      });
      setClubs(data.clubs);
    } catch {
      // Handled via healmoApi fallback
    } finally {
      setLoading(false);
    }
  }, [debouncedQuery, sport]);

  useEffect(() => {
    void loadClubs();
  }, [loadClubs]);

  const handleToggleJoin = async (club: Club) => {
    setTogglingId(club.id);
    try {
      const { data } = await healmoApi.toggleJoinClub(club.id);
      setClubs((prev) =>
        prev.map((item) => (item.id === club.id ? data.club : item))
      );
      showToast(data.message, data.joined ? "success" : "info");
    } catch (err) {
      if (err instanceof ApiError) {
        showToast(err.message, "error");
      } else {
        showToast("خطا در تغییر وضعیت عضویت باشگاه.", "error");
      }
    } finally {
      setTogglingId(null);
    }
  };

  return (
    <div className="flex-1 flex flex-col bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent pb-28 lg:pb-12">
      {/* Header */}
      <header className="sticky top-0 z-20 bg-[#F6F8FB]/95 dark:bg-[#0B0C0E]/95 lg:bg-transparent lg:dark:bg-transparent lg:static backdrop-blur-xl lg:backdrop-blur-none px-4 lg:px-8 pt-5 lg:pt-7 pb-3 border-b border-[#E2E8F0] dark:border-white/[0.06] lg:border-b-0">
        <div className="max-w-6xl mx-auto">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <Link
                href="/"
                aria-label="بازگشت به خانه"
                className="lg:hidden w-8 h-8 rounded-full bg-white border border-[#E2E8F0] hover:bg-slate-50 flex items-center justify-center text-[#0F172A] transition dark:bg-white/[0.05] dark:border-white/10 dark:text-white dark:hover:bg-white/[0.1]"
              >
                <ChevronLeft className="w-5 h-5 rtl:-scale-x-100" />
              </Link>
              <div>
                <h1 className="text-lg lg:text-2xl font-extrabold text-[#0F172A] dark:text-white">
                  باشگاه‌ها
                </h1>
                <p className="text-[11px] lg:text-xs text-[#64748B] dark:text-[#8A909B]">
                  گروه‌های ورزشی هفتگی و حلقه‌های تمرینی
                </p>
              </div>
            </div>

            <span className="rounded-full bg-white border border-[#E2E8F0] px-3 py-1 text-xs font-bold text-[#0F172A] dark:bg-[#15171D] dark:border-white/[0.08] dark:text-white">
              {toPersianDigits(clubs.length)} باشگاه
            </span>
          </div>

          <div className="mt-3.5 flex flex-col md:flex-row md:items-center gap-3">
            {/* Search */}
            <div className="flex-1 h-11 rounded-full bg-white border border-[#E2E8F0] shadow-sm px-3.5 flex items-center gap-2 focus-within:border-[#65A30D] transition dark:bg-[#15171C] dark:border-white/[0.08] dark:focus-within:border-[#C7F636]/55">
              <Search className="w-4 h-4 text-[#64748B] dark:text-[#8A909B] shrink-0" />
              <input
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="جست‌وجوی باشگاه، محله یا رشته..."
                className="w-full bg-transparent text-xs text-[#0F172A] dark:text-white placeholder:text-[#64748B] dark:placeholder:text-[#8A909B] focus:outline-none"
              />
              {query && (
                <button
                  type="button"
                  onClick={() => setQuery("")}
                  aria-label="پاک کردن"
                  className="w-6 h-6 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center dark:bg-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
                >
                  <X className="w-3.5 h-3.5" />
                </button>
              )}
            </div>

            {/* Sport Filter Chips */}
            <div className="flex gap-1.5 overflow-x-auto no-scrollbar -mx-4 px-4 md:mx-0 md:px-0 pb-1 md:pb-0">
              {CLUB_SPORTS.map((item) => (
                <button
                  key={item}
                  type="button"
                  onClick={() => setSport(item)}
                  className={`shrink-0 h-8 px-3.5 rounded-full text-xs font-semibold transition ${
                    sport === item
                      ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                      : "bg-white border border-[#E2E8F0] text-[#475569] hover:text-[#0F172A] dark:bg-[#15171D] dark:border-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
                  }`}
                >
                  {item}
                </button>
              ))}
            </div>
          </div>
        </div>
      </header>

      {/* Clubs Responsive Grid */}
      <div className="w-full max-w-6xl mx-auto px-4 lg:px-8 pt-4">
        {loading ? (
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
            {[1, 2, 3].map((s) => (
              <div
                key={s}
                className="h-64 rounded-[22px] bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.06]"
              />
            ))}
          </div>
        ) : clubs.length === 0 ? (
          <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-6 text-center space-y-2 dark:bg-[#14161A] dark:border-white/[0.07]">
            <p className="text-sm font-bold text-[#0F172A] dark:text-white">
              باشگاهی با این مشخصات پیدا نشد
            </p>
            <button
              type="button"
              onClick={() => {
                setQuery("");
                setSport("همه");
              }}
              className="h-9 px-4 rounded-full bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold"
            >
              نمایش همه باشگاه‌ها
            </button>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
            {clubs.map((club) => (
              <article
                key={club.id}
                className="rounded-[22px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden flex flex-col justify-between dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none"
              >
                <div>
                  <div className="relative h-36 w-full overflow-hidden bg-slate-100 dark:bg-[#181B22]">
                    <img
                      src={resolveImageUrl(club.image_url, "activity", club.sport)}
                      alt={club.name}
                      className="w-full h-full object-cover"
                    />
                    <div
                      aria-hidden="true"
                      className="absolute inset-0 bg-gradient-to-t from-slate-900/80 via-slate-900/30 to-black/25 dark:from-[#14161A] dark:via-[#14161A]/35"
                    />
                    <div className="absolute top-3 start-3 flex items-center gap-1.5">
                      <span className="rounded-full bg-[#0B0C0E]/80 backdrop-blur-md border border-white/15 px-2.5 py-0.5 text-[11px] font-bold text-white">
                        {club.sport}
                      </span>
                      <span className="rounded-full bg-[#0B0C0E]/75 backdrop-blur-md px-2.5 py-0.5 text-[10.5px] text-slate-200">
                        {club.level_label}
                      </span>
                    </div>
                    <div className="absolute bottom-2.5 end-3 rounded-full bg-[#0B0C0E]/80 backdrop-blur-md border border-white/15 px-2.5 py-1 text-[11px] font-semibold text-white inline-flex items-center gap-1">
                      <Users className="w-3.5 h-3.5 text-[#C7F636]" />
                      <span>{toPersianDigits(club.members_count)} عضو</span>
                    </div>
                  </div>

                  <div className="p-4 space-y-2.5">
                    <div>
                      <h2 className="text-[15px] font-bold text-[#0F172A] dark:text-white">
                        {club.name}
                      </h2>
                      <p className="text-xs text-[#475569] dark:text-[#9CA3AF] mt-1 leading-relaxed">
                        {club.description}
                      </p>
                    </div>

                    <div className="space-y-1 text-xs text-[#64748B] dark:text-[#8A909B]">
                      <div className="flex items-center gap-1.5">
                        <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                        <span>{club.city}</span>
                      </div>
                      <div className="flex items-center gap-1.5">
                        <Calendar className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                        <span>{toPersianDigits(club.schedule_label)}</span>
                      </div>
                    </div>
                  </div>
                </div>

                <div className="px-4 pb-4 pt-2 border-t border-[#E2E8F0] dark:border-white/[0.06] flex justify-end">
                  <button
                    type="button"
                    disabled={togglingId === club.id}
                    onClick={() => handleToggleJoin(club)}
                    className={`h-9 px-4 rounded-full text-xs font-extrabold inline-flex items-center gap-1.5 transition active:scale-95 disabled:opacity-55 ${
                      club.is_joined
                        ? "bg-[#ECFCCB] text-[#3F6212] border border-[#BEF264] hover:bg-[#D9F99D] dark:bg-[#C7F636]/15 dark:text-[#C7F636] dark:border-[#C7F636]/40 dark:hover:bg-[#C7F636]/25"
                        : "bg-[#C7F636] text-[#0B0C0E] shadow-sm hover:brightness-95"
                    }`}
                  >
                    {club.is_joined ? (
                      <>
                        <Check className="w-3.5 h-3.5" strokeWidth={2.6} />
                        <span>عضو هستید</span>
                      </>
                    ) : togglingId === club.id ? (
                      <span>...</span>
                    ) : (
                      <span>عضویت در باشگاه</span>
                    )}
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
