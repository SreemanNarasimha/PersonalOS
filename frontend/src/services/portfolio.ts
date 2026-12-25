/**
 * Server-side data access for public pages, backed by the Spring Boot API.
 *
 * Every function is cached with `use cache` and tagged with the cache tags from
 * API_CONTRACT.md §6, so the backend can refresh a page on publish through
 * /internal/revalidate. If the backend is unreachable during a background
 * revalidation, Next.js keeps serving the last good page.
 */
import { cacheLife, cacheTag } from "next/cache";
import { backendInternalUrl, fallbackSiteName } from "@/lib/config";
import type {
  Achievement,
  BlogDetail,
  BlogSummary,
  Education,
  Experience,
  PageResponse,
  ProjectDetail,
  ProjectSummary,
  PublicProfile,
  PublicResume,
  SkillGroup,
  Technology,
} from "@/types/api";

const TIMEOUT_MS = 10_000;

async function getJson<T>(path: string): Promise<T | null> {
  if (!backendInternalUrl) {
    // CI builds have no backend; they set ALLOW_EMPTY_BUILD=true to render the empty-state pages.
    // Never set it for a real deployment: the pages would be cached empty.
    if (process.env.ALLOW_EMPTY_BUILD === "true") return null;
    throw new Error("BACKEND_INTERNAL_URL (or BACKEND_URL) is not set; the site needs the backend to render.");
  }
  const res = await fetch(`${backendInternalUrl}${path}`, {
    headers: { Accept: "application/json" },
    signal: AbortSignal.timeout(TIMEOUT_MS),
  });
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`GET ${path} failed with ${res.status}`);
  return (await res.json()) as T;
}

/** Shown until the owner saves a profile in the dashboard (the API returns 404 until then). */
const EMPTY_PROFILE: PublicProfile = {
  fullName: fallbackSiteName,
  headline: "",
  shortBio: null,
  aboutMarkdown: null,
  location: null,
  publicEmail: null,
  photo: null,
  socialLinks: [],
  openToWork: false,
  seoTitle: null,
  seoDescription: null,
  resumeAvailable: false,
};

export async function getProfile(): Promise<PublicProfile> {
  "use cache";
  cacheLife("hours");
  cacheTag("profile");
  return (await getJson<PublicProfile>("/api/public/profile")) ?? EMPTY_PROFILE;
}

export async function getResume(): Promise<PublicResume | null> {
  "use cache";
  cacheLife("hours");
  cacheTag("resume");
  return getJson<PublicResume>("/api/public/resume");
}

/** Published projects: featured first, then display order (the backend sorts). */
export async function getProjects(): Promise<ProjectSummary[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("projects");
  return (await getJson<ProjectSummary[]>("/api/public/projects")) ?? [];
}

export async function getProjectSlugs(): Promise<string[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("projects");
  return (await getJson<string[]>("/api/public/projects/slugs")) ?? [];
}

export async function getProject(slug: string): Promise<ProjectDetail | null> {
  "use cache";
  cacheLife("hours");
  cacheTag("projects", `project:${slug}`);
  return getJson<ProjectDetail>(`/api/public/projects/${encodeURIComponent(slug)}`);
}

/** Technologies used by published projects (for filter chips). */
export async function getTechnologies(): Promise<Technology[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("technologies", "projects");
  return (await getJson<Technology[]>("/api/public/technologies")) ?? [];
}

export async function getSkillGroups(): Promise<SkillGroup[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("skills");
  return (await getJson<SkillGroup[]>("/api/public/skills")) ?? [];
}

export async function getExperience(): Promise<Experience[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("experience");
  return (await getJson<Experience[]>("/api/public/experience")) ?? [];
}

export async function getAchievements(): Promise<Achievement[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("achievements");
  return (await getJson<Achievement[]>("/api/public/achievements")) ?? [];
}

export async function getEducation(): Promise<Education[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("education");
  return (await getJson<Education[]>("/api/public/education")) ?? [];
}

/** Published blog posts, newest first. */
export async function getBlogPosts(): Promise<BlogSummary[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("blog");
  return (await getJson<PageResponse<BlogSummary>>("/api/public/blog?size=50"))?.items ?? [];
}

export async function getBlogSlugs(): Promise<string[]> {
  "use cache";
  cacheLife("hours");
  cacheTag("blog");
  return (await getJson<string[]>("/api/public/blog/slugs")) ?? [];
}

export async function getBlogPost(slug: string): Promise<BlogDetail | null> {
  "use cache";
  cacheLife("hours");
  cacheTag("blog", `post:${slug}`);
  return getJson<BlogDetail>(`/api/public/blog/${encodeURIComponent(slug)}`);
}