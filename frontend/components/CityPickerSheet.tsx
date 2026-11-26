"use client";

import { Check, MapPin, X } from "lucide-react";
import { CITY_OPTIONS } from "@/lib/persian";
import { useHealmo } from "./HealmoProvider";

export function CityPickerSheet() {
  const { cityPickerOpen, closeCityPicker, activeCity, setActiveCity, showToast } =
    useHealmo();

  if (!cityPickerOpen) return null;

  const options = ["همه شهرها", ...CITY_OPTIONS];

  const handleSelect = (city: string) => {
    setActiveCity(city);
    closeCityPicker();
    showToast(`محدوده مکانی به «${city}» تغییر یافت.`, "info");
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end md:items-center justify-center bg-black/60 backdrop-blur-sm md:p-4"
      onClick={closeCityPicker}
      role="dialog"
      aria-modal="true"
      aria-label="انتخاب شهر و محله"
    >
      <div
        className="w-full max-w-[460px] rounded-t-[28px] md:rounded-[28px] bg-white border border-[#E2E8F0] p-5 pb-8 md:pb-6 shadow-2xl dark:bg-[#13151A] dark:border-white/10"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="w-10 h-1 rounded-full bg-slate-200 dark:bg-white/15 mx-auto mb-4 md:hidden" />

        <div className="flex items-center justify-between mb-4">
          <div className="flex items-center gap-2">
            <span className="w-8 h-8 rounded-full bg-[#ECFCCB] text-[#3F6212] dark:bg-[#C7F636]/15 dark:text-[#C7F636] flex items-center justify-center">
              <MapPin className="w-4 h-4" />
            </span>
            <div>
              <h2 className="text-base font-bold text-[#0F172A] dark:text-white">
                انتخاب شهر و محدوده
              </h2>
              <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
                نمایش رویدادها و مجموعه‌های ورزشی نزدیک شما
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={closeCityPicker}
            aria-label="بستن"
            className="w-8 h-8 rounded-full bg-[#F1F5F9] text-[#475569] hover:text-[#0F172A] flex items-center justify-center dark:bg-white/[0.06] dark:text-[#9CA3AF] dark:hover:text-white"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="grid grid-cols-1 gap-2 max-h-[55vh] overflow-y-auto pe-1">
          {options.map((city) => {
            const selected = activeCity === city;
            return (
              <button
                key={city}
                type="button"
                onClick={() => handleSelect(city)}
                className={`w-full flex items-center justify-between px-4 py-3 rounded-2xl border text-start transition ${
                  selected
                    ? "bg-[#ECFCCB] border-[#84CC16] text-[#365314] dark:bg-[#C7F636]/[0.12] dark:border-[#C7F636]/45 dark:text-white"
                    : "bg-[#F8FAFC] border-[#E2E8F0] text-[#334155] hover:border-[#CBD5E1] dark:bg-[#1A1D24] dark:border-white/[0.06] dark:text-[#D1D5DB] dark:hover:border-white/15"
                }`}
              >
                <div className="flex items-center gap-2.5">
                  <MapPin
                    className={`w-4 h-4 ${
                      selected
                        ? "text-[#4D7C0F] dark:text-[#C7F636]"
                        : "text-[#64748B] dark:text-[#8A909B]"
                    }`}
                  />
                  <span className="text-sm font-semibold">{city}</span>
                </div>
                {selected && (
                  <span className="w-6 h-6 rounded-full bg-[#C7F636] text-[#0B0C0E] flex items-center justify-center">
                    <Check className="w-3.5 h-3.5" strokeWidth={2.8} />
                  </span>
                )}
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}
