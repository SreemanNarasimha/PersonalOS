import type { Metadata } from "next";
import { Suspense } from "react";
import { ProjectExplorer } from "@/components/public/project-explorer";
import { ProjectGrid } from "@/components/public/project-grid";
import { Container, EmptyState, PageHeader } from "@/components/shared/container";
import { getProjects, getTechnologies } from "@/services/portfolio";

export const metadata: Metadata = {
  title: "Projects",
  description: "Projects I have designed and built.",
};

export default async function ProjectsPage() {
  const [projects, technologies] = await Promise.all([getProjects(), getTechnologies()]);

  return (
    <Container className="py-16 md:py-24">
      <PageHeader
        eyebrow="Work"
        title="Projects"
        intro="Things I've designed and built, from full-stack applications to smaller experiments."
      />
      <div className="mt-12">
        {projects.length === 0 ? (
          <EmptyState title="Projects are on their way">Check back soon.</EmptyState>
        ) : (
          // The filter reads the URL; until it hydrates, the unfiltered grid is shown.
          <Suspense fallback={<ProjectGrid projects={projects} />}>
            <ProjectExplorer projects={projects} technologies={technologies} />
          </Suspense>
        )}
      </div>
    </Container>
  );
}
