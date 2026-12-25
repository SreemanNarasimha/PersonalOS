import type { Metadata } from "next";
import { GithubScreen } from "@/components/admin/screens/github";

export const metadata: Metadata = { title: "GitHub" };

export default function Page() {
  return <GithubScreen />;
}
