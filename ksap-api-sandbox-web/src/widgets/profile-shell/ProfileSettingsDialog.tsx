"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { Button } from "primereact/button";
import { confirmDialog } from "primereact/confirmdialog";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputSwitch } from "primereact/inputswitch";
import { InputText } from "primereact/inputtext";
import { InputTextarea } from "primereact/inputtextarea";
import { TabPanel, TabView } from "primereact/tabview";
import { profileApi } from "@/entities/profile/api";
import { Profile, ProfileVariable, Secret, SecretSourceType, TargetAuthType } from "@/entities/profile/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { useAppToast } from "@/app/providers";

const AUTH_OPTIONS: TargetAuthType[] = ["NONE", "BASIC", "BEARER_STATIC", "API_KEY_HEADER", "OAUTH2_CC"];
const OVERRIDE_OPTIONS = ["NONE", "NORMAL", "DOWN", "FAIL_N_THEN_OK", "REJECT", "SLOW", "NO_ACK", "AUTH_FAIL"];
const SECRET_SOURCES: SecretSourceType[] = ["ENV", "FILE"];

interface Props {
  visible: boolean;
  profile: Profile;
  onHide: () => void;
  onUpdated: (profile: Profile) => void;
}

export function ProfileSettingsDialog({ visible, profile, onHide, onUpdated }: Props) {
  const router = useRouter();
  const toast = useAppToast();
  const [name, setName] = useState(profile.name);
  const [enabled, setEnabled] = useState(profile.enabled);
  const [overrideMode, setOverrideMode] = useState(profile.overrideMode || "NONE");
  const [targetBaseUrl, setTargetBaseUrl] = useState(profile.targetBaseUrl);
  const [targetAuthType, setTargetAuthType] = useState<TargetAuthType>(profile.targetAuthType || "NONE");
  const [targetAuthConfig, setTargetAuthConfig] = useState(profile.targetAuthConfig || "");
  const [targetSecretId, setTargetSecretId] = useState<string | null>(profile.targetSecretId);
  const [repeatKeyName, setRepeatKeyName] = useState(profile.repeatKeyName || "Idempotency-Key");
  const [tokenReceiverEnabled, setTokenReceiverEnabled] = useState(profile.tokenReceiverEnabled);
  const [tokenClientId, setTokenClientId] = useState(profile.tokenClientId || "");
  const [tokenSecretId, setTokenSecretId] = useState<string | null>(profile.tokenSecretId);
  const [tokenTtlSeconds, setTokenTtlSeconds] = useState<number>(profile.tokenTtlSeconds || 3600);
  const [variables, setVariables] = useState<ProfileVariable[]>([]);
  const [secrets, setSecrets] = useState<Secret[]>([]);
  const [newVarKey, setNewVarKey] = useState("");
  const [newVarValue, setNewVarValue] = useState("");
  const [newSecretName, setNewSecretName] = useState("");
  const [newSecretSource, setNewSecretSource] = useState<SecretSourceType>("ENV");
  const [newSecretRef, setNewSecretRef] = useState("");
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!visible) return;
    setName(profile.name);
    setEnabled(profile.enabled);
    setOverrideMode(profile.overrideMode || "NONE");
    setTargetBaseUrl(profile.targetBaseUrl);
    setTargetAuthType(profile.targetAuthType || "NONE");
    setTargetAuthConfig(profile.targetAuthConfig || "");
    setTargetSecretId(profile.targetSecretId);
    setRepeatKeyName(profile.repeatKeyName || "Idempotency-Key");
    setTokenReceiverEnabled(profile.tokenReceiverEnabled);
    setTokenClientId(profile.tokenClientId || "");
    setTokenSecretId(profile.tokenSecretId);
    setTokenTtlSeconds(profile.tokenTtlSeconds || 3600);
    Promise.all([profileApi.listVariables(profile.id), profileApi.listSecrets(profile.id)])
      .then(([vars, secs]) => {
        setVariables(vars);
        setSecrets(secs);
      })
      .catch((err) => toast.error(formatApiError(err)));
  }, [visible, profile]);

  const handleSave = async () => {
    if (targetAuthConfig.trim()) {
      try {
        JSON.parse(targetAuthConfig);
      } catch {
        toast.error("Target Auth Config must be valid JSON");
        return;
      }
    }
    setSaving(true);
    try {
      const updated = await profileApi.update(profile.id, {
        code: profile.code,
        name: name.trim(),
        enabled,
        overrideMode: overrideMode === "NONE" ? null : overrideMode,
        targetBaseUrl: targetBaseUrl.trim().replace(/\/+$/, ""),
        targetAuthType,
        targetAuthConfig: targetAuthConfig.trim() || null,
        targetSecretId,
        repeatKeySource: profile.repeatKeySource || "HEADER",
        repeatKeyName: repeatKeyName.trim() || "Idempotency-Key",
        tokenReceiverEnabled,
        tokenClientId: tokenClientId.trim() || null,
        tokenSecretId,
        tokenTtlSeconds
      });
      toast.success("Profile settings saved");
      onUpdated(updated);
      onHide();
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  const handleAddVariable = async () => {
    if (!newVarKey.trim()) return;
    try {
      await profileApi.upsertVariable(profile.id, newVarKey.trim(), newVarValue);
      setNewVarKey("");
      setNewVarValue("");
      setVariables(await profileApi.listVariables(profile.id));
      toast.success("Variable saved");
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleDeleteVariable = async (variableId: string) => {
    try {
      await profileApi.deleteVariable(profile.id, variableId);
      setVariables((prev) => prev.filter((v) => v.id !== variableId));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleAddSecret = async () => {
    if (!newSecretName.trim() || !newSecretRef.trim()) return;
    try {
      await profileApi.createSecret(profile.id, {
        name: newSecretName.trim(),
        sourceType: newSecretSource,
        referenceValue: newSecretRef.trim()
      });
      setNewSecretName("");
      setNewSecretRef("");
      setSecrets(await profileApi.listSecrets(profile.id));
      toast.success("Secret added");
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleDeleteSecret = async (secretId: string) => {
    try {
      await profileApi.deleteSecret(profile.id, secretId);
      setSecrets((prev) => prev.filter((s) => s.id !== secretId));
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleExport = async () => {
    try {
      const data = await profileApi.exportProfile(profile.id);
      const blob = new Blob([JSON.stringify(data, null, 2)], { type: "application/json" });
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `${profile.code}-export.json`;
      a.click();
      URL.revokeObjectURL(url);
      toast.success("Exported profile JSON");
    } catch (err) {
      toast.error(formatApiError(err));
    }
  };

  const handleDelete = () => {
    confirmDialog({
      message: `Delete profile "${profile.name}" (${profile.code}) and all its data?`,
      header: "Confirm Delete",
      icon: "pi pi-exclamation-triangle",
      acceptClassName: "p-button-danger",
      accept: async () => {
        try {
          await profileApi.remove(profile.id);
          toast.success("Profile deleted");
          onHide();
          router.push("/");
        } catch (err) {
          toast.error(formatApiError(err));
        }
      }
    });
  };

  const secretOptions = secrets.map((s) => ({ label: `${s.name} (${s.sourceType})`, value: s.id }));

  return (
    <Dialog
      header={`Profile Settings — ${profile.code}`}
      visible={visible}
      onHide={onHide}
      style={{ width: "min(760px, 96vw)" }}
      modal
    >
      <TabView>
        <TabPanel header="General & Integration">
          <div className="flex flex-column gap-3 pt-2">
            <div className="flex align-items-center justify-content-between p-3 surface-50 border-round border-1 surface-border">
              <div>
                <div className="font-semibold text-sm">Profile Enabled</div>
                <div className="text-xs text-500 mono">/sys/{profile.code}/**</div>
              </div>
              <InputSwitch checked={enabled} onChange={(e) => setEnabled(Boolean(e.value))} />
            </div>
            <div className="grid">
              <div className="col-12 md:col-6">
                <label className="block text-xs font-semibold text-700 mb-1">Profile Name</label>
                <InputText value={name} onChange={(e) => setName(e.target.value)} className="w-full" />
              </div>
              <div className="col-12 md:col-6">
                <label className="block text-xs font-semibold text-700 mb-1">Global Override Mode</label>
                <Dropdown value={overrideMode} options={OVERRIDE_OPTIONS} onChange={(e) => setOverrideMode(e.value)} className="w-full" />
              </div>
            </div>
            <div>
              <label className="block text-xs font-semibold text-700 mb-1">Target Base URL</label>
              <InputText value={targetBaseUrl} onChange={(e) => setTargetBaseUrl(e.target.value)} className="w-full mono text-sm" />
            </div>
            <div className="grid">
              <div className="col-12 md:col-4">
                <label className="block text-xs font-semibold text-700 mb-1">Outbound Auth Type</label>
                <Dropdown value={targetAuthType} options={AUTH_OPTIONS} onChange={(e) => setTargetAuthType(e.value)} className="w-full" />
              </div>
              <div className="col-12 md:col-4">
                <label className="block text-xs font-semibold text-700 mb-1">Outbound Secret</label>
                <Dropdown
                  value={targetSecretId}
                  options={secretOptions}
                  onChange={(e) => setTargetSecretId(e.value)}
                  showClear
                  placeholder="None"
                  className="w-full"
                />
              </div>
              <div className="col-12 md:col-4">
                <label className="block text-xs font-semibold text-700 mb-1">Repeat Key Header</label>
                <InputText value={repeatKeyName} onChange={(e) => setRepeatKeyName(e.target.value)} className="w-full mono text-sm" />
              </div>
            </div>
            <div>
              <label className="block text-xs font-semibold text-700 mb-1">Target Auth Config (JSON)</label>
              <InputTextarea
                value={targetAuthConfig}
                onChange={(e) => setTargetAuthConfig(e.target.value)}
                rows={3}
                className="w-full mono text-xs"
                placeholder='{"tokenUrl":"https://...","clientId":"...","scope":"..."}'
              />
            </div>
            <div className="flex align-items-center justify-content-between pt-2 border-top-1 surface-border">
              <span className="text-sm font-medium text-700">Inbound OAuth2 Token Receiver</span>
              <InputSwitch checked={tokenReceiverEnabled} onChange={(e) => setTokenReceiverEnabled(Boolean(e.value))} />
            </div>
            {tokenReceiverEnabled && (
              <div className="grid">
                <div className="col-12 md:col-4">
                  <label className="block text-xs font-semibold text-700 mb-1">Client ID</label>
                  <InputText value={tokenClientId} onChange={(e) => setTokenClientId(e.target.value)} className="w-full" />
                </div>
                <div className="col-12 md:col-4">
                  <label className="block text-xs font-semibold text-700 mb-1">Client Secret</label>
                  <Dropdown
                    value={tokenSecretId}
                    options={secretOptions}
                    onChange={(e) => setTokenSecretId(e.value)}
                    showClear
                    placeholder="None"
                    className="w-full"
                  />
                </div>
                <div className="col-12 md:col-4">
                  <label className="block text-xs font-semibold text-700 mb-1">TTL (seconds)</label>
                  <InputNumber value={tokenTtlSeconds} onValueChange={(e) => setTokenTtlSeconds(e.value || 3600)} className="w-full" />
                </div>
              </div>
            )}
          </div>
        </TabPanel>

        <TabPanel header={`Variables (${variables.length})`}>
          <div className="flex flex-column gap-2 pt-2">
            {variables.map((v) => (
              <div key={v.id} className="flex align-items-center justify-content-between p-2 surface-50 border-round border-1 surface-border">
                <div className="mono text-sm">
                  <strong>{v.varKey}</strong> = <span className="text-600">{v.varValue}</span>
                </div>
                <Button icon="pi pi-trash" text severity="danger" size="small" onClick={() => handleDeleteVariable(v.id)} />
              </div>
            ))}
            <div className="flex gap-2 mt-2">
              <InputText value={newVarKey} onChange={(e) => setNewVarKey(e.target.value)} placeholder="varKey" className="flex-1 mono text-sm" />
              <InputText value={newVarValue} onChange={(e) => setNewVarValue(e.target.value)} placeholder="varValue" className="flex-1 mono text-sm" />
              <Button label="Save" icon="pi pi-plus" onClick={handleAddVariable} />
            </div>
          </div>
        </TabPanel>

        <TabPanel header={`Secrets (${secrets.length})`}>
          <div className="flex flex-column gap-2 pt-2">
            {secrets.map((s) => (
              <div key={s.id} className="flex align-items-center justify-content-between p-2 surface-50 border-round border-1 surface-border">
                <div className="text-sm">
                  <strong>{s.name}</strong> <span className="text-xs text-500 ml-2">({s.sourceType})</span>
                  <div className="mono text-xs text-500">{s.referenceValue}</div>
                </div>
                <Button icon="pi pi-trash" text severity="danger" size="small" onClick={() => handleDeleteSecret(s.id)} />
              </div>
            ))}
            <div className="grid mt-2">
              <div className="col-12 md:col-4">
                <InputText value={newSecretName} onChange={(e) => setNewSecretName(e.target.value)} placeholder="Secret name" className="w-full text-sm" />
              </div>
              <div className="col-12 md:col-3">
                <Dropdown value={newSecretSource} options={SECRET_SOURCES} onChange={(e) => setNewSecretSource(e.value)} className="w-full" />
              </div>
              <div className="col-12 md:col-5 flex gap-2">
                <InputText value={newSecretRef} onChange={(e) => setNewSecretRef(e.target.value)} placeholder="ENV var or file path" className="flex-1 mono text-sm" />
                <Button icon="pi pi-plus" onClick={handleAddSecret} />
              </div>
            </div>
          </div>
        </TabPanel>
      </TabView>

      <div className="flex flex-wrap justify-content-between gap-2 pt-3 mt-3 border-top-1 surface-border">
        <div className="flex gap-3">
          <Button label="Export JSON" icon="pi pi-download" outlined onClick={handleExport} />
          <Button label="Delete Profile" icon="pi pi-trash" outlined severity="danger" onClick={handleDelete} />
        </div>
        <div className="flex gap-3">
          <Button label="Cancel" outlined onClick={onHide} />
          <Button label="Save Settings" icon="pi pi-check" loading={saving} onClick={handleSave} />
        </div>
      </div>
    </Dialog>
  );
}
