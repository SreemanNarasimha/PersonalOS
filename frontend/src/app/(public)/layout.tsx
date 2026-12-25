import type { Metadata } from "next";
import { SiteFooter } from "@/components/public/site-footer";
import { SiteHeader } from "@/components/public/site-header";
import { getProfile } from "@/services/portfolio";

export async function generateMetadata(): Promise<Metadata> {
  const profile = await getProfile();
  const description = profile.seoDescription ?? profile.shortBio ?? (profile.headline || undefined);
  return {
    title: {
      absolute: profile.seoTitle ?? (profile.headline ? `${profile.fullName} — ${profile.headline}` : profile.fullName),
      template: `%s · ${profile.fullName}`,
    },
    description,
    openGraph: { siteName: profile.fullName, description },
  };
}

export default function PublicLayout({ children }: LayoutProps<"/">) {
  return (
    <div className="notebook">
      <a
        href="#main"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-md focus:bg-foreground focus:px-4 focus:py-2 focus:text-background"
      >
        Skip to content
      </a>
      <SiteHeader />
      <main id="main" className="flex-1">
        {children}
      </main>
      <SiteFooter />
    </div>
  );
}
