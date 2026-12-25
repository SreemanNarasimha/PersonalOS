import type { Metadata } from "next";
import { AchievementList } from "@/components/public/achievement-list";
import { Container, EmptyState, PageHeader } from "@/components/shared/container";
import { getAchievements } from "@/services/portfolio";

export const metadata: Metadata = { title: "Achievements" };

export default async function AchievementsPage() {
  const items = await getAchievements();
  return (
    <Container className="py-16 md:py-24">
      <PageHeader eyebrow="Recognition" title="Achievements" intro="Certifications, awards and competitions." />
      <div className="mt-14">
        {items.length > 0 ? <AchievementList items={items} /> : <EmptyState title="Nothing here yet" />}
      </div>
    </Container>
  );
}
