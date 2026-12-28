import { ApiErrorPayload, SandboxApiError } from "./types";

export function getSandboxBaseUrl(): string {
  return "http://127.0.0.1:8099";
}

export interface RequestOptions {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
  signal?: AbortSignal;
}

export async function sandboxRequest<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const { method = "GET", body, signal } = options;
  const headers: Record<string, string> = {};
  if (body !== undefined) {
    headers["Content-Type"] = "application/json";
  }

  const response = await fetch(path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
    signal,
    cache: "no-store"
  });

  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    let requestId: string | undefined;
    try {
      const data = (await response.json()) as ApiErrorPayload;
      if (data.error) message = data.error;
      if (data.requestId) requestId = data.requestId;
    } catch {
      const text = await response.text().catch(() => "");
      if (text) message = text;
    }
    throw new SandboxApiError(response.status, message, requestId);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  if (!text) {
    return undefined as T;
  }
  return JSON.parse(text) as T;
}

export function buildQuery(params: Record<string, string | number | undefined | null>): string {
  const qs = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") {
      qs.set(key, String(value));
    }
  });
  const encoded = qs.toString();
  return encoded ? `?${encoded}` : "";
}

export async function checkBackendHealth(signal?: AbortSignal): Promise<boolean> {
  try {
    const res = await fetch("/actuator/health", { signal, cache: "no-store" });
    if (!res.ok) return false;
    const json = (await res.json()) as { status?: string };
    return json.status === "UP";
  } catch {
    return false;
  }
}

export function formatApiError(err: unknown): string {
  if (err instanceof SandboxApiError) {
    return err.requestId ? `${err.message} (Request ID: ${err.requestId})` : err.message;
  }
  if (err instanceof Error) {
    return err.message;
  }
  return "Unexpected error";
}
