import type { Metadata } from "next";
import { ProjectEditRoute } from "@/components/admin/screens/project-editor";

export const metadata: Metadata = { title: "Edit project" };

export default function EditProjectPage() {
  return <ProjectEditRoute />;
}
