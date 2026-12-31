"use client";

import { InputText } from "primereact/inputtext";
import { TargetAuthType } from "@/entities/profile/types";

export function parseAuthConfig(raw: string | null | undefined): Record<string, string> {
  if (!raw || !raw.trim()) return {};
  try {
    const parsed = JSON.parse(raw) as Record<string, unknown>;
    const out: Record<string, string> = {};
    Object.entries(parsed).forEach(([k, v]) => {
      if (v !== undefined && v !== null) out[k] = String(v);
    });
    return out;
  } catch {
    return {};
  }
}

export function buildAuthConfigJson(authType: TargetAuthType, values: Record<string, string>): string | null {
  if (authType === "BASIC") {
    return JSON.stringify({
      username: (values.username || "").trim(),
      password: values.password || ""
    });
  }
  if (authType === "BEARER_STATIC") {
    return JSON.stringify({
      token: (values.token || "").trim()
    });
  }
  if (authType === "API_KEY_HEADER") {
    return JSON.stringify({
      headerName: (values.headerName || "X-API-Key").trim() || "X-API-Key",
      apiKey: (values.apiKey || "").trim()
    });
  }
  if (authType === "OAUTH2_CC") {
    const payload: Record<string, string> = {
      tokenUrl: (values.tokenUrl || "").trim(),
      clientId: (values.clientId || "").trim(),
      clientSecret: values.clientSecret || ""
    };
    if ((values.scope || "").trim()) {
      payload.scope = values.scope.trim();
    }
    return JSON.stringify(payload);
  }
  return null;
}

interface Props {
  authType: TargetAuthType;
  configValues: Record<string, string>;
  onConfigChange: (next: Record<string, string>) => void;
}

export function OutboundAuthFields({ authType, configValues, onConfigChange }: Props) {
  if (authType === "NONE") {
    return null;
  }

  const setField = (key: string, value: string) => {
    onConfigChange({ ...configValues, [key]: value });
  };

  return (
    <div className="sandbox-profile-chip flex flex-column gap-3">
      {authType === "BASIC" && (
        <div className="grid">
          <div className="col-12 sm:col-6 min-w-0">
            <label className="block text-xs font-semibold text-700 mb-1">Username</label>
            <InputText
              value={configValues.username || ""}
              onChange={(e) => setField("username", e.target.value)}
              placeholder="e.g. yms_user"
              className="w-full"
            />
          </div>
          <div className="col-12 sm:col-6 min-w-0">
            <label className="block text-xs font-semibold text-700 mb-1">Password</label>
            <InputText
              type="password"
              value={configValues.password || ""}
              onChange={(e) => setField("password", e.target.value)}
              placeholder="Enter password"
              className="w-full"
            />
          </div>
        </div>
      )}

      {authType === "BEARER_STATIC" && (
        <div>
          <label className="block text-xs font-semibold text-700 mb-1">Bearer Token</label>
          <InputText
            type="password"
            value={configValues.token || ""}
            onChange={(e) => setField("token", e.target.value)}
            placeholder="Enter bearer token"
            className="w-full mono text-sm"
          />
        </div>
      )}

      {authType === "API_KEY_HEADER" && (
        <div className="grid">
          <div className="col-12 sm:col-6 min-w-0">
            <label className="block text-xs font-semibold text-700 mb-1">Header Name</label>
            <InputText
              value={configValues.headerName ?? "X-API-Key"}
              onChange={(e) => setField("headerName", e.target.value)}
              placeholder="X-API-Key"
              className="w-full mono text-sm"
            />
          </div>
          <div className="col-12 sm:col-6 min-w-0">
            <label className="block text-xs font-semibold text-700 mb-1">API Key</label>
            <InputText
              type="password"
              value={configValues.apiKey || ""}
              onChange={(e) => setField("apiKey", e.target.value)}
              placeholder="Enter API key"
              className="w-full mono text-sm"
            />
          </div>
        </div>
      )}

      {authType === "OAUTH2_CC" && (
        <div className="flex flex-column gap-3">
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Token URL</label>
            <InputText
              value={configValues.tokenUrl || ""}
              onChange={(e) => setField("tokenUrl", e.target.value)}
              placeholder="https://example.com/oauth2/token"
              className="w-full mono text-sm"
            />
          </div>
          <div className="grid">
            <div className="col-12 sm:col-6 min-w-0">
              <label className="block text-xs font-semibold text-700 mb-1">Client ID</label>
              <InputText
                value={configValues.clientId || ""}
                onChange={(e) => setField("clientId", e.target.value)}
                placeholder="client-id"
                className="w-full mono text-sm"
              />
            </div>
            <div className="col-12 sm:col-6 min-w-0">
              <label className="block text-xs font-semibold text-700 mb-1">Client Secret</label>
              <InputText
                type="password"
                value={configValues.clientSecret || ""}
                onChange={(e) => setField("clientSecret", e.target.value)}
                placeholder="Enter client secret"
                className="w-full mono text-sm"
              />
            </div>
          </div>
          <div>
            <label className="block text-xs font-semibold text-700 mb-1">Scope (optional)</label>
            <InputText
              value={configValues.scope || ""}
              onChange={(e) => setField("scope", e.target.value)}
              placeholder="read write"
              className="w-full mono text-sm"
            />
          </div>
        </div>
      )}
    </div>
  );
}
