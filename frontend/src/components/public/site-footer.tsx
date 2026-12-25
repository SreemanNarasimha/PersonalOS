import Link from "next/link";
import { SocialIcon } from "@/components/shared/social-icon";
import { Container } from "@/components/shared/container";
import { getProfile } from "@/services/portfolio";

const footerLinks = [
  { href: "/projects", label: "Projects" },
  { href: "/experience", label: "Experience" },
  { href: "/achievements", label: "Achievements" },
  { href: "/about", label: "About" },
  { href: "/contact", label: "Contact" },
];

export async function SiteFooter() {
  const profile = await getProfile();
  return (
    <footer className="mt-auto border-t-2 border-foreground">
      <Container className="flex flex-col items-center gap-5 py-8 text-center">
        <nav aria-label="Footer" className="flex flex-wrap justify-center gap-x-6 gap-y-2 font-mono text-[0.7rem] uppercase tracking-[0.08em]">
          {footerLinks.map((l) => (
            <Link key={l.href} href={l.href} className="hover:text-accent">
              {l.label}
            </Link>
          ))}
        </nav>
        {profile.socialLinks.length > 0 && (
          <ul className="flex gap-2">
            {profile.socialLinks.map((s) => (
              <li key={s.url}>
                <a
                  href={s.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  aria-label={s.label}
                  className="inline-flex size-9 items-center justify-center text-foreground transition-colors hover:text-accent"
                >
                  <SocialIcon platform={s.platform} />
                </a>
              </li>
            ))}
          </ul>
        )}
        <p className="font-mono text-[0.7rem] uppercase tracking-[0.08em]">Field Notebook · © {profile.fullName}</p>
      </Container>
    </footer>
  );
}