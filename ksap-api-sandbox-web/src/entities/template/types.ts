export interface Template {
  id: string;
  profileId: string;
  code: string;
  name: string;
  httpMethod: string;
  pathTemplate: string;
  headers: string | null;
  bodyTemplate: string | null;
}

export interface TemplateExtract {
  id: string;
  templateId: string;
  source: string;
  varName: string;
  jsonPath: string;
}

export interface SendRequest {
  variables?: Record<string, string>;
  overrideBody?: string;
}
