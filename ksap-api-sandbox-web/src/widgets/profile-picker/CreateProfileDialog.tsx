"use client";

import { useState } from "react";
import { Button } from "primereact/button";
import { Checkbox } from "primereact/checkbox";
import { Dialog } from "primereact/dialog";
import { Dropdown } from "primereact/dropdown";
import { InputNumber } from "primereact/inputnumber";
import { InputText } from "primereact/inputtext";
import { InputTextarea } from "primereact/inputtextarea";
import { profileApi } from "@/entities/profile/api";
import { Profile, TargetAuthType } from "@/entities/profile/types";
import { formatApiError } from "@/shared/api/sandboxClient";
import { useAppToast } from "@/app/providers";

const AUTH_OPTIONS: TargetAuthType[] = ["NONE", "BASIC", "BEARER_STATIC", "API_KEY_HEADER", "OAUTH2_CC"];

interface Props {
  visible: boolean;
  onHide: () => void;
  onCreated: (profile: Profile) => void;
}

export function CreateProfileDialog({ visible, onHide, onCreated }: Props) {
  const toast = useAppToast();
  const [code, setCode] = useState("");
  const [name, setName] = useState("");
  const [targetBaseUrl, setTargetBaseUrl] = useState("");
  const [targetAuthType, setTargetAuthType] = useState<TargetAuthType>("NONE");
  const [targetAuthConfig, setTargetAuthConfig] = useState("");
  const [repeatKeyName, setRepeatKeyName] = useState("Idempotency-Key");
  const [tokenReceiverEnabled, setTokenReceiverEnabled] = useState(false);
  const [tokenClientId, setTokenClientId] = useState("");
  const [tokenTtlSeconds, setTokenTtlSeconds] = useState<number>(3600);
  const [saving, setSaving] = useState(false);

  const reset = () => {
    setCode("");
    setName("");
    setTargetBaseUrl("");
    setTargetAuthType("NONE");
    setTargetAuthConfig("");
    setRepeatKeyName("Idempotency-Key");
    setTokenReceiverEnabled(false);
    setTokenClientId("");
    setTokenTtlSeconds(3600);
  };

  const handleSubmit = async () => {
    if (!code.trim() || !name.trim() || !targetBaseUrl.trim()) {
      toast.error("Code, Name, and Target Base URL are required");
      return;
    }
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
      const created = await profileApi.create({
        code: code.trim(),
        name: name.trim(),
        enabled: true,
        targetBaseUrl: targetBaseUrl.trim().replace(/\/+$/, ""),
        targetAuthType,
        targetAuthConfig: targetAuthConfig.trim() || null,
        repeatKeySource: "HEADER",
        repeatKeyName: repeatKeyName.trim() || "Idempotency-Key",
        tokenReceiverEnabled,
        tokenClientId: tokenClientId.trim() || null,
        tokenTtlSeconds
      });
      toast.success(`Created profile "${created.name}"`);
      reset();
      onCreated(created);
      onHide();
    } catch (err) {
      toast.error(formatApiError(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Dialog header="Create Profile" visible={visible} onHide={onHide} style={{ width: "min(620px, 95vw)" }} modal>
      <div className="flex flex-column gap-3">
        <div className="grid">
          <div className="col-12 md:col-6">
            <label className="block text-xs font-semibold text-700 mb-1">Profile Code *</label>
            <InputText value={code} onChange={(e) => setCode(e.target.value)} placeholder="oc-sap" className="w-full" />
          </div>
          <div className="col-12 md:col-6">
            <label className="block text-xs font-semibold text-700 mb-1">Profile Name *</label>
            <InputText value={name} onChange={(e) => setName(e.target.value)} placeholder="OC YMS Local" className="w-full" />
          </div>
        </div>
        <div>
          <label className="block text-xs font-semibold text-700 mb-1">Target Base URL *</label>
          <InputText
            value={targetBaseUrl}
            onChange={(e) => setTargetBaseUrl(e.target.value)}
            placeholder="http://localhost:8080"
            className="w-full mono text-sm"
          />
        </div>
        <div className="grid">
          <div className="col-12 md:col-6">
            <label className="block text-xs font-semibold text-700 mb-1">Outbound Auth Type</label>
            <Dropdown
              value={targetAuthType}
              options={AUTH_OPTIONS}
              onChange={(e) => setTargetAuthType(e.value)}
              className="w-full"
            />
          </div>
          <div className="col-12 md:col-6">
            <label className="block text-xs font-semibold text-700 mb-1">Repeat Key Header</label>
            <InputText value={repeatKeyName} onChange={(e) => setRepeatKeyName(e.target.value)} className="w-full mono text-sm" />
          </div>
        </div>
        {targetAuthType !== "NONE" && (
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Target Auth Config (JSON)</label>
            <InputTextarea
              value={targetAuthConfig}
              onChange={(e) => setTargetAuthConfig(e.target.value)}
              rows={3}
              placeholder='{"tokenUrl":"https://...","clientId":"...","scope":"..."}'
              className="w-full mono text-xs"
            />
          </div>
        )}
        <div className="flex align-items-center gap-2 pt-1">
          <Checkbox
            inputId="token-rcv-enabled"
            checked={tokenReceiverEnabled}
            onChange={(e) => setTokenReceiverEnabled(Boolean(e.checked))}
          />
          <label htmlFor="token-rcv-enabled" className="text-sm text-700">
            Enable inbound OAuth2 token endpoint (/sys/{code || "{code}"}/oauth/token)
          </label>
        </div>
        {tokenReceiverEnabled && (
          <div className="grid">
            <div className="col-12 md:col-6">
              <label className="block text-xs font-semibold text-700 mb-1">Inbound Client ID</label>
              <InputText value={tokenClientId} onChange={(e) => setTokenClientId(e.target.value)} className="w-full" />
            </div>
            <div className="col-12 md:col-6">
              <label className="block text-xs font-semibold text-700 mb-1">Token TTL (seconds)</label>
              <InputNumber value={tokenTtlSeconds} onValueChange={(e) => setTokenTtlSeconds(e.value || 3600)} className="w-full" />
            </div>
          </div>
        )}
        <div className="flex justify-content-end gap-3 pt-2 border-top-1 surface-border">
          <Button label="Cancel" outlined onClick={onHide} />
          <Button label="Create Profile" icon="pi pi-check" loading={saving} onClick={handleSubmit} />
        </div>
      </div>
    </Dialog>
  );
}
