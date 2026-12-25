import type { Metadata } from "next";
import { BlogScreen } from "@/components/admin/screens/content-forms";

export const metadata: Metadata = { title: "Blog" };

export default function Page() {
  return <BlogScreen />;
}