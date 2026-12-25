import type {
  AchievementType,
  EmploymentType,
  Proficiency,
  ProjectCategory,
  SkillCategory,
  WorkMode,
} from "@/types/api";

export const projectCategoryLabel: Record<ProjectCategory, string> = {
  FULL_STACK: "Full stack",
  BACKEND: "Backend",
  FRONTEND: "Frontend",
  MOBILE: "Mobile",
  AUTOMATION_TESTING: "Automation testing",
  DATA: "Data",
  OTHER: "Other",
};

export const skillCategoryLabel: Record<SkillCategory, string> = {
  LANGUAGE: "Languages",
  FRONTEND: "Frontend",
  BACKEND: "Backend",
  DATABASE: "Databases",
  DEVOPS_CLOUD: "DevOps & cloud",
  TESTING: "Testing",
  TOOLS: "Tools",
  CORE_CS: "Core CS",
  OTHER: "Other",
};

export const proficiencyLabel: Record<Proficiency, string> = {
  FAMILIAR: "Familiar",
  PROFICIENT: "Proficient",
  ADVANCED: "Advanced",
};

export const achievementTypeLabel: Record<AchievementType, string> = {
  CERTIFICATION: "Certification",
  AWARD: "Award",
  HACKATHON: "Hackathon",
  COMPETITION: "Competition",
  ACADEMIC: "Academic",
  OTHER: "Other",
};

export const employmentTypeLabel: Record<EmploymentType, string> = {
  INTERNSHIP: "Internship",
  FULL_TIME: "Full-time",
  PART_TIME: "Part-time",
  CONTRACT: "Contract",
  FREELANCE: "Freelance",
};

export const workModeLabel: Record<WorkMode, string> = {
  ONSITE: "On-site",
  REMOTE: "Remote",
  HYBRID: "Hybrid",
};
