"use client";

import { api, ApiError } from "@/lib/admin/api";
import type { ContentStatus, PageResponse, Technology } from "@/types/api";
import type {
  AchievementRequest,
  Activity,
  AdminAchievement,
  AdminBlogPost,
  BlogPostRequest,
  AdminEducation,
  AdminExperience,
  AdminMe,
  AdminProfile,
  AdminProject,
  AdminProjectSummary,
  AdminSkill,
  ChangePasswordRequest,
  ContactMessage,
  DashboardSummary,
  EducationRequest,
  ExperienceRequest,
  MessageState,
  ProfileRequest,
  ProjectRequest,
  SkillRequest,
} from "@/types/admin";

/** Typed calls for every admin endpoint used by the dashboard (API_CONTRACT.md §3, §5). */

function query(params: Record<string, string | number | null | undefined>): string {
  const search = new URLSearchParams();
  for (const [k, v] of Object.entries(params)) if (v !== null && v !== undefined && v !== "") search.set(k, String(v));
  const s = search.toString();
  return s ? `?${s}` : "";
}

// ===== Auth =====
export const auth = {
  me: (signal?: AbortSignal) => api<AdminMe>("/auth/me", { signal }),
  login: (email: string, password: string) => api<AdminMe>("/auth/login", { method: "POST", body: { email, password } }),
  logout: () => api<void>("/auth/logout", { method: "POST" }),
  changePassword: (body: ChangePasswordRequest) => api<void>("/auth/password", { method: "PUT", body }),
};

// ===== Dashboard =====
export const dashboard = {
  summary: (signal?: AbortSignal) => api<DashboardSummary>("/admin/dashboard", { signal }),
  activity: (page: number, size = 20, signal?: AbortSignal) =>
    api<PageResponse<Activity>>(`/admin/activity${query({ page, size })}`, { signal }),
};

// ===== Projects =====
export interface ProjectSearch {
  status?: ContentStatus | null;
  q?: string;
  page?: number;
  size?: number;
  sort?: string;
}

export const projects = {
  search: (p: ProjectSearch, signal?: AbortSignal) =>
    api<PageResponse<AdminProjectSummary>>(`/admin/projects${query({ ...p })}`, { signal }),
  get: (id: number, signal?: AbortSignal) => api<AdminProject>(`/admin/projects/${id}`, { signal }),
  create: (body: ProjectRequest) => api<AdminProject>("/admin/projects", { method: "POST", body }),
  update: (id: number, body: ProjectRequest) => api<AdminProject>(`/admin/projects/${id}`, { method: "PUT", body }),
  remove: (id: number) => api<void>(`/admin/projects/${id}`, { method: "DELETE" }),
  transition: (id: number, action: Transition) => api<AdminProject>(`/admin/projects/${id}/${action}`, { method: "PATCH" }),
  featured: (id: number, featured: boolean) =>
    api<AdminProject>(`/admin/projects/${id}/featured`, { method: "PATCH", body: { featured } }),
  reorder: (ids: number[]) => api<void>("/admin/projects/order", { method: "PUT", body: { ids } }),
  slugAvailable: (slug: string, excludeId?: number) =>
    api<{ available: boolean }>(`/admin/projects/slug-available${query({ slug, excludeId })}`),
};

export type Transition = "publish" | "unpublish" | "archive";

/** Technology names for the editor's suggestions: those used by published projects. */
export const technologies = {
  list: (signal?: AbortSignal) => api<Technology[]>("/public/technologies", { signal }),
};

// ===== Skills =====
export const skills = {
  list: (signal?: AbortSignal) => api<AdminSkill[]>("/admin/skills", { signal }),
  create: (body: SkillRequest) => api<AdminSkill>("/admin/skills", { method: "POST", body }),
  update: (id: number, body: SkillRequest) => api<AdminSkill>(`/admin/skills/${id}`, { method: "PUT", body }),
  remove: (id: number) => api<void>(`/admin/skills/${id}`, { method: "DELETE" }),
  reorder: (ids: number[]) => api<void>("/admin/skills/order", { method: "PUT", body: { ids } }),
};

// ===== Experience / Education / Achievements (same endpoint pattern, §5.4) =====
export type ContentResource = "experience" | "education" | "achievements" | "blog";

interface ResourceTypes {
  experience: { item: AdminExperience; request: ExperienceRequest };
  education: { item: AdminEducation; request: EducationRequest };
  achievements: { item: AdminAchievement; request: AchievementRequest };
  blog: { item: AdminBlogPost; request: BlogPostRequest };
}

