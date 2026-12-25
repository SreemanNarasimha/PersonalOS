import Image from "next/image";
import { projectCategoryLabel } from "@/lib/labels";
import { cn } from "@/lib/utils";
import type { Media, ProjectCategory } from "@/types/api";

/**
 * Project thumbnail. When no image has been uploaded yet, renders a typographic
 * cover (title initials on a dark panel) so cards never look broken.
 */
export function ProjectCover({
  title,
  category,
  thumbnail,
  priority = false,
  className,
  sizes = "(min-width: 1024px) 400px, (min-width: 640px) 50vw, 100vw",
}: {
  title: string;
  category: ProjectCategory;
  thumbnail: Media | null;
  priority?: boolean;
  className?: string;
  sizes?: string;
}) {
  if (thumbnail) {
    return (
      <div className={cn("relative aspect-[16/10] overflow-hidden border border-[#c9bf9f] bg-surface", className)}>
        <Image
          src={thumbnail.url}
          alt={thumbnail.altText ?? ""}
          fill
          sizes={sizes}
          priority={priority}
          className="object-cover transition-transform duration-500 ease-out-soft group-hover:scale-[1.03]"
        />
      </div>
    );
  }

  const initials = title
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]!.toUpperCase())
    .join("");
  const plates = ["#d9c9a3", "#c9d6c0", "#c3d2dd", "#e2c3bd"];
  const plate = plates[[...title].reduce((a, ch) => a + ch.charCodeAt(0), 0) % plates.length];

  return (
    <div
      aria-hidden
      style={{ backgroundColor: plate }}
      className={cn("relative flex aspect-[16/10] items-end overflow-hidden border border-[#c9bf9f] p-3", className)}
    >
      {/* pencil hatching */}
      <div className="absolute inset-0 [background:repeating-linear-gradient(45deg,transparent_0_14px,rgb(29_58_122/0.12)_14px_15px)]" />
      <span className="absolute right-4 top-2 font-display text-6xl font-bold leading-none text-foreground/80 transition-transform duration-500 group-hover:-rotate-3">
        {initials}
      </span>
      <span className="relative font-mono text-[0.65rem] uppercase tracking-[0.08em] text-[#4a4a48]">
        {projectCategoryLabel[category]}
      </span>
    </div>
  );
}