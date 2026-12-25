import { Reveal } from "@/components/shared/reveal";
import { ScribbleUnderline } from "@/components/shared/scribble";
import { proficiencyLabel, skillCategoryLabel } from "@/lib/labels";
import { resolveSkillIcon } from "@/lib/skill-icons";
import type { Skill, SkillGroup } from "@/types/api";
import { type StickerSkill, SkillStickers } from "./skill-stickers";

function toStickers(skills: Skill[], withLevel: boolean): StickerSkill[] {
  return skills.map((s) => ({
    id: s.id,
    name: s.name,
    level: withLevel && s.proficiency ? proficiencyLabel[s.proficiency] : null,
    icon: resolveSkillIcon(s.name, s.iconKey),
    imageUrl: s.icon?.url ?? null,
  }));
}

/** Skills page: one sticker sheet per category. */
export function SkillGroups({ groups }: { groups: SkillGroup[] }) {
  return (
    <div className="space-y-12">
      {groups.map((g) => (
        <Reveal key={g.category}>
          <h2 className="sub-title">
            {skillCategoryLabel[g.category]} <span className="nb-link text-muted">({g.skills.length})</span>
          </h2>
          <ScribbleUnderline className="!w-32 md:!w-32 text-accent" />
          <div className="mt-6">
            <SkillStickers skills={toStickers(g.skills, true)} />
          </div>
        </Reveal>
      ))}
    </div>
  );
}

/** Home page: every skill on one sticker sheet. */
export function SkillSummary({ groups }: { groups: SkillGroup[] }) {
  return <SkillStickers skills={toStickers(groups.flatMap((g) => g.skills), false)} />;
}