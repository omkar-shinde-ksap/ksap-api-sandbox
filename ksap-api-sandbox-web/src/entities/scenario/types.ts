export type ScenarioStepType =
  | "SEND"
  | "WAIT_FOR_RECEIVE"
  | "EXPECT_NO_RECEIVE"
  | "POLL_UNTIL"
  | "SET_MODE"
  | "DELAY"
  | "ASSERT"
  | "MANUAL";

export const SCENARIO_STEP_TYPES: ScenarioStepType[] = [
  "SEND",
  "WAIT_FOR_RECEIVE",
  "EXPECT_NO_RECEIVE",
  "POLL_UNTIL",
  "SET_MODE",
  "DELAY",
  "ASSERT",
  "MANUAL"
];

export const STEP_DEFAULT_CONFIGS: Record<ScenarioStepType, string> = {
  SEND: JSON.stringify({ templateCode: "ZYMS_SHIPMENT_STATUS", expectedStatus: 202 }, null, 2),
  WAIT_FOR_RECEIVE: JSON.stringify({ receiverCode: "checkin", timeoutSeconds: 15 }, null, 2),
  EXPECT_NO_RECEIVE: JSON.stringify({ receiverCode: "checkin", durationSeconds: 5 }, null, 2),
  POLL_UNTIL: JSON.stringify({ templateCode: "STATUS_CHECK", jsonPath: "$.status", operator: "equals", expected: "READY", timeoutSeconds: 30, intervalSeconds: 2 }, null, 2),
  SET_MODE: JSON.stringify({ receiverCode: "checkin", mode: "NORMAL" }, null, 2),
  DELAY: JSON.stringify({ seconds: 2 }, null, 2),
  ASSERT: JSON.stringify({ jsonPath: "$.status", operator: "equals", expected: "RECEIVED" }, null, 2),
  MANUAL: JSON.stringify({ prompt: "Verify downstream state and click Continue" }, null, 2)
};

export interface Scenario {
  id: string;
  profileId: string;
  code: string;
  name: string;
}

export interface ScenarioStep {
  id: string;
  scenarioId: string;
  seq: number;
  stepType: ScenarioStepType;
  name: string;
  configJson: string | null;
  continueOnFailure: boolean;
}

export interface ScenarioRun {
  id: string;
  scenarioId: string;
  status: string;
  runVariables: string | null;
  startedAt: string;
  finishedAt: string | null;
  errorMessage: string | null;
}

export interface ScenarioRunStep {
  id: string;
  runId: string;
  stepId: string;
  status: string;
  durationMs: number;
  exchangeIds: string | null;
  message: string | null;
}

export interface ScenarioRunDetail {
  run: ScenarioRun;
  steps: ScenarioRunStep[];
}
