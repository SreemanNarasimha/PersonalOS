import { clsx, type ClassValue } from "clsx";
import { twMerge } from "tailwind-merge";

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs));
}

const monthYear = new Intl.DateTimeFormat("en-IN", { month: "short", year: "numeric", timeZone: "UTC" });
const fullDate = new Intl.DateTimeFormat("en-IN", { day: "numeric", month: "short", year: "numeric", timeZone: "UTC" });

/** "2026-01-15" → "Jan 2026" */
export function formatMonthYear(isoDate: string): string {
  return monthYear.format(new Date(`${isoDate.slice(0, 10)}T00:00:00Z`));
}

/** "2026-01-15" → "15 Jan 2026" */
export function formatDate(isoDate: string): string {
  return fullDate.format(new Date(`${isoDate.slice(0, 10)}T00:00:00Z`));
}

/** "Jan 2026 — Present" */
export function formatRange(start: string, end: string | null): string {
  return `${formatMonthYear(start)} — ${end ? formatMonthYear(end) : "Present"}`;
}
