import { ArrowUpRight, ExternalLink } from "lucide-react";
import Link from "next/link";
import { GithubMark } from "@/components/shared/social-icon";
import { cn } from "@/lib/utils";
import type { ProjectSummary } from "@/types/api";
import { ProjectCover } from "./project-cover";
import { TechTagList } from "./tech-tag";

export function ProjectCard({
  project,
  large = false,
  priority = false,
}: {
  project: ProjectSummary;
  large?: boolean;
  priority?: boolean;
}) {
  return (
    <article
      className={cn(
        "group relative flex h-full flex-col overflow-hidden rounded-[14px] border border-border bg-surface-raised transition-[transform,box-shadow,border-color] duration-200 ease-out-soft hover:-translate-y-1 hover:shadow-raised dark:hover:border-[#3a3a3a]",
      )}
    >
      <ProjectCover
        title={project.title}
        category={project.category}
        thumbnail={project.thumbnail}
        priority={priority}
        className="aspect-[2/1]"
        sizes={large ? "(min-width: 1024px) 400px, 100vw" : undefined}
      />
      <div className="flex flex-1 flex-col gap-3 p-4 md:p-5">
        <div className="flex items-start justify-between gap-3">
          <h3 className={cn("text-lg")}>
            {/* Stretched link: the whole card is clickable */}
            <Link href={`/projects/${project.slug}`} className="after:absolute after:inset-0 after:content-['']">
              {project.title}
            </Link>
          </h3>
          <ArrowUpRight
            aria-hidden
            className="mt-1 size-5 shrink-0 text-muted transition-[transform,color] duration-200 group-hover:-translate-y-0.5 group-hover:translate-x-0.5 group-hover:text-accent"
          />
        </div>
        <p className="line-clamp-2 text-sm text-muted">{project.summary}</p>
        <div className="mt-auto flex items-end justify-between gap-3 pt-1">
          <TechTagList names={project.technologies.map((t) => t.name)} max={4} />
          <div className="relative z-10 flex shrink-0 gap-1">
            {project.githubUrl && (
              <a
                href={project.githubUrl}
                target="_blank"
                rel="noopener noreferrer"
                aria-label={`${project.title} on GitHub`}
                className="inline-flex size-8 items-center justify-center rounded-full text-muted hover:bg-surface hover:text-foreground"
              >
                <GithubMark className="size-4" />
              </a>
            )}
            {project.liveUrl && (
              <a
                href={project.liveUrl}
                target="_blank"
                rel="noopener noreferrer"
                aria-label={`${project.title} live demo`}
                className="inline-flex size-8 items-center justify-center rounded-full text-muted hover:bg-surface hover:text-foreground"
              >
                <ExternalLink className="size-4" aria-hidden />
              </a>
            )}
          </div>
        </div>
      </div>
    </article>
  );
}
