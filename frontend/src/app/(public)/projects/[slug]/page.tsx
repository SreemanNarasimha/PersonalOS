import { ArrowLeft, ArrowRight, ExternalLink, GitFork, Star } from "lucide-react";
import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { Gallery } from "@/components/public/gallery";
import { ProjectCover } from "@/components/public/project-cover";
import { TechTagList } from "@/components/public/tech-tag";
import { Container } from "@/components/shared/container";
import { MarkdownContent } from "@/components/shared/markdown-content";
import { Reveal } from "@/components/shared/reveal";
import { GithubMark } from "@/components/shared/social-icon";
import { buttonClasses } from "@/components/ui/button";
import { projectCategoryLabel } from "@/lib/labels";
import { formatMonthYear } from "@/lib/utils";
import { getProject, getProjects, getProjectSlugs } from "@/services/portfolio";
import type { ProjectGithubStats } from "@/types/api";

export async function generateStaticParams() {
  const slugs = await getProjectSlugs();
  // Cache Components requires at least one param; the placeholder renders a 404.
  return slugs.length > 0 ? slugs.map((slug) => ({ slug })) : [{ slug: "__none__" }];
}

export async function generateMetadata({ params }: PageProps<"/projects/[slug]">): Promise<Metadata> {
  const { slug } = await params;
  const project = await getProject(slug);
  if (!project) return { title: "Project not found" };
  const description = project.seoDescription ?? project.summary;
  return {
    title: project.seoTitle ?? project.title,
    description,
    alternates: { canonical: `/projects/${project.slug}` },
    openGraph: {
      type: "article",
      title: project.title,
      description,
      images: project.thumbnail ? [{ url: project.thumbnail.url, alt: project.thumbnail.altText ?? project.title }] : undefined,
    },
  };
}

export default function ProjectPage({ params }: PageProps<"/projects/[slug]">) {
  return (
    <Suspense fallback={<ProjectSkeleton />}>
      <ProjectDetails params={params} />
    </Suspense>
  );
}

async function ProjectDetails({ params }: Pick<PageProps<"/projects/[slug]">, "params">) {
  const { slug } = await params;
  const [project, all] = await Promise.all([getProject(slug), getProjects()]);
  if (!project) notFound();

  const idx = all.findIndex((p) => p.slug === project.slug);
  const next = all.length > 1 ? all[(idx + 1) % all.length] : null;

  const dates =
    project.startedOn &&
    `${formatMonthYear(project.startedOn)} — ${project.completedOn ? formatMonthYear(project.completedOn) : "Ongoing"}`;

  return (
    <article>
      <Container className="pt-10 md:pt-14">
        <Link href="/projects" className="group inline-flex items-center gap-1.5 text-sm text-muted hover:text-foreground">
          <ArrowLeft className="size-4 transition-transform group-hover:-translate-x-0.5" aria-hidden /> All projects
        </Link>

        <Reveal className="mt-8 max-w-3xl">
          <p className="font-mono text-xs font-medium uppercase tracking-[0.18em] text-accent-strong">
            {projectCategoryLabel[project.category]}
          </p>
          <h1 className="mt-4 text-[2.5rem] tracking-[-0.03em] md:text-6xl">{project.title}</h1>
          <p className="mt-5 text-xl text-muted">{project.summary}</p>
        </Reveal>

        <Reveal delay={0.08} className="mt-8 flex flex-col gap-6 border-y border-border py-6 md:flex-row md:items-center md:justify-between">
          <dl className="flex flex-wrap gap-x-10 gap-y-4 text-sm">
            {project.role && (
              <div>
                <dt className="text-muted">Role</dt>
                <dd className="mt-0.5 font-medium">{project.role}</dd>
              </div>
            )}
            {dates && (
              <div>
                <dt className="text-muted">Timeline</dt>
                <dd className="mt-0.5 font-medium">{dates}</dd>
              </div>
            )}
            {project.technologies.length > 0 && (
              <div>
                <dt className="sr-only">Technologies</dt>
                <dd>
                  <TechTagList names={project.technologies.map((t) => t.name)} />
                </dd>
              </div>
            )}
          </dl>
          {(project.githubUrl || project.liveUrl) && (
            <div className="flex shrink-0 gap-2">
              {project.liveUrl && (
                <a href={project.liveUrl} target="_blank" rel="noopener noreferrer" className={buttonClasses("primary", "md")}>
                  Live demo <ExternalLink className="size-4" aria-hidden />
                </a>
              )}
              {project.githubUrl && (
                <a href={project.githubUrl} target="_blank" rel="noopener noreferrer" className={buttonClasses("outline", "md")}>
                  <GithubMark className="size-4" /> Source
                </a>
              )}
            </div>
          )}
        </Reveal>
      </Container>

      <Container className="py-12 md:py-16">
        {project.images.length > 0 ? (
          <Gallery images={project.images} title={project.title} />
        ) : (
          <ProjectCover
            title={project.title}
            category={project.category}
            thumbnail={project.thumbnail}
            priority
            sizes="(min-width: 1200px) 1140px, 100vw"
            className="rounded-[14px] md:aspect-[21/9]"
          />
        )}
      </Container>

      <Container className="grid gap-12 pb-16 md:pb-24 lg:grid-cols-[minmax(0,1fr)_300px]">
        <div>{project.bodyMarkdown && <MarkdownContent markdown={project.bodyMarkdown} />}</div>
        {project.github && <GithubStatsPanel stats={project.github} />}
      </Container>

      {next && (
        <Link href={`/projects/${next.slug}`} className="group block border-t border-border">
          <Container className="flex items-center justify-between gap-6 py-10 md:py-14">
            <div>
              <p className="text-sm text-muted">Next project</p>
              <p className="mt-1 font-display text-2xl font-semibold tracking-tight md:text-4xl">{next.title}</p>
            </div>
            <ArrowRight
              className="size-7 shrink-0 text-muted transition-[transform,color] duration-200 group-hover:translate-x-1 group-hover:text-accent"
              aria-hidden
            />
          </Container>
        </Link>
      )}
    </article>
  );
}

