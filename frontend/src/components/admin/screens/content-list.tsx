"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowDown, ArrowUp, Pencil, Plus, Trash2 } from "lucide-react";
import { useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { confirmDiscard, errorMessage } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { moveItem, transitionDone, transitionsFor } from "@/lib/admin/lifecycle";
import { cn } from "@/lib/utils";
import { type ContentResource, contentApi, type ResourceItem, type Transition } from "@/services/admin";
import type { ContentStatus } from "@/types/api";
import { ConfirmDialog, Modal } from "../dialog";
import { type MenuItem, RowMenu } from "../row-menu";
import { useToast } from "../toast";
import { AdminPageHeader, DataTable, EmptyPanel, ErrorPanel, IconButton, Select, StatusBadge, TableSkeleton, TimeAgo } from "../ui";

export interface ContentFormProps<R extends ContentResource> {
  item: ResourceItem<R> | null;
  onSaved: () => void;
  onCancel: () => void;
  /** Lets the sheet ask before closing over unsaved edits. */
  onDirtyChange: (dirty: boolean) => void;
}

export interface ContentConfig<R extends ContentResource> {
  resource: R;
  singular: string;
  plural: string;
  description: string;
  emptyHint: string;
  /** Only where display order changes the public page */
  reorderable: boolean;
  label: (item: ResourceItem<R>) => string;
  meta: (item: ResourceItem<R>) => React.ReactNode;
  Form: React.ComponentType<ContentFormProps<R>>;
}

/** List + side-sheet editor for experience, education and achievements (API_CONTRACT.md §5.4). */
export function ContentListScreen<R extends ContentResource>({ config }: { config: ContentConfig<R> }) {
  const { resource, singular, plural, Form } = config;
  const api = contentApi(resource);
  const queryClient = useQueryClient();
  const toast = useToast();
  const [status, setStatus] = useState<ContentStatus | "">("");
  const [editing, setEditing] = useState<ResourceItem<R> | "new" | null>(null);
  const [toDelete, setToDelete] = useState<ResourceItem<R> | null>(null);
  const dirtyRef = useRef(false);
  const openEditor = (value: ResourceItem<R> | "new") => {
    dirtyRef.current = false;
    setEditing(value);
  };
  const closeEditor = () => {
    if (confirmDiscard(dirtyRef.current)) setEditing(null);
  };

  const listKey = keys.content(resource, status || null);
  const list = useQuery({ queryKey: listKey, queryFn: ({ signal }) => api.list(status || null, signal) });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: keys.content(resource) });
    queryClient.invalidateQueries({ queryKey: keys.dashboard });
  };

  const transition = useMutation({
    mutationFn: ({ item, action }: { item: ResourceItem<R>; action: Transition }) => api.transition(item.id, action),
    onSuccess: (saved, { action }) => {
      toast.success(`“${config.label(saved)}” ${transitionDone[action]}`);
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const remove = useMutation({
    mutationFn: (item: ResourceItem<R>) => api.remove(item.id),
    onSuccess: (_, item) => {
      toast.success(`“${config.label(item)}” deleted`);
      setToDelete(null);
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const reorder = useMutation({
    mutationFn: (ids: number[]) => api.reorder(ids),
    onMutate: (ids) => {
      const previous = queryClient.getQueryData<ResourceItem<R>[]>(listKey);
      if (previous) queryClient.setQueryData(listKey, ids.map((id) => previous.find((p) => p.id === id)!));
      return { previous };
    },
    onError: (e, _ids, ctx) => {
      if (ctx?.previous) queryClient.setQueryData(listKey, ctx.previous);
      toast.error(errorMessage(e));
    },
    onSettled: invalidate,
  });

  const items = list.data ?? [];
  const canReorder = config.reorderable && !status && items.length > 1;

  const menuFor = (item: ResourceItem<R>): MenuItem[] => [
    { label: "Edit", icon: Pencil, onSelect: () => openEditor(item) },
    ...transitionsFor(item.status).map((t) => ({ label: t.label, onSelect: () => transition.mutate({ item, action: t.action }) })),
    { label: "Delete", icon: Trash2, danger: true, onSelect: () => setToDelete(item) },
  ];

  const newButton = (text: string) => (
    <Button size="sm" onClick={() => openEditor("new")}>
      <Plus className="size-4" aria-hidden /> {text}
    </Button>
  );

  return (
    <>
      <AdminPageHeader title={plural} description={config.description} actions={newButton(`New ${singular.toLowerCase()}`)} />

      <div className="mb-4">
        <Select aria-label="Filter by status" value={status} onChange={(e) => setStatus(e.target.value as ContentStatus | "")} className="w-auto">
          <option value="">All statuses</option>
          <option value="PUBLISHED">Published</option>
          <option value="DRAFT">Draft</option>
          <option value="ARCHIVED">Archived</option>
        </Select>
      </div>

      {list.isError ? (
        <ErrorPanel error={list.error} onRetry={() => list.refetch()} />
      ) : !list.data ? (
        <TableSkeleton />
      ) : items.length === 0 ? (
        status ? (
          <EmptyPanel title={`No ${plural.toLowerCase()} with this status`} />
        ) : (
          <EmptyPanel title={`No ${plural.toLowerCase()} yet`} action={newButton(`Add ${singular.toLowerCase()}`)}>
            {config.emptyHint}
          </EmptyPanel>
        )
      ) : (
        <div className={cn("transition-opacity", list.isFetching && "opacity-70")}>
          <DataTable caption={plural}>
            <thead>
              <tr>
                {canReorder && <th className="w-20">Order</th>}
                <th>{singular}</th>
                <th>Status</th>
                <th>Updated</th>
                <th className="w-12">
                  <span className="sr-only">Actions</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {items.map((item, i) => (
                <tr key={item.id} className="hover:bg-surface/60">
                  {canReorder && (
                    <td>
                      <div className="flex">
                        <IconButton
                          label={`Move ${config.label(item)} up`}
                          disabled={i === 0 || reorder.isPending}
                          onClick={() => reorder.mutate(moveItem(items, i, -1).map((x) => x.id))}
                        >
                          <ArrowUp className="size-4" aria-hidden />
                        </IconButton>
                        <IconButton
                          label={`Move ${config.label(item)} down`}
                          disabled={i === items.length - 1 || reorder.isPending}
                          onClick={() => reorder.mutate(moveItem(items, i, 1).map((x) => x.id))}
                        >
                          <ArrowDown className="size-4" aria-hidden />
                        </IconButton>
                      </div>
                    </td>
                  )}
                  <td>
                    <button type="button" onClick={() => openEditor(item)} className="text-left font-medium hover:text-accent-strong hover:underline">
                      {config.label(item)}
                    </button>
                    <div className="text-xs text-muted">{config.meta(item)}</div>
                  </td>
                  <td>
                    <StatusBadge status={item.status} />
                  </td>
                  <td className="whitespace-nowrap text-muted">
                    <TimeAgo iso={item.updatedAt} />
                  </td>
                  <td>
                    <RowMenu label={`Actions for ${config.label(item)}`} items={menuFor(item)} />
                  </td>
                </tr>
              ))}
            </tbody>
          </DataTable>
        </div>
      )}

      <Modal
        open={editing !== null}
        onClose={closeEditor}
        title={editing === "new" ? `New ${singular.toLowerCase()}` : `Edit ${singular.toLowerCase()}`}
        description={editing === "new" ? "Saved as a draft unless you publish it." : undefined}
        variant="sheet"
      >
        {editing !== null && (
          <Form
            key={editing === "new" ? "new" : editing.id}
            item={editing === "new" ? null : editing}
            onSaved={() => {
              setEditing(null);
              invalidate();
            }}
            onCancel={closeEditor}
            onDirtyChange={(dirty) => {
              dirtyRef.current = dirty;
            }}
          />
        )}
      </Modal>

      <ConfirmDialog
        open={!!toDelete}
        title={`Delete ${singular.toLowerCase()}?`}
        description={toDelete ? `Delete ${singular.toLowerCase()} “${config.label(toDelete)}”? This cannot be undone.` : ""}
        confirmLabel="Delete"
        danger
        pending={remove.isPending}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
        onClose={() => setToDelete(null)}
      />
    </>
  );
}
