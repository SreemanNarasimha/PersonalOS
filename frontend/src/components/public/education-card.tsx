import { GraduationCap } from "lucide-react";
import type { Education } from "@/types/api";

export function EducationCard({ item }: { item: Education }) {
  return (
    <article className="flex gap-5 rounded-[14px] border border-border bg-surface-raised p-5 md:p-6">
      <div aria-hidden className="flex size-12 shrink-0 items-center justify-center rounded-xl bg-surface text-muted">
        <GraduationCap className="size-6 stroke-[1.5]" />
      </div>
      <div className="min-w-0">
        <p className="font-mono text-[0.8rem] text-muted">
          {item.startYear} — {item.endYear ?? "Present"}
        </p>
        <h3 className="mt-1 text-xl">
          {item.degree}
          {item.fieldOfStudy && <span className="font-normal text-muted">, {item.fieldOfStudy}</span>}
        </h3>
        <p className="mt-1 font-medium">{item.institution}</p>
        {(item.location || item.grade) && (
          <p className="mt-1 text-sm text-muted">{[item.location, item.grade].filter(Boolean).join(" · ")}</p>
        )}
        {item.description && <p className="mt-3 text-[0.95rem] text-muted">{item.description}</p>}
      </div>
    </article>
  );
}
