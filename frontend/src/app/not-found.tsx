import Link from "next/link";
import { SiteFooter } from "@/components/public/site-footer";
import { SiteHeader } from "@/components/public/site-header";
import { Container } from "@/components/shared/container";
import { buttonClasses } from "@/components/ui/button";

export default function NotFound() {
  return (
    <>
      <SiteHeader />
      <main id="main" className="flex flex-1 items-center">
        <Container className="py-24 md:py-32">
          <p className="font-display text-[7rem] leading-none font-semibold tracking-tighter text-accent md:text-[10rem]">
            404
          </p>
          <h1 className="mt-6 text-3xl md:text-4xl">This page doesn&apos;t exist.</h1>
          <p className="mt-3 max-w-md text-muted">It may have been moved, unpublished, or the link might be mistyped.</p>
          <Link href="/" className={buttonClasses("primary", "lg", "mt-10")}>
            Back to home
          </Link>
        </Container>
      </main>
      <SiteFooter />
    </>
  );
}
