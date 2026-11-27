"use client";

import React, { useEffect, useMemo, useState } from "react";
import {
  Activity,
  Droplets,
  Flame,
  Footprints,
  HeartPulse,
  Moon,
  Mountain,
  Scale,
  Timer,
  TrendingUp,
} from "lucide-react";
import {
  formatDurationClock,
  formatPace,
  formatPersianDecimal,
  formatPersianNumber,
  toPersianDigits,
} from "@/lib/persian";
import type {
  ActivitySeriesPoint,
  ConsistencyDay,
  DailyHealthLog,
  HealthProfile,
  HeartRateZone,
  PerformanceRange,
  RoutePoint,
  SportBreakdownItem,
} from "@/lib/types";

function buildSmoothCubicPath(pts: Array<{ x: number; y: number }>): string {
  if (pts.length === 0) return "";
  if (pts.length === 1) return `M ${pts[0].x.toFixed(1)} ${pts[0].y.toFixed(1)}`;
  let d = `M ${pts[0].x.toFixed(1)} ${pts[0].y.toFixed(1)}`;
  for (let i = 0; i < pts.length - 1; i++) {
    const p0 = pts[i];
    const p1 = pts[i + 1];
    const cx = ((p0.x + p1.x) / 2).toFixed(1);
    d += ` C ${cx} ${p0.y.toFixed(1)}, ${cx} ${p1.y.toFixed(1)}, ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}`;
  }
  return d;
}

