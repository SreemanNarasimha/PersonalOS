import type { Metadata } from "next";
import { MessagesScreen } from "@/components/admin/screens/messages";

export const metadata: Metadata = { title: "Messages" };

export default function MessagesPage() {
  return <MessagesScreen />;
}
