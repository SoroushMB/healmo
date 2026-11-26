import { normalizePersianText } from "./persian";

const ASSET_MAP: Record<string, string> = {
  "/images/avatar-user.png": "/images/avatar-user.jpg",
  "/images/avatar-user.jpg": "/images/avatar-user.jpg",
  "/images/profile-skyline.png": "/images/profile-skyline.svg",
  "/images/profile-skyline.svg": "/images/profile-skyline.svg",
  "/images/hero-court.png": "/images/hero-court.svg",
  "/images/hero-court.svg": "/images/hero-court.svg",
  "/images/activity-padel.png": "/images/activity-padel.svg",
  "/images/activity-padel.svg": "/images/activity-padel.svg",
  "/images/activity-wellness.png": "/images/activity-wellness.jpg",
  "/images/activity-wellness.jpg": "/images/activity-wellness.jpg",
  "/images/venue-center.png": "/images/venue-center.jpg",
  "/images/venue-center.jpg": "/images/venue-center.jpg",
  "/images/venue-stadium.png": "/images/venue-stadium.svg",
  "/images/venue-stadium.svg": "/images/venue-stadium.svg",
  "/images/venue-indoor.png": "/images/venue-indoor.svg",
  "/images/venue-indoor.svg": "/images/venue-indoor.svg",
};

const BADGE_ARTWORK_MAP: Record<string, string> = {
  "streak-3-weeks": "/images/badge-streak.svg",
  "early-bird": "/images/badge-earlybird.svg",
  "zero-no-shows": "/images/badge-zeronoshow.svg",
};

export type AssetKind = "activity" | "venue" | "avatar" | "banner" | "hero";

export function resolveImageUrl(
  rawUrl: string | null | undefined,
  kind: AssetKind = "activity",
  sportHint?: string
): string {
  const trimmed = (rawUrl || "").trim();
  if (trimmed && ASSET_MAP[trimmed]) {
    return ASSET_MAP[trimmed];
  }
  if (trimmed && (trimmed.startsWith("http://") || trimmed.startsWith("https://"))) {
    return trimmed;
  }

  if (kind === "avatar") return "/images/avatar-user.jpg";
  if (kind === "banner") return "/images/profile-skyline.svg";
  if (kind === "hero") return "/images/hero-court.svg";
  if (kind === "venue") return "/images/venue-center.jpg";

  const normalizedSport = normalizePersianText(sportHint || "");
  if (
    normalizedSport.includes("پدل") ||
    normalizedSport.includes("تنیس") ||
    normalizedSport.includes("اسکواش") ||
    normalizedSport.includes("بدمینتون")
  ) {
    return "/images/activity-padel.svg";
  }
  return "/images/activity-wellness.jpg";
}

export function resolveBadgeImage(slug: string): string | null {
  return BADGE_ARTWORK_MAP[slug] || null;
}
