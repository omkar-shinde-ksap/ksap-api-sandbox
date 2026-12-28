import { buildQuery, sandboxRequest } from "@/shared/api/sandboxClient";
import { Scenario, ScenarioRun, ScenarioRunDetail, ScenarioStep } from "./types";

const BASE = "/api/sandbox/scenarios";

export const scenarioApi = {
  list: (profileId?: string, signal?: AbortSignal) =>
    sandboxRequest<Scenario[]>(`${BASE}${buildQuery({ profileId })}`, { signal }),
  get: (id: string, signal?: AbortSignal) => sandboxRequest<Scenario>(`${BASE}/${id}`, { signal }),
  create: (payload: Partial<Scenario>) =>
    sandboxRequest<Scenario>(BASE, { method: "POST", body: payload }),
  remove: (id: string) => sandboxRequest<void>(`${BASE}/${id}`, { method: "DELETE" }),

  listSteps: (scenarioId: string, signal?: AbortSignal) =>
    sandboxRequest<ScenarioStep[]>(`${BASE}/${scenarioId}/steps`, { signal }),
  addStep: (scenarioId: string, payload: Partial<ScenarioStep>) =>
    sandboxRequest<ScenarioStep>(`${BASE}/${scenarioId}/steps`, {
      method: "POST",
      body: { ...payload, scenarioId }
    }),
  deleteStep: (scenarioId: string, stepId: string) =>
    sandboxRequest<void>(`${BASE}/${scenarioId}/steps/${stepId}`, { method: "DELETE" }),

  startRun: (scenarioId: string, variables?: Record<string, string>) =>
    sandboxRequest<ScenarioRun>(`${BASE}/${scenarioId}/runs`, {
      method: "POST",
      body: variables || {}
    }),
  listRuns: (scenarioId: string, signal?: AbortSignal) =>
    sandboxRequest<ScenarioRun[]>(`${BASE}/${scenarioId}/runs`, { signal }),
  getRunDetail: (runId: string, signal?: AbortSignal) =>
    sandboxRequest<ScenarioRunDetail>(`${BASE}/runs/${runId}`, { signal }),
  stopRun: (runId: string) =>
    sandboxRequest<{ status: string }>(`${BASE}/runs/${runId}/stop`, { method: "POST" }),
  completeManual: (runId: string, proceed: boolean) =>
    sandboxRequest<{ status: string }>(`${BASE}/runs/${runId}/manual`, {
      method: "POST",
      body: { proceed }
    })
};
