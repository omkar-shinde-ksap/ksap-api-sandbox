import { buildQuery, sandboxRequest } from "@/shared/api/sandboxClient";
import { Rule } from "./types";

const BASE = "/api/sandbox/rules";

export const ruleApi = {
  list: (receiverId?: string, signal?: AbortSignal) =>
    sandboxRequest<Rule[]>(`${BASE}${buildQuery({ receiverId })}`, { signal }),
  get: (id: string, signal?: AbortSignal) => sandboxRequest<Rule>(`${BASE}/${id}`, { signal }),
  create: (payload: Partial<Rule>) =>
    sandboxRequest<Rule>(BASE, { method: "POST", body: payload }),
  update: (id: string, payload: Partial<Rule>) =>
    sandboxRequest<Rule>(`${BASE}/${id}`, { method: "PUT", body: payload }),
  setEnabled: (id: string, enabled: boolean) =>
    sandboxRequest<Rule>(`${BASE}/${id}/enabled`, { method: "PATCH", body: { enabled } }),
  remove: (id: string) => sandboxRequest<void>(`${BASE}/${id}`, { method: "DELETE" })
};
