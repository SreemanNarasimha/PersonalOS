import type { Metadata } from "next";
import { AchievementsScreen } from "@/components/admin/screens/content-forms";

export const metadata: Metadata = { title: "Achievements" };

export default function Page() {
  return <AchievementsScreen />;
}