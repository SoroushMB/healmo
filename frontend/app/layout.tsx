import type { Metadata, Viewport } from "next";
import localFont from "next/font/local";
import { AppShell } from "@/components/AppShell";
import { HealmoProvider } from "@/components/HealmoProvider";
import "./globals.css";

const peyda = localFont({
  variable: "--font-peyda",
  display: "swap",
  fallback: ["Peyda", "Tahoma", "sans-serif"],
  src: [
    {
      path: "../public/fonts/peyda/PeydaWeb-Thin.woff2",
      weight: "100",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/peydaWeb-extralight.woff2",
      weight: "200",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/peydaWeb-light.woff2",
      weight: "300",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/PeydaWeb-Regular.woff2",
      weight: "400",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/PeydaWeb-Medium.woff2",
      weight: "500",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/PeydaWeb-SemiBold.woff2",
      weight: "600",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/PeydaWeb-Bold.woff2",
      weight: "700",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/PeydaWeb-ExtraBold.woff2",
      weight: "800",
      style: "normal",
    },
    {
      path: "../public/fonts/peyda/PeydaWeb-Black.woff2",
      weight: "900",
      style: "normal",
    },
  ],
});

export const metadata: Metadata = {
  title: "هیلمو | کشف رویدادها، رزرو زمین و باشگاه‌های ورزشی",
  description:
    "پلتفرم جامع پیدا کردن رویدادهای ورزشی، رزرو مجموعه‌های پدل و تندرستی، پیشنهادهای اختصاصی، رده‌بندی بازیکنان و باشگاه‌های ورزشی.",
};

export const viewport: Viewport = {
  width: "device-width",
  initialScale: 1,
  maximumScale: 1,
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#F6F8FB" },
    { media: "(prefers-color-scheme: dark)", color: "#0B0C0E" },
  ],
};

const THEME_INIT_SCRIPT = `
(function() {
  try {
    var saved = localStorage.getItem('healmo_theme');
    if (saved === 'dark') {
      document.documentElement.classList.add('dark');
      document.documentElement.style.colorScheme = 'dark';
    } else {
      document.documentElement.classList.remove('dark');
      document.documentElement.style.colorScheme = 'light';
    }
  } catch (e) {}
})();
`;

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="fa" dir="rtl" className={peyda.variable} suppressHydrationWarning>
      <head>
        <script dangerouslySetInnerHTML={{ __html: THEME_INIT_SCRIPT }} />
      </head>
      <body
        className={`${peyda.className} font-sans antialiased bg-[#F6F8FB] text-[#0F172A] dark:bg-[#050608] dark:text-white transition-colors duration-200`}
      >
        <HealmoProvider>
          <AppShell>{children}</AppShell>
        </HealmoProvider>
      </body>
    </html>
  );
}
