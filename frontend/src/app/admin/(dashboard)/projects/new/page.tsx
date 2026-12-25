import type { Metadata } from "next";
import { ProjectCreateRoute } from "@/components/admin/screens/project-editor";

export const metadata: Metadata = { title: "New project" };

export default function NewProjectPage() {
  return <ProjectCreateRoute />;
}
