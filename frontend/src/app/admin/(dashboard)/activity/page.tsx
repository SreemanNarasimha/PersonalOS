import type { Metadata } from "next";
import { ActivityScreen } from "@/components/admin/screens/activity";

export const metadata: Metadata = { title: "Activity" };

export default function ActivityPage() {
  return <ActivityScreen />;
}
