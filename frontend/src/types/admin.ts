/**
 * Admin API types (API_CONTRACT.md §3 and §5), checked against the backend records.
 * Change the contract first, then this file, in the same commit.
 */
import type {
  Achievement,
  AchievementType,
  ContentStatus,
  Education,
  EmploymentType,
  Experience,
  Media,
  Proficiency,
  ProjectCategory,
  ProjectDetail,
  PublicProfile,
  SkillCategory,
  SocialLink,
  WorkMode,
} from "./api";

// ===== Auth =====
export interface AdminMe {
  id: number;
  email: string;
  displayName: string;
  role: string;
  lastLoginAt: string | null;
}

export interface ChangePasswordRequest {
  currentPassword: string;
  newPassword: string;
}

// ===== Dashboard =====
export interface Activity {
  id: number;
  action: string;
  entityType: string;
  entityId: number | null;
  summary: string;
  createdAt: string;
}

export interface DashboardSummary {
  projects: { total: number; published: number; draft: number; archived: number };
  achievements: number;
  skills: number;
  unreadMessages: number;
  reposAwaitingReview: number;
  lastSync: { status: string; finishedAt: string | null; reposAdded: number } | null;
  recentActivity: Activity[];
}

// ===== Shared lifecycle fields =====
export interface Lifecycle {
  status: ContentStatus;
  publishedAt: string | null;
  displayOrder: number;
  createdAt: string;
  updatedAt: string;
}

// ===== Projects =====
export interface AdminProjectSummary {
  id: number;
  title: string;
  slug: string;
  category: ProjectCategory;
  status: ContentStatus;
  featured: boolean;
  thumbnail: Media | null;
  updatedAt: string;
}

export interface AdminProject extends Omit<ProjectDetail, "publishedAt"> {
  publishedAt: string | null;
  status: ContentStatus;
  displayOrder: number;
  githubRepositoryId: number | null;
  createdAt: string;
}

export interface ProjectRequest {
  title: string;
  slug: string | null;
  summary: string;
  bodyMarkdown: string | null;
  category: ProjectCategory;
  role: string | null;
  githubUrl: string | null;
  liveUrl: string | null;
  thumbnailMediaId: number | null;
  technologies: string[];
  startedOn: string | null;
  completedOn: string | null;
  seoTitle: string | null;
  seoDescription: string | null;
  confirmSlugChange: boolean;
}

// ===== Skills =====
export interface AdminSkill {
  id: number;
  name: string;
  category: SkillCategory;
  proficiency: Proficiency | null;
  icon: Media | null;
  iconKey: string | null;
  visible: boolean;
  displayOrder: number;
  createdAt: string;
  updatedAt: string;
}

export interface SkillRequest {
  name: string;
  category: SkillCategory;
  proficiency: Proficiency | null;
  iconMediaId: number | null;
  iconKey: string | null;
  visible: boolean;
}

// ===== Experience / Education / Achievements =====
export type AdminExperience = Experience & Lifecycle;
export type AdminEducation = Education & Lifecycle;
export type AdminAchievement = Achievement & Lifecycle;

export interface ExperienceRequest {
  company: string;
  roleTitle: string;
  employmentType: EmploymentType;
  location: string | null;
  workMode: WorkMode | null;
  startDate: string;
  endDate: string | null;
  descriptionMarkdown: string | null;
  companyUrl: string | null;
  logoMediaId: number | null;
  technologies: string[];
}

export interface EducationRequest {
  institution: string;
  degree: string;
  fieldOfStudy: string | null;
  startYear: number;
  endYear: number | null;
  grade: string | null;
  description: string | null;
  location: string | null;
  logoMediaId: number | null;
}

export interface AchievementRequest {
  title: string;
  type: AchievementType;
  issuer: string;
  issuedOn: string;
  expiresOn: string | null;
  credentialId: string | null;
  credentialUrl: string | null;
  description: string | null;
  certificateMediaId: number | null;
}

// ===== Profile =====
export interface AdminProfile extends PublicProfile {
  updatedAt: string;
}

export interface ProfileRequest {
  fullName: string;
  headline: string;
  shortBio: string | null;
  aboutMarkdown: string | null;
  location: string | null;
  publicEmail: string | null;
  photoMediaId: number | null;
  socialLinks: SocialLink[];
  openToWork: boolean;
  seoTitle: string | null;
  seoDescription: string | null;
}

// ===== Messages =====
export type MessageState = "UNREAD" | "READ" | "ARCHIVED";

export interface ContactMessage {
  id: number;
  name: string;
  email: string;
  subject: string | null;
  message: string;
  state: MessageState;
  notified: boolean;
  createdAt: string;
}

// ===== Media, resumes, GitHub (Phases 6 and 8) =====
export interface AdminResume {
  id: number;
  label: string;
  active: boolean;
  file: import("./api").Media;
  createdAt: string;
}

export type ReviewState = "NEW" | "IMPORTED" | "IGNORED";

export interface GithubRepository {
  id: number;
  githubId: number;
  name: string;
  fullName: string;
  description: string | null;
  htmlUrl: string;
  homepageUrl: string | null;
  primaryLanguage: string | null;
  topics: string[];
  stars: number;
  forks: number;
  isFork: boolean;
  isArchived: boolean;
  repoPushedAt: string | null;
  reviewState: ReviewState;
  firstSeenAt: string;
  lastSyncedAt: string;
  removedAt: string | null;
}

export interface SyncLog {
  id: number;
  triggerType: "SCHEDULED" | "MANUAL" | "WEBHOOK";
  status: "RUNNING" | "SUCCESS" | "NOT_MODIFIED" | "FAILED";
  startedAt: string;
  finishedAt: string | null;
  reposSeen: number;
  reposAdded: number;
  reposUpdated: number;
  reposRemoved: number;
  apiCalls: number;
  rateLimitRemaining: number | null;
  errorMessage: string | null;
}
// ===== Blog =====
export type AdminBlogPost = import("./api").BlogDetail & Lifecycle;

export interface BlogPostRequest {
  title: string;
  slug: string | null;
  excerpt: string;
  bodyMarkdown: string;
  coverMediaId: number | null;
  tags: string[];
  seoTitle: string | null;
  seoDescription: string | null;
}