export type ResourceItem<R extends ContentResource> = ResourceTypes[R]["item"];
export type ResourceRequest<R extends ContentResource> = ResourceTypes[R]["request"];

export function contentApi<R extends ContentResource>(resource: R) {
  const base = `/admin/${resource}`;
  return {
    list: (status: ContentStatus | null, signal?: AbortSignal) =>
      api<ResourceItem<R>[]>(`${base}${query({ status })}`, { signal }),
    get: (id: number, signal?: AbortSignal) => api<ResourceItem<R>>(`${base}/${id}`, { signal }),
    create: (body: ResourceRequest<R>) => api<ResourceItem<R>>(base, { method: "POST", body }),
    update: (id: number, body: ResourceRequest<R>) => api<ResourceItem<R>>(`${base}/${id}`, { method: "PUT", body }),
    remove: (id: number) => api<void>(`${base}/${id}`, { method: "DELETE" }),
    transition: (id: number, action: Transition) => api<ResourceItem<R>>(`${base}/${id}/${action}`, { method: "PATCH" }),
    reorder: (ids: number[]) => api<void>(`${base}/order`, { method: "PUT", body: { ids } }),
  };
}

// ===== Profile =====
export const profile = {
  /** null until the profile is saved for the first time (the backend answers 404). */
  get: async (signal?: AbortSignal): Promise<AdminProfile | null> => {
    try {
      return await api<AdminProfile>("/admin/profile", { signal });
    } catch (e) {
      if (e instanceof ApiError && e.status === 404) return null;
      throw e;
    }
  },
  save: (body: ProfileRequest) => api<AdminProfile>("/admin/profile", { method: "PUT", body }),
};

// ===== Messages =====
export const messages = {
  list: (state: MessageState | null, page: number, size = 20, signal?: AbortSignal) =>
    api<PageResponse<ContactMessage>>(`/admin/messages${query({ state, page, size })}`, { signal }),
  setState: (id: number, state: MessageState) =>
    api<ContactMessage>(`/admin/messages/${id}`, { method: "PATCH", body: { state } }),
  remove: (id: number) => api<void>(`/admin/messages/${id}`, { method: "DELETE" }),
};

// ===== Media, resumes, GitHub =====
export type MediaPurpose = "PROFILE" | "PROJECT" | "SKILL" | "CERTIFICATE" | "LOGO" | "RESUME" | "BLOG" | "OTHER";

export const media = {
  upload(file: File, purpose: MediaPurpose, altText?: string) {
    const form = new FormData();
    form.set("file", file);
    form.set("purpose", purpose);
    if (altText) form.set("altText", altText);
    return api<import("@/types/api").Media>("/admin/media", { method: "POST", body: form });
  },
};

export const resumes = {
  list: (signal?: AbortSignal) => api<import("@/types/admin").AdminResume[]>("/admin/resumes", { signal }),
  create(file: File, label: string, activate: boolean) {
    const form = new FormData();
    form.set("file", file);
    form.set("label", label);
    form.set("activate", String(activate));
    return api<import("@/types/admin").AdminResume>("/admin/resumes", { method: "POST", body: form });
  },
  activate: (id: number) => api<import("@/types/admin").AdminResume>(`/admin/resumes/${id}/activate`, { method: "PATCH" }),
  remove: (id: number) => api<void>(`/admin/resumes/${id}`, { method: "DELETE" }),
};

export const github = {
  repos: (state: string | null, includeForks: boolean, signal?: AbortSignal) =>
    api<import("@/types/api").PageResponse<import("@/types/admin").GithubRepository>>(
      `/admin/github/repositories?size=100&includeForks=${includeForks}${state ? `&reviewState=${state}` : ""}`,
      { signal },
    ),
  sync: () => api<{ syncLogId: number }>("/admin/github/sync", { method: "POST" }),
  logs: (signal?: AbortSignal) =>
    api<import("@/types/api").PageResponse<import("@/types/admin").SyncLog>>("/admin/github/sync-logs?size=5", { signal }),
  setState: (id: number, reviewState: "NEW" | "IGNORED") =>
    api<import("@/types/admin").GithubRepository>(`/admin/github/repositories/${id}`, { method: "PATCH", body: { reviewState } }),
  import: (id: number, ai = false) =>
    api<import("@/types/admin").AdminProject>(`/admin/github/import/${id}${ai ? "?ai=true" : ""}`, { method: "POST" }),
  aiStatus: (signal?: AbortSignal) => api<{ configured: boolean }>("/admin/github/ai", { signal }),
};