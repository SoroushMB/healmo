"use client";

import React from "react";
import { Calendar, Check, MapPin, Users } from "lucide-react";
import { resolveImageUrl } from "@/lib/assets";
import { toPersianDigits } from "@/lib/persian";
import type { Activity } from "@/lib/types";

interface ActivityCardProps {
  activity: Activity;
  onToggleJoin: (activity: Activity) => void;
  joining?: boolean;
  variant?: "carousel" | "list" | "grid";
}

const AVATAR_TONES = [
  "bg-indigo-500 text-white",
  "bg-emerald-500 text-[#0B0C0E]",
  "bg-amber-400 text-[#0B0C0E]",
  "bg-purple-500 text-white",
];

export function ActivityCard({
  activity,
  onToggleJoin,
  joining = false,
  variant = "carousel",
}: ActivityCardProps) {
  const isFull =
    !activity.is_joined &&
    activity.participants_count >= activity.max_participants;
  const imgSrc = resolveImageUrl(activity.image_url, "activity", activity.sport);
  const dotCount = Math.min(3, Math.max(1, activity.participants_count));

  const containerLayout =
    variant === "carousel"
      ? "w-[80%] min-w-[274px] max-w-[308px] md:w-full md:min-w-0 md:max-w-none shrink-0 snap-start"
      : "w-full";

  return (
    <article
      className={`rounded-[22px] bg-white border border-[#E2E8F0] shadow-cardLight overflow-hidden flex flex-col transition hover:border-[#84CC16]/60 dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none dark:hover:border-white/[0.16] ${containerLayout}`}
    >
      {/* Top Illustrated Artwork + Floating White Price Pill */}
      <div
        className={`relative w-full overflow-hidden bg-slate-100 dark:bg-[#181B22] ${
          variant === "carousel" ? "h-[144px]" : "h-[160px]"
        }`}
      >
        <img
          src={imgSrc}
          alt={activity.title}
          className="w-full h-full object-cover"
        />
        <div
          aria-hidden="true"
          className="absolute inset-0 bg-gradient-to-t from-slate-900/70 via-transparent to-black/25 dark:from-[#14161A]/80"
        />

        {/* Top-Start Sport & Level Badge */}
        <div className="absolute top-2.5 start-2.5 flex items-center gap-1.5">
          <span className="rounded-full bg-[#0B0C0E]/75 backdrop-blur-md border border-white/15 px-2.5 py-0.5 text-[10.5px] font-semibold text-white">
            {activity.sport}
          </span>
          {activity.level_label && (
            <span className="rounded-full bg-[#0B0C0E]/65 backdrop-blur-md px-2 py-0.5 text-[10px] text-[#E2E8F0]">
              {activity.level_label}
            </span>
          )}
        </div>

        {/* Floating White Price Pill overlapping bottom-end corner */}
        <div className="absolute bottom-2.5 end-2.5 rounded-full bg-white text-[#0B0C0E] px-3 py-1 text-[11px] font-extrabold shadow-[0_6px_20px_rgba(0,0,0,0.28)]">
          {toPersianDigits(activity.price_label)}
        </div>
      </div>

      {/* Card Body */}
      <div className="p-3.5 pt-3 flex-1 flex flex-col justify-between gap-2.5">
        <div className="space-y-1.5">
          <h3 className="text-[14.5px] font-bold text-[#0F172A] dark:text-white leading-snug line-clamp-1">
            {activity.title}
          </h3>

          <div className="flex items-center gap-1.5 text-xs text-[#475569] dark:text-[#9CA3AF]">
            <Calendar className="w-3.5 h-3.5 text-[#64748B] dark:text-[#8A909B] shrink-0" />
            <span className="line-clamp-1">
              {toPersianDigits(activity.date_label)} •{" "}
              {toPersianDigits(activity.time_label)}
            </span>
          </div>

          <div className="flex items-center gap-1.5 text-xs text-[#475569] dark:text-[#9CA3AF]">
            <MapPin className="w-3.5 h-3.5 text-[#64748B] dark:text-[#8A909B] shrink-0" />
            <span className="line-clamp-1">{activity.venue_name}</span>
          </div>
        </div>

        {/* Participant Dots + Interactive Join Button */}
        <div className="pt-2.5 border-t border-[#E2E8F0] dark:border-white/[0.06] flex items-center justify-between gap-2">
          <div className="flex items-center gap-2 min-w-0">
            <div className="flex items-center -space-x-2 space-x-reverse">
              {Array.from({ length: dotCount }).map((_, idx) => (
                <span
                  key={idx}
                  className={`w-6 h-6 rounded-full ring-2 ring-white dark:ring-[#14161A] flex items-center justify-center text-[10px] font-bold ${
                    AVATAR_TONES[idx % AVATAR_TONES.length]
                  }`}
                >
                  {idx === 0 ? "آ" : idx === 1 ? "س" : "پ"}
                </span>
              ))}
            </div>
            <span className="text-[11px] text-[#475569] dark:text-[#9CA3AF] flex items-center gap-1 truncate">
              <Users className="w-3 h-3 text-[#64748B] dark:text-[#8A909B] shrink-0" />
              {toPersianDigits(activity.participants_count)} از{" "}
              {toPersianDigits(activity.max_participants)} نفر
            </span>
          </div>

          <button
            type="button"
            disabled={joining || isFull}
            onClick={() => onToggleJoin(activity)}
            className={`shrink-0 h-8 px-3.5 rounded-full text-xs font-bold flex items-center gap-1 transition active:scale-95 disabled:opacity-50 ${
              activity.is_joined
                ? "bg-[#ECFCCB] text-[#3F6212] border border-[#BEF264] hover:bg-[#D9F99D] dark:bg-[#C7F636]/15 dark:text-[#C7F636] dark:border-[#C7F636]/40 dark:hover:bg-[#C7F636]/25"
                : isFull
                ? "bg-slate-100 text-[#64748B] dark:bg-white/[0.07] dark:text-[#8A909B] cursor-not-allowed"
                : "bg-[#C7F636] text-[#0B0C0E] hover:brightness-95 shadow-sm"
            }`}
          >
            {activity.is_joined ? (
              <>
                <Check className="w-3.5 h-3.5" strokeWidth={2.6} />
                <span>ثبت‌نام شده</span>
              </>
            ) : isFull ? (
              <span>تکمیل ظرفیت</span>
            ) : joining ? (
              <span>...</span>
            ) : (
              <span>پیوستن</span>
            )}
          </button>
        </div>
      </div>
    </article>
  );
}
