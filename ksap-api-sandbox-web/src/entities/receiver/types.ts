export type ReceiverMode =
  | "NORMAL"
  | "DOWN"
  | "FAIL_N_THEN_OK"
  | "REJECT"
  | "SLOW"
  | "NO_ACK"
  | "AUTH_FAIL";

export const RECEIVER_MODES: ReceiverMode[] = [
  "NORMAL",
  "SLOW",
  "FAIL_N_THEN_OK",
  "REJECT",
  "DOWN",
  "NO_ACK",
  "AUTH_FAIL"
];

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
