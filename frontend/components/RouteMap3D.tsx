"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  Compass,
  Layers,
  MapPin,
  Mountain,
  Pause,
  Play,
  RotateCcw,
} from "lucide-react";
import "maplibre-gl/dist/maplibre-gl.css";
import { formatPace, toPersianDigits } from "@/lib/persian";
import type { RoutePoint } from "@/lib/types";
import { useHealmo } from "./HealmoProvider";

export interface RouteMap3DProps {
  routePoints: RoutePoint[];
  routeName?: string;
  sport?: string;
  activePointIndex: number | null;
  onSelectPoint?: (index: number) => void;
  heightClassName?: string;
}

const STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty";
const STYLE_DARK = "https://tiles.openfreemap.org/styles/dark";
const TERRARIUM_TILES =
  "https://s3.amazonaws.com/elevation-tiles-prod/terrarium/{z}/{x}/{y}.png";

function isWebGLAvailable(): boolean {
  if (typeof window === "undefined") return false;
  try {
    const canvas = document.createElement("canvas");
    return Boolean(
      window.WebGLRenderingContext &&
        (canvas.getContext("webgl2") ||
          canvas.getContext("webgl") ||
          canvas.getContext("experimental-webgl"))
    );
  } catch {
    return false;
  }
}

function createPinElement(
  label: string,
  variant: "start" | "finish" | "km" | "scrub"
): HTMLDivElement {
  const el = document.createElement("div");
  el.style.fontFamily = 'var(--font-peyda), "Peyda", Tahoma, sans-serif';
  el.style.direction = "rtl";

  if (variant === "scrub") {
    el.className =
      "w-6 h-6 rounded-full bg-[#C7F636] border-[3px] border-[#0066FF] shadow-[0_0_18px_rgba(199,246,54,0.85)] transition-transform";
    return el;
  }

  if (variant === "km") {
    el.className =
      "px-2 py-0.5 rounded-full bg-[#0F172A]/90 text-white border border-white/25 text-[10px] font-extrabold shadow-md whitespace-nowrap";
    el.textContent = label;
    return el;
  }

  const isStart = variant === "start";
  el.className = `px-2.5 py-1 rounded-full text-[10.5px] font-extrabold shadow-lg border whitespace-nowrap flex items-center gap-1 ${
    isStart
      ? "bg-[#C7F636] text-[#0B0C0E] border-[#3F6212]"
      : "bg-[#0066FF] text-white border-white/40"
  }`;
  el.textContent = label;
  return el;
}

