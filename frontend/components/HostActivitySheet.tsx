"use client";

import React, { useEffect, useState } from "react";
import { Calendar, Clock, MapPin, Sparkles, Users, X } from "lucide-react";
import { ApiError, healmoApi } from "@/lib/api";
import {
  CITY_OPTIONS,
  SPORT_FILTER_OPTIONS,
  toPersianDigits,
} from "@/lib/persian";
import { useHealmo } from "./HealmoProvider";

const HOST_SPORTS = SPORT_FILTER_OPTIONS.filter((s) => s !== "همه");
const LEVELS = ["همه سطوح", "مقدماتی", "سطح متوسط", "سطح پیشرفته"];

export function HostActivitySheet() {
  const {
    hostModalOpen,
    closeHostModal,
    activeCity,
    notifyActivityCreated,
    showToast,
  } = useHealmo();

  const defaultCity =
    activeCity && activeCity !== "همه شهرها" ? activeCity : "تهران، سعادت‌آباد";

  const [title, setTitle] = useState("");
  const [sport, setSport] = useState("پدل");
  const [dateLabel, setDateLabel] = useState("پنج‌شنبه ۱۵ آذر");
  const [timeLabel, setTimeLabel] = useState("۱۹:۰۰ تا ۲۰:۳۰");
  const [venueName, setVenueName] = useState("مجموعه پدل و تنیس سعادت‌آباد");
  const [city, setCity] = useState(defaultCity);
  const [priceToman, setPriceToman] = useState("250000");
  const [maxParticipants, setMaxParticipants] = useState("4");
  const [levelLabel, setLevelLabel] = useState("سطح متوسط");
  const [description, setDescription] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (hostModalOpen) {
      setCity(defaultCity);
      setError(null);
    }
  }, [hostModalOpen, defaultCity]);

  if (!hostModalOpen) return null;

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);

    if (!title.trim()) {
      setError("لطفاً عنوان رویداد را وارد کنید.");
      return;
    }
    if (!venueName.trim()) {
      setError("نام مجموعه یا محل برگزاری الزامی است.");
      return;
    }

    const parsedPrice = Math.max(0, Number.parseInt(priceToman || "0", 10) || 0);
    const rawMax = maxParticipants.trim();
    const parsedMax = rawMax === "" ? 4 : Number.parseInt(rawMax, 10);
    if (Number.isNaN(parsedMax) || parsedMax < 1 || parsedMax > 200) {
      setError("ظرفیت شرکت‌کنندگان باید بین ۱ تا ۲۰۰ نفر باشد.");
      return;
    }

    setSubmitting(true);
    try {
      const { data } = await healmoApi.createActivity({
        title: title.trim(),
        sport,
        date_label: dateLabel.trim(),
        time_label: timeLabel.trim(),
        venue_name: venueName.trim(),
        city: city.trim(),
        price_toman: parsedPrice,
        max_participants: parsedMax,
        level_label: levelLabel,
        description: description.trim(),
      });

      notifyActivityCreated(data.activity);
      showToast(data.message || "فعالیت جدید با موفقیت ثبت شد.", "success");
      setTitle("");
      setDescription("");
      closeHostModal();
    } catch (err) {
      if (err instanceof ApiError) {
        setError(err.message);
      } else {
        setError("ثبت فعالیت انجام نشد. دوباره تلاش کنید.");
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/65 backdrop-blur-sm md:p-4"
      onClick={closeHostModal}
      role="dialog"
      aria-modal="true"
      aria-label="میزبانی فعالیت جدید"
    >
      <div
        className="w-full max-w-[520px] max-h-[90dvh] overflow-y-auto rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] p-5 pb-8 md:pb-6 shadow-2xl dark:bg-[#13151A] dark:border-white/10"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="w-10 h-1 rounded-full bg-slate-200 dark:bg-white/15 mx-auto mb-4 md:hidden" />

        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-2.5">
            <span className="w-9 h-9 rounded-2xl bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/15 dark:text-[#C7F636] flex items-center justify-center">
              <Sparkles className="w-[18px] h-[18px]" />
            </span>
            <div>
              <h2 className="text-base font-bold text-[#0F172A] dark:text-white">
                میزبانی فعالیت جدید
              </h2>
              <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
                دورهمی یا مسابقه بسازید تا دیگران به شما بپیوندند
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={closeHostModal}
            aria-label="بستن"
            className="w-8 h-8 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center dark:bg-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          {error && (
            <div className="rounded-2xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs text-rose-700 dark:bg-rose-500/15 dark:border-rose-500/30 dark:text-rose-200">
              {error}
            </div>
          )}

          <div>
            <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
              عنوان رویداد
            </label>
            <input
              type="text"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="مثلاً: بازی پدل شبانه سعادت‌آباد"
              className="w-full h-11 rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] px-3.5 text-sm text-[#0F172A] placeholder:text-[#94A3B8] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:placeholder:text-[#6B7280] dark:focus:border-[#C7F636]/60"
            />
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
              رشته ورزشی
            </label>
            <div className="flex flex-wrap gap-1.5">
              {HOST_SPORTS.map((item) => (
                <button
                  key={item}
                  type="button"
                  onClick={() => setSport(item)}
                  className={`px-3 py-1.5 rounded-full text-xs font-medium transition ${
                    sport === item
                      ? "bg-[#C7F636] text-[#0B0C0E] font-bold"
                      : "bg-[#F1F5F9] text-[#475569] border border-[#E2E8F0] hover:text-[#0F172A] dark:bg-[#1A1D24] dark:text-[#9CA3AF] dark:border-white/[0.06] dark:hover:text-white"
                  }`}
                >
                  {item}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="flex items-center gap-1.5 text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                <Calendar className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                تاریخ
              </label>
              <input
                type="text"
                value={dateLabel}
                onChange={(e) => setDateLabel(e.target.value)}
                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
              />
            </div>
            <div>
              <label className="flex items-center gap-1.5 text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                <Clock className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                ساعت
              </label>
              <input
                type="text"
                value={timeLabel}
                onChange={(e) => setTimeLabel(e.target.value)}
                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
              />
            </div>
          </div>

          <div>
            <label className="flex items-center gap-1.5 text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
              <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
              نام مجموعه یا محل برگزاری
            </label>
            <input
              type="text"
              value={venueName}
              onChange={(e) => setVenueName(e.target.value)}
              className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
            />
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                شهر و محله
              </label>
              <select
                value={city}
                onChange={(e) => setCity(e.target.value)}
                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 text-xs text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
              >
                {CITY_OPTIONS.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                سطح بازی
              </label>
              <select
                value={levelLabel}
                onChange={(e) => setLevelLabel(e.target.value)}
                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 text-xs text-[#0F172A] focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
              >
                {LEVELS.map((lvl) => (
                  <option key={lvl} value={lvl}>
                    {lvl}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <div>
              <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                هزینه هر نفر (تومان)
              </label>
              <input
                type="number"
                dir="ltr"
                min={0}
                step={10000}
                value={priceToman}
                onChange={(e) => setPriceToman(e.target.value)}
                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] text-start focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
              />
              <span className="text-[10.5px] text-[#64748B] dark:text-[#8A909B] mt-1 block">
                {Number(priceToman) > 0
                  ? `${toPersianDigits(
                      Number(priceToman).toLocaleString("en-US").replace(/,/g, "٬")
                    )} تومان`
                  : "رایگان"}
              </span>
            </div>
            <div>
              <label className="flex items-center gap-1.5 text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
                <Users className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
                حداکثر ظرفیت (نفر)
              </label>
              <input
                type="number"
                dir="ltr"
                min={2}
                max={200}
                value={maxParticipants}
                onChange={(e) => setMaxParticipants(e.target.value)}
                className="w-full h-10 rounded-xl bg-[#F8FAFC] border border-[#E2E8F0] px-3 text-xs text-[#0F172A] text-start focus:outline-none focus:border-[#65A30D] dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:focus:border-[#C7F636]/60"
              />
              <span className="text-[10.5px] text-[#64748B] dark:text-[#8A909B] mt-1 block">
                ظرفیت کل: {toPersianDigits(maxParticipants || "4")} نفر
              </span>
            </div>
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#334155] dark:text-[#D1D5DB] mb-1.5">
              توضیحات تکمیلی (اختیاری)
            </label>
            <textarea
              rows={2}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="نکات مربوط به تجهیزات، توپ، یا سطح هماهنگی..."
              className="w-full rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 text-xs text-[#0F172A] placeholder:text-[#94A3B8] focus:outline-none focus:border-[#65A30D] resize-none dark:bg-[#1A1D24] dark:border-white/[0.08] dark:text-white dark:placeholder:text-[#6B7280] dark:focus:border-[#C7F636]/60"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full h-12 rounded-full bg-[#C7F636] text-[#0B0C0E] font-extrabold text-sm shadow-lime hover:brightness-95 active:scale-[0.99] transition disabled:opacity-60"
          >
            {submitting ? "در حال ثبت رویداد..." : "ثبت و انتشار رویداد"}
          </button>
        </form>
      </div>
    </div>
  );
}
