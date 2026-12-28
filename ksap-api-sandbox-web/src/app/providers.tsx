"use client";

import { PrimeReactProvider } from "primereact/api";
import { ConfirmDialog } from "primereact/confirmdialog";
import { Toast } from "primereact/toast";
import { createContext, ReactNode, useCallback, useContext, useEffect, useMemo, useRef, useState } from "react";

export type AppTheme = "light" | "dark";

interface ToastApi {
  success: (detail: string, summary?: string) => void;
  error: (detail: string, summary?: string) => void;
  info: (detail: string, summary?: string) => void;
}

interface ThemeApi {
  theme: AppTheme;
  toggleTheme: () => void;
  setTheme: (theme: AppTheme) => void;
}

const ToastContext = createContext<ToastApi | null>(null);
const ThemeContext = createContext<ThemeApi | null>(null);

export function useAppToast(): ToastApi {
  const ctx = useContext(ToastContext);
  if (!ctx) {
    throw new Error("useAppToast must be used within Providers");
  }
  return ctx;
}

export function useAppTheme(): ThemeApi {
  const ctx = useContext(ThemeContext);
  if (!ctx) {
    throw new Error("useAppTheme must be used within Providers");
  }
  return ctx;
}

export function Providers({ children }: { children: ReactNode }) {
  const toastRef = useRef<Toast>(null);
  const [theme, setThemeState] = useState<AppTheme>("light");

  useEffect(() => {
    try {
      const saved = window.localStorage.getItem("ksap-sandbox-theme");
      const next: AppTheme = saved === "dark" ? "dark" : "light";
      setThemeState(next);
      document.documentElement.setAttribute("data-theme", next);
    } catch {
      document.documentElement.setAttribute("data-theme", "light");
    }
  }, []);

  const setTheme = useCallback((next: AppTheme) => {
    setThemeState(next);
    document.documentElement.setAttribute("data-theme", next);
    try {
      window.localStorage.setItem("ksap-sandbox-theme", next);
    } catch {
      return;
    }
  }, []);

  const toggleTheme = useCallback(() => {
    setThemeState((prev) => {
      const next: AppTheme = prev === "light" ? "dark" : "light";
      document.documentElement.setAttribute("data-theme", next);
      try {
        window.localStorage.setItem("ksap-sandbox-theme", next);
      } catch {
        return next;
      }
      return next;
    });
  }, []);

  const toastApi = useMemo<ToastApi>(
    () => ({
      success: (detail, summary = "Success") =>
        toastRef.current?.show({ severity: "success", summary, detail, life: 3000 }),
      error: (detail, summary = "Error") =>
        toastRef.current?.show({ severity: "error", summary, detail, life: 5500 }),
      info: (detail, summary = "Info") =>
        toastRef.current?.show({ severity: "info", summary, detail, life: 3000 })
    }),
    []
  );

  const themeApi = useMemo<ThemeApi>(
    () => ({
      theme,
      toggleTheme,
      setTheme
    }),
    [theme, toggleTheme, setTheme]
  );

  return (
    <PrimeReactProvider>
      <ThemeContext.Provider value={themeApi}>
        <ToastContext.Provider value={toastApi}>
          <Toast ref={toastRef} position="bottom-right" />
          <ConfirmDialog />
          {children}
        </ToastContext.Provider>
      </ThemeContext.Provider>
    </PrimeReactProvider>
  );
}