const languageColors = ["var(--foreground)", "var(--accent)", "var(--muted)", "#a8a29e", "#d6d3d1"];

function GithubStatsPanel({ stats }: { stats: ProjectGithubStats }) {
  const total = Object.values(stats.languages).reduce((a, b) => a + b, 0);
  const langs = Object.entries(stats.languages)
    .sort((a, b) => b[1] - a[1])
    .slice(0, 5);

  return (
    <aside className="h-fit rounded-[14px] border border-border p-6 lg:sticky lg:top-24">
      <h2 className="sub-title flex items-center gap-2">
        <GithubMark className="size-4" /> Repository
      </h2>
      <div className="mt-4 flex gap-6 text-sm">
        <span className="inline-flex items-center gap-1.5">
          <Star className="size-4 text-muted" aria-hidden /> {stats.stars} <span className="sr-only">stars</span>
        </span>
        <span className="inline-flex items-center gap-1.5">
          <GitFork className="size-4 text-muted" aria-hidden /> {stats.forks} <span className="sr-only">forks</span>
        </span>
      </div>
      {total > 0 && (
        <>
          <div className="mt-5 flex h-2 overflow-hidden rounded-full bg-surface" role="img" aria-label="Language breakdown">
            {langs.map(([name, bytes], i) => (
              <span key={name} style={{ width: `${(bytes / total) * 100}%`, background: languageColors[i] }} />
            ))}
          </div>
          <ul className="mt-3 space-y-1 text-sm">
            {langs.map(([name, bytes], i) => (
              <li key={name} className="flex items-center justify-between">
                <span className="inline-flex items-center gap-2">
                  <span aria-hidden className="size-2 rounded-full" style={{ background: languageColors[i] }} />
                  {name}
                </span>
                <span className="text-muted">{((bytes / total) * 100).toFixed(1)}%</span>
              </li>
            ))}
          </ul>
        </>
      )}
      {stats.pushedAt && (
        <p className="mt-5 text-xs text-muted">Last updated {formatMonthYear(stats.pushedAt)}</p>
      )}
    </aside>
  );
}

function ProjectSkeleton() {
  return (
    <Container className="animate-pulse py-14 motion-reduce:animate-none" aria-busy="true">
      <div className="h-4 w-24 rounded bg-surface" />
      <div className="mt-10 h-14 w-2/3 rounded bg-surface" />
      <div className="mt-6 h-6 w-1/2 rounded bg-surface" />
      <div className="mt-12 aspect-[21/9] rounded-[14px] bg-surface" />
    </Container>
  );
}