function IsometricTerrainFallback({
  routePoints,
  routeName,
  activePointIndex,
  onSelectPoint,
  is3D,
  isFlying,
  onToggle3D,
  onToggleFly,
  onRetryMapLibre,
  canUseWebGL,
  heightClassName,
}: {
  routePoints: RoutePoint[];
  routeName?: string;
  activePointIndex: number | null;
  onSelectPoint?: (index: number) => void;
  is3D: boolean;
  isFlying: boolean;
  onToggle3D: () => void;
  onToggleFly: () => void;
  onRetryMapLibre: () => void;
  canUseWebGL: boolean;
  heightClassName: string;
}) {
  const { theme } = useHealmo();
  const isDark = theme === "dark";

  const projected = useMemo(() => {
    if (routePoints.length === 0) return [];
    const lats = routePoints.map((p) => p.lat);
    const lngs = routePoints.map((p) => p.lng);
    const eles = routePoints.map((p) => p.ele ?? 1400);

    const minLat = Math.min(...lats);
    const maxLat = Math.max(...lats);
    const minLng = Math.min(...lngs);
    const maxLng = Math.max(...lngs);
    const minEle = Math.min(...eles);
    const maxEle = Math.max(...eles);

    const spanLat = Math.max(0.002, maxLat - minLat);
    const spanLng = Math.max(0.002, maxLng - minLng);
    const spanEle = Math.max(15, maxEle - minEle);

    return routePoints.map((pt, idx) => {
      const nx = (pt.lng - minLng) / spanLng; // 0..1
      const ny = 1 - (pt.lat - minLat) / spanLat; // 0..1 (north up)
      const ne = ((pt.ele ?? minEle) - minEle) / spanEle; // 0..1

      if (!is3D) {
        return {
          idx,
          x: 70 + nx * 460,
          y: 44 + ny * 212,
          groundY: 44 + ny * 212,
          pt,
        };
      }

      // Isometric projection with elevation lift
      const isoX = 300 + (nx - ny) * 200;
      const groundY = 92 + (nx + ny) * 86;
      const elevLift = ne * 58;
      return {
        idx,
        x: isoX,
        y: groundY - elevLift,
        groundY,
        pt,
      };
    });
  }, [is3D, routePoints]);

  const pathD = useMemo(() => {
    if (projected.length === 0) return "";
    return projected
      .map((p, i) => `${i === 0 ? "M" : "L"} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`)
      .join(" ");
  }, [projected]);

  const terrainRibbonD = useMemo(() => {
    if (projected.length < 2 || !is3D) return "";
    const top = projected
      .map((p, i) => `${i === 0 ? "M" : "L"} ${p.x.toFixed(1)} ${p.y.toFixed(1)}`)
      .join(" ");
    const bottom = [...projected]
      .reverse()
      .map((p) => `L ${p.x.toFixed(1)} ${p.groundY.toFixed(1)}`)
      .join(" ");
    return `${top} ${bottom} Z`;
  }, [is3D, projected]);

  const activeIdx =
    activePointIndex !== null &&
    activePointIndex >= 0 &&
    activePointIndex < projected.length
      ? activePointIndex
      : 0;
  const activeNode = projected[activeIdx];

  return (
    <div
      className={`relative w-full ${heightClassName} rounded-[24px] overflow-hidden border border-[#E2E8F0] dark:border-white/[0.08] bg-gradient-to-br ${
        isDark
          ? "from-[#090C14] via-[#0F172A] to-[#0B1220]"
          : "from-[#EEF4FF] via-[#F8FAFC] to-[#ECFCCB]/45"
      }`}
    >
      {/* Top Overlay Controls */}
      <div className="absolute top-3 start-3 end-3 z-10 flex flex-wrap items-center justify-between gap-2 pointer-events-none">
        <div className="pointer-events-auto inline-flex items-center gap-1.5 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 px-3 py-1.5 text-[11px] font-bold text-[#0F172A] dark:text-white shadow-sm">
          <Mountain className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
          <span className="truncate max-w-[180px]">
            {routeName || "نمای توپوگرافی سه‌بعدی مسیر"}
          </span>
        </div>

        <div className="pointer-events-auto flex items-center gap-1.5">
          <button
            type="button"
            onClick={onToggleFly}
            className={`h-8 px-3 rounded-full text-[11px] font-extrabold inline-flex items-center gap-1.5 shadow-sm transition ${
              isFlying
                ? "bg-[#0066FF] text-white"
                : "bg-[#C7F636] text-[#0B0C0E] hover:brightness-95"
            }`}
          >
            {isFlying ? (
              <>
                <Pause className="w-3.5 h-3.5" />
                <span>توقف پرواز</span>
              </>
            ) : (
              <>
                <Play className="w-3.5 h-3.5" />
                <span>پرواز سه‌بعدی مسیر</span>
              </>
            )}
          </button>

          <button
            type="button"
            onClick={onToggle3D}
            className="h-8 px-2.5 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 text-[11px] font-extrabold text-[#0F172A] dark:text-white shadow-sm inline-flex items-center gap-1"
          >
            <Layers className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
            <span>{is3D ? "۳D" : "۲D"}</span>
          </button>

          {canUseWebGL && (
            <button
              type="button"
              onClick={onRetryMapLibre}
              title="تلاش مجدد برای نقشه زنده"
              className="h-8 px-2.5 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 text-[11px] font-bold text-[#475569] dark:text-[#CBD5E1] shadow-sm inline-flex items-center gap-1"
            >
              <RotateCcw className="w-3 h-3" />
              <span>نقشه زنده</span>
            </button>
          )}
        </div>
      </div>

      {/* Isometric SVG Terrain Canvas */}
      <svg
        viewBox="0 0 600 300"
        className="w-full h-full select-none"
        role="img"
        aria-label="مدل توپوگرافی سه‌بعدی مسیر"
      >
        <defs>
          <linearGradient id="healmo-iso-curtain" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#0066FF" stopOpacity="0.38" />
            <stop offset="100%" stopColor="#C7F636" stopOpacity="0.06" />
          </linearGradient>
          <filter id="healmo-route-glow" x="-20%" y="-20%" width="140%" height="140%">
            <feGaussianBlur stdDeviation="3.5" result="blur" />
            <feMerge>
              <feMergeNode in="blur" />
              <feMergeNode in="SourceGraphic" />
            </feMerge>
          </filter>
        </defs>

        {/* Topographic Grid */}
        <g opacity={isDark ? 0.18 : 0.32}>
          {[0, 1, 2, 3, 4, 5].map((i) => (
            <line
              key={`h-${i}`}
              x1={60}
              y1={50 + i * 42}
              x2={540}
              y2={50 + i * 42}
              stroke={isDark ? "#94A3B8" : "#64748B"}
              strokeDasharray="4 6"
              strokeWidth="1"
            />
          ))}
          {[0, 1, 2, 3, 4, 5, 6].map((i) => (
            <line
              key={`v-${i}`}
              x1={75 + i * 75}
              y1={36}
              x2={75 + i * 75}
              y2={274}
              stroke={isDark ? "#94A3B8" : "#64748B"}
              strokeDasharray="4 6"
              strokeWidth="1"
            />
          ))}
        </g>

        {/* Ground Shadow Path */}
        {is3D && projected.length > 1 && (
          <path
            d={projected
              .map(
                (p, i) =>
                  `${i === 0 ? "M" : "L"} ${p.x.toFixed(1)} ${p.groundY.toFixed(1)}`
              )
              .join(" ")}
            fill="none"
            stroke={isDark ? "#000000" : "#94A3B8"}
            strokeOpacity="0.35"
            strokeWidth="5"
            strokeLinecap="round"
          />
        )}

        {/* Extruded Elevation Curtain */}
        {terrainRibbonD && (
          <path d={terrainRibbonD} fill="url(#healmo-iso-curtain)" />
        )}

        {/* Route Casing (#0066FF) + Core (#C7F636) */}
        {pathD && (
          <>
            <path
              d={pathD}
              fill="none"
              stroke="#0066FF"
              strokeWidth="8"
              strokeOpacity="0.32"
              strokeLinecap="round"
              strokeLinejoin="round"
              filter="url(#healmo-route-glow)"
            />
            <path
              d={pathD}
              fill="none"
              stroke={isDark ? "#C7F636" : "#0066FF"}
              strokeWidth="4.2"
              strokeLinecap="round"
              strokeLinejoin="round"
              className="healmo-chart-line"
            />
            <path
              d={pathD}
              fill="none"
              stroke="#C7F636"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </>
        )}

        {/* KM Split Pins & Interactive Hit Targets */}
        {projected.map((node) => {
          const isStart = node.idx === 0;
          const isFinish = node.idx === projected.length - 1;
          const isActive = node.idx === activeIdx;

          return (
            <g key={node.idx}>
              {node.pt.km_split && !isStart && !isFinish && (
                <g transform={`translate(${node.x}, ${node.y - 16})`}>
                  <rect
                    x="-20"
                    y="-10"
                    width="40"
                    height="17"
                    rx="8.5"
                    fill={isDark ? "#0F172A" : "#1E293B"}
                    stroke="#FFFFFF"
                    strokeOpacity="0.25"
                  />
                  <text
                    x="0"
                    y="2"
                    textAnchor="middle"
                    fill="#FFFFFF"
                    fontSize="9"
                    fontWeight="700"
                  >
                    {toPersianDigits(node.pt.km_split)} ک‌م
                  </text>
                </g>
              )}

              <circle
                cx={node.x}
                cy={node.y}
                r={isActive ? 7 : isStart || isFinish ? 5.5 : 3.2}
                fill={
                  isActive
                    ? "#C7F636"
                    : isStart
                    ? "#C7F636"
                    : isFinish
                    ? "#0066FF"
                    : "#FFFFFF"
                }
                stroke={isActive ? "#0066FF" : "#0F172A"}
                strokeWidth={isActive ? 3 : 1.5}
                className="cursor-pointer transition-all"
                onMouseEnter={() => onSelectPoint?.(node.idx)}
                onClick={() => onSelectPoint?.(node.idx)}
              />
            </g>
          );
        })}

        {/* Start & Finish Tags */}
        {projected[0] && (
          <g transform={`translate(${projected[0].x}, ${projected[0].y + 18})`}>
            <rect
              x="-18"
              y="-9"
              width="36"
              height="18"
              rx="9"
              fill="#C7F636"
              stroke="#3F6212"
            />
            <text
              x="0"
              y="3"
              textAnchor="middle"
              fill="#0B0C0E"
              fontSize="9.5"
              fontWeight="800"
            >
              شروع
            </text>
          </g>
        )}

        {projected.length > 1 && (
          <g
            transform={`translate(${projected[projected.length - 1].x}, ${
              projected[projected.length - 1].y - 18
            })`}
          >
            <rect
              x="-18"
              y="-9"
              width="36"
              height="18"
              rx="9"
              fill="#0066FF"
              stroke="#FFFFFF"
              strokeOpacity="0.4"
            />
            <text
              x="0"
              y="3"
              textAnchor="middle"
              fill="#FFFFFF"
              fontSize="9.5"
              fontWeight="800"
            >
              پایان
            </text>
          </g>
        )}
      </svg>

      {/* Live Telemetry Footer Pill */}
      {activeNode && (
        <div className="absolute bottom-3 start-3 end-3 flex items-center justify-between gap-2 pointer-events-none">
          <div className="pointer-events-auto rounded-2xl bg-white/92 dark:bg-[#14161A]/92 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 px-3 py-1.5 text-[11px] flex items-center gap-3 shadow-sm">
            <span className="inline-flex items-center gap-1 font-extrabold text-[#0F172A] dark:text-white">
              <MapPin className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
              <span>ارتفاع: {toPersianDigits(activeNode.pt.ele ?? 1450)} متر</span>
            </span>
            {activeNode.pt.hr && (
              <span className="text-[#475569] dark:text-[#CBD5E1] font-semibold">
                ضربان: {toPersianDigits(activeNode.pt.hr)} bpm
              </span>
            )}
            {activeNode.pt.pace_sec_per_km && (
              <span className="text-[#3F6212] dark:text-[#C7F636] font-bold">
                ریتم: {formatPace(activeNode.pt.pace_sec_per_km)}
              </span>
            )}
          </div>
          <span className="hidden sm:inline-flex items-center gap-1 rounded-full bg-white/85 dark:bg-[#14161A]/85 border border-[#E2E8F0] dark:border-white/10 px-2.5 py-1 text-[10px] font-bold text-[#64748B] dark:text-[#9CA3AF]">
            نمای توپوگرافی تعاملی سه‌بعدی
          </span>
        </div>
      )}
    </div>
  );
}

