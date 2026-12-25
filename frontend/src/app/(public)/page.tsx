import { ArrowRight } from "lucide-react";
import Link from "next/link";
import { ExperienceTimeline } from "@/components/public/experience-timeline";
import { ScribbleCircle } from "@/components/shared/scribble";
import { HeroPhoto } from "@/components/public/hero-photo";
import { ProjectCard } from "@/components/public/project-card";
import { SkillSummary } from "@/components/public/skill-groups";
import { Container, Section, SectionHeading } from "@/components/shared/container";
import { Reveal, RevealGroup, RevealItem } from "@/components/shared/reveal";
import { SocialIcon } from "@/components/shared/social-icon";
import { ButtonLink, buttonClasses } from "@/components/ui/button";
import { getAchievements, getExperience, getProfile, getProjects, getResume, getSkillGroups } from "@/services/portfolio";

export default async function HomePage() {
  const [profile, resume, projects, skills, experience, achievements] = await Promise.all([
    getProfile(),
    getResume(),
    getProjects(),
    getSkillGroups(),
    getExperience(),
    getAchievements(),
  ]);
  const topAchievements = achievements.slice(0, 3);

  const featured = projects.filter((p) => p.featured).slice(0, 3);
  const highlighted = featured.length > 0 ? featured : projects.slice(0, 3);
  const latestExperience = experience.slice(0, 2);
  const [firstName, ...rest] = profile.fullName.split(' ');
  const lastName = rest.join(' ');
  const cardRows = [
    profile.headline && { label: 'Role', value: profile.headline },
    profile.location && { label: 'Base', value: profile.location },
    { label: 'Status', value: profile.openToWork ? 'Open to work' : 'Heads down, building' },
  ].filter(Boolean) as { label: string; value: string }[];

  return (
    <>
      {/* ===== Hero ===== */}
      <section>
        <Container className="grid items-center gap-12 pb-10 pt-14 md:pt-24 lg:grid-cols-[1.2fr_0.8fr] lg:gap-16">
          <div>
            {profile.openToWork && (
              <Reveal>
                <p className="mb-5 inline-flex items-center gap-2 border-2 border-dashed border-foreground px-3 py-1 font-mono text-xs uppercase tracking-[0.08em] text-foreground">
                  <span className="relative flex size-2">
                    <span className="absolute inline-flex size-full animate-ping rounded-full bg-success opacity-60 motion-reduce:hidden" />
                    <span className="relative inline-flex size-2 rounded-full bg-success" />
                  </span>
                  Open to work
                </p>
              </Reveal>
            )}
            <Reveal delay={0.05}>
              <h1 className="leading-[0.9]">
                <span className="relative inline-block">
                  {firstName}
                  <ScribbleCircle />
                </span>
                {lastName && <> {lastName}</>}
              </h1>
            </Reveal>
            <Reveal delay={0.15}>
              <p className="mt-7 max-w-[40ch] text-2xl italic">{profile.headline}</p>
              {profile.shortBio && <p className="mt-4 max-w-[54ch]">{profile.shortBio}</p>}
              <p className="sketch-note mt-4">
                <Link href="/projects" className="hover:underline">← start with the projects</Link>
              </p>
            </Reveal>
            <Reveal delay={0.25} className="mt-8 flex flex-wrap items-center gap-3">
              <ButtonLink href="/projects" size="lg">
                View projects <ArrowRight className="size-4" aria-hidden />
              </ButtonLink>
              {resume ? (
                <a href={resume.url} target="_blank" rel="noopener noreferrer" className={buttonClasses("outline", "lg")}>
                  Download resume
                </a>
              ) : (
                <ButtonLink href="/contact" variant="outline" size="lg">
                  Get in touch
                </ButtonLink>
              )}
              {profile.socialLinks.length > 0 && (
                <ul className="ml-1 flex gap-1">
                  {profile.socialLinks.map((s) => (
                    <li key={s.url}>
                      <a
                        href={s.url}
                        target="_blank"
                        rel="noopener noreferrer"
                        aria-label={s.label}
                        className="inline-flex size-11 items-center justify-center text-foreground transition-colors hover:text-accent"
                      >
                        <SocialIcon platform={s.platform} className="size-5" />
                      </a>
                    </li>
                  ))}
                </ul>
              )}
            </Reveal>
          </div>
          <HeroPhoto name={profile.fullName} photo={profile.photo} rows={cardRows} />
        </Container>
      </section>
      {/* ===== Featured projects ===== */}
      {highlighted.length > 0 && (
        <Section className="pt-0 md:pt-0">
          <SectionHeading
            eyebrow="Selected work"
            title="Featured projects"
            action={
              <Link
                href="/projects"
                className="group inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-foreground"
              >
                All projects
                <ArrowRight className="size-4 transition-transform group-hover:translate-x-0.5" aria-hidden />
              </Link>
            }
          />
          <RevealGroup className="grid gap-5 sm:grid-cols-2 md:gap-6 lg:grid-cols-3">
            {highlighted.map((p, i) => (
              <RevealItem key={p.id}>
                <ProjectCard project={p} large priority={i === 0} />
              </RevealItem>
            ))}
          </RevealGroup>
        </Section>
      )}

      {/* ===== Skills ===== */}
      {skills.length > 0 && (
        <Section>
          <SectionHeading
            eyebrow="At a glance"
            title="What I work with"
            action={
              <Link href="/about#skills" className="group inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-foreground">
                All skills
                <ArrowRight className="size-4 transition-transform group-hover:translate-x-0.5" aria-hidden />
              </Link>
            }
          />
          <Reveal>
            <SkillSummary groups={skills} />
          </Reveal>
        </Section>
      )}

      {/* ===== Experience ===== */}
      {latestExperience.length > 0 && (
        <Section>
          <SectionHeading
            eyebrow="Experience"
            title="Where I've worked"
            action={
              experience.length > latestExperience.length ? (
                <Link href="/experience" className="group inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-foreground">
                  Full timeline
                  <ArrowRight className="size-4 transition-transform group-hover:translate-x-0.5" aria-hidden />
                </Link>
              ) : undefined
            }
          />
          <ExperienceTimeline items={latestExperience} />
        </Section>
      )}

      {/* ===== Achievements highlights ===== */}
      {topAchievements.length > 0 && (
        <Section className="pt-0 md:pt-0">
          <SectionHeading
            eyebrow="Highlights"
            title="Recognition"
            action={
              <Link href="/achievements" className="group inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-foreground">
                All achievements
                <ArrowRight className="size-4 transition-transform group-hover:translate-x-0.5" aria-hidden />
              </Link>
            }
          />
          <ul className="grid gap-4 sm:grid-cols-3">
            {topAchievements.map((a) => (
              <li key={a.id} className="border-2 border-dashed border-foreground bg-surface-raised p-4">
                <p className="font-display text-2xl font-bold leading-tight">{a.title}</p>
                <p className="nb-link mt-1 text-muted">{a.issuer}</p>
              </li>
            ))}
          </ul>
        </Section>
      )}

      {/* ===== Contact band ===== */}
      <section className="mt-6 border-t-2 border-foreground">
        <Container className="py-16 text-center md:py-24">
          <Reveal>
            <p className="margin-note">write to me:</p>
            <Link href="/contact" className="mt-2 inline-block font-display text-6xl font-bold leading-none text-foreground transition-colors hover:text-accent md:text-8xl">
              Say hello
            </Link>
            <p className="mt-4 font-mono text-xs uppercase tracking-[0.08em]">Have a role or a project in mind? Let&apos;s talk.</p>
            <p className="mt-6">
              <Link href="/projects" className="nb-link text-accent underline underline-offset-4">
                or see more of my work →
              </Link>
            </p>
          </Reveal>
        </Container>
      </section>    </>
  );
}
