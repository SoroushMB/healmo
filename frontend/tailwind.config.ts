import type { Config } from "tailwindcss";

const config: Config = {
  darkMode: "class",
  content: [
    "./app/**/*.{js,ts,jsx,tsx,mdx}",
    "./components/**/*.{js,ts,jsx,tsx,mdx}",
    "./lib/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      fontFamily: {
        sans: ["var(--font-peyda)", "Peyda", "Tahoma", "sans-serif"],
      },
      colors: {
        healmo: {
          backdrop: "#050608",
          bg: "#0B0C0E",
          surface: "#14161A",
          elevated: "#1A1D23",
          lime: "#C7F636",
          limeDeep: "#3F6212",
          muted: "#8A909B",
          gold: "#FACC15",
          canvas: "#F6F8FB",
          ink: "#0F172A",
          slate: "#475569",
          hairline: "#E2E8F0",
        },
      },
      boxShadow: {
        lime: "0 10px 26px rgba(132, 204, 22, 0.28)",
        cardLight: "0 6px 24px rgba(15, 23, 42, 0.05)",
      },
    },
  },
  plugins: [],
};

export default config;
