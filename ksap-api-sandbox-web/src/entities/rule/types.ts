export interface Rule {
  id: string;
  name: string;
  enabled: boolean;
  receiverId: string;
  bodyConditions: string | null;
  delaySeconds: number;
  templateId: string;
}
