"use client";

import { useCallback, useEffect, useState } from "react";
import Link from "next/link";
import { Button } from "primereact/button";
import { InputText } from "primereact/inputtext";
import { ProgressSpinner } from "primereact/progressspinner";
import { profileApi } from "@/entities/profile/api";
import { Profile } from "@/entities/profile/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { ThemeToggle } from "@/shared/ui/ThemeToggle";
import { CreateProfileDialog } from "@/widgets/profile-picker/CreateProfileDialog";
import { ImportProfileDialog } from "@/widgets/profile-picker/ImportProfileDialog";
import { useAppToast } from "./providers";

export default function HomePage() {
  const toast = useAppToast();
  const [profiles, setProfiles] = useState<Profile[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [exportingId, setExportingId] = useState<string | null>(null);
  const [showCreate, setShowCreate] = useState(false);
  const [showImport, setShowImport] = useState(false);

  const loadProfiles = useCallback(async () => {
    setLoading(true);
    try {
      const list = await profileApi.list();
      setProfiles(list);
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setLoading(false);
    }
  }, [toast]);

  useEffect(() => {
    loadProfiles();
  }, [loadProfiles]);

  const handleExport = async (profile: Profile) => {
    setExportingId(profile.id);
    try {
      const bundle = await profileApi.exportProfile(profile.id);
      const blob = new Blob([JSON.stringify(bundle, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `${profile.code}-sandbox-export.json`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      toast.success(`Exported ${profile.name}.`);
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setExportingId(null);
    }
  };

  const filtered = profiles.filter((p) => {
    const q = search.trim().toLowerCase();
    if (!q) return true;
    return p.name.toLowerCase().includes(q) || p.code.toLowerCase().includes(q) || p.targetBaseUrl.toLowerCase().includes(q);
  });

  return (
    <div className="min-h-screen flex flex-column">
      <header className="sandbox-topbar">
        <div className="flex align-items-center gap-3">
          <div
            className="flex align-items-center justify-content-center border-round-lg"
            style={{ width: 34, height: 34, background: "var(--sb-accent)", color: "#fff" }}
          >
            <i className="pi pi-cog" />
          </div>
          <span className="font-bold text-900">KSAP API Sandbox</span>
        </div>
        <div className="flex align-items-center gap-3">
          <ThemeToggle />
          <Button label="Import Profile" icon="pi pi-upload" outlined size="small" onClick={() => setShowImport(true)} />
          <Button label="Create Profile" icon="pi pi-plus" size="small" onClick={() => setShowCreate(true)} />
        </div>
      </header>

      <main className="p-4 md:p-6 mx-auto w-full" style={{ maxWidth: 1140 }}>
        {loading ? (
          <div className="flex justify-content-center py-8">
            <ProgressSpinner style={{ width: 40, height: 40 }} />
          </div>
        ) : profiles.length === 0 ? (
          <div className="sandbox-card p-6 text-center mx-auto mt-6" style={{ maxWidth: 520 }}>
            <div
              className="mx-auto mb-4 flex align-items-center justify-content-center border-round-xl"
              style={{ width: 64, height: 64, background: "var(--sb-accent-soft)", color: "var(--sb-accent)" }}
            >
              <i className="pi pi-database text-3xl" />
            </div>
            <h1 className="text-2xl font-bold text-900 mt-0 mb-2">No profiles yet</h1>
            <p className="text-sm text-600 mb-5">
              Create a local sandbox profile or import an exported JSON file to get started.
            </p>
            <div className="flex justify-content-center gap-3 flex-wrap">
              <Button label="Create Profile" icon="pi pi-plus" onClick={() => setShowCreate(true)} />
              <Button label="Import Profile" icon="pi pi-upload" outlined onClick={() => setShowImport(true)} />
            </div>
          </div>
        ) : (
          <div>
            <div className="flex flex-column md:flex-row md:align-items-end justify-content-between gap-3 mb-4">
              <div>
                <h1 className="text-2xl font-bold text-900 m-0">Profiles</h1>
                <p className="text-sm text-600 mt-1 mb-0">
                  Select a profile to manage Receivers, Senders, Rules, Scenarios, and Exchanges.
                </p>
              </div>
              <InputText
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search profiles..."
                className="w-full md:w-18rem"
              />
            </div>

            <div className="grid">
              {filtered.map((p) => (
                <div key={p.id} className="col-12 md:col-6 lg:col-4">
                  <div className="sandbox-card sandbox-card-interactive p-4 h-full flex flex-column justify-content-between gap-4">
                    <div>
                      <div className="flex align-items-start justify-content-between gap-3 mb-2">
                        <div>
                          <div className="font-bold text-900 text-lg">{p.name}</div>
                          <span className="mono text-xs surface-100 px-2 py-1 border-round text-700">{p.code}</span>
                        </div>
                      </div>
                      <div className="text-xs text-500 mt-3 mono word-break-all">{p.targetBaseUrl}</div>
                    </div>
                    <div className="flex gap-3">
                      <Link href={`/profiles/${p.id}/receivers`} className="no-underline flex-1">
                        <Button label="Open" icon="pi pi-arrow-right" iconPos="right" className="w-full" />
                      </Link>
                      <Button
                        label="Export"
                        icon="pi pi-download"
                        outlined
                        loading={exportingId === p.id}
                        onClick={() => handleExport(p)}
                      />
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}
      </main>

      <CreateProfileDialog
        visible={showCreate}
        onHide={() => setShowCreate(false)}
        onCreated={(p) => setProfiles((prev) => [p, ...prev])}
      />
      <ImportProfileDialog
        visible={showImport}
        onHide={() => setShowImport(false)}
        onImported={loadProfiles}
      />
    </div>
  );
}
