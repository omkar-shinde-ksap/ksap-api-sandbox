"use client";

export function MethodBadge({ method }: { method: string }) {
  const m = (method || "").toUpperCase();
  const cls =
    m === "GET"
      ? "badge-blue"
      : m === "POST"
        ? "badge-green"
        : m === "PUT"
          ? "badge-amber"
          : m === "PATCH"
            ? "badge-purple"
            : m === "DELETE"
              ? "badge-red"
              : "badge-gray";
  return <span className={`sandbox-badge ${cls}`}>{m}</span>;
}

export function ModeBadge({ mode }: { mode: string }) {
  const cls =
    mode === "NORMAL"
      ? "badge-green"
      : mode === "SLOW" || mode === "FAIL_N_THEN_OK"
        ? "badge-amber"
        : mode === "DOWN" || mode === "REJECT" || mode === "AUTH_FAIL"
          ? "badge-red"
          : "badge-gray";
  return <span className={`sandbox-badge ${cls}`}>{mode}</span>;
}

export function DirectionBadge({ direction }: { direction: string }) {
  const cls =
    direction === "RECEIVED"
      ? "badge-blue"
      : direction === "REPLAYED"
        ? "badge-amber"
        : direction === "SENT"
          ? "badge-purple"
          : "badge-gray";
  return <span className={`sandbox-badge ${cls}`}>{direction}</span>;
}

export function HttpStatusBadge({ status }: { status: number }) {
  const cls = status >= 500 ? "badge-red" : status >= 400 ? "badge-amber" : "badge-green";
  return <span className={`sandbox-badge ${cls}`}>{status}</span>;
}

export function prettyJson(value: string | null | undefined): string {
  if (!value) return "";
  try {
    return JSON.stringify(JSON.parse(value), null, 2);
  } catch {
    return value;
  }
}
