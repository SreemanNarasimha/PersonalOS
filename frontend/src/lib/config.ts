/** Canonical public URL of the site, used for metadata, sitemap and OG tags. */
export const siteUrl = (
  process.env.NEXT_PUBLIC_SITE_URL ??
  (process.env.VERCEL_PROJECT_PRODUCTION_URL ? `https://${process.env.VERCEL_PROJECT_PRODUCTION_URL}` : "http://localhost:3000")
).replace(/\/$/, "");

/** Name shown before the owner has saved a profile in the dashboard. */
export const fallbackSiteName = process.env.NEXT_PUBLIC_SITE_NAME ?? "Portfolio";

/**
 * Server-side base URL of the Spring Boot backend, used for prerendering and
 * revalidation. Falls back to BACKEND_URL (the target of the /api/* rewrite).
 */
export const backendInternalUrl = (process.env.BACKEND_INTERNAL_URL ?? process.env.BACKEND_URL ?? "").replace(/\/$/, "");
