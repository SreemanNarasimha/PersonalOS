import { RevealGroup, RevealItem } from "@/components/shared/reveal";
import type { ProjectSummary } from "@/types/api";
import { ProjectCard } from "./project-card";

export function ProjectGrid({ projects }: { projects: ProjectSummary[] }) {
  return (
    <RevealGroup className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3 md:gap-6">
      {projects.map((p, i) => (
        <RevealItem key={p.id}>
          <ProjectCard project={p} priority={i < 3} />
        </RevealItem>
      ))}
    </RevealGroup>
  );
}
