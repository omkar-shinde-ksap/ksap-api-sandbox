export type ReceiverMode =
  | "NORMAL"
  | "DOWN"
  | "FAIL_N_THEN_OK"
  | "REJECT"
  | "SLOW"
  | "NO_ACK";

export const RECEIVER_MODES: ReceiverMode[] = [
  "NORMAL",
  "SLOW",
  "FAIL_N_THEN_OK",
  "REJECT",
  "DOWN",
  "NO_ACK"
];

export const MODE_INFO: Record<ReceiverMode, { status: number | null; note: string }> = {
  NORMAL: { status: 200, note: "Returns configured response status and body." },
  SLOW: { status: 200, note: "Delays by Slow (ms), then returns configured status and body." },
  FAIL_N_THEN_OK: { status: 503, note: "Returns 503 for first N calls, then succeeds. Replay is turned off to prevent retry loops." },
  REJECT: { status: 400, note: "Returns 400 Bad Request." },
  DOWN: { status: 503, note: "Returns 503 Service Unavailable." },
  NO_ACK: { status: 200, note: "Returns 200 with an empty response body." }
};

export interface Receiver {
  id: string;
  profileId: string;
  code: string;
  name: string;
  enabled: boolean;
  isDefault: boolean;
  priority: number;
  httpMethod: string;
  pathPattern: string;
  headerConditions: string | null;
  bodyConditions: string | null;
  requireToken: boolean;
  mode: ReceiverMode;
  failCountTarget: number;
  failCountUsed: number;
  slowDelayMs: number;
  responseStatus: number;
  responseHeaders: string | null;
  responseBody: string | null;
  responseDelayMs: number;
  replayFirstResponse: boolean;
}

export interface ModeUpdateRequest {
  mode: ReceiverMode;
  failCountTarget?: number;
  slowDelayMs?: number;
}
