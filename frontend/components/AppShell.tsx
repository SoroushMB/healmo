"use client";

import React, { useEffect } from "react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import {
  Activity,
  Bell,
  Home,
  LogOut,
  MapPin,
  Plus,
  Search,
  Stethoscope,
  Trophy,
  User as UserIcon,
  Users,
  WifiOff,
  X,
} from "lucide-react";
import { resolveImageUrl } from "@/lib/assets";
import { toPersianDigits } from "@/lib/persian";
import { AuthExperience } from "./AuthExperience";
import { BottomNav } from "./BottomNav";
import { CityPickerSheet } from "./CityPickerSheet";
import { useHealmo } from "./HealmoProvider";
import { HealmoLogo } from "./HealmoLogo";
import { HostActivitySheet } from "./HostActivitySheet";
import { ThemeToggle } from "./ThemeToggle";

const DESKTOP_NAV_ITEMS = [
  { href: "/", label: "خانه", icon: Home },
  { href: "/explore", label: "کاوش و رزرو", icon: Search },
  { href: "/performance", label: "تمرین و تحلیل", icon: Activity },
  { href: "/care", label: "پزشک و تجهیزات", icon: Stethoscope },
  { href: "/standings", label: "رده‌بندی", icon: Trophy },
  { href: "/clubs", label: "باشگاه‌ها", icon: Users },
  { href: "/notifications", label: "اعلان‌ها", icon: Bell },
  { href: "/profile", label: "پروفایل", icon: UserIcon },
] as const;