function MiniProgressRing({
  value,
  max,
  color,
  label,
  valueText,
  icon,
}: {
  value: number;
  max: number;
  color: string;
  label: string;
  valueText: string;
  icon: React.ReactNode;
}) {
  const ratio = Math.max(0, Math.min(1, value / Math.max(1, max)));
  const r = 21;
  const circ = 2 * Math.PI * r;
  const dashOffset = circ * (1 - ratio);

  return (
    <div className="rounded-2xl bg-[#F8FAFC] border border-[#E2E8F0] p-3 flex items-center gap-3 dark:bg-[#1A1D24] dark:border-white/[0.06]">
      <div className="relative w-12 h-12 shrink-0">
        <svg viewBox="0 0 52 52" className="w-full h-full -rotate-90">
          <circle
            cx="26"
            cy="26"
            r={r}
            fill="none"
            stroke="currentColor"
            className="text-[#E2E8F0] dark:text-white/10"
            strokeWidth="5"
          />
          <circle
            cx="26"
            cy="26"
            r={r}
            fill="none"
            stroke={color}
            strokeWidth="5"
            strokeLinecap="round"
            strokeDasharray={circ}
            strokeDashoffset={dashOffset}
            style={{ transition: "stroke-dashoffset 850ms cubic-bezier(0.22, 1, 0.36, 1)" }}
          />
        </svg>
        <div className="absolute inset-0 flex items-center justify-center text-[#0F172A] dark:text-white">
          {icon}
        </div>
      </div>
      <div className="min-w-0">
        <div className="text-[11px] font-semibold text-[#64748B] dark:text-[#9CA3AF]">
          {label}
        </div>
        <div className="text-xs font-extrabold text-[#0F172A] dark:text-white truncate mt-0.5">
          {valueText}
        </div>
      </div>
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* 1. ReadinessRingChart                                                      */
/* -------------------------------------------------------------------------- */
export function ReadinessRingChart({
  score,
  label,
  advice,
  todayLog,
  profile,
}: {
  score: number;
  label: string;
  advice: string;
  todayLog: DailyHealthLog;
  profile: HealthProfile;
}) {
  const [animatedScore, setAnimatedScore] = useState<number>(0);

  useEffect(() => {
    const id = window.requestAnimationFrame(() => {
      setAnimatedScore(score);
    });
    return () => window.cancelAnimationFrame(id);
  }, [score]);

  const radius = 58;
  const circumference = 2 * Math.PI * radius;
  const clamped = Math.max(0, Math.min(100, animatedScore));
  const offset = circumference * (1 - clamped / 100);
  const ringColor =
    score >= 80 ? "#C7F636" : score >= 60 ? "#0066FF" : "#F59E0B";

  return (
    <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none flex flex-col justify-between gap-4">
      <div className="flex items-center justify-between gap-3">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-[#ECFCCB] border border-[#BEF264] px-2.5 py-0.5 text-[11px] font-extrabold text-[#3F6212] dark:bg-[#C7F636]/15 dark:border-[#C7F636]/30 dark:text-[#C7F636]">
            <HeartPulse className="w-3.5 h-3.5" />
            <span>شاخص آمادگی امروز</span>
          </span>
          <h3 className="text-lg font-extrabold text-[#0F172A] dark:text-white mt-2">
            {label}
          </h3>
        </div>

        <div className="relative w-[132px] h-[132px] shrink-0">
          <svg viewBox="0 0 140 140" className="w-full h-full -rotate-90">
            <defs>
              <linearGradient id="readinessGrad" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" stopColor="#0066FF" />
                <stop offset="100%" stopColor={ringColor} />
              </linearGradient>
            </defs>
            <circle
              cx="70"
              cy="70"
              r={radius}
              fill="none"
              stroke="currentColor"
              className="text-[#E2E8F0] dark:text-white/10"
              strokeWidth="12"
            />
            <circle
              cx="70"
              cy="70"
              r={radius}
              fill="none"
              stroke="url(#readinessGrad)"
              strokeWidth="12"
              strokeLinecap="round"
              strokeDasharray={circumference}
              strokeDashoffset={offset}
              style={{
                transition: "stroke-dashoffset 950ms cubic-bezier(0.22, 1, 0.36, 1)",
              }}
            />
          </svg>
          <div className="absolute inset-0 flex flex-col items-center justify-center">
            <span className="text-3xl font-black text-[#0F172A] dark:text-white leading-none">
              {toPersianDigits(score)}
            </span>
            <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] mt-1">
              از ۱۰۰
            </span>
          </div>
        </div>
      </div>

      <p className="text-xs text-[#475569] dark:text-[#CBD5E1] leading-relaxed rounded-2xl bg-[#F8FAFC] dark:bg-[#1A1D24] border border-[#E2E8F0] dark:border-white/[0.06] px-3.5 py-2.5">
        {advice}
      </p>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
        <MiniProgressRing
          value={todayLog.sleep_hours}
          max={profile.daily_sleep_goal_hours || 8}
          color="#0066FF"
          label="خواب دیشب"
          valueText={`${formatPersianDecimal(todayLog.sleep_hours)} ساعت`}
          icon={<Moon className="w-3.5 h-3.5 text-[#0066FF]" />}
        />
        <MiniProgressRing
          value={todayLog.water_ml}
          max={profile.daily_water_goal_ml || 2500}
          color="#0EA5E9"
          label="آب دریافتی"
          valueText={`${formatPersianNumber(todayLog.water_ml)} میلی‌لیتر`}
          icon={<Droplets className="w-3.5 h-3.5 text-[#0EA5E9]" />}
        />
        <MiniProgressRing
          value={todayLog.steps_count}
          max={profile.daily_steps_goal || 9000}
          color="#84CC16"
          label="گام‌های امروز"
          valueText={`${formatPersianNumber(todayLog.steps_count)} گام`}
          icon={<Footprints className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />}
        />
      </div>
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* 2. ActivityTrendChart                                                      */
/* -------------------------------------------------------------------------- */
type TrendMetric = "distance_km" | "calories" | "active_minutes" | "training_load";

const METRIC_META: Record<
  TrendMetric,
  { label: string; unit: string; color: string }
> = {
  distance_km: { label: "مسافت", unit: "کیلومتر", color: "#0066FF" },
  calories: { label: "کالری", unit: "کیلوکالری", color: "#F97316" },
  active_minutes: { label: "زمان فعال", unit: "دقیقه", color: "#84CC16" },
  training_load: { label: "بار تمرینی", unit: "امتیاز", color: "#A855F7" },
};

export function ActivityTrendChart({
  series,
  range,
  onRangeChange,
}: {
  series: ActivitySeriesPoint[];
  range: PerformanceRange;
  onRangeChange: (r: PerformanceRange) => void;
}) {
  const [metric, setMetric] = useState<TrendMetric>("distance_km");
  const [hoveredIdx, setHoveredIdx] = useState<number | null>(null);

  const meta = METRIC_META[metric];
  const chartW = 640;
  const chartH = 220;
  const padX = 28;
  const padTop = 22;
  const padBottom = 32;
  const innerW = chartW - padX * 2;
  const innerH = chartH - padTop - padBottom;

  const { maxVal, points } = useMemo(() => {
    const vals = series.map((d) => Number(d[metric]) || 0);
    const maxV = Math.max(1, ...vals) * 1.15;
    const count = Math.max(1, series.length);
    const pts = series.map((d, i) => {
      const val = Number(d[metric]) || 0;
      const x =
        count === 1
          ? padX + innerW / 2
          : padX + (i / (count - 1)) * innerW;
      const y = padTop + innerH - (val / maxV) * innerH;
      return { x, y, val, d };
    });
    return { maxVal: maxV, points: pts };
  }, [innerH, innerW, metric, series]);

  const linePath = useMemo(() => buildSmoothCubicPath(points), [points]);
  const areaPath = useMemo(() => {
    if (points.length === 0) return "";
    const baseY = padTop + innerH;
    return `${linePath} L ${points[points.length - 1].x.toFixed(1)} ${baseY} L ${points[0].x.toFixed(1)} ${baseY} Z`;
  }, [innerH, linePath, points]);

  const barWidth = Math.max(
    4,
    Math.min(28, (innerW / Math.max(1, series.length)) * 0.54)
  );
  const activeIdx =
    hoveredIdx !== null && hoveredIdx >= 0 && hoveredIdx < points.length
      ? hoveredIdx
      : points.length - 1;
  const activePoint = points[activeIdx];

  return (
    <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
            <TrendingUp className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
            <span>روند فعالیت و بار تمرینی</span>
          </h3>
          {activePoint && (
            <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
              {activePoint.d.label}:{" "}
              <strong className="text-[#0F172A] dark:text-white">
                {metric === "distance_km"
                  ? formatPersianDecimal(activePoint.val)
                  : formatPersianNumber(activePoint.val)}{" "}
                {meta.unit}
              </strong>
            </p>
          )}
        </div>

        {/* Period Switch */}
        <div className="inline-flex rounded-full bg-[#F1F5F9] p-1 border border-[#E2E8F0] dark:bg-[#1A1D24] dark:border-white/[0.08]">
          {(
            [
              { id: "7d", label: "۷ روز" },
              { id: "30d", label: "۳۰ روز" },
              { id: "90d", label: "۹۰ روز" },
            ] as const
          ).map((item) => (
            <button
              key={item.id}
              type="button"
              onClick={() => onRangeChange(item.id)}
              className={`px-3 py-1 rounded-full text-[11px] font-extrabold transition ${
                range === item.id
                  ? "bg-[#C7F636] text-[#0B0C0E] shadow-sm"
                  : "text-[#64748B] hover:text-[#0F172A] dark:text-[#9CA3AF] dark:hover:text-white"
              }`}
            >
              {item.label}
            </button>
          ))}
        </div>
      </div>

      {/* Metric Switch Pills */}
      <div className="flex flex-wrap items-center gap-1.5">
        {(Object.keys(METRIC_META) as TrendMetric[]).map((mKey) => {
          const active = metric === mKey;
          return (
            <button
              key={mKey}
              type="button"
              onClick={() => setMetric(mKey)}
              className={`h-8 px-3 rounded-full text-xs font-bold border transition ${
                active
                  ? "bg-[#0F172A] text-white border-[#0F172A] dark:bg-[#C7F636] dark:text-[#0B0C0E] dark:border-[#C7F636]"
                  : "bg-[#F8FAFC] text-[#475569] border-[#E2E8F0] hover:border-[#94A3B8] dark:bg-[#1A1D24] dark:text-[#CBD5E1] dark:border-white/[0.08]"
              }`}
            >
              {METRIC_META[mKey].label}
            </button>
          );
        })}
      </div>

      {/* Interactive SVG Bar + Curve Chart */}
      <div className="relative w-full overflow-hidden">
        <svg viewBox={`0 0 ${chartW} ${chartH}`} style={{ direction: "ltr" }} className="w-full h-auto overflow-visible">
          <defs>
            <linearGradient id="trendAreaGrad" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor={meta.color} stopOpacity="0.30" />
              <stop offset="100%" stopColor={meta.color} stopOpacity="0.02" />
            </linearGradient>
          </defs>

          {/* Horizontal Grid Lines */}
          {[0.25, 0.5, 0.75, 1].map((t) => {
            const y = padTop + innerH * (1 - t);
            return (
              <g key={t}>
                <line
                  x1={padX}
                  y1={y}
                  x2={chartW - padX}
                  y2={y}
                  stroke="currentColor"
                  className="text-[#E2E8F0] dark:text-white/[0.07]"
                  strokeDasharray="3 5"
                />
                <text
                  x={padX - 4}
                  y={y + 3}
                  textAnchor="end"
                  fontSize="9.5"
                  fill="currentColor"
                  className="text-[#94A3B8] dark:text-[#6B7280]"
                >
                  {formatPersianNumber(Math.round(maxVal * t))}
                </text>
              </g>
            );
          })}

          {/* Area Fill */}
          {areaPath && <path d={areaPath} fill="url(#trendAreaGrad)" />}

          {/* Rounded Vertical Bars */}
          {points.map((pt, idx) => {
            const barH = Math.max(3, padTop + innerH - pt.y);
            const isActive = idx === activeIdx;
            return (
              <rect
                key={`${metric}-${idx}`}
                x={pt.x - barWidth / 2}
                y={padTop + innerH - barH}
                width={barWidth}
                height={barH}
                rx={Math.min(6, barWidth / 2)}
                fill={meta.color}
                fillOpacity={isActive ? 0.92 : 0.34}
                className="healmo-chart-bar cursor-pointer transition-opacity"
                style={{ animationDelay: `${Math.min(idx * 18, 360)}ms` }}
                onMouseEnter={() => setHoveredIdx(idx)}
                onClick={() => setHoveredIdx(idx)}
              />
            );
          })}

          {/* Smooth Cubic Curve */}
          {linePath && (
            <path
              key={`line-${metric}-${range}`}
              d={linePath}
              fill="none"
              stroke={meta.color}
              strokeWidth="2.6"
              strokeLinecap="round"
              className="healmo-chart-line pointer-events-none"
            />
          )}

          {/* Active Point Ring */}
          {activePoint && (
            <g className="pointer-events-none">
              <line
                x1={activePoint.x}
                y1={padTop}
                x2={activePoint.x}
                y2={padTop + innerH}
                stroke={meta.color}
                strokeOpacity="0.45"
                strokeDasharray="3 3"
              />
              <circle
                cx={activePoint.x}
                cy={activePoint.y}
                r="5.5"
                fill="#C7F636"
                stroke={meta.color}
                strokeWidth="2.5"
              />
            </g>
          )}

          {/* Sparse X-Axis Labels */}
          {points.map((pt, idx) => {
            const step =
              series.length <= 8 ? 1 : series.length <= 31 ? 5 : 15;
            if (idx % step !== 0 && idx !== points.length - 1) return null;
            return (
              <text
                key={`lbl-${idx}`}
                x={pt.x}
                y={chartH - 8}
                textAnchor="middle"
                fontSize="10"
                fontWeight={idx === activeIdx ? "800" : "600"}
                fill="currentColor"
                className={
                  idx === activeIdx
                    ? "text-[#0F172A] dark:text-[#C7F636]"
                    : "text-[#64748B] dark:text-[#9CA3AF]"
                }
              >
                {pt.d.label}
              </text>
            );
          })}
        </svg>
      </div>
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* 3. RouteElevationChart (Synchronized with RouteMap3D)                      */
/* -------------------------------------------------------------------------- */
export function RouteElevationChart({
  routePoints,
  activePointIndex,
  onSelectPoint,
}: {
  routePoints: RoutePoint[];
  activePointIndex: number | null;
  onSelectPoint: (index: number | null) => void;
}) {
  const chartW = 620;
  const chartH = 180;
  const padX = 36;
  const padTop = 20;
  const padBottom = 26;
  const innerW = chartW - padX * 2;
  const innerH = chartH - padTop - padBottom;

  const { elePts, pacePts, minEle, maxEle } = useMemo(() => {
    if (routePoints.length === 0) {
      return { elePts: [], pacePts: [], minEle: 0, maxEle: 100 };
    }
    const eles = routePoints.map((p) => p.ele ?? 1400);
    const paces = routePoints.map((p) => p.pace_sec_per_km ?? 330);
    const minE = Math.min(...eles) - 10;
    const maxE = Math.max(...eles) + 12;
    const minP = Math.min(...paces) - 20;
    const maxP = Math.max(...paces) + 20;
    const spanE = Math.max(10, maxE - minE);
    const spanP = Math.max(20, maxP - minP);

    const ePts = routePoints.map((pt, i) => {
      const x =
        routePoints.length === 1
          ? padX + innerW / 2
          : padX + (i / (routePoints.length - 1)) * innerW;
      const y = padTop + innerH - (((pt.ele ?? minE) - minE) / spanE) * innerH;
      return { x, y, pt };
    });

    const pPts = routePoints.map((pt, i) => {
      const x = ePts[i].x;
      // Faster pace (lower sec) higher on chart
      const paceVal = pt.pace_sec_per_km ?? 330;
      const y = padTop + (((paceVal - minP) / spanP) * innerH);
      return { x, y };
    });

    return { elePts: ePts, pacePts: pPts, minEle: minE, maxEle: maxE };
  }, [innerH, innerW, routePoints]);

  if (routePoints.length < 2) {
    return null;
  }

  const eleLine = buildSmoothCubicPath(elePts);
  const paceLine = buildSmoothCubicPath(pacePts);
  const eleArea = `${eleLine} L ${elePts[elePts.length - 1].x.toFixed(1)} ${
    padTop + innerH
  } L ${elePts[0].x.toFixed(1)} ${padTop + innerH} Z`;

  const idx =
    activePointIndex !== null &&
    activePointIndex >= 0 &&
    activePointIndex < routePoints.length
      ? activePointIndex
      : 0;
  const activeNode = elePts[idx];

  const handlePointer = (e: React.PointerEvent<SVGSVGElement>) => {
    const rect = e.currentTarget.getBoundingClientRect();
    const relX = ((e.clientX - rect.left) / rect.width) * chartW;
    const ratio = Math.max(0, Math.min(1, (relX - padX) / innerW));
    const nearest = Math.round(ratio * (routePoints.length - 1));
    onSelectPoint(nearest);
  };

  return (
    <div className="rounded-[24px] bg-white border border-[#E2E8F0] p-4 dark:bg-[#14161A] dark:border-white/[0.08] space-y-2.5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Mountain className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
          <h4 className="text-xs sm:text-sm font-extrabold text-[#0F172A] dark:text-white">
            پروفیل ارتفاع و ریتم مسیر (همگام با نقشه سه‌بعدی)
          </h4>
        </div>

        <div className="flex items-center gap-3 text-[11px] font-bold">
          <span className="inline-flex items-center gap-1.5 text-[#0F172A] dark:text-white">
            <span className="w-2.5 h-2.5 rounded-full bg-[#0066FF]" />
            <span>ارتفاع: {toPersianDigits(activeNode.pt.ele ?? 1450)} متر</span>
          </span>
          {Boolean(activeNode.pt.pace_sec_per_km && activeNode.pt.pace_sec_per_km > 0) && (
            <span className="inline-flex items-center gap-1.5 text-[#3F6212] dark:text-[#C7F636]">
              <span className="w-2.5 h-2.5 rounded-full bg-[#C7F636]" />
              <span>ریتم: {formatPace(activeNode.pt.pace_sec_per_km!)} /ک‌م</span>
            </span>
          )}
          {activeNode.pt.timestamp_sec !== undefined && (
            <span className="text-[#64748B] dark:text-[#9CA3AF]">
              زمان: {formatDurationClock(activeNode.pt.timestamp_sec)}
            </span>
          )}
        </div>
      </div>

      <svg
        viewBox={`0 0 ${chartW} ${chartH}`}
        style={{ direction: "ltr" }}
        className="w-full h-auto cursor-crosshair touch-none select-none"
        onPointerMove={handlePointer}
        onPointerDown={handlePointer}
      >
        <defs>
          <linearGradient id="eleAreaGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#0066FF" stopOpacity="0.35" />
            <stop offset="100%" stopColor="#0066FF" stopOpacity="0.02" />
          </linearGradient>
        </defs>

        {/* Min/Max Elevation Reference */}
        <text
          x={padX - 4}
          y={padTop + 6}
          textAnchor="end"
          fontSize="9"
          fill="currentColor"
          className="text-[#94A3B8]"
        >
          {toPersianDigits(Math.round(maxEle))}م
        </text>
        <text
          x={padX - 4}
          y={padTop + innerH}
          textAnchor="end"
          fontSize="9"
          fill="currentColor"
          className="text-[#94A3B8]"
        >
          {toPersianDigits(Math.round(minEle))}م
        </text>

        <path d={eleArea} fill="url(#eleAreaGrad)" />
        <path
          d={eleLine}
          fill="none"
          stroke="#0066FF"
          strokeWidth="2.6"
          strokeLinecap="round"
          className="healmo-chart-line"
        />
        <path
          d={paceLine}
          fill="none"
          stroke="#84CC16"
          strokeWidth="1.8"
          strokeDasharray="4 4"
          strokeLinecap="round"
        />

        {/* Scrub Crosshair */}
        <line
          x1={activeNode.x}
          y1={padTop}
          x2={activeNode.x}
          y2={padTop + innerH}
          stroke="#C7F636"
          strokeWidth="2"
        />
        <circle
          cx={activeNode.x}
          cy={activeNode.y}
          r="5.5"
          fill="#C7F636"
          stroke="#0066FF"
          strokeWidth="2.5"
        />

        <text
          x={padX}
          y={chartH - 6}
          textAnchor="start"
          fontSize="9.5"
          fill="currentColor"
          className="text-[#64748B] dark:text-[#9CA3AF]"
        >
          نقطه شروع
        </text>
        <text
          x={chartW - padX}
          y={chartH - 6}
          textAnchor="end"
          fontSize="9.5"
          fill="currentColor"
          className="text-[#64748B] dark:text-[#9CA3AF]"
        >
          پایان مسیر
        </text>
      </svg>
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* 4. HeartRateZonesChart                                                     */
/* -------------------------------------------------------------------------- */
export function HeartRateZonesChart({ zones }: { zones: HeartRateZone[] }) {
  const [activeZone, setActiveZone] = useState<string | null>(null);
  const maxMinutes = Math.max(1, ...zones.map((z) => z.minutes));

  return (
    <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
            <Activity className="w-4 h-4 text-rose-500" />
            <span>نواحی ضربان قلب (فرمول کاروونن)</span>
          </h3>
          <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
            توزیع دقایق تمرین در ۵ ناحیه از ریکاوری تا اوج توان هوازی
          </p>
        </div>
      </div>

      <div className="space-y-2.5">
        {zones.map((z, idx) => {
          const widthPct = Math.max(8, Math.round((z.minutes / maxMinutes) * 100));
          const isHighlighted = activeZone === z.zone;
          return (
            <div
              key={z.zone}
              onMouseEnter={() => setActiveZone(z.zone)}
              onMouseLeave={() => setActiveZone(null)}
              className={`rounded-2xl p-2.5 border transition cursor-pointer ${
                isHighlighted
                  ? "bg-[#F8FAFC] border-[#84CC16] dark:bg-[#1A1D24] dark:border-[#C7F636]/45"
                  : "bg-[#F8FAFC]/65 border-[#E2E8F0] dark:bg-[#1A1D24]/65 dark:border-white/[0.05]"
              }`}
            >
              <div className="flex items-center justify-between gap-2 text-xs mb-1.5">
                <div className="flex items-center gap-2 min-w-0">
                  <span
                    className="px-2 py-0.5 rounded-lg text-[10.5px] font-black text-[#0B0C0E] shrink-0"
                    style={{ backgroundColor: z.color_hex }}
                  >
                    {z.zone}
                  </span>
                  <span className="font-bold text-[#0F172A] dark:text-white truncate">
                    {z.label}
                  </span>
                </div>

                <div className="flex items-center gap-2 shrink-0 text-[11px]">
                  <span className="text-[#64748B] dark:text-[#9CA3AF] font-semibold">
                    {toPersianDigits(z.min_bpm)}–{toPersianDigits(z.max_bpm)}{" "}
                    <bdi dir="ltr">bpm</bdi>
                  </span>
                  <span className="font-extrabold text-[#0F172A] dark:text-white">
                    {toPersianDigits(z.minutes)} دقیقه
                  </span>
                </div>
              </div>

              <div className="h-2.5 w-full rounded-full bg-[#E2E8F0] dark:bg-white/[0.07] overflow-hidden">
                <div
                  className="h-full rounded-full transition-all duration-700"
                  style={{
                    width: `${widthPct}%`,
                    backgroundColor: z.color_hex,
                    transitionDelay: `${idx * 70}ms`,
                  }}
                />
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* 5. BiometricTrendChart                                                     */
/* -------------------------------------------------------------------------- */
export function BiometricTrendChart({
  series,
}: {
  series: ActivitySeriesPoint[];
}) {
  const [focusIdx, setFocusIdx] = useState<number | null>(null);
  const [showSleep, setShowSleep] = useState<boolean>(true);
  const [showWeight, setShowWeight] = useState<boolean>(true);
  const [showReadiness, setShowReadiness] = useState<boolean>(true);

  const visibleSeries = series.slice(-14);
  const chartW = 600;
  const chartH = 200;
  const padX = 24;
  const padTop = 20;
  const padBottom = 28;
  const innerW = chartW - padX * 2;
  const innerH = chartH - padTop - padBottom;

  const { sleepPts, weightPts, readyPts } = useMemo(() => {
    const count = Math.max(1, visibleSeries.length);
    const weights = visibleSeries.map((d) => d.weight_kg);
    const minW = Math.min(...weights) - 0.8;
    const maxW = Math.max(...weights) + 0.8;
    const spanW = Math.max(1.5, maxW - minW);

    const toX = (i: number) =>
      count === 1 ? padX + innerW / 2 : padX + (i / (count - 1)) * innerW;

    return {
      sleepPts: visibleSeries.map((d, i) => ({
        x: toX(i),
        y: padTop + innerH - (Math.min(10, Math.max(4, d.sleep_hours)) - 4) / 6 * innerH,
      })),
      weightPts: visibleSeries.map((d, i) => ({
        x: toX(i),
        y: padTop + innerH - ((d.weight_kg - minW) / spanW) * innerH,
      })),
      readyPts: visibleSeries.map((d, i) => ({
        x: toX(i),
        y: padTop + innerH - (Math.min(100, Math.max(20, d.readiness_score)) - 20) / 80 * innerH,
      })),
    };
  }, [innerH, innerW, visibleSeries]);

  const activeIdx =
    focusIdx !== null && focusIdx >= 0 && focusIdx < visibleSeries.length
      ? focusIdx
      : visibleSeries.length - 1;
  const activeDay = visibleSeries[activeIdx];

  return (
    <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
            <Scale className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
            <span>همبستگی خواب، وزن و آمادگی</span>
          </h3>
          {activeDay && (
            <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
              {activeDay.label}: خواب{" "}
              <strong className="text-[#0066FF]">
                {formatPersianDecimal(activeDay.sleep_hours)} ساعت
              </strong>{" "}
              • وزن{" "}
              <strong className="text-[#F59E0B]">
                {formatPersianDecimal(activeDay.weight_kg)} ک‌گ
              </strong>{" "}
              • آمادگی{" "}
              <strong className="text-[#3F6212] dark:text-[#C7F636]">
                {toPersianDigits(activeDay.readiness_score)}
              </strong>
            </p>
          )}
        </div>

        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={() => setShowSleep((v) => !v)}
            className={`px-2.5 py-1 rounded-full text-[11px] font-bold border transition ${
              showSleep
                ? "bg-[#0066FF]/10 border-[#0066FF] text-[#0066FF]"
                : "border-[#E2E8F0] text-[#94A3B8] dark:border-white/10"
            }`}
          >
            خواب
          </button>
          <button
            type="button"
            onClick={() => setShowWeight((v) => !v)}
            className={`px-2.5 py-1 rounded-full text-[11px] font-bold border transition ${
              showWeight
                ? "bg-[#F59E0B]/10 border-[#F59E0B] text-[#B45309] dark:text-[#FBBF24]"
                : "border-[#E2E8F0] text-[#94A3B8] dark:border-white/10"
            }`}
          >
            وزن
          </button>
          <button
            type="button"
            onClick={() => setShowReadiness((v) => !v)}
            className={`px-2.5 py-1 rounded-full text-[11px] font-bold border transition ${
              showReadiness
                ? "bg-[#C7F636]/25 border-[#84CC16] text-[#3F6212] dark:text-[#C7F636]"
                : "border-[#E2E8F0] text-[#94A3B8] dark:border-white/10"
            }`}
          >
            آمادگی
          </button>
        </div>
      </div>

      <svg
        viewBox={`0 0 ${chartW} ${chartH}`}
        className="w-full h-auto overflow-visible"
      >
        {[0.25, 0.5, 0.75].map((t) => (
          <line
            key={t}
            x1={padX}
            y1={padTop + innerH * t}
            x2={chartW - padX}
            y2={padTop + innerH * t}
            stroke="currentColor"
            className="text-[#E2E8F0] dark:text-white/[0.06]"
            strokeDasharray="3 5"
          />
        ))}

        {showReadiness && (
          <path
            d={buildSmoothCubicPath(readyPts)}
            fill="none"
            stroke="#84CC16"
            strokeWidth="2.5"
            strokeLinecap="round"
            className="healmo-chart-line"
          />
        )}
        {showSleep && (
          <path
            d={buildSmoothCubicPath(sleepPts)}
            fill="none"
            stroke="#0066FF"
            strokeWidth="2.5"
            strokeLinecap="round"
            className="healmo-chart-line"
          />
        )}
        {showWeight && (
          <path
            d={buildSmoothCubicPath(weightPts)}
            fill="none"
            stroke="#F59E0B"
            strokeWidth="2.2"
            strokeDasharray="5 4"
            strokeLinecap="round"
            className="healmo-chart-line"
          />
        )}

        {visibleSeries.map((d, idx) => {
          const x = readyPts[idx]?.x ?? padX;
          const isFocus = idx === activeIdx;
          return (
            <g
              key={d.date}
              className="cursor-pointer"
              onMouseEnter={() => setFocusIdx(idx)}
              onClick={() => setFocusIdx(idx)}
            >
              <rect
                x={x - 14}
                y={padTop}
                width={28}
                height={innerH}
                fill="transparent"
              />
              {isFocus && (
                <line
                  x1={x}
                  y1={padTop}
                  x2={x}
                  y2={padTop + innerH}
                  stroke="currentColor"
                  className="text-[#94A3B8]/40"
                />
              )}
              {showSleep && (
                <circle
                  cx={x}
                  cy={sleepPts[idx].y}
                  r={isFocus ? 4.5 : 2.8}
                  fill="#0066FF"
                />
              )}
              {showReadiness && (
                <circle
                  cx={x}
                  cy={readyPts[idx].y}
                  r={isFocus ? 4.5 : 2.8}
                  fill="#C7F636"
                  stroke="#3F6212"
                  strokeWidth="1"
                />
              )}
              {showWeight && (
                <circle
                  cx={x}
                  cy={weightPts[idx].y}
                  r={isFocus ? 4.5 : 2.5}
                  fill="#F59E0B"
                />
              )}
              {(idx % 3 === 0 || idx === visibleSeries.length - 1) && (
                <text
                  x={x}
                  y={chartH - 6}
                  textAnchor="middle"
                  fontSize="9.5"
                  fill="currentColor"
                  className={
                    isFocus
                      ? "font-extrabold text-[#0F172A] dark:text-[#C7F636]"
                      : "text-[#64748B] dark:text-[#9CA3AF]"
                  }
                >
                  {d.label}
                </text>
              )}
            </g>
          );
        })}
      </svg>
    </div>
  );
}

/* -------------------------------------------------------------------------- */
/* 6. SportBreakdownAndHeatmap                                                */
/* -------------------------------------------------------------------------- */
export function SportBreakdownAndHeatmap({
  breakdown,
  heatmap,
}: {
  breakdown: SportBreakdownItem[];
  heatmap: ConsistencyDay[];
}) {
  const [hoveredSport, setHoveredSport] = useState<string | null>(null);
  const [hoveredDay, setHoveredDay] = useState<ConsistencyDay | null>(
    heatmap[heatmap.length - 1] || null
  );

  const radius = 50;
  const circ = 2 * Math.PI * radius;
  const totalMin = Math.max(
    1,
    breakdown.reduce((sum, item) => sum + item.minutes, 0)
  );

  const slices = useMemo(() => {
    let acc = 0;
    return breakdown.map((item) => {
      const frac = item.minutes / totalMin;
      const len = frac * circ;
      const offset = -acc;
      acc += len;
      return {
        ...item,
        len,
        offset,
      };
    });
  }, [breakdown, circ, totalMin]);

  const activeSlice =
    slices.find((s) => s.sport === hoveredSport) || slices[0] || null;

  const intensityClass = (lvl: ConsistencyDay["intensity"]) => {
    switch (lvl) {
      case 4:
        return "bg-[#84CC16] dark:bg-[#C7F636] text-[#0B0C0E]";
      case 3:
        return "bg-[#A3E635]/80 dark:bg-[#C7F636]/70 text-[#0B0C0E]";
      case 2:
        return "bg-[#0066FF]/45 dark:bg-[#0066FF]/65 text-white";
      case 1:
        return "bg-[#CBD5E1] dark:bg-white/20 text-[#0F172A] dark:text-white";
      default:
        return "bg-[#F1F5F9] dark:bg-white/[0.05] text-[#94A3B8]";
    }
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
      {/* Sport Mix Donut */}
      <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4">
        <div className="flex items-center justify-between gap-2">
          <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
            <Flame className="w-4 h-4 text-[#F97316]" />
            <span>ترکیب رشته‌های ورزشی</span>
          </h3>
          <span className="text-xs font-bold text-[#64748B] dark:text-[#9CA3AF]">
            مجموع: {toPersianDigits(totalMin)} دقیقه
          </span>
        </div>

        <div className="flex flex-col sm:flex-row items-center gap-5">
          <div className="relative w-[138px] h-[138px] shrink-0">
            <svg viewBox="0 0 130 130" className="w-full h-full -rotate-90">
              <circle
                cx="65"
                cy="65"
                r={radius}
                fill="none"
                stroke="currentColor"
                className="text-[#F1F5F9] dark:text-white/[0.06]"
                strokeWidth="16"
              />
              {slices.map((s) => {
                const active = activeSlice?.sport === s.sport;
                return (
                  <circle
                    key={s.sport}
                    cx="65"
                    cy="65"
                    r={radius}
                    fill="none"
                    stroke={s.color_hex}
                    strokeWidth={active ? 19 : 15}
                    strokeDasharray={`${s.len} ${circ}`}
                    strokeDashoffset={s.offset}
                    className="cursor-pointer transition-all duration-500"
                    onMouseEnter={() => setHoveredSport(s.sport)}
                    onClick={() => setHoveredSport(s.sport)}
                  />
                );
              })}
            </svg>
            <div className="absolute inset-0 flex flex-col items-center justify-center text-center px-2">
              {activeSlice && (
                <>
                  <span className="text-lg font-black text-[#0F172A] dark:text-white leading-none">
                    {toPersianDigits(activeSlice.percent)}٪
                  </span>
                  <span className="text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF] mt-1 line-clamp-1">
                    {activeSlice.sport}
                  </span>
                </>
              )}
            </div>
          </div>

          <div className="flex-1 w-full space-y-2">
            {slices.map((s) => (
              <button
                key={s.sport}
                type="button"
                onMouseEnter={() => setHoveredSport(s.sport)}
                onClick={() => setHoveredSport(s.sport)}
                className={`w-full rounded-2xl px-3 py-2 border text-start flex items-center justify-between gap-2 transition ${
                  activeSlice?.sport === s.sport
                    ? "bg-[#F8FAFC] border-[#84CC16] dark:bg-[#1A1D24] dark:border-[#C7F636]/45"
                    : "border-[#E2E8F0] dark:border-white/[0.06]"
                }`}
              >
                <span className="flex items-center gap-2 min-w-0">
                  <span
                    className="w-3 h-3 rounded-full shrink-0"
                    style={{ backgroundColor: s.color_hex }}
                  />
                  <span className="text-xs font-bold text-[#0F172A] dark:text-white truncate">
                    {s.sport}
                  </span>
                </span>
                <span className="text-[11px] font-bold text-[#64748B] dark:text-[#9CA3AF] shrink-0">
                  {toPersianDigits(s.minutes)} دقیقه ({toPersianDigits(s.percent)}٪)
                </span>
              </button>
            ))}
          </div>
        </div>
      </div>

      {/* 4-Week Consistency Heatmap */}
      <div className="rounded-[26px] bg-white border border-[#E2E8F0] shadow-cardLight p-5 dark:bg-[#14161A] dark:border-white/[0.08] dark:shadow-none space-y-4 flex flex-col justify-between">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h3 className="text-base font-extrabold text-[#0F172A] dark:text-white flex items-center gap-2">
              <Timer className="w-4 h-4 text-[#0066FF] dark:text-[#C7F636]" />
              <span>نقشه استمرار ۴ هفته اخیر</span>
            </h3>
            <p className="text-xs text-[#64748B] dark:text-[#9CA3AF] mt-0.5">
              {hoveredDay
                ? `${hoveredDay.date}: ${toPersianDigits(hoveredDay.active_minutes)} دقیقه فعالیت`
                : "روی هر روز ضربه بزنید"}
            </p>
          </div>
        </div>

        <div className="grid grid-cols-7 gap-2">
          {["ش", "ی", "د", "س", "چ", "پ", "ج"].map((dayName) => (
            <div
              key={dayName}
              className="text-center text-[10.5px] font-bold text-[#64748B] dark:text-[#9CA3AF]"
            >
              {dayName}
            </div>
          ))}
          {heatmap.map((day, idx) => (
            <button
              key={`${day.date}-${idx}`}
              type="button"
              onMouseEnter={() => setHoveredDay(day)}
              onClick={() => setHoveredDay(day)}
              title={`${day.date}: ${toPersianDigits(day.active_minutes)} دقیقه`}
              className={`h-9 rounded-xl text-[10.5px] font-extrabold transition hover:scale-105 ${intensityClass(
                day.intensity
              )} ${
                hoveredDay?.date === day.date
                  ? "ring-2 ring-[#0066FF] dark:ring-white"
                  : ""
              }`}
            >
              {toPersianDigits(day.active_minutes)}
            </button>
          ))}
        </div>

        <div className="flex items-center justify-between text-[10.5px] text-[#64748B] dark:text-[#9CA3AF] pt-1">
          <span>استراحت</span>
          <div className="flex items-center gap-1.5">
            {([0, 1, 2, 3, 4] as const).map((lvl) => (
              <span
                key={lvl}
                className={`w-3.5 h-3.5 rounded ${intensityClass(lvl)}`}
              />
            ))}
          </div>
          <span>فشار بالا</span>
        </div>
      </div>
    </div>
  );
}
