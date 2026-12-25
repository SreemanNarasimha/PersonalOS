import { cn } from "@/lib/utils";

export function TechTag({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <span
      className={cn(
        "inline-flex items-center rounded-full border border-border px-2.5 py-0.5 font-mono text-[0.75rem] font-medium text-muted",
        className,
      )}
    >
      {children}
    </span>
  );
}

export function TechTagList({ names, max }: { names: string[]; max?: number }) {
  const shown = max ? names.slice(0, max) : names;
  const rest = names.length - shown.length;
  if (names.length === 0) return null;
  return (
    <ul className="flex flex-wrap gap-1.5" aria-label="Technologies">
      {shown.map((n) => (
        <li key={n}>
          <TechTag>{n}</TechTag>
        </li>
      ))}
      {rest > 0 && (
        <li>
          <TechTag>+{rest}</TechTag>
        </li>
      )}
    </ul>
  );
}
