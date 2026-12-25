import type { Metadata } from "next";
import { ExperienceTimeline } from "@/components/public/experience-timeline";
import { Container, EmptyState, PageHeader } from "@/components/shared/container";
import { getExperience } from "@/services/portfolio";

export const metadata: Metadata = { title: "Experience" };

export default async function ExperiencePage() {
  const items = await getExperience();
  return (
    <Container className="py-16 md:py-24">
      <PageHeader eyebrow="Career" title="Experience" intro="Where I've worked and what I worked on." />
      <div className="mt-14">
        {items.length > 0 ? <ExperienceTimeline items={items} /> : <EmptyState title="Nothing here yet" />}
      </div>
    </Container>
  );
}
