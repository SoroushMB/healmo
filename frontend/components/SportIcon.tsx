import { normalizePersianText } from "@/lib/persian";

export function SportIcon({
  sport,
  className = "w-4 h-4",
}: {
  sport: string;
  className?: string;
}) {
  const s = normalizePersianText(sport);

  if (s.includes("فوتسال")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="12" cy="12" r="9" fill="#1E293B" stroke="#C7F636" strokeWidth="1.6" />
        <polygon points="12,7 15.5,9.8 14.2,14 9.8,14 8.5,9.8" fill="#C7F636" />
      </svg>
    );
  }

  if (s.includes("بسکتبال")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="12" cy="12" r="9" fill="#9A3412" stroke="#FB923C" strokeWidth="1.6" />
        <path d="M3 12 H21 M12 3 V21 M6 5.5 C9 9 9 15 6 18.5 M18 5.5 C15 9 15 15 18 18.5" stroke="#FED7AA" strokeWidth="1.2" />
      </svg>
    );
  }

  if (s.includes("والیبال")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="12" cy="12" r="9" fill="#1E3A8A" stroke="#60A5FA" strokeWidth="1.6" />
        <path d="M5 10 Q12 13 19 8 M8 19 Q12 12 12 3 M17 19 Q12 13 6 7" stroke="#E0F2FE" strokeWidth="1.2" />
      </svg>
    );
  }

  if (s.includes("یوگا") || s.includes("پیلاتس") || s.includes("تندرستی")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="12" cy="12" r="9" fill="#064E3B" stroke="#34D399" strokeWidth="1.6" />
        <path d="M12 7 C14 9.5 15 12 12 17 C9 12 10 9.5 12 7 Z" fill="#6EE7B7" />
      </svg>
    );
  }

  if (s.includes("دویدن") || s.includes("دوومیدانی")) {
    return (
      <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
        <circle cx="12" cy="12" r="9" fill="#312E81" stroke="#A78BFA" strokeWidth="1.6" />
        <path d="M8 15 L12 9 L14 12 L17 9" stroke="#C7F636" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
    );
  }

  // Default racket / padel / tennis / squash / badminton
  return (
    <svg viewBox="0 0 24 24" fill="none" className={className} aria-hidden="true">
      <circle cx="12" cy="12" r="9" fill="#365314" stroke="#C7F636" strokeWidth="1.6" />
      <path d="M6.5 8.5 Q12 12 6.5 15.5 M17.5 8.5 Q12 12 17.5 15.5" stroke="#ECFCCB" strokeWidth="1.4" strokeLinecap="round" />
    </svg>
  );
}
