import { MarkdownContent } from "@/components/shared/markdown-content";
import { employmentTypeLabel, workModeLabel } from "@/lib/labels";
import { formatRange } from "@/lib/utils";
import type { Experience } from "@/types/api";
import { RoadmapCard, RoadmapFrame, RoadmapNode } from "./roadmap";
import { TechTagList } from "./tech-tag";

/** Career roadmap: a spine with stops, cards alternating sides on wide screens. */
export function ExperienceTimeline({ items }: { items: Experience[] }) {
  return (
    <RoadmapFrame>
      {items.map((item, i) => {
        const left = i % 2 === 0;
        return (
          <li key={item.id} className="relative pb-12 pl-10 last:pb-0 md:grid md:grid-cols-2 md:gap-16 md:pl-0">
            <RoadmapNode current={item.current} />
            {/* date on the opposite side of the card (desktop) */}
            <p
              className={`hidden pt-1 font-mono text-[0.8rem] text-muted md:block ${left ? "order-2 text-left" : "order-1 text-right"}`}
            >
              {formatRange(item.startDate, item.endDate)}
            </p>
            <RoadmapCard
              side={left ? "left" : "right"}
              className={`rounded-[14px] border border-border bg-surface-raised p-5 transition-[border-color,box-shadow] duration-200 hover:border-accent/50 hover:shadow-raised md:p-6 ${left ? "order-1" : "order-2"}`}
            >
              <p className="mb-2 font-mono text-[0.8rem] text-muted md:hidden">{formatRange(item.startDate, item.endDate)}</p>
              <div className="flex flex-wrap items-center gap-2">
                <h3 className="text-xl">{item.roleTitle}</h3>
                <span className="rounded-full bg-surface px-2.5 py-0.5 text-xs font-medium text-muted">
                  {employmentTypeLabel[item.employmentType]}
                </span>
              </div>
              <p className="mt-1 text-muted">
                {item.companyUrl ? (
                  <a href={item.companyUrl} target="_blank" rel="noopener noreferrer" className="font-medium text-foreground hover:text-accent-strong">
                    {item.company}
                  </a>
                ) : (
                  <span className="font-medium text-foreground">{item.company}</span>
                )}
                {item.location && <> · {item.location}</>}
                {item.workMode && <> · {workModeLabel[item.workMode]}</>}
              </p>
              {item.descriptionMarkdown && <MarkdownContent markdown={item.descriptionMarkdown} className="mt-4 text-[0.97rem]" />}
              {item.technologies.length > 0 && (
                <div className="mt-4">
                  <TechTagList names={item.technologies.map((t) => t.name)} />
                </div>
              )}
            </RoadmapCard>
          </li>
        );
      })}
    </RoadmapFrame>
  );
}