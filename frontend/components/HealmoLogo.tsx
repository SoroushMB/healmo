"use client";

import React from "react";

interface HealmoLogoProps {
  variant?: "full" | "small";
  onDarkBanner?: boolean;
  className?: string;
}

export function HealmoLogo({
  variant = "full",
  onDarkBanner = false,
  className = "",
}: HealmoLogoProps) {
  if (variant === "small") {
    return (
      <span
        className={`inline-flex items-center justify-center rounded-xl transition ${
          onDarkBanner
            ? "bg-white/95 p-1.5 shadow-md"
            : "bg-white border border-[#E2E8F0] p-1.5 shadow-sm dark:bg-white/95 dark:border-transparent"
        } ${className}`}
      >
        <img
          src="/images/small-logo.png"
          alt="هیلمو"
          className="h-6 w-6 object-contain"
        />
      </span>
    );
  }

  return (
    <span
      className={`inline-flex items-center justify-center rounded-2xl transition ${
        onDarkBanner
          ? "bg-white/95 backdrop-blur-md px-3 py-1.5 shadow-lg"
          : "bg-transparent dark:bg-white/95 dark:px-3 dark:py-1.5 dark:shadow-sm"
      } ${className}`}
    >
      <img
        src="/images/full-logo.png"
        alt="هیلمو"
        className="h-7 w-auto object-contain"
      />
    </span>
  );
}
