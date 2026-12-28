export type TargetAuthType = "NONE" | "BASIC" | "BEARER_STATIC" | "API_KEY_HEADER" | "OAUTH2_CC";
export type SecretSourceType = "ENV" | "FILE";

export interface Profile {
  id: string;
  code: string;
  name: string;
  enabled: boolean;
  overrideMode: string | null;
  targetBaseUrl: string;
  targetAuthType: TargetAuthType;
  targetAuthConfig: string | null;
  targetSecretId: string | null;
  repeatKeySource: string;
  repeatKeyName: string | null;
  tokenReceiverEnabled: boolean;
  tokenClientId: string | null;
  tokenSecretId: string | null;
  tokenTtlSeconds: number | null;
  seqCounter?: number;
  statusTemplateId?: string | null;
  createdAt?: string;
  updatedAt?: string;
}

export type ProfileInput = Omit<Profile, "id" | "createdAt" | "updatedAt" | "seqCounter">;

export interface ProfileVariable {
  id: string;
  profileId: string;
  varKey: string;
  varValue: string;
}

export interface Secret {
  id: string;
  profileId: string;
  name: string;
  sourceType: SecretSourceType;
  referenceValue: string;
}

export interface SendResultDto {
  exchangeId: string;
  method: string;
  url: string;
  statusCode: number;
  durationMs: number;
  responseBody: string;
  extracted: Record<string, string>;
}
