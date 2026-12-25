import { cn } from "@/lib/utils";
import { ScribbleArrow, ScribbleUnderline } from "./scribble";

export function Container({ className, children }: { className?: string; children: React.ReactNode }) {
  return <div className={cn("mx-auto w-full max-w-[1200px] px-5 sm:px-8", className)}>{children}</div>;
}

export function Section({
  id,
  className,
  children,
}: {
  id?: string;
  className?: string;
  children: React.ReactNode;
}) {
  return (
    <section id={id} className={cn("py-16 md:py-24", className)}>
      <Container>{children}</Container>
    </section>
  );
}

/** Page-level heading block used at the top of each public page. */
export function PageHeader({ eyebrow, title, intro }: { eyebrow?: string; title: string; intro?: string }) {
  return (
    <div className="max-w-3xl">
      {eyebrow && (
        <p className="mb-3 font-mono text-xs font-bold uppercase tracking-[0.18em] text-muted">{eyebrow} ·</p>
      )}
      <h1>{title}</h1>
      <ScribbleUnderline />
      {intro && <p className="mt-6 max-w-[56ch] text-xl italic">{intro}</p>}
    </div>
  );
}

export function SectionHeading({
  eyebrow,
  title,
  action,
}: {
  eyebrow?: string;
  title: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="mb-10 flex flex-wrap items-end justify-between gap-4 md:mb-12">
      <div>
        {eyebrow && <p className="mb-1 font-mono text-xs font-bold uppercase tracking-[0.18em] text-muted">{eyebrow} ·</p>}
        <div className="flex items-baseline gap-4">
          <h2>{title}</h2>
          <ScribbleArrow />
        </div>
      </div>
      {action}
    </div>
  );
}
export function EmptyState({ title, children }: { title: string; children?: React.ReactNode }) {
  return (
    <div className="border-2 border-dashed border-border px-6 py-14 text-center">
      <p className="font-display text-3xl font-bold text-foreground">{title}</p>
      {children && <div className="mt-2 text-muted">{children}</div>}
    </div>
  );
}
