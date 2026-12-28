"use client";

import { ReactNode, useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Button } from "primereact/button";
import { ProgressSpinner } from "primereact/progressspinner";
import { profileApi } from "@/entities/profile/api";
import { Profile } from "@/entities/profile/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { ThemeToggle } from "@/shared/ui/ThemeToggle";
import { useAppToast } from "@/app/providers";
import { ProfileSettingsDialog } from "./ProfileSettingsDialog";

interface Props {
  profileId: string;
  children: ReactNode;
}

export function ProfileShell({ profileId, children }: Props) {
  const pathname = usePathname();
  const toast = useAppToast();
  const [profile, setProfile] = useState<Profile | null>(null);
  const [loading, setLoading] = useState(true);
  const [showSettings, setShowSettings] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setProfile(await profileApi.get(profileId));
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setLoading(false);
    }
  }, [profileId, toast]);

  useEffect(() => {
    load();
  }, [load]);

  if (loading) {
    return (
      <div className="min-h-screen flex align-items-center justify-content-center">
        <ProgressSpinner style={{ width: 40, height: 40 }} />
      </div>
    );
  }

  if (!profile) {
    return (
      <div className="min-h-screen flex flex-column align-items-center justify-content-center gap-3">
        <div className="text-lg font-semibold">Profile not found</div>
        <Link href="/">
          <Button label="Back to Profiles" icon="pi pi-arrow-left" />
        </Link>
      </div>
    );
  }

  const navItems = [
    { href: `/profiles/${profileId}/receivers`, label: "Receivers", icon: "pi pi-wifi" },
    { href: `/profiles/${profileId}/templates`, label: "Senders", icon: "pi pi-send" },
    { href: `/profiles/${profileId}/rules`, label: "Rules", icon: "pi pi-sitemap" },
    { href: `/profiles/${profileId}/scenarios`, label: "Scenarios", icon: "pi pi-play-circle" },
    { href: `/profiles/${profileId}/exchanges`, label: "Exchanges", icon: "pi pi-arrow-right-arrow-left" }
  ];

  const activeLabel = navItems.find((n) => pathname?.startsWith(n.href))?.label || "Workspace";

  return (
    <div className="sandbox-shell">
      <aside className="sandbox-sidebar">
        <div className="p-3 border-bottom-1 surface-border flex align-items-center gap-2">
          <div
            className="flex align-items-center justify-content-center border-round-lg"
            style={{ width: 34, height: 34, background: "var(--sb-accent)", color: "#fff" }}
          >
            <i className="pi pi-cog" />
          </div>
          <span className="font-bold text-sm text-900">KSAP API Sandbox</span>
        </div>

        <div className="p-3 border-bottom-1 surface-border">
          <Link href="/" className="sandbox-nav-link mb-2 p-2 text-xs">
            <i className="pi pi-angle-left" /> All Profiles
          </Link>
          <div className="sandbox-profile-chip">
            <div className="font-bold text-sm text-900">{profile.name}</div>
            <div className="mono text-xs text-500">{profile.code}</div>
          </div>
        </div>

        <nav className="p-3 flex flex-column gap-2 flex-1">
          {navItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className={`sandbox-nav-link ${pathname?.startsWith(item.href) ? "active" : ""}`}
            >
              <i className={item.icon} />
              <span>{item.label}</span>
            </Link>
          ))}
        </nav>

        <div className="p-3 border-top-1 surface-border">
          <Button
            label="Profile Settings"
            icon="pi pi-sliders-h"
            outlined
            size="small"
            className="w-full"
            onClick={() => setShowSettings(true)}
          />
        </div>
      </aside>

      <div className="sandbox-main">
        <header className="sandbox-topbar">
          <div className="text-sm text-600">
            <span className="font-medium text-800">{profile.name}</span>
            <span className="mx-2">/</span>
            <span className="font-semibold text-900">{activeLabel}</span>
          </div>
          <div className="flex align-items-center gap-3">
            <ThemeToggle />
          </div>
        </header>
        <main className="sandbox-content">{children}</main>
      </div>

      <ProfileSettingsDialog
        visible={showSettings}
        profile={profile}
        onHide={() => setShowSettings(false)}
        onUpdated={setProfile}
      />
    </div>
  );
}
