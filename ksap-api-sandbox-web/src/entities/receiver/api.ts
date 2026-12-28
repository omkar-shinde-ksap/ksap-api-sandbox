import { buildQuery, sandboxRequest } from "@/shared/api/sandboxClient";
import { ModeUpdateRequest, Receiver } from "./types";

const BASE = "/api/sandbox/receivers";

export const receiverApi = {
  list: (profileId?: string, signal?: AbortSignal) =>
    sandboxRequest<Receiver[]>(`${BASE}${buildQuery({ profileId })}`, { signal }),
  get: (id: string, signal?: AbortSignal) => sandboxRequest<Receiver>(`${BASE}/${id}`, { signal }),
  create: (payload: Partial<Receiver>) =>
    sandboxRequest<Receiver>(BASE, { method: "POST", body: payload }),
  update: (id: string, payload: Partial<Receiver>) =>
    sandboxRequest<Receiver>(`${BASE}/${id}`, { method: "PUT", body: payload }),
  updateMode: (id: string, payload: ModeUpdateRequest) =>
    sandboxRequest<Receiver>(`${BASE}/${id}/mode`, { method: "PATCH", body: payload }),
  remove: (id: string) => sandboxRequest<void>(`${BASE}/${id}`, { method: "DELETE" })
};
