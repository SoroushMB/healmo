"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { ChevronLeft, Crown, Medal, Trophy } from "lucide-react";
import { healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import { formatPersianNumber, toPersianDigits } from "@/lib/persian";
import type { Standing } from "@/lib/types";

const STANDING_SPORTS = ["همه", "پدل", "فوتسال", "تنیس", "اسکواش"];

export default function StandingsPage() {
  const [sport, setSport] = useState<string>("همه");
  const [standings, setStandings] = useState<Standing[]>([]);
  const [loading, setLoading] = useState<boolean>(true);

  const loadStandings = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await healmoApi.getStandings(
        sport === "همه" ? undefined : sport
      );
      setStandings(data.standings);
    } catch {
      // Handled via healmoApi fallback
    } finally {
      setLoading(false);
    }
  }, [sport]);

  useEffect(() => {
    void loadStandings();
  }, [loadStandings]);

  const topThree = standings.slice(0, 3);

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
                  رده‌بندی
                </h1>
                <p className="text-[11px] lg:text-xs text-[#64748B] dark:text-[#8A909B]">
                  جدول امتیازات فصل پاییز هیلمو
                </p>
              </div>
            </div>

            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-3 py-1 text-xs font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
              <Trophy className="w-3.5 h-3.5" />
              <span>{toPersianDigits(standings.length)} بازیکن</span>
            </span>
          </div>

          {/* Sport Filter Chips */}
          <div className="flex gap-1.5 overflow-x-auto no-scrollbar mt-3.5 -mx-4 px-4 lg:mx-0 lg:px-0 pb-1">
            {STANDING_SPORTS.map((item) => (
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
      </header>

      <div className="w-full max-w-6xl mx-auto px-4 lg:px-8 pt-4 space-y-6">
        {/* Top 3 Podium Cards */}
        {!loading && topThree.length > 0 && (
          <section className="grid grid-cols-3 gap-2.5 lg:gap-4">
            {topThree.map((player, index) => {
              const isFirst = index === 0;
              return (
                <div
                  key={player.id}
                  className={`rounded-2xl p-3.5 lg:p-5 border text-center flex flex-col items-center justify-between shadow-cardLight dark:shadow-none ${
                    player.is_current_user
                      ? "bg-[#ECFCCB]/70 border-[#84CC16] dark:bg-[#C7F636]/[0.12] dark:border-[#C7F636]/45"
                      : isFirst
                      ? "bg-gradient-to-b from-amber-50 to-white border-amber-300 dark:from-[#232049] dark:to-[#14161A] dark:border-amber-400/35"
                      : "bg-white border-[#E2E8F0] dark:bg-[#14161A] dark:border-white/[0.07]"
                  }`}
                >
                  <div className="flex items-center gap-1 text-[11px] lg:text-xs font-bold mb-2">
                    {isFirst ? (
                      <Crown className="w-4 h-4 text-amber-500 dark:text-amber-400" />
                    ) : (
                      <Medal className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                    )}
                    <span className="text-[#0F172A] dark:text-white">
                      رتبه {toPersianDigits(player.rank)}
                    </span>
                  </div>

                  <div
                    className={`w-12 h-12 lg:w-16 lg:h-16 rounded-full overflow-hidden flex items-center justify-center font-extrabold text-sm border-2 ${
                      player.is_current_user
                        ? "border-[#84CC16] dark:border-[#C7F636]"
                        : isFirst
                        ? "border-amber-400"
                        : "border-[#E2E8F0] dark:border-white/15"
                    } bg-[#F1F5F9] dark:bg-[#1E2230]`}
                  >
                    {player.avatar_url ? (
                      <img
                        src={resolveImageUrl(player.avatar_url, "avatar")}
                        alt={player.player_name}
                        className="w-full h-full object-cover"
                      />
                    ) : (
                      <span className="text-[#0F172A] dark:text-white">
                        {player.player_name.slice(0, 1)}
                      </span>
                    )}
                  </div>

                  <div className="mt-2.5">
                    <div className="text-xs lg:text-sm font-bold text-[#0F172A] dark:text-white line-clamp-1">
                      {player.player_name}
                    </div>
                    <div className="text-[10.5px] lg:text-xs text-[#3F6212] dark:text-[#C7F636] font-extrabold mt-0.5">
                      {formatPersianNumber(player.points)} امتیاز
                    </div>
                  </div>
                </div>
              );
            })}
          </section>
        )}

        {/* Desktop Leaderboard Table (md:) */}
        <section className="hidden md:block">
          {loading ? (
            <div className="space-y-2.5">
              {[1, 2, 3, 4, 5].map((s) => (
                <div
                  key={s}
                  className="h-16 rounded-2xl bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.06]"
                />
              ))}
            </div>
          ) : standings.length === 0 ? (
            <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-6 text-center text-xs text-[#64748B] dark:bg-[#14161A] dark:border-white/[0.07] dark:text-[#8A909B]">
              بازیکنی در این رشته ثبت نشده است.
            </div>
          ) : (
            <div className="rounded-[24px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none">
              <table className="w-full text-start border-collapse">
                <thead>
                  <tr className="border-b border-[#E2E8F0] bg-[#F8FAFC] text-[11.5px] font-bold text-[#64748B] dark:border-white/[0.07] dark:bg-[#181B22] dark:text-[#9CA3AF]">
                    <th className="py-3.5 px-4 text-start">رتبه</th>
                    <th className="py-3.5 px-4 text-start">بازیکن</th>
                    <th className="py-3.5 px-4 text-start">رشته</th>
                    <th className="py-3.5 px-4 text-start">شهر</th>
                    <th className="py-3.5 px-4 text-start">بازی / برد</th>
                    <th className="py-3.5 px-4 text-start">نرخ برد</th>
                    <th className="py-3.5 px-4 text-end">امتیاز</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E2E8F0] dark:divide-white/[0.06]">
                  {standings.map((row) => (
                    <tr
                      key={row.id}
                      className={
                        row.is_current_user
                          ? "bg-[#ECFCCB]/60 dark:bg-[#C7F636]/[0.08]"
                          : "hover:bg-[#F8FAFC] dark:hover:bg-white/[0.02]"
                      }
                    >
                      <td className="py-3.5 px-4">
                        <span
                          className={`w-7 h-7 rounded-full inline-flex items-center justify-center text-xs font-extrabold ${
                            row.rank === 1
                              ? "bg-amber-400 text-[#0B0C0E]"
                              : row.is_current_user
                              ? "bg-[#C7F636] text-[#0B0C0E]"
                              : "bg-[#F1F5F9] text-[#334155] dark:bg-white/[0.06] dark:text-[#D1D5DB]"
                          }`}
                        >
                          {toPersianDigits(row.rank)}
                        </span>
                      </td>
                      <td className="py-3.5 px-4">
                        <div className="flex items-center gap-2.5">
                          <div className="w-9 h-9 rounded-full overflow-hidden bg-[#F1F5F9] dark:bg-[#1D2230] border border-[#E2E8F0] dark:border-white/10 flex items-center justify-center shrink-0">
                            {row.avatar_url ? (
                              <img
                                src={resolveImageUrl(row.avatar_url, "avatar")}
                                alt={row.player_name}
                                className="w-full h-full object-cover"
                              />
                            ) : (
                              <span className="text-xs font-bold text-[#0F172A] dark:text-white">
                                {row.player_name.slice(0, 1)}
                              </span>
                            )}
                          </div>
                          <span className="text-sm font-bold text-[#0F172A] dark:text-white">
                            {row.player_name}
                          </span>
                          {row.is_current_user && (
                            <span className="rounded-full bg-[#C7F636] text-[#0B0C0E] px-2 py-0.5 text-[10px] font-extrabold">
                              شما
                            </span>
                          )}
                        </div>
                      </td>
                      <td className="py-3.5 px-4 text-xs font-semibold text-[#334155] dark:text-[#D1D5DB]">
                        {row.sport}
                      </td>
                      <td className="py-3.5 px-4 text-xs text-[#64748B] dark:text-[#8A909B]">
                        {row.city}
                      </td>
                      <td className="py-3.5 px-4 text-xs text-[#334155] dark:text-[#D1D5DB]">
                        {toPersianDigits(row.wins)} از{" "}
                        {toPersianDigits(row.matches_played)}
                      </td>
                      <td className="py-3.5 px-4">
                        <div className="flex items-center gap-2">
                          <div className="w-20 h-1.5 rounded-full bg-[#E2E8F0] dark:bg-white/10 overflow-hidden">
                            <div
                              className="h-full rounded-full bg-[#84CC16] dark:bg-[#C7F636]"
                              style={{ width: `${row.win_rate}%` }}
                            />
                          </div>
                          <span className="text-xs font-bold text-[#0F172A] dark:text-white">
                            {toPersianDigits(row.win_rate)}٪
                          </span>
                        </div>
                      </td>
                      <td className="py-3.5 px-4 text-end text-sm font-extrabold text-[#3F6212] dark:text-[#C7F636]">
                        {formatPersianNumber(row.points)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </section>

        {/* Mobile Standings Rows (< md) */}
        <section className="md:hidden space-y-2.5">
          {loading ? (
            [1, 2, 3, 4, 5].map((s) => (
              <div
                key={s}
                className="h-16 rounded-2xl bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.06]"
              />
            ))
          ) : standings.length === 0 ? (
            <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-6 text-center text-xs text-[#64748B] dark:bg-[#14161A] dark:border-white/[0.07] dark:text-[#8A909B]">
              بازیکنی در این رشته ثبت نشده است.
            </div>
          ) : (
            standings.map((row) => (
              <div
                key={row.id}
                className={`rounded-2xl p-3.5 border flex items-center justify-between gap-3 transition ${
                  row.is_current_user
                    ? "bg-[#ECFCCB]/75 border-[#84CC16] dark:bg-[#C7F636]/[0.12] dark:border-[#C7F636]/50"
                    : "bg-white border-[#E2E8F0] dark:bg-[#14161A] dark:border-white/[0.07]"
                }`}
              >
                <div className="flex items-center gap-3 min-w-0">
                  <span
                    className={`w-7 h-7 rounded-full flex items-center justify-center text-xs font-extrabold shrink-0 ${
                      row.rank === 1
                        ? "bg-amber-400 text-[#0B0C0E]"
                        : row.is_current_user
                        ? "bg-[#C7F636] text-[#0B0C0E]"
                        : "bg-[#F1F5F9] text-[#334155] dark:bg-white/[0.06] dark:text-[#D1D5DB]"
                    }`}
                  >
                    {toPersianDigits(row.rank)}
                  </span>

                  <div className="w-10 h-10 rounded-full overflow-hidden bg-[#F1F5F9] dark:bg-[#1D2230] border border-[#E2E8F0] dark:border-white/10 flex items-center justify-center shrink-0">
                    {row.avatar_url ? (
                      <img
                        src={resolveImageUrl(row.avatar_url, "avatar")}
                        alt={row.player_name}
                        className="w-full h-full object-cover"
                      />
                    ) : (
                      <span className="text-xs font-bold text-[#0F172A] dark:text-white">
                        {row.player_name.slice(0, 1)}
                      </span>
                    )}
                  </div>

                  <div className="min-w-0">
                    <div className="flex items-center gap-1.5">
                      <span className="text-sm font-bold text-[#0F172A] dark:text-white truncate">
                        {row.player_name}
                      </span>
                      {row.is_current_user && (
                        <span className="rounded-full bg-[#C7F636] text-[#0B0C0E] px-2 py-0.5 text-[10px] font-extrabold shrink-0">
                          شما
                        </span>
                      )}
                    </div>
                    <p className="text-[11px] text-[#64748B] dark:text-[#8A909B] truncate">
                      {row.sport} • {row.city}
                    </p>
                  </div>
                </div>

                <div className="text-end shrink-0">
                  <div className="text-sm font-extrabold text-[#3F6212] dark:text-[#C7F636]">
                    {formatPersianNumber(row.points)}
                  </div>
                  <div className="text-[10.5px] text-[#475569] dark:text-[#9CA3AF]">
                    {toPersianDigits(row.wins)} برد از{" "}
                    {toPersianDigits(row.matches_played)} ({toPersianDigits(row.win_rate)}٪)
                  </div>
                </div>
              </div>
            ))
          )}
        </section>
      </div>
    </div>
  );
}
