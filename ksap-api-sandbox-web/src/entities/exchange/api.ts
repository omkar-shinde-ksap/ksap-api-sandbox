import { buildQuery, sandboxRequest } from "@/shared/api/sandboxClient";
import { SendResultDto } from "@/entities/profile/types";
import { Template } from "@/entities/template/types";
import { Exchange, ExchangeGroup, ExchangeSearchParams } from "./types";

const BASE = "/api/sandbox/exchanges";

export const exchangeApi = {
  search: (params: ExchangeSearchParams, signal?: AbortSignal) =>
    sandboxRequest<Exchange[]>(`${BASE}${buildQuery({
      profileId: params.profileId,
      direction: params.direction,
      minStatus: params.minStatus,
      maxStatus: params.maxStatus,
      runId: params.runId,
      q: params.q
    })}`, { signal }),
  get: (id: string, signal?: AbortSignal) => sandboxRequest<Exchange>(`${BASE}/${id}`, { signal }),
  groups: (profileId?: string, signal?: AbortSignal) =>
    sandboxRequest<ExchangeGroup[]>(`${BASE}/groups${buildQuery({ profileId })}`, { signal }),
  resend: (id: string) =>
    sandboxRequest<SendResultDto>(`${BASE}/${id}/resend`, { method: "POST" }),
  saveAsTemplate: (id: string, code: string, name: string) =>
    sandboxRequest<Template>(`${BASE}/${id}/save-as-template`, {
      method: "POST",
      body: { code, name }
    })
};
