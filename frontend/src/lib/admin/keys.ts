import type { ContentStatus } from "@/types/api";
import type { MessageState } from "@/types/admin";
import type { ContentResource, ProjectSearch } from "@/services/admin";

/** TanStack Query keys for the admin. Invalidate a prefix (e.g. ["projects"]) after a write. */
export const keys = {
  resumes: ["resumes"] as const,
  github: (state?: string | null, forks?: boolean) => ["github", state ?? null, forks ?? false] as const,
  syncLogs: ["github-sync-logs"] as const,
  me: ["me"] as const,
  dashboard: ["dashboard"] as const,
  activity: (page: number) => ["activity", page] as const,
  projects: (search?: ProjectSearch) => (search ? (["projects", search] as const) : (["projects"] as const)),
  project: (id: number) => ["project", id] as const,
  technologies: ["technologies"] as const,
  skills: ["skills"] as const,
  content: (resource: ContentResource, status?: ContentStatus | null) =>
    status === undefined ? ([resource] as const) : ([resource, status] as const),
  profile: ["profile"] as const,
  messages: (state?: MessageState | null, page?: number) =>
    state === undefined ? (["messages"] as const) : (["messages", state, page] as const),
};
