"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ExternalLink, RefreshCw, Star } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { errorMessage } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { github } from "@/services/admin";
import type { GithubRepository, ReviewState } from "@/types/admin";
import { useToast } from "../toast";
import { AdminPageHeader, Badge, EmptyPanel, ErrorPanel, Select, TableSkeleton, TimeAgo } from "../ui";

/** Review queue for discovered repositories. Nothing is published here: import creates a DRAFT project. */
export function GithubScreen() {
  const qc = useQueryClient();
  const toast = useToast();
  const [state, setState] = useState<ReviewState | "">("NEW");
  const [forks, setForks] = useState(false);

  const repos = useQuery({ queryKey: keys.github(state || null, forks), queryFn: ({ signal }) => github.repos(state || null, forks, signal) });
  const logs = useQuery({ queryKey: keys.syncLogs, queryFn: ({ signal }) => github.logs(signal), refetchInterval: (q) => (q.state.data?.items[0]?.status === "RUNNING" ? 2000 : false) });

  const refresh = () => {
    qc.invalidateQueries({ queryKey: ["github"] });
    qc.invalidateQueries({ queryKey: keys.syncLogs });
    qc.invalidateQueries({ queryKey: keys.dashboard });
  };
  const sync = useMutation({
    mutationFn: github.sync,
    onSuccess: () => {
      toast.success("Sync started");
      refresh();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });
  const setReview = useMutation({
    mutationFn: ({ r, to }: { r: GithubRepository; to: "NEW" | "IGNORED" }) => github.setState(r.id, to),
    onSuccess: refresh,
    onError: (e) => toast.error(errorMessage(e)),
  });
  const importRepo = useMutation({
    mutationFn: ({ r, ai }: { r: GithubRepository; ai: boolean }) => github.import(r.id, ai),
    onSuccess: (p) => {
      toast.success(`Draft project “${p.title}” created. Review it before publishing.`);
      qc.invalidateQueries({ queryKey: ["projects"] });
      refresh();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const aiStatus = useQuery({ queryKey: ["github", "ai"], queryFn: ({ signal }) => github.aiStatus(signal) });
  const last = logs.data?.items[0];
  const running = last?.status === "RUNNING";

  return (
    <>
      <AdminPageHeader
        title="GitHub"
        description="Public repositories found on your account. Nothing is published until you import one and publish the draft."
        actions={
          <Button size="sm" onClick={() => sync.mutate()} disabled={sync.isPending || running}>
            <RefreshCw className={`size-4 ${running ? "animate-spin" : ""}`} aria-hidden /> {running ? "Syncing…" : "Sync now"}
          </Button>
        }
      />

      {last && (
        <p className="mb-4 text-sm text-muted" role="status">
          Last sync: {last.status.toLowerCase().replace("_", " ")} · <TimeAgo iso={last.startedAt} />
          {last.status === "SUCCESS" && ` · ${last.reposSeen} seen, ${last.reposAdded} new`}
          {last.errorMessage && <span className="text-danger"> · {last.errorMessage}</span>}
        </p>
      )}

      <div className="mb-4 flex flex-wrap items-center gap-3">
        <Select aria-label="Review state" value={state} onChange={(e) => setState(e.target.value as ReviewState | "")} className="w-auto">
          <option value="NEW">Needs review</option>
          <option value="IMPORTED">Imported</option>
          <option value="IGNORED">Ignored</option>
          <option value="">All</option>
        </Select>
        <label className="flex items-center gap-2 text-sm">
          <input type="checkbox" checked={forks} onChange={(e) => setForks(e.target.checked)} className="size-4 accent-[var(--accent)]" /> Include forks
        </label>
      </div>

      {repos.isError ? (
        <ErrorPanel error={repos.error} onRetry={() => repos.refetch()} />
      ) : !repos.data ? (
        <TableSkeleton />
      ) : repos.data.items.length === 0 ? (
        <EmptyPanel title="Nothing here">
          {last ? "No repositories in this view." : "Run a sync to find your repositories. Set GITHUB_USERNAME on the backend first."}
        </EmptyPanel>
      ) : (
        <ul className="divide-y divide-border rounded-[14px] border border-border bg-background">
          {repos.data.items.map((r) => (
            <li key={r.id} className="flex flex-wrap items-start gap-3 px-4 py-3">
              <div className="min-w-0 flex-1">
                <p className="flex flex-wrap items-center gap-2 text-sm font-medium">
                  {r.name}
                  <Badge>{r.reviewState === "NEW" ? "Needs review" : r.reviewState.toLowerCase()}</Badge>
                  {r.isFork && <Badge>fork</Badge>}
                  {r.isArchived && <Badge>archived</Badge>}
                  {r.removedAt && <Badge className="text-danger">removed on GitHub</Badge>}
                </p>
                {r.description && <p className="mt-0.5 text-sm text-muted">{r.description}</p>}
                <p className="mt-1 flex flex-wrap items-center gap-x-3 text-xs text-muted">
                  {r.primaryLanguage && <span>{r.primaryLanguage}</span>}
                  <span className="inline-flex items-center gap-1">
                    <Star className="size-3" aria-hidden /> {r.stars}
                  </span>
                  {r.repoPushedAt && <span>pushed <TimeAgo iso={r.repoPushedAt} /></span>}
                  <a href={r.htmlUrl} target="_blank" rel="noreferrer" className="inline-flex items-center gap-1 underline">
                    GitHub <ExternalLink className="size-3" aria-hidden /> <span className="sr-only">(opens in a new tab)</span>
                  </a>
                </p>
              </div>
              <div className="flex gap-2">
                {r.reviewState === "NEW" && (
                  <>
                    <Button size="sm" disabled={importRepo.isPending} onClick={() => importRepo.mutate({ r, ai: false })}>
                      Import as draft
                    </Button>
                    {aiStatus.data?.configured && (
                      <Button size="sm" variant="outline" disabled={importRepo.isPending} onClick={() => importRepo.mutate({ r, ai: true })}>
                        Import with AI draft
                      </Button>
                    )}
                    <Button size="sm" variant="outline" onClick={() => setReview.mutate({ r, to: "IGNORED" })}>
                      Ignore
                    </Button>
                  </>
                )}
                {r.reviewState === "IGNORED" && (
                  <Button size="sm" variant="outline" onClick={() => setReview.mutate({ r, to: "NEW" })}>
                    Back to review
                  </Button>
                )}
                {r.reviewState === "IMPORTED" && (
                  <Link href="/admin/projects" className="text-sm underline">
                    View projects
                  </Link>
                )}
              </div>
            </li>
          ))}
        </ul>
      )}
    </>
  );
}