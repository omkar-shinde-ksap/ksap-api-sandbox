export interface Exchange {
  id: string;
  profileId: string;
  direction: string;
  method: string;
  url: string;
  statusCode: number;
  durationMs: number;
  requestHeaders: string | null;
  requestBody: string | null;
  requestTruncated: boolean;
  requestBytes: number;
  responseHeaders: string | null;
  responseBody: string | null;
  responseTruncated: boolean;
  responseBytes: number;
  repeatKey: string | null;
  repeatNumber: number;
  receiverId: string | null;
  templateId: string | null;
  ruleId: string | null;
  scenarioRunId: string | null;
  occurredAt: string;
}

export interface ExchangeSearchParams {
  profileId?: string;
  direction?: string;
  minStatus?: number;
  maxStatus?: number;
  runId?: string;
  q?: string;
}

export type ExchangeGroup = Record<string, unknown>;
