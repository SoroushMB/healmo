"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import { Bell, Home, Search, User } from "lucide-react";
import { toPersianDigits } from "@/lib/persian";
import { useHealmo } from "./HealmoProvider";

const NAV_ITEMS = [
  { href: "/", label: "خانه", icon: Home },
  { href: "/explore", label: "کاوش", icon: Search },
  { href: "/notifications", label: "اعلان‌ها", icon: Bell },
  { href: "/profile", label: "پروفایل", icon: User },
] as const;

export function BottomNav() {
  const pathname = usePathname();
  const { unreadCount } = useHealmo();

  return (
    <nav
      aria-label="ناوبری اصلی موبایل"
      className="lg:hidden fixed bottom-0 inset-x-0 z-40 max-w-[480px] md:max-w-3xl mx-auto bg-white/95 backdrop-blur-xl border-t border-[#E2E8F0] px-2 pt-2 pb-[max(0.65rem,env(safe-area-inset-bottom))] dark:bg-[#101216]/95 dark:border-white/[0.08] transition-colors"
    >
      <div className="grid grid-cols-4 items-center gap-1">
        {NAV_ITEMS.map((item) => {
          const isActive =
            item.href === "/"
              ? pathname === "/"
              : pathname.startsWith(item.href);
          const Icon = item.icon;
          const isNotif = item.href === "/notifications";

          return (
            <Link
              key={item.href}
              href={item.href}
              aria-current={isActive ? "page" : undefined}
              className={`relative flex flex-col items-center justify-center gap-1 py-1.5 rounded-2xl transition-colors ${
                isActive
                  ? "text-[#3F6212] dark:text-[#C7F636]"
                  : "text-[#64748B] hover:text-[#0F172A] dark:text-[#8A909B] dark:hover:text-white/90"
              }`}
            >
              {isActive && (
                <span
                  aria-hidden="true"
                  className="absolute -top-2 w-9 h-[3px] rounded-full bg-[#84CC16] dark:bg-[#C7F636] shadow-[0_0_12px_rgba(132,204,22,0.55)]"
                />
              )}

              <div className="relative flex items-center justify-center">
                <Icon
                  className="w-[22px] h-[22px]"
                  strokeWidth={isActive ? 2.3 : 1.9}
                />
                {isNotif && unreadCount > 0 && (
                  <span
                    dir="ltr"
                    className="absolute -top-1.5 -end-3 min-w-[20px] h-[17px] px-1.5 rounded-full bg-[#C7F636] text-[#0B0C0E] text-[10px] font-extrabold leading-none flex items-center justify-center shadow-sm ring-2 ring-white dark:ring-[#101216]"
                  >
                    {toPersianDigits(unreadCount > 99 ? "۹۹+" : unreadCount)}
                  </span>
                )}
              </div>

              <span
                className={`text-[11px] leading-tight ${
                  isActive
                    ? "font-extrabold text-[#3F6212] dark:text-[#C7F636]"
                    : "font-medium"
                }`}
              >
                {item.label}
              </span>
            </Link>
          );
        })}
      </div>
    </nav>
  );
}
