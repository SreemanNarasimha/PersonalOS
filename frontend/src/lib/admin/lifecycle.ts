import type { ContentStatus } from "@/types/api";
import type { Transition } from "@/services/admin";

/** Status changes offered for each status (PROJECT_REQUIREMENTS.md §4). */
export function transitionsFor(status: ContentStatus): { action: Transition; label: string }[] {
  switch (status) {
    case "DRAFT":
      return [
        { action: "publish", label: "Publish" },
        { action: "archive", label: "Archive" },
      ];
    case "PUBLISHED":
      return [
        { action: "unpublish", label: "Move to drafts" },
        { action: "archive", label: "Archive" },
      ];
    case "ARCHIVED":
      return [
        { action: "unpublish", label: "Restore to drafts" },
        { action: "publish", label: "Publish" },
      ];
  }
}

export const transitionDone: Record<Transition, string> = {
  publish: "published",
  unpublish: "moved to drafts",
  archive: "archived",
};

export const SLUG_PATTERN = /^[a-z0-9]+(-[a-z0-9]+)*$/;

/** Same rules as the backend's Slugs.slugify: "Lumora — E-Commerce!" → "lumora-e-commerce". */
export function slugify(text: string, maxLength = 220): string {
  let slug = text
    .normalize("NFKD")
    .replace(/\p{M}/gu, "")
    .toLowerCase()
    .replaceAll("+", " plus ")
    .replaceAll("#", " sharp ")
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
  if (slug.length > maxLength) slug = slug.slice(0, maxLength).replace(/-+$/, "");
  return slug;
}

/** Returns a copy of `ids` with the item at `index` moved by `delta` (−1 up, +1 down). */
export function moveItem<T>(items: T[], index: number, delta: -1 | 1): T[] {
  const target = index + delta;
  if (target < 0 || target >= items.length) return items;
  const next = items.slice();
  [next[index], next[target]] = [next[target], next[index]];
  return next;
}
