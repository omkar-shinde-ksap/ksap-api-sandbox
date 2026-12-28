import { ReactNode } from "react";
import { ProfileShell } from "@/widgets/profile-shell/ProfileShell";

export default async function ProfileLayout({
  children,
  params
}: {
  children: ReactNode;
  params: Promise<{ profileId: string }>;
}) {
  const { profileId } = await params;
  return <ProfileShell profileId={profileId}>{children}</ProfileShell>;
}
