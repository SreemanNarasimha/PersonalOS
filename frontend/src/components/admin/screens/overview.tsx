"use client";

import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Plus } from "lucide-react";
import Link from "next/link";
import { ButtonLink } from "@/components/ui/button";
import { keys } from "@/lib/admin/keys";
import { auth, dashboard } from "@/services/admin";
import { ActivityList } from "../activity-list";
import { AdminPageHeader, Card, ErrorPanel, Skeleton } from "../ui";

export function OverviewScreen() {
  const me = useQuery({ queryKey: keys.me, queryFn: ({ signal }) => auth.me(signal) });
  const summary = useQuery({ queryKey: keys.dashboard, queryFn: ({ signal }) => dashboard.summary(signal) });
  const s = summary.data;

  return (
    <>
      <AdminPageHeader
        title={me.data ? `Hello, ${me.data.displayName.split(" ")[0]}` : "Overview"}
        description="What is on the site, and what changed recently."
        actions={
          <ButtonLink href="/admin/projects/new" size="sm">
            <Plus className="size-4" aria-hidden /> New project
          </ButtonLink>
        }
      />

      {summary.isError ? (
        <ErrorPanel error={summary.error} onRetry={() => summary.refetch()} />
      ) : (
        <>
          <ul className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
            <Stat
              label="Projects"
              href="/admin/projects"
              value={s?.projects.total}
              detail={s && `${s.projects.published} published · ${s.projects.draft} draft · ${s.projects.archived} archived`}
            />
            <Stat label="Achievements" href="/admin/achievements" value={s?.achievements} detail="All statuses" />
            <Stat label="Skills" href="/admin/skills" value={s?.skills} detail="Visible and hidden" />
            <Stat
              label="Unread messages"
              href="/admin/messages"
              value={s?.unreadMessages}
              detail="From the contact form"
              highlight={(s?.unreadMessages ?? 0) > 0}
            />
          </ul>

          <div className="mt-8 grid gap-6 lg:grid-cols-[minmax(0,1fr)_300px]">
            <Card
              title="Recent activity"
              actions={
                <Link href="/admin/activity" className="text-sm text-muted hover:text-foreground">
                  View all
                </Link>
              }
            >
              {s ? (
                <ActivityList items={s.recentActivity} />
              ) : (
                <div className="space-y-3" aria-busy="true">
                  {Array.from({ length: 4 }, (_, i) => (
                    <Skeleton key={i} className="h-10" />
                  ))}
                </div>
              )}
            </Card>

            <Card title="Quick actions">
              <ul className="-my-1 text-sm">
                {[
                  { href: "/admin/projects/new", label: "Add a project" },
                  { href: "/admin/settings", label: "Edit profile and social links" },
                  { href: "/admin/experience", label: "Update experience" },
                  { href: "/admin/messages", label: "Read messages" },
                ].map((a) => (
                  <li key={a.href}>
                    <Link href={a.href} className="group flex items-center justify-between rounded-md py-2 hover:text-accent-strong">
                      {a.label}
                      <ArrowRight className="size-4 text-muted transition-transform group-hover:translate-x-0.5" aria-hidden />
                    </Link>
                  </li>
                ))}
              </ul>
              <p className="mt-4 border-t border-border pt-4 text-xs text-muted">
                Review new GitHub repositories under GitHub; manage the downloadable resume under Resume.
              </p>
            </Card>
          </div>
        </>
      )}
    </>
  );
}

function Stat({
  label,
  value,
  detail,
  href,
  highlight,
}: {
  label: string;
  value: number | undefined;
  detail?: string | false;
  href: string;
  highlight?: boolean;
}) {
  return (
    <li>
      <Link
        href={href}
        className="block rounded-[14px] border border-border bg-background p-5 transition-colors hover:border-accent"
      >
        <p className="text-sm text-muted">{label}</p>
        {value === undefined ? (
          <Skeleton className="mt-2 h-9 w-16" />
        ) : (
          <p className={`mt-1 font-display text-3xl font-semibold tabular-nums ${highlight ? "text-accent-strong" : ""}`}>
            {value}
          </p>
        )}
        {detail && <p className="mt-1 text-xs text-muted">{detail}</p>}
      </Link>
    </li>
  );
}
