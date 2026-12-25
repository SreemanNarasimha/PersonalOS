import type { Activity } from "@/types/admin";
import { TimeAgo } from "./ui";

const actionTone: Record<string, string> = {
  CREATED: "bg-foreground",
  UPDATED: "bg-muted",
  PUBLISHED: "bg-success",
  UNPUBLISHED: "bg-warning",
  ARCHIVED: "bg-muted",
  DELETED: "bg-danger",
};

export function ActivityList({ items }: { items: Activity[] }) {
  if (items.length === 0) return <p className="text-sm text-muted">No changes recorded yet.</p>;
  return (
    <ol className="divide-y divide-border">
      {items.map((a) => (
        <li key={a.id} className="flex items-start gap-3 py-2.5 first:pt-0 last:pb-0">
          <span aria-hidden className={`mt-2 size-1.5 shrink-0 rounded-full ${actionTone[a.action] ?? "bg-accent"}`} />
          <div className="min-w-0 flex-1">
            <p className="text-sm first-letter:uppercase">{a.summary}</p>
            <p className="text-xs text-muted">
              {humanize(a.entityType)} · {humanize(a.action)} · <TimeAgo iso={a.createdAt} />
            </p>
          </div>
        </li>
      ))}
    </ol>
  );
}

function humanize(value: string) {
  const s = value.replace(/_/g, " ").toLowerCase();
  return s.charAt(0).toUpperCase() + s.slice(1);
}
