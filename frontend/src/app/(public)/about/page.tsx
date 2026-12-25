import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { Container, PageHeader } from "@/components/shared/container";
import { MarkdownContent } from "@/components/shared/markdown-content";
import { EducationCard } from "@/components/public/education-card";
import { SkillGroups } from "@/components/public/skill-groups";
import { Reveal, RevealGroup, RevealItem } from "@/components/shared/reveal";
import { ScribbleUnderline } from "@/components/shared/scribble";
import { buttonClasses } from "@/components/ui/button";
import { SocialIcon } from "@/components/shared/social-icon";
import { getEducation, getExperience, getProfile, getResume, getSkillGroups } from "@/services/portfolio";

export const metadata: Metadata = { title: "About" };

export default async function AboutPage() {
  const [profile, education, experience, skills, resume] = await Promise.all([
    getProfile(),
    getEducation(),
    getExperience(),
    getSkillGroups(),
    getResume(),
  ]);
  const currentRole = experience.find((e) => e.current);
  const latestEducation = education[0];

  const facts = [
    profile.location && { label: "Based in", value: profile.location },
    currentRole && { label: "Currently", value: `${currentRole.roleTitle}, ${currentRole.company}` },
    latestEducation && {
      label: "Education",
      value: `${latestEducation.degree}${latestEducation.fieldOfStudy ? `, ${latestEducation.fieldOfStudy}` : ""} · ${latestEducation.institution}`,
    },
  ].filter(Boolean) as { label: string; value: string }[];

  const initials = profile.fullName
    .split(/\s+/)
    .map((w) => w[0])
    .slice(0, 2)
    .join("");

  return (
    <Container className="py-16 md:py-24">
      <PageHeader eyebrow="About" title={`Hi, I'm ${profile.fullName.split(" ")[0]}.`} intro={profile.headline} />

      <div className="mt-14 grid gap-12 md:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] md:gap-16">
        <Reveal>
          <div className="relative -rotate-1 border border-[#cfc7b0] bg-[#fffdf5] p-4 pb-10 shadow-[0_10px_24px_rgb(0_0_0/0.12)]">
            <span aria-hidden className="absolute -top-3 left-1/2 h-6 w-24 -translate-x-1/2 rotate-2 bg-[var(--tape)]" />
            <div className="relative aspect-[4/5] overflow-hidden border border-[#c9bf9f] bg-surface">
            {profile.photo ? (
              <Image
                src={profile.photo.url}
                alt={profile.photo.altText ?? profile.fullName}
                fill
                priority
                sizes="(min-width: 768px) 40vw, 100vw"
                className="object-cover"
              />
            ) : (
              <div aria-hidden className="flex size-full items-center justify-center [background:repeating-linear-gradient(45deg,transparent_0_14px,rgb(29_58_122/0.12)_14px_15px)]">
                <span className="font-display text-8xl font-bold text-foreground/70">{initials}</span>
              </div>
            )}
            </div>
          </div>
        </Reveal>

        <Reveal delay={0.08}>
          {profile.aboutMarkdown && <MarkdownContent markdown={profile.aboutMarkdown} className="text-[1.05rem]" />}

          {facts.length > 0 && (
            <dl className="mt-10 divide-y divide-border border-y border-border">
              {facts.map((f) => (
                <div key={f.label} className="grid gap-1 py-4 sm:grid-cols-[140px_1fr]">
                  <dt className="font-mono text-xs uppercase tracking-[0.16em] text-muted sm:pt-1">{f.label}</dt>
                  <dd>{f.value}</dd>
                </div>
              ))}
            </dl>
          )}

          <div className="mt-8 flex flex-wrap items-center gap-4">
            {resume && (
              <a href={resume.url} target="_blank" rel="noopener noreferrer" className={buttonClasses("outline", "md")}>
                Download resume
              </a>
            )}
            <Link href="/contact" className="font-medium text-foreground underline decoration-accent underline-offset-4 hover:text-accent">
              Get in touch
            </Link>
            {profile.socialLinks.map((s) => (
              <a
                key={s.url}
                href={s.url}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-2 text-muted hover:text-foreground"
              >
                <SocialIcon platform={s.platform} className="size-4" /> {s.label}
              </a>
            ))}
          </div>
        </Reveal>
      </div>

      {skills.length > 0 && (
        <section id="skills" aria-labelledby="skills-heading" className="mt-20 scroll-mt-24 md:mt-28">
          <h2 id="skills-heading" className="text-4xl font-bold md:text-5xl">Skills and tools</h2>
          <ScribbleUnderline className="text-accent" />
          <p className="mt-4 max-w-2xl text-muted">Languages, frameworks and tools I use to build software.</p>
          <div className="mt-10">
            <SkillGroups groups={skills} />
          </div>
        </section>
      )}

      {education.length > 0 && (
        <section id="education" aria-labelledby="education-heading" className="mt-20 scroll-mt-24 md:mt-28">
          <h2 id="education-heading" className="text-4xl font-bold md:text-5xl">Education</h2>
          <ScribbleUnderline className="text-accent" />
          <RevealGroup className="mt-10 max-w-3xl space-y-5">
            {education.map((e) => (
              <RevealItem key={e.id}>
                <EducationCard item={e} />
              </RevealItem>
            ))}
          </RevealGroup>
        </section>
      )}
    </Container>
  );
}
