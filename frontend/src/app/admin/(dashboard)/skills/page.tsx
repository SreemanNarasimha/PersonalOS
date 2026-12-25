import type { Metadata } from "next";
import { SkillsScreen } from "@/components/admin/screens/skills";

export const metadata: Metadata = { title: "Skills" };

export default function SkillsPage() {
  return <SkillsScreen />;
}
