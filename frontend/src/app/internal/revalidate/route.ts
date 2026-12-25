import { revalidateTag } from "next/cache";
import { after } from "next/server";
import { timingSafeEqual } from "node:crypto";

/**
 * On-demand revalidation hook called by the backend after content changes
 * (API_CONTRACT.md §6). Body: { "tags": ["projects", "project:lumora"] }.
 *
 * Tags are marked stale with the "max" profile, so a page is never taken down by
 * a backend outage: if regeneration fails, the last good version keeps being
 * served. Stale-while-revalidate would normally show the old page to the next
 * visitor, so after responding we request the affected pages ourselves; that
 * request triggers the background regeneration and real visitors get fresh pages.
 */
const TAG_PATTERN = /^(profile|projects|technologies|skills|experience|achievements|education|resume|blog|(project|post):[a-z0-9-]{1,220})$/;

/** Every public page renders the layout, which reads the profile (header/footer) and resume. */
const ALL_PAGES = ["/", "/about", "/projects", "/experience", "/achievements", "/contact", "/blog"];

const PAGES_BY_TAG: Record<string, string[]> = {
  profile: ALL_PAGES,
  resume: ALL_PAGES,
  projects: ["/", "/projects", "/sitemap.xml"],
  technologies: ["/projects"],
  skills: ["/", "/about"],
  experience: ["/", "/about", "/experience"],
  education: ["/about"],
  achievements: ["/", "/achievements"],
  blog: ["/blog", "/blog/feed.xml", "/sitemap.xml"],
};

function pagesFor(tags: string[]): string[] {
  const paths = new Set<string>();
  for (const tag of tags) {
    for (const p of PAGES_BY_TAG[tag] ?? []) paths.add(p);
    if (tag.startsWith("project:")) paths.add(`/projects/${tag.slice("project:".length)}`);
    if (tag.startsWith("post:")) paths.add(`/blog/${tag.slice("post:".length)}`);
  }
  return [...paths];
}

function authorized(header: string | null): boolean {
  const secret = process.env.REVALIDATE_SECRET;
  if (!secret || !header?.startsWith("Bearer ")) return false;
  const given = Buffer.from(header.slice(7));
  const expected = Buffer.from(secret);
  return given.length === expected.length && timingSafeEqual(given, expected);
}

export async function POST(request: Request) {
  if (!authorized(request.headers.get("authorization"))) {
    return Response.json({ revalidated: false, error: "unauthorized" }, { status: 401 });
  }

  let tags: unknown;
  try {
    ({ tags } = (await request.json()) as { tags?: unknown });
  } catch {
    return Response.json({ revalidated: false, error: "invalid JSON" }, { status: 400 });
  }
  if (!Array.isArray(tags) || tags.length === 0 || tags.length > 50 || !tags.every((t) => typeof t === "string" && TAG_PATTERN.test(t))) {
    return Response.json({ revalidated: false, error: "tags must be a non-empty array of known cache tags" }, { status: 400 });
  }

  for (const tag of tags as string[]) revalidateTag(tag, "max");

  const origin = new URL(request.url).origin;
  const pages = pagesFor(tags as string[]);
  after(async () => {
    // Warm-up: each request is served stale and starts the regeneration in the background.
    await Promise.allSettled(pages.map((p) => fetch(new URL(p, origin), { signal: AbortSignal.timeout(15_000) })));
  });

  return Response.json({ revalidated: true, tags, warmed: pages });
}
