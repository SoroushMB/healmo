"use client";

import React from "react";
import { Moon, Sun } from "lucide-react";
import { useHealmo } from "./HealmoProvider";

interface ThemeToggleProps {
  variant?: "segmented" | "pill" | "icon";
  className?: string;
}

export function ThemeToggle({
  variant = "segmented",
  className = "",
}: ThemeToggleProps) {
  const { theme, setTheme, toggleTheme } = useHealmo();

  if (variant === "icon") {
    const isDark = theme === "dark";
    return (
      <button
        type="button"
        onClick={toggleTheme}
        aria-label={isDark ? "تغییر به حالت روشن" : "تغییر به حالت تیره"}
        className={`w-9 h-9 rounded-full border border-[#E2E8F0] bg-[#F8FAFC] text-[#0F172A] hover:border-[#84CC16] active:scale-95 transition flex items-center justify-center dark:border-white/10 dark:bg-[#1A1D24] dark:text-white ${className}`}
      >
        {isDark ? (
          <Sun className="w-4 h-4 text-[#C7F636]" />
        ) : (
          <Moon className="w-4 h-4 text-[#3F6212]" />
        )}
      </button>
    );
  }

  if (variant === "pill") {
    const isDark = theme === "dark";
    return (
      <button
        type="button"
        onClick={toggleTheme}
        aria-label={isDark ? "تغییر به حالت روشن" : "تغییر به حالت تیره"}
        className={`inline-flex items-center gap-1.5 rounded-full border border-[#E2E8F0] bg-white/90 px-3 py-1.5 text-xs font-bold text-[#0F172A] shadow-sm hover:bg-slate-50 active:scale-95 transition dark:border-white/15 dark:bg-[#161922]/90 dark:text-white dark:hover:bg-[#1E222E] ${className}`}
      >
        {isDark ? (
          <>
            <Sun className="w-3.5 h-3.5 text-[#C7F636]" />
            <span>حالت روشن</span>
          </>
        ) : (
          <>
            <Moon className="w-3.5 h-3.5 text-[#3F6212]" />
            <span>حالت تیره</span>
          </>
        )}
      </button>
    );
  }

  return (
    <div
      role="group"
      aria-label="انتخاب پوسته ظاهری"
      className={`grid grid-cols-2 gap-1 rounded-2xl bg-[#F1F5F9] p-1 border border-[#E2E8F0] dark:bg-[#14161D] dark:border-white/[0.08] ${className}`}
    >
      <button
        type="button"
        onClick={() => setTheme("light")}
        className={`h-8 rounded-xl text-xs font-bold inline-flex items-center justify-center gap-1.5 transition active:scale-[0.98] ${
          theme === "light"
            ? "bg-white text-[#0F172A] shadow-sm border border-[#E2E8F0]"
            : "text-[#64748B] hover:text-[#0F172A] dark:text-[#9CA3AF] dark:hover:text-white"
        }`}
      >
        <Sun className="w-3.5 h-3.5 text-amber-500" />
        <span>روشن</span>
      </button>
      <button
        type="button"
        onClick={() => setTheme("dark")}
        className={`h-8 rounded-xl text-xs font-bold inline-flex items-center justify-center gap-1.5 transition active:scale-[0.98] ${
          theme === "dark"
            ? "bg-[#1F2430] text-[#C7F636] shadow-sm border border-white/10"
            : "text-[#64748B] hover:text-[#0F172A] dark:text-[#9CA3AF] dark:hover:text-white"
        }`}
      >
        <Moon className="w-3.5 h-3.5" />
        <span>تیره</span>
      </button>
    </div>
  );
}
