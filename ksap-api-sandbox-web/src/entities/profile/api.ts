import { sandboxRequest } from "@/shared/api/sandboxClient";
import { Profile, ProfileInput, ProfileVariable, Secret, SendResultDto } from "./types";

const BASE = "/api/sandbox/profiles";

export const profileApi = {
  list: (signal?: AbortSignal) => sandboxRequest<Profile[]>(BASE, { signal }),
  get: (id: string, signal?: AbortSignal) => sandboxRequest<Profile>(`${BASE}/${id}`, { signal }),
  create: (payload: Partial<ProfileInput>) =>
    sandboxRequest<Profile>(BASE, { method: "POST", body: payload }),
  update: (id: string, payload: Partial<ProfileInput>) =>
    sandboxRequest<Profile>(`${BASE}/${id}`, { method: "PUT", body: payload }),
  setEnabled: (id: string, enabled: boolean) =>
    sandboxRequest<Profile>(`${BASE}/${id}/enabled`, { method: "PATCH", body: { enabled } }),
  setOverrideMode: (id: string, mode: string | null) =>
    sandboxRequest<Profile>(`${BASE}/${id}/override-mode`, { method: "PATCH", body: { mode } }),
  remove: (id: string) => sandboxRequest<void>(`${BASE}/${id}`, { method: "DELETE" }),

  listVariables: (profileId: string, signal?: AbortSignal) =>
    sandboxRequest<ProfileVariable[]>(`${BASE}/${profileId}/variables`, { signal }),
  upsertVariable: (profileId: string, varKey: string, varValue: string) =>
    sandboxRequest<ProfileVariable>(`${BASE}/${profileId}/variables`, {
      method: "POST",
      body: { varKey, varValue }
    }),
  deleteVariable: (profileId: string, variableId: string) =>
    sandboxRequest<void>(`${BASE}/${profileId}/variables/${variableId}`, { method: "DELETE" }),

  listSecrets: (profileId: string, signal?: AbortSignal) =>
    sandboxRequest<Secret[]>(`${BASE}/${profileId}/secrets`, { signal }),
  createSecret: (profileId: string, payload: Omit<Secret, "id" | "profileId">) =>
    sandboxRequest<Secret>(`${BASE}/${profileId}/secrets`, {
      method: "POST",
      body: { ...payload, profileId }
    }),
  updateSecret: (profileId: string, secretId: string, payload: Partial<Omit<Secret, "id" | "profileId">>) =>
    sandboxRequest<Secret>(`${BASE}/${profileId}/secrets/${secretId}`, {
      method: "PUT",
      body: { ...payload, profileId }
    }),
  deleteSecret: (profileId: string, secretId: string) =>
    sandboxRequest<void>(`${BASE}/${profileId}/secrets/${secretId}`, { method: "DELETE" }),

  exportProfile: (profileId: string) =>
    sandboxRequest<Record<string, unknown>>(`${BASE}/${profileId}/export`),
  importProfile: (payload: Record<string, unknown>) =>
    sandboxRequest<Record<string, unknown>>(`${BASE}/import`, { method: "POST", body: payload }),
  checkStatus: (profileId: string, vars?: Record<string, string>) =>
    sandboxRequest<SendResultDto>(`${BASE}/${profileId}/check-status`, {
      method: "POST",
      body: vars || {}
    })
};
