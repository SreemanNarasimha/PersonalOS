"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { EmptyState } from "@/components/shared/container";
import { projectCategoryLabel } from "@/lib/labels";
import type { ProjectCategory, ProjectSummary, Technology } from "@/types/api";
import { FilterChips } from "./filter-chips";
import { ProjectGrid } from "./project-grid";

/**
 * Filterable project grid. Filters live in the URL (?category=&tech=) so a
 * filtered view can be shared. Filtering happens on the client because the
 * full published list is small and already part of the static page.
 */
export function ProjectExplorer({ projects, technologies }: { projects: ProjectSummary[]; technologies: Technology[] }) {
  const router = useRouter();
  const pathname = usePathname();
  const params = useSearchParams();
  const category = params.get("category");
  const tech = params.get("tech");

  const categories = [...new Set(projects.map((p) => p.category))] as ProjectCategory[];

  const setParam = (key: "category" | "tech", value: string | null) => {
    const next = new URLSearchParams(params.toString());
    if (value) next.set(key, value);
    else next.delete(key);
    const qs = next.toString();
    router.replace(qs ? `${pathname}?${qs}` : pathname, { scroll: false });
  };

  const filtered = projects.filter(
    (p) => (!category || p.category === category) && (!tech || p.technologies.some((t) => t.slug === tech)),
  );

  return (
    <div className="space-y-10">
      <div className="space-y-4">
        {categories.length > 1 && (
          <FilterChips
            label="Filter by category"
            options={categories.map((c) => ({ value: c, label: projectCategoryLabel[c] }))}
            value={category}
            onChange={(v) => setParam("category", v)}
          />
        )}
        {technologies.length > 0 && (
          <FilterChips
            label="Filter by technology"
            options={technologies.map((t) => ({ value: t.slug, label: t.name }))}
            value={tech}
            onChange={(v) => setParam("tech", v)}
          />
        )}
      </div>
      <p className="sr-only" aria-live="polite">
        {filtered.length} project{filtered.length === 1 ? "" : "s"} shown
      </p>
      {filtered.length > 0 ? (
        <ProjectGrid projects={filtered} />
      ) : (
        <EmptyState title="No projects match these filters">
          <button type="button" className="underline underline-offset-4" onClick={() => router.replace(pathname, { scroll: false })}>
            Clear filters
          </button>
        </EmptyState>
      )}
    </div>
  );
}
