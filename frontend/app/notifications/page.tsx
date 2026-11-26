"use client";

import React, { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import {
  Award,
  Bell,
  CalendarCheck,
  CheckCheck,
  ChevronLeft,
  Clock,
  MapPin,
  Shield,
  Sparkles,
  TrendingUp,
  Users,
} from "lucide-react";
import { useHealmo } from "@/components/HealmoProvider";
import { ApiError, healmoApi } from "@/lib/api";
import { toPersianDigits } from "@/lib/persian";
import type { Notification } from "@/lib/types";

function NotificationTypeIcon({ type }: { type: string }) {
  const baseClass = "w-[18px] h-[18px]";
  switch (type) {
    case "reminder":
      return <Clock className={`${baseClass} text-amber-500 dark:text-amber-300`} />;
    case "badge":
      return <Award className={`${baseClass} text-[#4D7C0F] dark:text-[#C7F636]`} />;
    case "standing":
      return <TrendingUp className={`${baseClass} text-emerald-600 dark:text-emerald-400`} />;
    case "club":
      return <Users className={`${baseClass} text-sky-600 dark:text-sky-400`} />;
    case "booking":
      return <CalendarCheck className={`${baseClass} text-purple-600 dark:text-purple-300`} />;
    case "venue":
      return <MapPin className={`${baseClass} text-rose-500 dark:text-rose-300`} />;
    case "stats":
      return <Sparkles className={`${baseClass} text-[#4D7C0F] dark:text-[#C7F636]`} />;
    case "system":
      return <Shield className={`${baseClass} text-indigo-600 dark:text-indigo-300`} />;
    default:
      return <Bell className={`${baseClass} text-[#4D7C0F] dark:text-[#C7F636]`} />;
  }
}

export default function NotificationsPage() {
  const { unreadCount, setUnreadCount, showToast } = useHealmo();

  const [tab, setTab] = useState<"all" | "unread">("all");
  const [notifications, setNotifications] = useState<Notification[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [markingAll, setMarkingAll] = useState<boolean>(false);

  const loadNotifications = useCallback(async () => {
    setLoading(true);
    try {
      const { data } = await healmoApi.getNotifications(tab === "unread");
      setNotifications(data.notifications);
      setUnreadCount(data.unread_count);
    } catch {
      // Handled via healmoApi fallback
    } finally {
      setLoading(false);
    }
  }, [tab, setUnreadCount]);

  useEffect(() => {
    void loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (notif: Notification) => {
    if (notif.is_read) return;
    try {
      const { data } = await healmoApi.markNotificationRead(notif.id);
      setUnreadCount(data.unread_count);
      setNotifications((prev) =>
        tab === "unread"
          ? prev.filter((item) => item.id !== notif.id)
          : prev.map((item) =>
              item.id === notif.id ? data.notification : item
            )
      );
    } catch (err) {
      if (err instanceof ApiError) {
        showToast(err.message, "error");
      }
    }
  };

  const handleMarkAllRead = async () => {
    if (unreadCount === 0) return;
    setMarkingAll(true);
    try {
      const { data } = await healmoApi.markAllNotificationsRead();
      setUnreadCount(data.unread_count);
      setNotifications((prev) =>
        tab === "unread"
          ? []
          : prev.map((item) => ({ ...item, is_read: true }))
      );
      showToast(data.message || "همه اعلان‌ها خوانده شد.", "success");
    } catch (err) {
      if (err instanceof ApiError) {
        showToast(err.message, "error");
      }
    } finally {
      setMarkingAll(false);
    }
  };

  return (
    <div className="flex-1 flex flex-col bg-[#F6F8FB] dark:bg-[#0B0C0E] lg:bg-transparent lg:dark:bg-transparent pb-28 lg:pb-12">
      {/* Header */}
      <header className="sticky top-0 z-20 bg-[#F6F8FB]/95 dark:bg-[#0B0C0E]/95 lg:bg-transparent lg:dark:bg-transparent lg:static backdrop-blur-xl lg:backdrop-blur-none px-4 lg:px-8 pt-5 lg:pt-7 pb-3 border-b border-[#E2E8F0] dark:border-white/[0.06] lg:border-b-0">
        <div className="max-w-4xl mx-auto">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <Link
                href="/"
                aria-label="بازگشت به خانه"
                className="lg:hidden w-8 h-8 rounded-full bg-white border border-[#E2E8F0] hover:bg-slate-50 flex items-center justify-center text-[#0F172A] transition dark:bg-white/[0.05] dark:border-white/10 dark:text-white dark:hover:bg-white/[0.1]"
              >
                <ChevronLeft className="w-5 h-5 rtl:-scale-x-100" />
              </Link>
              <div className="flex items-center gap-2.5">
                <h1 className="text-lg lg:text-2xl font-extrabold text-[#0F172A] dark:text-white">
                  اعلان‌ها
                </h1>
                {unreadCount > 0 ? (
                  <span className="rounded-full bg-[#C7F636] text-[#0B0C0E] px-2.5 py-0.5 text-[11px] font-extrabold">
                    {toPersianDigits(unreadCount)} خوانده‌نشده
                  </span>
                ) : (
                  <span className="rounded-full bg-white border border-[#E2E8F0] text-[#64748B] px-2.5 py-0.5 text-[11px] font-medium dark:bg-white/[0.07] dark:border-transparent dark:text-[#9CA3AF]">
                    همه خوانده شد
                  </span>
                )}
              </div>
            </div>

            <button
              type="button"
              disabled={unreadCount === 0 || markingAll}
              onClick={handleMarkAllRead}
              className="inline-flex items-center gap-1 rounded-full bg-white border border-[#E2E8F0] px-3.5 py-1.5 text-xs font-bold text-[#3F6212] hover:border-[#84CC16] disabled:opacity-40 transition dark:bg-[#15171D] dark:border-white/[0.08] dark:text-[#C7F636] dark:hover:border-[#C7F636]/40"
            >
              <CheckCheck className="w-3.5 h-3.5" />
              <span>خواندن همه</span>
            </button>
          </div>

          {/* Filter Tabs */}
          <div className="grid grid-cols-2 gap-2 mt-3.5 max-w-md p-1 rounded-full bg-white border border-[#E2E8F0] dark:bg-[#14161A] dark:border-white/[0.06]">
            <button
              type="button"
              onClick={() => setTab("all")}
              className={`h-8 rounded-full text-xs font-bold transition ${
                tab === "all"
                  ? "bg-[#C7F636] text-[#0B0C0E]"
                  : "text-[#64748B] hover:text-[#0F172A] dark:text-[#9CA3AF] dark:hover:text-white"
              }`}
            >
              همه
            </button>
            <button
              type="button"
              onClick={() => setTab("unread")}
              className={`h-8 rounded-full text-xs font-bold transition ${
                tab === "unread"
                  ? "bg-[#C7F636] text-[#0B0C0E]"
                  : "text-[#64748B] hover:text-[#0F172A] dark:text-[#9CA3AF] dark:hover:text-white"
              }`}
            >
              خوانده‌نشده ({toPersianDigits(unreadCount)})
            </button>
          </div>
        </div>
      </header>

      {/* Notification Cards */}
      <div className="w-full max-w-4xl mx-auto px-4 lg:px-8 pt-4 space-y-2.5">
        {loading ? (
          [1, 2, 3, 4].map((s) => (
            <div
              key={s}
              className="h-24 rounded-2xl bg-white border border-[#E2E8F0] animate-pulse dark:bg-[#14161A] dark:border-white/[0.06]"
            />
          ))
        ) : notifications.length === 0 ? (
          <div className="rounded-[22px] bg-white border border-[#E2E8F0] p-8 text-center space-y-2 mt-4 shadow-cardLight dark:bg-[#14161A] dark:border-white/[0.07] dark:shadow-none">
            <div className="w-12 h-12 rounded-2xl bg-[#ECFCCB] text-[#3F6212] mx-auto flex items-center justify-center dark:bg-[#C7F636]/[0.12] dark:text-[#C7F636]">
              <CheckCheck className="w-6 h-6" />
            </div>
            <h2 className="text-sm font-bold text-[#0F172A] dark:text-white">
              اعلان خوانده‌نشده‌ای باقی نمانده است
            </h2>
            <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
              وقتی در رویدادی شرکت کنید یا رزروی انجام دهید، اعلان جدید اینجا نمایش داده می‌شود.
            </p>
          </div>
        ) : (
          notifications.map((notif) => (
            <button
              key={notif.id}
              type="button"
              onClick={() => handleMarkRead(notif)}
              className={`w-full rounded-2xl p-4 text-start border transition flex items-start gap-3 ${
                notif.is_read
                  ? "bg-white/75 border-[#E2E8F0] opacity-80 dark:bg-[#121418] dark:border-white/[0.05]"
                  : "bg-white border-[#84CC16] shadow-cardLight hover:border-[#65A30D] dark:bg-[#161920] dark:border-[#C7F636]/25 dark:shadow-none dark:hover:border-[#C7F636]/50"
              }`}
            >
              <div
                className={`w-10 h-10 rounded-2xl shrink-0 flex items-center justify-center ${
                  notif.is_read
                    ? "bg-[#F1F5F9] dark:bg-white/[0.05]"
                    : "bg-[#ECFCCB] dark:bg-[#1F2430]"
                }`}
              >
                <NotificationTypeIcon type={notif.type} />
              </div>

              <div className="flex-1 min-w-0">
                <div className="flex items-center justify-between gap-2">
                  <h3 className="text-[13.5px] font-bold text-[#0F172A] dark:text-white line-clamp-1">
                    {notif.title}
                  </h3>
                  <div className="flex items-center gap-1.5 shrink-0">
                    <span className="text-[10.5px] text-[#64748B] dark:text-[#8A909B]">
                      {toPersianDigits(notif.time_label)}
                    </span>
                    {!notif.is_read && (
                      <span
                        aria-label="خوانده‌نشده"
                        className="w-2.5 h-2.5 rounded-full bg-[#84CC16] dark:bg-[#C7F636] shadow-[0_0_8px_rgba(132,204,22,0.75)]"
                      />
                    )}
                  </div>
                </div>
                <p className="text-xs text-[#475569] dark:text-[#A1A7B3] leading-relaxed mt-1">
                  {toPersianDigits(notif.message)}
                </p>
              </div>
            </button>
          ))
        )}
      </div>
    </div>
  );
}
