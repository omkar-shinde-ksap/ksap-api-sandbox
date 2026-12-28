import { buildQuery, sandboxRequest } from "@/shared/api/sandboxClient";
import { SendResultDto } from "@/entities/profile/types";
import { SendRequest, Template, TemplateExtract } from "./types";

const BASE = "/api/sandbox/templates";

export const templateApi = {
  list: (profileId?: string, signal?: AbortSignal) =>
    sandboxRequest<Template[]>(`${BASE}${buildQuery({ profileId })}`, { signal }),
  get: (id: string, signal?: AbortSignal) => sandboxRequest<Template>(`${BASE}/${id}`, { signal }),
  create: (payload: Partial<Template>) =>
    sandboxRequest<Template>(BASE, { method: "POST", body: payload }),
  update: (id: string, payload: Partial<Template>) =>
    sandboxRequest<Template>(`${BASE}/${id}`, { method: "PUT", body: payload }),
  remove: (id: string) => sandboxRequest<void>(`${BASE}/${id}`, { method: "DELETE" }),

  listExtracts: (templateId: string, signal?: AbortSignal) =>
    sandboxRequest<TemplateExtract[]>(`${BASE}/${templateId}/extracts`, { signal }),
  addExtract: (templateId: string, payload: Omit<TemplateExtract, "id" | "templateId">) =>
    sandboxRequest<TemplateExtract>(`${BASE}/${templateId}/extracts`, {
      method: "POST",
      body: { ...payload, templateId }
    }),
  deleteExtract: (templateId: string, extractId: string) =>
    sandboxRequest<void>(`${BASE}/${templateId}/extracts/${extractId}`, { method: "DELETE" }),

  render: (templateId: string, vars?: Record<string, string>) =>
    sandboxRequest<Record<string, unknown>>(`${BASE}/${templateId}/render`, {
      method: "POST",
      body: vars || {}
    }),
  send: (templateId: string, request?: SendRequest) =>
    sandboxRequest<SendResultDto>(`${BASE}/${templateId}/send`, {
      method: "POST",
      body: request || {}
    }),

  getSessionVars: (profileId: string, signal?: AbortSignal) =>
    sandboxRequest<Record<string, string>>(`${BASE}/session-vars/${profileId}`, { signal }),
  clearSessionVars: (profileId: string) =>
    sandboxRequest<void>(`${BASE}/session-vars/${profileId}`, { method: "DELETE" })
};
