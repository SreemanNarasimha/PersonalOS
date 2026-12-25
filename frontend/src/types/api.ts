/**
 * Public API types. These mirror documentation/API_CONTRACT.md exactly.
 * Change the contract first, then this file, in the same commit.
 */

// ===== Shared =====
export type ContentStatus = "DRAFT" | "PUBLISHED" | "ARCHIVED";
export type ProjectCategory =
  | "FULL_STACK"
  | "BACKEND"
  | "FRONTEND"
  | "MOBILE"
  | "AUTOMATION_TESTING"
  | "DATA"
  | "OTHER";
export type SkillCategory =
  | "LANGUAGE"
  | "FRONTEND"
  | "BACKEND"
  | "DATABASE"
  | "DEVOPS_CLOUD"
  | "TESTING"
  | "TOOLS"
  | "CORE_CS"
  | "OTHER";
export type Proficiency = "FAMILIAR" | "PROFICIENT" | "ADVANCED";
export type AchievementType = "CERTIFICATION" | "AWARD" | "HACKATHON" | "COMPETITION" | "ACADEMIC" | "OTHER";
export type EmploymentType = "INTERNSHIP" | "FULL_TIME" | "PART_TIME" | "CONTRACT" | "FREELANCE";
export type WorkMode = "ONSITE" | "REMOTE" | "HYBRID";
export type SocialPlatform = "GITHUB" | "LINKEDIN" | "LEETCODE" | "HACKERRANK" | "X" | "EMAIL" | "WEBSITE" | "OTHER";

export interface Media {
  id: number;
  url: string;
  resourceType: "IMAGE" | "RAW";
  mimeType: string;
  width: number | null;
  height: number | null;
  altText: string | null;
}

export interface Technology {
  id: number;
  name: string;
  slug: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface ProblemDetail {
  type: string;
  title: string;
  status: number;
  detail?: string;
  instance?: string;
  errors?: { field: string; message: string }[];
}

// ===== Profile =====
export interface SocialLink {
  platform: SocialPlatform;
  url: string;
  label: string;
}

export interface PublicProfile {
  fullName: string;
  headline: string;
  shortBio: string | null;
  aboutMarkdown: string | null;
  location: string | null;
  publicEmail: string | null;
  photo: Media | null;
  socialLinks: SocialLink[];
  openToWork: boolean;
  seoTitle: string | null;
  seoDescription: string | null;
  resumeAvailable: boolean;
}

// ===== Projects =====
export interface ProjectSummary {
  id: number;
  title: string;
  slug: string;
  summary: string;
  category: ProjectCategory;
  thumbnail: Media | null;
  technologies: Technology[];
  githubUrl: string | null;
  liveUrl: string | null;
  featured: boolean;
}

export interface ProjectImage {
  id: number;
  caption: string | null;
  media: Media;
}

export interface ProjectGithubStats {
  stars: number;
  forks: number;
  primaryLanguage: string | null;
  languages: Record<string, number>;
  topics: string[];
  pushedAt: string | null;
}

export interface ProjectDetail extends ProjectSummary {
  bodyMarkdown: string | null;
  role: string | null;
  startedOn: string | null;
  completedOn: string | null;
  images: ProjectImage[];
  github: ProjectGithubStats | null;
  seoTitle: string | null;
  seoDescription: string | null;
  publishedAt: string;
  updatedAt: string;
}

// ===== Skills =====
export interface Skill {
  id: number;
  name: string;
  proficiency: Proficiency | null;
  icon: Media | null;
  iconKey: string | null;
}

export interface SkillGroup {
  category: SkillCategory;
  skills: Skill[];
}

// ===== Experience / Achievements / Education =====
export interface Experience {
  id: number;
  company: string;
  roleTitle: string;
  employmentType: EmploymentType;
  location: string | null;
  workMode: WorkMode | null;
  startDate: string;
  endDate: string | null;
  current: boolean;
  descriptionMarkdown: string | null;
  companyUrl: string | null;
  logo: Media | null;
  technologies: Technology[];
}

export interface Achievement {
  id: number;
  title: string;
  type: AchievementType;
  issuer: string;
  issuedOn: string;
  expiresOn: string | null;
  credentialId: string | null;
  credentialUrl: string | null;
  description: string | null;
  certificate: Media | null;
}

export interface Education {
  id: number;
  institution: string;
  degree: string;
  fieldOfStudy: string | null;
  startYear: number;
  endYear: number | null;
  grade: string | null;
  description: string | null;
  location: string | null;
  logo: Media | null;
}

// ===== Resume / Contact =====
export interface PublicResume {
  label: string;
  url: string;
  updatedAt: string;
}

export interface ContactRequest {
  name: string;
  email: string;
  subject: string;
  message: string;
  /** Honeypot: must stay empty */
  website: string;
}

// ===== Blog =====
export interface BlogSummary {
  id: number;
  title: string;
  slug: string;
  excerpt: string;
  cover: Media | null;
  tags: string[];
  readingMinutes: number;
  publishedAt: string;
}

export interface BlogDetail extends BlogSummary {
  bodyMarkdown: string;
  updatedAt: string;
  seoTitle: string | null;
  seoDescription: string | null;
}