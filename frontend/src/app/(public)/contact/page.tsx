import { Mail } from "lucide-react";
import type { Metadata } from "next";
import { ContactForm } from "@/components/public/contact-form";
import { Container, PageHeader } from "@/components/shared/container";
import { SocialIcon } from "@/components/shared/social-icon";
import { getProfile } from "@/services/portfolio";

export const metadata: Metadata = {
  title: "Contact",
  description: "Get in touch about roles, projects or collaborations.",
};

export default async function ContactPage() {
  const profile = await getProfile();
  return (
    <Container className="py-16 md:py-24">
      <div className="grid gap-14 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)] lg:gap-20">
        <div>
          <PageHeader
            eyebrow="Contact"
            title="Let's talk."
            intro="Whether it's a role, a project or a question about my work, send a message and I'll reply as soon as I can."
          />
          <ul className="mt-10 space-y-3">
            {profile.publicEmail && (
              <li>
                <a href={`mailto:${profile.publicEmail}`} className="inline-flex items-center gap-3 font-medium hover:text-accent-strong">
                  <Mail className="size-[18px] text-muted" aria-hidden /> {profile.publicEmail}
                </a>
              </li>
            )}
            {profile.socialLinks.map((s) => (
              <li key={s.url}>
                <a
                  href={s.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-3 font-medium hover:text-accent-strong"
                >
                  <span className="text-muted">
                    <SocialIcon platform={s.platform} />
                  </span>
                  {s.label}
                </a>
              </li>
            ))}
          </ul>
        </div>
        <div className="rounded-[14px] border border-border p-6 md:p-8">
          <ContactForm />
        </div>
      </div>
    </Container>
  );
}