export function AppShell({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const {
    authStatus,
    needsSurvey,
    resurveyOpen,
    user,
    activeCity,
    unreadCount,
    cartCount,
    isOffline,
    offlineDismissed,
    dismissOfflineBanner,
    toast,
    openCityPicker,
    openHostModal,
    logout,
  } = useHealmo();

  const isAuthPage = pathname.startsWith("/auth");

  // Sync URL cleanly when gated
  useEffect(() => {
    if (authStatus === "unauthenticated" && !isAuthPage) {
      router.replace("/auth");
    }
  }, [authStatus, isAuthPage, router]);

  const toastPortal = toast ? (
    <div className="fixed bottom-24 lg:bottom-6 inset-x-0 lg:inset-x-auto lg:end-6 z-[60] max-w-[440px] mx-auto px-4 lg:px-0 pointer-events-none flex justify-center lg:justify-end">
      <div
        role="status"
        className={`pointer-events-auto rounded-full px-4 py-2.5 text-xs font-bold shadow-xl border backdrop-blur-xl transition-all ${
          toast.tone === "error"
            ? "bg-rose-600 border-rose-500 text-white dark:bg-rose-950/95 dark:border-rose-500/40 dark:text-rose-100"
            : toast.tone === "info"
            ? "bg-white/95 border-[#E2E8F0] text-[#0F172A] dark:bg-[#1A1D24]/95 dark:border-[#C7F636]/35 dark:text-white"
            : "bg-[#C7F636] border-[#84CC16] text-[#0B0C0E]"
        }`}
      >
        {toast.message}
      </div>
    </div>
  ) : null;

  // Loading Splash while checking GET /api/auth/me
  if (authStatus === "checking") {
    return (
      <div className="min-h-[100dvh] bg-[#F6F8FB] text-[#0F172A] dark:bg-[#050608] dark:text-white flex flex-col items-center justify-center p-6 gap-4">
        <HealmoLogo variant="full" />
        <div className="flex items-center gap-2 text-xs font-semibold text-[#64748B] dark:text-[#9CA3AF]">
          <span className="w-2.5 h-2.5 rounded-full bg-[#84CC16] dark:bg-[#C7F636] animate-ping" />
          <span>در حال بررسی نشست کاربری...</span>
        </div>
        {toastPortal}
      </div>
    );
  }

  // Forced Auth Gate (Unauthenticated OR New Sign-Up Onboarding Survey OR Profile Re-Survey)
  if (authStatus === "unauthenticated" || needsSurvey || resurveyOpen) {
    return (
      <>
        <AuthExperience forceSurveyMode={needsSurvey || resurveyOpen} />
        {toastPortal}
      </>
    );
  }

  // Fallback guard when visiting /auth while already authenticated & surveyed
  if (isAuthPage) {
    return (
      <>
        {children}
        {toastPortal}
      </>
    );
  }

  return (
    <div className="relative min-h-[100dvh] bg-[#F6F8FB] text-[#0F172A] dark:bg-[#050608] dark:text-white overflow-x-clip transition-colors duration-200">
      {/* Subtle Desktop Ambient Glow */}
      <div
        aria-hidden="true"
        className="pointer-events-none fixed inset-0 hidden lg:block overflow-hidden"
      >
        <div className="absolute -top-36 start-1/3 w-[620px] h-[360px] rounded-full bg-[#0066FF]/[0.05] dark:bg-[#2432A8]/20 blur-[140px]" />
        <div className="absolute bottom-0 end-1/4 w-[420px] h-[320px] rounded-full bg-[#C7F636]/[0.12] dark:bg-[#C7F636]/[0.05] blur-[150px]" />
      </div>

      <div className="relative z-10 min-h-[100dvh] flex flex-col lg:flex-row">
        {/* Sticky RTL Start-Side Desktop Sidebar Navigation */}
        <aside
          aria-label="ناوبری دسکتاپ"
          className="hidden lg:flex lg:flex-col lg:w-[272px] lg:shrink-0 lg:sticky lg:top-0 lg:h-[100dvh] bg-white/95 dark:bg-[#0E1015]/95 backdrop-blur-xl border-e border-[#E2E8F0] dark:border-white/[0.07] px-4 py-5 justify-between gap-4 overflow-y-auto"
        >
          <div className="space-y-5">
            {/* Brand Header */}
            <div className="flex items-center justify-between px-1">
              <Link href="/" className="focus:outline-none">
                <HealmoLogo variant="full" />
              </Link>
            </div>

            {/* User Summary Mini-Card */}
            <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 space-y-2.5 dark:bg-[#151820] dark:border-white/[0.07]">
              <div className="flex items-center gap-2.5">
                <div className="w-10 h-10 rounded-full overflow-hidden ring-2 ring-[#C7F636]/70 bg-slate-200 dark:bg-[#1E2450] shrink-0">
                  <img
                    src={resolveImageUrl(user?.avatar_url, "avatar")}
                    alt={user?.full_name || "کاربر هیلمو"}
                    className="w-full h-full object-cover"
                  />
                </div>
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-extrabold text-[#0F172A] dark:text-white truncate">
                    {user?.full_name || "کاربر هیلمو"}
                  </div>
                  {user?.email && (
                    <div className="text-[11px] text-[#64748B] dark:text-[#8A909B] truncate">
                      <bdi dir="ltr">{user.email}</bdi>
                    </div>
                  )}
                </div>
              </div>

              <button
                type="button"
                onClick={openCityPicker}
                className="w-full h-8 rounded-xl bg-white border border-[#E2E8F0] px-2.5 text-[11px] font-semibold text-[#475569] hover:border-[#84CC16] hover:text-[#0F172A] flex items-center justify-between gap-1.5 transition dark:bg-[#1B1F2A] dark:border-white/[0.07] dark:text-[#D1D5DB] dark:hover:border-[#C7F636]/50"
              >
                <span className="flex items-center gap-1.5 truncate">
                  <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                  <span className="truncate">{activeCity}</span>
                </span>
                <span className="text-[10px] font-bold text-[#3F6212] dark:text-[#C7F636] shrink-0">
                  تغییر
                </span>
              </button>
            </div>

            {/* Primary Navigation Links */}
            <nav className="space-y-1">
              {DESKTOP_NAV_ITEMS.map((item) => {
                const isActive =
                  item.href === "/"
                    ? pathname === "/"
                    : pathname.startsWith(item.href);
                const Icon = item.icon;
                const isNotif = item.href === "/notifications";
                const isCare = item.href === "/care";

                return (
                  <Link
                    key={item.href}
                    href={item.href}
                    aria-current={isActive ? "page" : undefined}
                    className={`h-11 px-3.5 rounded-2xl border flex items-center justify-between gap-2 text-xs transition ${
                      isActive
                        ? "bg-[#ECFCCB] border-[#BEF264] text-[#365314] font-extrabold shadow-sm dark:bg-[#C7F636]/15 dark:border-[#C7F636]/35 dark:text-[#C7F636]"
                        : "border-transparent text-[#475569] hover:bg-[#F1F5F9] hover:text-[#0F172A] font-semibold dark:text-[#9CA3AF] dark:hover:bg-white/[0.05] dark:hover:text-white"
                    }`}
                  >
                    <span className="flex items-center gap-2.5">
                      <Icon
                        className="w-[18px] h-[18px]"
                        strokeWidth={isActive ? 2.3 : 1.9}
                      />
                      <span>{item.label}</span>
                    </span>

                    {isNotif && unreadCount > 0 && (
                      <span
                        dir="ltr"
                        className="min-w-[22px] h-5 px-1.5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-[10px] font-extrabold flex items-center justify-center"
                      >
                        {toPersianDigits(unreadCount > 99 ? "۹۹+" : unreadCount)}
                      </span>
                    )}
                    {isCare && cartCount > 0 && (
                      <span
                        dir="ltr"
                        className="min-w-[22px] h-5 px-1.5 rounded-full bg-[#0F172A] text-white dark:bg-[#C7F636] dark:text-[#0B0C0E] text-[10px] font-extrabold flex items-center justify-center"
                      >
                        {toPersianDigits(cartCount > 99 ? "۹۹+" : cartCount)}
                      </span>
                    )}
                  </Link>
                );
              })}
            </nav>
          </div>

          {/* Sidebar Footer Actions */}
          <div className="space-y-3 pt-3 border-t border-[#E2E8F0] dark:border-white/[0.07]">
            <div>
              <span className="block text-[10.5px] font-bold text-[#64748B] dark:text-[#8A909B] mb-1.5 px-1">
                پوسته ظاهری
              </span>
              <ThemeToggle variant="segmented" />
            </div>

            <button
              type="button"
              onClick={openHostModal}
              className="w-full h-11 rounded-2xl bg-[#C7F636] text-[#0B0C0E] text-xs font-extrabold shadow-lime hover:brightness-95 active:scale-[0.98] transition inline-flex items-center justify-center gap-1.5"
            >
              <Plus className="w-4 h-4" strokeWidth={2.6} />
              <span>میزبانی رویداد</span>
            </button>

            <button
              type="button"
              onClick={() => void logout()}
              className="w-full h-10 rounded-2xl border border-[#E2E8F0] text-xs font-bold text-rose-600 hover:bg-rose-50 transition inline-flex items-center justify-center gap-1.5 dark:border-white/[0.07] dark:text-rose-400 dark:hover:bg-rose-500/10"
            >
              <LogOut className="w-3.5 h-3.5" />
              <span>خروج از حساب</span>
            </button>
          </div>
        </aside>

        {/* Responsive Content Canvas (Mobile Frame < lg, Full Wide Canvas on lg:) */}
        <div className="flex-1 min-w-0 max-w-[480px] md:max-w-3xl lg:max-w-none mx-auto lg:mx-0 w-full min-h-[100dvh] bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent shadow-sm md:shadow-xl lg:shadow-none md:border-x md:border-[#E2E8F0] dark:md:border-white/[0.07] lg:border-x-0 flex flex-col">
          {/* Compact Mobile Top Header Strip (< lg) */}
          <header className="lg:hidden sticky top-0 z-30 bg-white/90 dark:bg-[#0E1015]/90 backdrop-blur-xl border-b border-[#E2E8F0] dark:border-white/[0.07] px-3.5 py-2.5 flex items-center justify-between gap-2">
            <Link href="/" className="shrink-0 focus:outline-none">
              <HealmoLogo variant="small" />
            </Link>

            <div className="flex items-center gap-1.5 min-w-0">
              <button
                type="button"
                onClick={openCityPicker}
                className="h-9 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] px-2.5 text-[11px] font-bold text-[#0F172A] hover:border-[#84CC16] inline-flex items-center gap-1 min-w-0 max-w-[138px] dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
              >
                <MapPin className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636] shrink-0" />
                <span className="truncate">{activeCity}</span>
              </button>

              <Link
                href="/notifications"
                aria-label="اعلان‌ها"
                className="relative w-9 h-9 rounded-full bg-[#F8FAFC] border border-[#E2E8F0] text-[#0F172A] hover:border-[#84CC16] flex items-center justify-center shrink-0 dark:bg-[#1A1D24] dark:border-white/10 dark:text-white"
              >
                <Bell className="w-4 h-4" />
                {unreadCount > 0 && (
                  <span
                    dir="ltr"
                    className="absolute -top-1 -end-1 min-w-[17px] h-[17px] px-1 rounded-full bg-[#C7F636] text-[#0B0C0E] text-[9.5px] font-extrabold flex items-center justify-center ring-2 ring-white dark:ring-[#0E1015]"
                  >
                    {toPersianDigits(unreadCount > 99 ? "۹۹+" : unreadCount)}
                  </span>
                )}
              </Link>

              <ThemeToggle variant="icon" />
            </div>
          </header>

          {/* Subtle Dismissible Offline Preview Pill */}
          {isOffline && !offlineDismissed && (
            <div className="sticky top-0 z-40 px-3 lg:px-8 pt-2 pb-1">
              <div className="max-w-6xl mx-auto flex items-center justify-between gap-2 rounded-full bg-amber-50/95 border border-amber-300 px-3 py-1.5 shadow-sm backdrop-blur-md dark:bg-[#191B22]/95 dark:border-amber-400/25">
                <div className="flex items-center gap-2 min-w-0">
                  <WifiOff className="w-3.5 h-3.5 text-amber-600 dark:text-amber-300 shrink-0" />
                  <p className="text-[10.5px] text-amber-900 dark:text-amber-100/95 leading-snug truncate">
                    حالت پیش‌نمایش آفلاین؛ برای ذخیره در{" "}
                    <bdi dir="ltr">SQLite</bdi> سرور <bdi dir="ltr">Go</bdi> را
                    روی پورت ۸۰۸۰ اجرا کنید
                  </p>
                </div>
                <button
                  type="button"
                  onClick={dismissOfflineBanner}
                  aria-label="بستن اعلان آفلاین"
                  className="w-5 h-5 rounded-full bg-amber-200/70 text-amber-900 hover:bg-amber-300/70 dark:bg-white/[0.07] dark:text-[#9CA3AF] dark:hover:text-white flex items-center justify-center shrink-0"
                >
                  <X className="w-3 h-3" />
                </button>
              </div>
            </div>
          )}

          <main className="flex-1 flex flex-col">{children}</main>

          <BottomNav />
        </div>
      </div>

      {toastPortal}
      <CityPickerSheet />
      <HostActivitySheet />
    </div>
  );
}
