"use client";

import React, { useEffect, useState } from "react";
import {
  Calendar,
  CheckCircle2,
  Clock,
  MapPin,
  Sparkles,
  Star,
  X,
} from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import { resolveImageUrl } from "@/lib/assets";
import {
  BOOKING_DATE_OPTIONS,
  formatPersianDecimal,
  formatToman,
  toPersianDigits,
} from "@/lib/persian";
import type { Venue } from "@/lib/types";
import { useHealmo } from "./HealmoProvider";
import { SportIcon } from "./SportIcon";

interface VenueBookingSheetProps {
  venue: Venue | null;
  onClose: () => void;
}

export function VenueBookingSheet({ venue, onClose }: VenueBookingSheetProps) {
  const { setUnreadCount, showToast } = useHealmo();

  const [detailVenue, setDetailVenue] = useState<Venue | null>(venue);
  const [selectedDate, setSelectedDate] = useState<string>(
    BOOKING_DATE_OPTIONS[0].value
  );
  const [bookedSlots, setBookedSlots] = useState<string[]>([]);
  const [selectedSlot, setSelectedSlot] = useState<string>("");
  const [notes, setNotes] = useState<string>("");
  const [loadingSlots, setLoadingSlots] = useState<boolean>(false);
  const [submitting, setSubmitting] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [confirmedMsg, setConfirmedMsg] = useState<string | null>(null);

  useEffect(() => {
    if (!venue) {
      setDetailVenue(null);
      return;
    }
    setDetailVenue(venue);
    setSelectedSlot("");
    setNotes("");
    setError(null);
    setConfirmedMsg(null);
  }, [venue]);

  useEffect(() => {
    if (!venue) return;
    let active = true;
    setLoadingSlots(true);
    setError(null);

    healmoApi
      .getVenueById(venue.id, selectedDate)
      .then(({ data }) => {
        if (!active) return;
        setDetailVenue(data.venue);
        setBookedSlots(data.booked_slots || []);
        setSelectedSlot((prev) =>
          (data.booked_slots || []).includes(prev) ? "" : prev
        );
      })
      .catch((err) => {
        if (!active) return;
        if (err instanceof ApiError) {
          setError(err.message);
        }
      })
      .finally(() => {
        if (active) setLoadingSlots(false);
      });

    return () => {
      active = false;
    };
  }, [venue, selectedDate]);

  if (!venue || !detailVenue) return null;

  const handleBook = async () => {
    if (!selectedSlot) {
      setError("لطفاً یکی از بازه‌های زمانی آزاد را انتخاب کنید.");
      return;
    }

    setSubmitting(true);
    setError(null);
    try {
      const { data } = await healmoApi.createBooking({
        venue_id: detailVenue.id,
        slot_label: selectedSlot,
        booking_date: selectedDate,
        notes: notes.trim(),
      });

      setBookedSlots((prev) => Array.from(new Set([...prev, selectedSlot])));
      setSelectedSlot("");
      setNotes("");
      setConfirmedMsg(
        `نوبت ${toPersianDigits(data.booking.slot_label)} برای تاریخ ${toPersianDigits(
          data.booking.booking_date
        )} با موفقیت رزرو شد.`
      );
      setUnreadCount((c) => c + 1);
      showToast(data.message || "رزرو با موفقیت ثبت شد.", "success");
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("ثبت رزرو با خطا مواجه شد.");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/65 backdrop-blur-sm md:p-4"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={`جزئیات و رزرو ${detailVenue.name}`}
    >
      <div
        className="w-full max-w-[540px] max-h-[90dvh] overflow-y-auto rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] shadow-2xl pb-8 md:pb-6 dark:bg-[#13151A] dark:border-white/10"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Top Cover Image */}
        <div className="relative h-52 w-full overflow-hidden">
          <img
            src={resolveImageUrl(detailVenue.image_url, "venue")}
            alt={detailVenue.name}
            className="w-full h-full object-cover"
          />
          <div
            aria-hidden="true"
            className="absolute inset-0 bg-gradient-to-t from-slate-900/85 via-slate-900/35 to-black/30 dark:from-[#13151A] dark:via-[#13151A]/35"
          />
          <button
            type="button"
            onClick={onClose}
            aria-label="بستن"
            className="absolute top-4 end-4 w-9 h-9 rounded-full bg-[#0B0C0E]/75 backdrop-blur-md border border-white/15 text-white flex items-center justify-center hover:bg-[#0B0C0E]"
          >
            <X className="w-4 h-4" />
          </button>

          <div className="absolute bottom-3 start-4 end-4 flex items-end justify-between gap-2">
            <div>
              <h2 className="text-lg font-extrabold text-white leading-snug">
                {detailVenue.name}
              </h2>
              <p className="text-xs text-slate-200 flex items-center gap-1 mt-0.5">
                <MapPin className="w-3.5 h-3.5 text-[#C7F636] shrink-0" />
                {detailVenue.city} • {toPersianDigits(detailVenue.distance_label)}
              </p>
            </div>
            <div className="rounded-full bg-[#0B0C0E]/85 backdrop-blur-md border border-white/15 px-2.5 py-1 flex items-center gap-1 shrink-0">
              <Star className="w-3.5 h-3.5 text-[#FACC15] fill-[#FACC15]" />
              <span className="text-xs font-bold text-white">
                {formatPersianDecimal(detailVenue.rating)}
              </span>
              <span className="text-[10.5px] text-slate-300">
                ({toPersianDigits(detailVenue.reviews_count)})
              </span>
            </div>
          </div>
        </div>

        <div className="px-5 pt-4 space-y-4">
          {/* Address & Hours */}
          <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3.5 space-y-2 dark:bg-[#1A1D24] dark:border-white/[0.06]">
            <p className="text-xs text-[#334155] dark:text-[#D1D5DB] leading-relaxed">
              {detailVenue.description}
            </p>
            <div className="pt-2 border-t border-[#E2E8F0] dark:border-white/[0.06] flex flex-col gap-1.5 text-xs text-[#475569] dark:text-[#9CA3AF]">
              <div className="flex items-center gap-1.5">
                <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                <span>{toPersianDigits(detailVenue.address)}</span>
              </div>
              <div className="flex items-center gap-1.5">
                <Clock className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                <span>ساعات کاری: {toPersianDigits(detailVenue.open_hours)}</span>
              </div>
            </div>
          </div>

          {/* Sports & Facilities */}
          <div className="space-y-2">
            <div className="flex flex-wrap gap-1.5">
              {detailVenue.sports.map((sport) => (
                <span
                  key={sport}
                  className="inline-flex items-center gap-1.5 rounded-full bg-[#F1F5F9] border border-[#E2E8F0] px-2.5 py-1 text-[11px] font-medium text-[#0F172A] dark:bg-[#1C2029] dark:border-white/[0.07] dark:text-white"
                >
                  <SportIcon sport={sport} className="w-3.5 h-3.5" />
                  {sport}
                </span>
              ))}
            </div>
            {detailVenue.facilities.length > 0 && (
              <div className="flex flex-wrap gap-1.5">
                {detailVenue.facilities.map((facility) => (
                  <span
                    key={facility}
                    className="inline-flex items-center gap-1 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-2.5 py-0.5 text-[10.5px] font-semibold text-[#3F6212] dark:bg-[#C7F636]/10 dark:border-[#C7F636]/20 dark:text-[#C7F636]"
                  >
                    <Sparkles className="w-3 h-3" />
                    {facility}
                  </span>
                ))}
              </div>
            )}
          </div>

          {/* Date Selector */}
          <div>
            <h3 className="text-xs font-bold text-[#0F172A] dark:text-white flex items-center gap-1.5 mb-2">
              <Calendar className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
              انتخاب تاریخ رزرو
            </h3>
            <div className="grid grid-cols-4 gap-2">
              {BOOKING_DATE_OPTIONS.map((opt) => {
                const active = selectedDate === opt.value;
                return (
                  <button
                    key={opt.value}
                    type="button"
                    onClick={() => setSelectedDate(opt.value)}
                    className={`rounded-2xl py-2 px-1.5 text-center border transition ${
                      active
                        ? "bg-[#C7F636] text-[#0B0C0E] border-[#84CC16] font-bold"
                        : "bg-[#F8FAFC] text-[#334155] border-[#E2E8F0] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:text-[#D1D5DB] dark:border-white/[0.06] dark:hover:border-white/20"
                    }`}
                  >
                    <div className="text-[10.5px] opacity-80">{opt.dayName}</div>
                    <div className="text-xs font-bold mt-0.5">{opt.shortLabel}</div>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Time Slots */}
          <div>
            <div className="flex items-center justify-between mb-2">
              <h3 className="text-xs font-bold text-[#0F172A] dark:text-white flex items-center gap-1.5">
                <Clock className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                سانس‌های موجود ({toPersianDigits(selectedDate)})
              </h3>
              {loadingSlots && (
                <span className="text-[11px] text-[#64748B] dark:text-[#8A909B]">
                  در حال بررسی...
                </span>
              )}
            </div>

            <div className="grid grid-cols-2 gap-2">
              {detailVenue.available_slots.map((slot) => {
                const isBooked = bookedSlots.includes(slot);
                const isSelected = selectedSlot === slot;
                return (
                  <button
                    key={slot}
                    type="button"
                    disabled={isBooked || loadingSlots}
                    onClick={() => setSelectedSlot(slot)}
                    className={`h-11 rounded-2xl px-3 border text-xs font-semibold flex items-center justify-between transition ${
                      isBooked
                        ? "bg-slate-100 border-[#E2E8F0] text-[#94A3B8] dark:bg-white/[0.03] dark:border-white/[0.04] dark:text-[#6B7280] cursor-not-allowed line-through"
                        : isSelected
                        ? "bg-[#ECFCCB] border-[#65A30D] text-[#365314] dark:bg-[#C7F636]/15 dark:border-[#C7F636] dark:text-[#C7F636]"
                        : "bg-[#F8FAFC] border-[#E2E8F0] text-[#0F172A] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-white dark:hover:border-white/20"
                    }`}
                  >
                    <span>{toPersianDigits(slot)}</span>
                    <span className="text-[10px]">
                      {isBooked ? "رزرو شده" : isSelected ? "انتخاب شد" : "آزاد"}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Notes */}
          <div>
            <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
              یادداشت رزرو (اختیاری)
            </label>
            <input
              type="text"
              value={notes}
              onChange={(e) => setNotes(e.target.value)}
              placeholder="مثلاً: نیاز به اجاره دو عدد راکت"
              className="w-full h-10 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-xs text-[#0F172A] placeholder:text-[#94A3B8] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.07] dark:text-white dark:placeholder:text-[#6B7280] dark:focus:border-[#C7F636]/60"
            />
          </div>

          {error && (
            <div className="rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-200">
              {error}
            </div>
          )}

          {confirmedMsg && (
            <div className="rounded-2xl bg-[#ECFCCB] border border-[#BEF264] px-3.5 py-2.5 text-xs text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636] flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 shrink-0" />
              <span>{confirmedMsg}</span>
            </div>
          )}

          {/* Price + Confirm CTA */}
          <div className="pt-2 flex items-center justify-between gap-3">
            <div>
              <span className="text-[11px] text-[#64748B] dark:text-[#8A909B] block">
                هزینه رزرو هر سانس
              </span>
              <span className="text-sm font-extrabold text-[#3F6212] dark:text-[#C7F636]">
                {formatToman(detailVenue.price_from_toman)}
              </span>
            </div>
            <button
              type="button"
              disabled={!selectedSlot || submitting}
              onClick={handleBook}
              className="flex-1 max-w-[215px] h-12 rounded-full bg-[#C7F636] text-[#0B0C0E] font-extrabold text-sm shadow-lime hover:brightness-95 active:scale-[0.99] transition disabled:opacity-45 disabled:shadow-none"
            >
              {submitting ? "در حال ثبت..." : "ثبت رزرو"}
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
