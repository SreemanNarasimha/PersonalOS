"use client";

import { Container } from "@/components/shared/container";
import { Button } from "@/components/ui/button";

/** Shown when a page cannot be built, for example while the backend is unreachable and nothing is cached yet. */
export default function PublicError({ unstable_retry }: { error: Error & { digest?: string }; unstable_retry: () => void }) {
  return (
    <Container className="py-24 text-center">
      <h1 className="hand text-5xl font-bold">The notebook is closed for a moment</h1>
      <p className="mx-auto mt-4 max-w-md text-muted">
        This page could not load its content right now. It usually fixes itself in a minute. Try again, or come back later.
      </p>
      <Button className="mt-8" onClick={() => unstable_retry()}>
        Try again
      </Button>
    </Container>
  );
}