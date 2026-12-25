import type { Metadata } from "next";
import { ProjectsListScreen } from "@/components/admin/screens/projects-list";

export const metadata: Metadata = { title: "Projects" };

export default function ProjectsPage() {
  return <ProjectsListScreen />;
}
