"use client";

import { useAppTheme } from "@/app/providers";

export function ThemeToggle() {
  const { theme, toggleTheme } = useAppTheme();
  const isDark = theme === "dark";

  return (
    <button
      type="button"
      className="theme-toggle-btn"
      onClick={toggleTheme}
      aria-label={isDark ? "Switch to light theme" : "Switch to dark theme"}
      title={isDark ? "Switch to light theme" : "Switch to dark theme"}
    >
      <i className={`pi ${isDark ? "pi-sun" : "pi-moon"}`} />
      <span>{isDark ? "Light" : "Dark"}</span>
    </button>
  );
}
