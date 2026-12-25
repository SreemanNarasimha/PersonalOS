"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowDown, ArrowUp, ExternalLink, Pencil, Plus, Search, Star, Trash2 } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { ButtonLink } from "@/components/ui/button";
import { errorMessage } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { moveItem, transitionDone, transitionsFor } from "@/lib/admin/lifecycle";
import { projectCategoryLabel } from "@/lib/labels";
import { cn } from "@/lib/utils";
import { projects, type ProjectSearch, type Transition } from "@/services/admin";
import type { ContentStatus } from "@/types/api";
import type { AdminProjectSummary } from "@/types/admin";
import { ConfirmDialog } from "../dialog";
import { Pagination } from "../pagination";
import { type MenuItem, RowMenu } from "../row-menu";
import { useToast } from "../toast";
import { AdminPageHeader, DataTable, EmptyPanel, ErrorPanel, IconButton, Input, Select, StatusBadge, TableSkeleton, TimeAgo } from "../ui";

const SORTS = [
  { value: "updatedAt,desc", label: "Recently updated" },
  { value: "displayOrder,asc", label: "Display order" },
  { value: "title,asc", label: "Title" },
];

export function ProjectsListScreen() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const toast = useToast();
  const [q, setQ] = useState("");
  const [debouncedQ, setDebouncedQ] = useState("");
  const [status, setStatus] = useState<ContentStatus | "">("");
  const [sort, setSort] = useState(SORTS[0].value);
  const [page, setPage] = useState(0);
  const [toDelete, setToDelete] = useState<AdminProjectSummary | null>(null);

  useEffect(() => {
    const t = window.setTimeout(() => {
      setDebouncedQ(q.trim());
      setPage(0);
    }, 300);
    return () => window.clearTimeout(t);
  }, [q]);

  const search: ProjectSearch = { status: status || null, q: debouncedQ, page, size: 50, sort };
  const list = useQuery({
    queryKey: keys.projects(search),
    queryFn: ({ signal }) => projects.search(search, signal),
    placeholderData: keepPreviousData,
  });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: keys.projects() });
    queryClient.invalidateQueries({ queryKey: keys.dashboard });
  };

  const transition = useMutation({
    mutationFn: ({ p, action }: { p: AdminProjectSummary; action: Transition }) => projects.transition(p.id, action),
    onSuccess: (updated, { action }) => {
      toast.success(`“${updated.title}” ${transitionDone[action]}`);
      queryClient.setQueryData(keys.project(updated.id), updated);
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const featured = useMutation({
    mutationFn: (p: AdminProjectSummary) => projects.featured(p.id, !p.featured),
    onSuccess: (updated) => {
      toast.success(updated.featured ? `“${updated.title}” is featured` : `“${updated.title}” is no longer featured`);
      queryClient.setQueryData(keys.project(updated.id), updated);
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const remove = useMutation({
    mutationFn: (p: AdminProjectSummary) => projects.remove(p.id),
    onSuccess: (_, p) => {
      toast.success(`“${p.title}” deleted`);
      setToDelete(null);
      queryClient.removeQueries({ queryKey: keys.project(p.id) });
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const reorder = useMutation({
    mutationFn: (ids: number[]) => projects.reorder(ids),
    onMutate: (ids) => {
      const key = keys.projects(search);
      const previous = queryClient.getQueryData(key);
      queryClient.setQueryData(key, (old: typeof list.data) =>
        old ? { ...old, items: ids.map((id) => old.items.find((p) => p.id === id)!) } : old,
      );
      return { previous, key };
    },
    onError: (e, _ids, ctx) => {
      if (ctx) queryClient.setQueryData(ctx.key, ctx.previous);
      toast.error(errorMessage(e));
    },
    onSettled: invalidate,
  });

  const data = list.data;
  // Reordering needs the complete list in display order
  const canReorder = sort === "displayOrder,asc" && !status && !debouncedQ && !!data && data.totalPages <= 1;
  const filtered = !!status || !!debouncedQ;

  const move = (index: number, delta: -1 | 1) => {
    if (!data) return;
    reorder.mutate(moveItem(data.items, index, delta).map((p) => p.id));
  };

  const menuFor = (p: AdminProjectSummary): MenuItem[] => [
    { label: "Edit", icon: Pencil, onSelect: () => router.push(`/admin/projects/${p.id}`) },
    ...transitionsFor(p.status).map((t) => ({ label: t.label, onSelect: () => transition.mutate({ p, action: t.action }) })),
    ...(p.status === "PUBLISHED"
      ? [{ label: "View on site", icon: ExternalLink, onSelect: () => window.open(`/projects/${p.slug}`, "_blank", "noopener") }]
      : []),
    { label: "Delete", icon: Trash2, danger: true, onSelect: () => setToDelete(p) },
  ];

  return (
    <>
      <AdminPageHeader
        title="Projects"
        description="Featured projects come first on the site, then the display order."
        actions={
          <ButtonLink href="/admin/projects/new" size="sm">
            <Plus className="size-4" aria-hidden /> New project
          </ButtonLink>
        }
      />

      <div className="mb-4 flex flex-wrap items-center gap-3">
        <div className="relative w-full sm:w-72">
          <Search className="pointer-events-none absolute top-1/2 left-3 size-4 -translate-y-1/2 text-muted" aria-hidden />
          <Input
            type="search"
            aria-label="Search projects by title"
            placeholder="Search by title…"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            className="pl-9"
          />
        </div>
        <Select
          aria-label="Filter by status"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as ContentStatus | "");
            setPage(0);
          }}
          className="w-auto"
        >
          <option value="">All statuses</option>
          <option value="PUBLISHED">Published</option>
          <option value="DRAFT">Draft</option>
          <option value="ARCHIVED">Archived</option>
        </Select>
        <Select aria-label="Sort by" value={sort} onChange={(e) => setSort(e.target.value)} className="w-auto">
          {SORTS.map((s) => (
            <option key={s.value} value={s.value}>
              {s.label}
            </option>
          ))}
        </Select>
        {sort === "displayOrder,asc" && !canReorder && data && (
          <p className="text-xs text-muted">Clear the search and status filter to reorder.</p>
        )}
      </div>

      {list.isError ? (
        <ErrorPanel error={list.error} onRetry={() => list.refetch()} />
      ) : !data ? (
        <TableSkeleton />
      ) : data.items.length === 0 ? (
        filtered ? (
          <EmptyPanel title="No matching projects">Try a different search or status.</EmptyPanel>
        ) : (
          <EmptyPanel
            title="No projects yet"
            action={
              <ButtonLink href="/admin/projects/new" size="sm">
                <Plus className="size-4" aria-hidden /> Add your first project
              </ButtonLink>
            }
          >
            New projects start as drafts and appear on the site once published.
          </EmptyPanel>
        )
      ) : (
        <>
          <div className={cn("transition-opacity", list.isFetching && "opacity-70")}>
            <DataTable caption="Projects">
              <thead>
                <tr>
                  {canReorder && <th className="w-20">Order</th>}
                  <th>Title</th>
                  <th>Category</th>
                  <th>Status</th>
                  <th className="w-20 text-center">Featured</th>
                  <th>Updated</th>
                  <th className="w-12">
                    <span className="sr-only">Actions</span>
                  </th>
                </tr>
              </thead>
              <tbody>
                {data.items.map((p, i) => (
                  <tr key={p.id} className="hover:bg-surface/60">
                    {canReorder && (
                      <td>
                        <div className="flex">
                          <IconButton label={`Move ${p.title} up`} disabled={i === 0 || reorder.isPending} onClick={() => move(i, -1)}>
                            <ArrowUp className="size-4" aria-hidden />
                          </IconButton>
                          <IconButton
                            label={`Move ${p.title} down`}
                            disabled={i === data.items.length - 1 || reorder.isPending}
                            onClick={() => move(i, 1)}
                          >
                            <ArrowDown className="size-4" aria-hidden />
                          </IconButton>
                        </div>
                      </td>
                    )}
                    <td>
                      <Link href={`/admin/projects/${p.id}`} className="font-medium hover:text-accent-strong hover:underline">
                        {p.title}
                      </Link>
                      <p className="font-mono text-xs text-muted">/{p.slug}</p>
                    </td>
                    <td className="text-muted">{projectCategoryLabel[p.category]}</td>
                    <td>
                      <StatusBadge status={p.status} />
                    </td>
                    <td className="text-center">
                      <IconButton
                        label={p.featured ? `Unfeature ${p.title}` : `Feature ${p.title}`}
                        aria-pressed={p.featured}
                        disabled={featured.isPending}
                        onClick={() => featured.mutate(p)}
                      >
                        <Star className={cn("size-4", p.featured && "fill-accent text-accent")} aria-hidden />
                      </IconButton>
                    </td>
                    <td className="text-muted whitespace-nowrap">
                      <TimeAgo iso={p.updatedAt} />
                    </td>
                    <td>
                      <RowMenu label={`Actions for ${p.title}`} items={menuFor(p)} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </DataTable>
          </div>
          <Pagination page={data.page} totalPages={data.totalPages} totalItems={data.totalItems} onPage={setPage} label={["project", "projects"]} />
        </>
      )}

      <ConfirmDialog
        open={!!toDelete}
        title="Delete project?"
        description={toDelete ? `Delete project “${toDelete.title}”? This cannot be undone.` : ""}
        confirmLabel="Delete project"
        danger
        pending={remove.isPending}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
        onClose={() => setToDelete(null)}
      />
    </>
  );
}