export function RouteMap3D({
  routePoints,
  routeName,
  activePointIndex,
  onSelectPoint,
  heightClassName = "h-[340px] sm:h-[400px]",
}: RouteMap3DProps) {
  const { theme } = useHealmo();
  const containerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<import("maplibre-gl").Map | null>(null);
  const maplibreModuleRef = useRef<typeof import("maplibre-gl") | null>(null);
  const markersRef = useRef<import("maplibre-gl").Marker[]>([]);
  const scrubMarkerRef = useRef<import("maplibre-gl").Marker | null>(null);

  const [canUseWebGL] = useState<boolean>(() => isWebGLAvailable());
  const [useFallback, setUseFallback] = useState<boolean>(() => !isWebGLAvailable());
  const [mapReady, setMapReady] = useState<boolean>(false);
  const [is3D, setIs3D] = useState<boolean>(true);
  const [isFlying, setIsFlying] = useState<boolean>(false);

  const routePointsRef = useRef<RoutePoint[]>(routePoints);
  routePointsRef.current = routePoints;
  const themeRef = useRef(theme);
  themeRef.current = theme;
  const is3DRef = useRef(is3D);
  is3DRef.current = is3D;

  // Apply 3D terrain, 3D buildings, route line, and markers safely
  const hydrateMapLayers = React.useCallback(
    (map: import("maplibre-gl").Map, maplibre: typeof import("maplibre-gl")) => {
      const pts = routePointsRef.current;
      const isDark = themeRef.current === "dark";

      // 1. AWS Terrarium 3D Terrain DEM
      try {
        if (!map.getSource("healmo-terrain")) {
          map.addSource("healmo-terrain", {
            type: "raster-dem",
            tiles: [TERRARIUM_TILES],
            encoding: "terrarium",
            tileSize: 256,
            maxzoom: 15,
          });
        }
        map.setTerrain({ source: "healmo-terrain", exaggeration: 1.35 });
      } catch {
        // Ignore terrain unsupported errors
      }

      // 2. 3D Fill-Extrusion Buildings on openmaptiles vector source
      try {
        const styleObj = map.getStyle();
        const sources = styleObj?.sources || {};
        const vectorSourceKey = sources.openmaptiles
          ? "openmaptiles"
          : Object.keys(sources).find((k) => sources[k]?.type === "vector");

        if (vectorSourceKey && !map.getLayer("healmo-3d-buildings")) {
          map.addLayer({
            id: "healmo-3d-buildings",
            type: "fill-extrusion",
            source: vectorSourceKey,
            "source-layer": "building",
            minzoom: 14,
            paint: {
              "fill-extrusion-color": isDark ? "#1E293B" : "#CBD5E1",
              "fill-extrusion-height": [
                "coalesce",
                ["get", "render_height"],
                ["get", "height"],
                12,
              ],
              "fill-extrusion-base": [
                "coalesce",
                ["get", "render_min_height"],
                0,
              ],
              "fill-extrusion-opacity": 0.8,
            },
          });
        }
      } catch {
        // Style might not expose building source-layer
      }

      // 3. GPS Route GeoJSON + glowing casing + core line
      const coords: [number, number][] = pts.map((p) => [p.lng, p.lat]);
      const geojson: GeoJSON.FeatureCollection = {
        type: "FeatureCollection",
        features:
          coords.length >= 2
            ? [
                {
                  type: "Feature",
                  properties: {},
                  geometry: {
                    type: "LineString",
                    coordinates: coords,
                  },
                },
              ]
            : [],
      };

      const existingSource = map.getSource("healmo-route") as
        | import("maplibre-gl").GeoJSONSource
        | undefined;

      if (existingSource) {
        existingSource.setData(geojson);
      } else {
        map.addSource("healmo-route", {
          type: "geojson",
          data: geojson,
        });
      }

      if (!map.getLayer("healmo-route-casing")) {
        map.addLayer({
          id: "healmo-route-casing",
          type: "line",
          source: "healmo-route",
          layout: {
            "line-cap": "round",
            "line-join": "round",
          },
          paint: {
            "line-color": "#0066FF",
            "line-width": 9,
            "line-opacity": 0.35,
            "line-blur": 3,
          },
        });
      }

      if (!map.getLayer("healmo-route-core")) {
        map.addLayer({
          id: "healmo-route-core",
          type: "line",
          source: "healmo-route",
          layout: {
            "line-cap": "round",
            "line-join": "round",
          },
          paint: {
            "line-color": isDark ? "#C7F636" : "#0066FF",
            "line-width": 4.5,
          },
        });
      }

      if (!map.getLayer("healmo-route-inner")) {
        map.addLayer({
          id: "healmo-route-inner",
          type: "line",
          source: "healmo-route",
          layout: {
            "line-cap": "round",
            "line-join": "round",
          },
          paint: {
            "line-color": "#C7F636",
            "line-width": 2,
          },
        });
      }

      // 4. DOM Markers (Start, Finish, KM splits)
      markersRef.current.forEach((m) => m.remove());
      markersRef.current = [];

      if (pts.length > 0) {
        const startMarker = new maplibre.Marker({
          element: createPinElement("شروع", "start"),
          anchor: "bottom",
        })
          .setLngLat([pts[0].lng, pts[0].lat])
          .addTo(map);
        markersRef.current.push(startMarker);

        if (pts.length > 1) {
          const last = pts[pts.length - 1];
          const finishMarker = new maplibre.Marker({
            element: createPinElement("پایان", "finish"),
            anchor: "bottom",
          })
            .setLngLat([last.lng, last.lat])
            .addTo(map);
          markersRef.current.push(finishMarker);
        }

        pts.forEach((pt, idx) => {
          if (pt.km_split && idx > 0 && idx < pts.length - 1) {
            const kmMarker = new maplibre.Marker({
              element: createPinElement(`${toPersianDigits(pt.km_split)} ک‌م`, "km"),
              anchor: "center",
            })
              .setLngLat([pt.lng, pt.lat])
              .addTo(map);
            markersRef.current.push(kmMarker);
          }
        });

        // Fit map bounds to route
        if (pts.length >= 2) {
          const bounds = new maplibre.LngLatBounds();
          pts.forEach((p) => bounds.extend([p.lng, p.lat]));
          map.fitBounds(bounds, {
            padding: 56,
            pitch: is3DRef.current ? 58 : 0,
            bearing: is3DRef.current ? -24 : 0,
            maxZoom: 15.2,
            duration: 700,
          });
        }
      }
    },
    []
  );

  // Initialize MapLibre GL dynamically on client only
  useEffect(() => {
    if (useFallback || !containerRef.current) return;

    let cancelled = false;
    let mapInstance: import("maplibre-gl").Map | null = null;
    let loadTimeout: number | null = null;

    (async () => {
      try {
        const maplibre = await import("maplibre-gl");
        if (cancelled || !containerRef.current) return;
        if (typeof maplibre.setWorkerUrl === "function") {
          maplibre.setWorkerUrl("/maplibre-gl-worker.mjs");
        }
        maplibreModuleRef.current = maplibre;

        const pts = routePointsRef.current;
        const center: [number, number] =
          pts.length > 0 ? [pts[0].lng, pts[0].lat] : [51.4012, 35.8048];

        const map = new maplibre.Map({
          container: containerRef.current,
          style: themeRef.current === "dark" ? STYLE_DARK : STYLE_LIGHT,
          center,
          zoom: 13.8,
          pitch: is3DRef.current ? 58 : 0,
          bearing: is3DRef.current ? -24 : 0,
          canvasContextAttributes: { antialias: true },
          attributionControl: false,
        });
        mapInstance = map;
        mapRef.current = map;

        map.addControl(
          new maplibre.NavigationControl({ visualizePitch: true }),
          "top-left"
        );
        map.addControl(
          new maplibre.AttributionControl({ compact: true }),
          "bottom-left"
        );

        let loadedOnce = false;
        loadTimeout = window.setTimeout(() => {
          if (!loadedOnce && !cancelled) {
            setUseFallback(true);
          }
        }, 7000);

        map.on("load", () => {
          loadedOnce = true;
          if (loadTimeout) window.clearTimeout(loadTimeout);
          if (cancelled) return;
          setMapReady(true);
          hydrateMapLayers(map, maplibre);
        });

        map.on("style.load", () => {
          if (!cancelled && loadedOnce) {
            hydrateMapLayers(map, maplibre);
          }
        });

        map.on("error", () => {
          if (!loadedOnce && !cancelled) {
            if (loadTimeout) window.clearTimeout(loadTimeout);
            setUseFallback(true);
          }
        });
      } catch {
        if (!cancelled) setUseFallback(true);
      }
    })();

    return () => {
      cancelled = true;
      if (loadTimeout) window.clearTimeout(loadTimeout);
      markersRef.current.forEach((m) => m.remove());
      markersRef.current = [];
      scrubMarkerRef.current?.remove();
      scrubMarkerRef.current = null;
      if (mapInstance) {
        mapInstance.remove();
      }
      mapRef.current = null;
      setMapReady(false);
    };
  }, [hydrateMapLayers, useFallback]);

  // Sync OpenMapTiles style when Healmo theme toggles Light <-> Dark
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady || useFallback) return;
    try {
      map.setStyle(theme === "dark" ? STYLE_DARK : STYLE_LIGHT);
    } catch {
      // Ignore style switch error
    }
  }, [theme, mapReady, useFallback]);

  // Re-hydrate route layers when selected workout/routePoints change
  useEffect(() => {
    const map = mapRef.current;
    const maplibre = maplibreModuleRef.current;
    if (!map || !maplibre || !mapReady || useFallback) return;
    hydrateMapLayers(map, maplibre);
  }, [routePoints, mapReady, useFallback, hydrateMapLayers]);

  // Update scrubbed activePointIndex marker cleanly
  useEffect(() => {
    const map = mapRef.current;
    const maplibre = maplibreModuleRef.current;
    if (!map || !maplibre || !mapReady || useFallback) return;

    if (
      activePointIndex === null ||
      activePointIndex < 0 ||
      activePointIndex >= routePoints.length
    ) {
      scrubMarkerRef.current?.remove();
      scrubMarkerRef.current = null;
      return;
    }

    const pt = routePoints[activePointIndex];
    if (!scrubMarkerRef.current) {
      scrubMarkerRef.current = new maplibre.Marker({
        element: createPinElement("", "scrub"),
        anchor: "center",
      })
        .setLngLat([pt.lng, pt.lat])
        .addTo(map);
    } else {
      scrubMarkerRef.current.setLngLat([pt.lng, pt.lat]);
    }
  }, [activePointIndex, routePoints, mapReady, useFallback]);

  // 3D Flyover animation loop
  useEffect(() => {
    if (!isFlying || routePoints.length < 2) return;
    let step = activePointIndex ?? 0;

    const timer = window.setInterval(() => {
      step = (step + 1) % routePoints.length;
      onSelectPoint?.(step);

      const map = mapRef.current;
      if (map && mapReady && !useFallback) {
        const pt = routePoints[step];
        map.easeTo({
          center: [pt.lng, pt.lat],
          zoom: 15.2,
          pitch: 64,
          bearing: -24 + step * 7,
          duration: 520,
        });
      }

      if (step === routePoints.length - 1) {
        setIsFlying(false);
      }
    }, 560);

    return () => window.clearInterval(timer);
  }, [isFlying, routePoints, mapReady, useFallback, onSelectPoint, activePointIndex]);

  const handleToggle3D = () => {
    const next = !is3D;
    setIs3D(next);
    const map = mapRef.current;
    if (map && mapReady && !useFallback) {
      map.easeTo({
        pitch: next ? 58 : 0,
        bearing: next ? -24 : 0,
        duration: 450,
      });
    }
  };

  const handleResetView = () => {
    setIsFlying(false);
    const map = mapRef.current;
    const maplibre = maplibreModuleRef.current;
    if (map && maplibre && mapReady && !useFallback && routePoints.length >= 2) {
      const bounds = new maplibre.LngLatBounds();
      routePoints.forEach((p) => bounds.extend([p.lng, p.lat]));
      map.fitBounds(bounds, {
        padding: 56,
        pitch: is3D ? 58 : 0,
        bearing: is3D ? -24 : 0,
        maxZoom: 15.2,
        duration: 600,
      });
    }
  };

  if (routePoints.length === 0) {
    return (
      <div className="rounded-[24px] border border-dashed border-[#CBD5E1] dark:border-white/15 bg-[#F8FAFC] dark:bg-[#14161A] p-8 text-center space-y-2">
        <Compass className="w-8 h-8 mx-auto text-[#4D7C0F] dark:text-[#C7F636]" />
        <p className="text-sm font-extrabold text-[#0F172A] dark:text-white">
          این تمرین بدون مسیر GPS فضای باز ثبت شده است
        </p>
        <p className="text-xs text-[#64748B] dark:text-[#8A909B]">
          برای مشاهده نقشه سه‌بعدی مسیر، یکی از مسیرهای دویدن یا دوچرخه‌سواری تهران را انتخاب کنید یا یک مسیر جدید ضبط کنید.
        </p>
      </div>
    );
  }

  if (useFallback) {
    return (
      <IsometricTerrainFallback
        routePoints={routePoints}
        routeName={routeName}
        activePointIndex={activePointIndex}
        onSelectPoint={onSelectPoint}
        is3D={is3D}
        isFlying={isFlying}
        onToggle3D={handleToggle3D}
        onToggleFly={() => setIsFlying((f) => !f)}
        onRetryMapLibre={() => setUseFallback(false)}
        canUseWebGL={canUseWebGL}
        heightClassName={heightClassName}
      />
    );
  }

  const activePt =
    activePointIndex !== null &&
    activePointIndex >= 0 &&
    activePointIndex < routePoints.length
      ? routePoints[activePointIndex]
      : null;

  return (
    <div
      className={`relative w-full ${heightClassName} rounded-[24px] overflow-hidden border border-[#E2E8F0] dark:border-white/[0.08] bg-[#E2E8F0] dark:bg-[#0F172A] shadow-sm`}
    >
      <div ref={containerRef} className="w-full h-full" />

      {/* Top Overlay Toolbar */}
      <div className="absolute top-3 start-3 end-14 z-10 flex flex-wrap items-center justify-between gap-2 pointer-events-none">
        <div className="pointer-events-auto inline-flex items-center gap-1.5 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 px-3 py-1.5 text-[11px] font-extrabold text-[#0F172A] dark:text-white shadow-md">
          <Mountain className="w-3.5 h-3.5 text-[#0066FF] dark:text-[#C7F636]" />
          <span className="truncate max-w-[180px]">
            {routeName || "نقشه سه‌بعدی مسیر"}
          </span>
        </div>

        <div className="pointer-events-auto flex items-center gap-1.5">
          <button
            type="button"
            onClick={() => setIsFlying((f) => !f)}
            className={`h-8 px-3 rounded-full text-[11px] font-extrabold inline-flex items-center gap-1.5 shadow-md transition ${
              isFlying
                ? "bg-[#0066FF] text-white"
                : "bg-[#C7F636] text-[#0B0C0E] hover:brightness-95"
            }`}
          >
            {isFlying ? (
              <>
                <Pause className="w-3.5 h-3.5" />
                <span>توقف پرواز</span>
              </>
            ) : (
              <>
                <Play className="w-3.5 h-3.5" />
                <span>پرواز سه‌بعدی مسیر</span>
              </>
            )}
          </button>

          <button
            type="button"
            onClick={handleToggle3D}
            className="h-8 px-2.5 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 text-[11px] font-extrabold text-[#0F172A] dark:text-white shadow-md inline-flex items-center gap-1"
          >
            <Layers className="w-3.5 h-3.5 text-[#4D7C0F] dark:text-[#C7F636]" />
            <span>{is3D ? "۳D" : "۲D"}</span>
          </button>

          <button
            type="button"
            onClick={handleResetView}
            title="نمای کامل مسیر"
            aria-label="نمای کامل مسیر"
            className="w-8 h-8 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 text-[#475569] dark:text-[#CBD5E1] shadow-md flex items-center justify-center"
          >
            <RotateCcw className="w-3.5 h-3.5" />
          </button>

          <button
            type="button"
            onClick={() => setUseFallback(true)}
            className="h-8 px-2.5 rounded-full bg-white/90 dark:bg-[#14161A]/90 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 text-[10.5px] font-bold text-[#475569] dark:text-[#CBD5E1] shadow-md hidden sm:inline-flex items-center"
          >
            نمای توپوگرافی
          </button>
        </div>
      </div>

      {/* Live Scrubbed Point Telemetry Pill */}
      {activePt && (
        <div className="absolute bottom-3 start-3 z-10 pointer-events-none">
          <div className="rounded-2xl bg-white/92 dark:bg-[#14161A]/92 backdrop-blur-md border border-[#E2E8F0] dark:border-white/10 px-3 py-1.5 text-[11px] flex items-center gap-3 shadow-md">
            <span className="font-extrabold text-[#0F172A] dark:text-white">
              ارتفاع: {toPersianDigits(activePt.ele ?? 1450)} متر
            </span>
            {activePt.hr && (
              <span className="text-[#475569] dark:text-[#CBD5E1] font-semibold">
                ضربان: {toPersianDigits(activePt.hr)} bpm
              </span>
            )}
            {activePt.pace_sec_per_km && (
              <span className="text-[#3F6212] dark:text-[#C7F636] font-bold">
                ریتم: {formatPace(activePt.pace_sec_per_km)}
              </span>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
