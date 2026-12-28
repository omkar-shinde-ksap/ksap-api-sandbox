export interface ApiErrorPayload {
  error?: string;
  requestId?: string;
}

export class SandboxApiError extends Error {
  readonly status: number;
  readonly requestId?: string;

  constructor(status: number, message: string, requestId?: string) {
    super(message);
    this.name = "SandboxApiError";
    this.status = status;
    this.requestId = requestId;
  }
}
