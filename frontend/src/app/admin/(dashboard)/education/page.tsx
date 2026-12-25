import type { Metadata } from "next";
import { EducationScreen } from "@/components/admin/screens/content-forms";

export const metadata: Metadata = { title: "Education" };

export default function Page() {
  return <EducationScreen />;
}