"use client";

import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Archive, ArchiveRestore, ArrowLeft, Mail, MailOpen, Reply, Trash2 } from "lucide-react";
import { useState } from "react";
import { Button, buttonClasses } from "@/components/ui/button";
import { errorMessage } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { cn } from "@/lib/utils";
import { messages } from "@/services/admin";
import type { ContactMessage, MessageState } from "@/types/admin";
import { ConfirmDialog } from "../dialog";
import { Pagination } from "../pagination";
import { useToast } from "../toast";
import { AdminPageHeader, Badge, EmptyPanel, ErrorPanel, formatDateTime, TableSkeleton, TimeAgo } from "../ui";

const FILTERS: { value: MessageState | null; label: string }[] = [
  { value: null, label: "All" },
  { value: "UNREAD", label: "Unread" },
  { value: "READ", label: "Read" },
  { value: "ARCHIVED", label: "Archived" },
];

/** Inbox list and reading pane (UI_DESIGN.md §4.2). Messages are shown as plain text, never as HTML or Markdown. */
export function MessagesScreen() {
  const queryClient = useQueryClient();
  const toast = useToast();
  const [filter, setFilter] = useState<MessageState | null>(null);
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState<ContactMessage | null>(null);
  const [confirmDelete, setConfirmDelete] = useState(false);

  const list = useQuery({
    queryKey: keys.messages(filter, page),
    queryFn: ({ signal }) => messages.list(filter, page, 20, signal),
    placeholderData: keepPreviousData,
  });

  const refresh = () => {
    queryClient.invalidateQueries({ queryKey: keys.messages() });
    queryClient.invalidateQueries({ queryKey: keys.dashboard });
  };

  const setState = useMutation({
    mutationFn: ({ id, state }: { id: number; state: MessageState }) => messages.setState(id, state),
    onSuccess: (msg) => {
      setSelected((cur) => (cur?.id === msg.id ? msg : cur));
      refresh();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const remove = useMutation({
    mutationFn: (id: number) => messages.remove(id),
    onSuccess: () => {
      toast.success("Message deleted");
      setConfirmDelete(false);
      setSelected(null);
      refresh();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const open = (m: ContactMessage) => {
    setSelected(m);
    if (m.state === "UNREAD") setState.mutate({ id: m.id, state: "READ" });
  };

  return (
    <>
      <AdminPageHeader title="Messages" description="Sent through the contact form on the site." />

      <div role="group" aria-label="Filter messages" className="mb-4 inline-flex flex-wrap gap-1 rounded-lg bg-surface p-1">
        {FILTERS.map((f) => (
          <button
            key={f.label}
            type="button"
            aria-pressed={filter === f.value}
            onClick={() => {
              setFilter(f.value);
              setPage(0);
            }}
            className={cn(
              "rounded-md px-3 py-1.5 text-sm transition-colors",
              filter === f.value ? "bg-background font-medium shadow-sm" : "text-muted hover:text-foreground",
            )}
          >
            {f.label}
          </button>
        ))}
      </div>

      {list.isError ? (
        <ErrorPanel error={list.error} onRetry={() => list.refetch()} />
      ) : !list.data ? (
        <TableSkeleton />
      ) : list.data.items.length === 0 ? (
        filter ? (
          <EmptyPanel title={`No ${filter.toLowerCase()} messages`} />
        ) : (
          <EmptyPanel title="No messages yet">Messages from the contact form appear here.</EmptyPanel>
        )
      ) : (
        <div className="grid gap-4 lg:grid-cols-[minmax(0,360px)_minmax(0,1fr)]">
          <div className={cn(selected && "hidden lg:block")}>
            <ul className="overflow-hidden rounded-[14px] border border-border bg-background">
              {list.data.items.map((m) => (
                <li key={m.id} className="border-b border-border last:border-b-0">
                  <button
                    type="button"
                    onClick={() => open(m)}
                    aria-current={selected?.id === m.id ? "true" : undefined}
                    className={cn(
                      "block w-full px-4 py-3 text-left transition-colors hover:bg-surface",
                      selected?.id === m.id && "bg-surface",
                    )}
                  >
                    <span className="flex items-baseline justify-between gap-3">
                      <span className={cn("truncate text-sm", m.state === "UNREAD" ? "font-semibold" : "text-muted")}>
                        {m.state === "UNREAD" && <span className="sr-only">Unread: </span>}
                        {m.name}
                      </span>
                      <span className="shrink-0 text-xs text-muted">
                        <TimeAgo iso={m.createdAt} />
                      </span>
                    </span>
                    <span className={cn("mt-0.5 block truncate text-sm", m.state === "UNREAD" && "font-medium")}>
                      {m.subject || "(no subject)"}
                    </span>
                    <span className="mt-0.5 block truncate text-xs text-muted">{m.message}</span>
                  </button>
                </li>
              ))}
            </ul>
            <Pagination
              page={list.data.page}
              totalPages={list.data.totalPages}
              totalItems={list.data.totalItems}
              onPage={setPage}
              label={["message", "messages"]}
            />
          </div>

          <div className={cn(!selected && "hidden lg:block")}>
            {selected ? (
              <article className="rounded-[14px] border border-border bg-background" aria-labelledby="message-subject">
                <div className="border-b border-border px-5 py-4">
                  <Button variant="ghost" size="sm" className="-ml-3 mb-2 lg:hidden" onClick={() => setSelected(null)}>
                    <ArrowLeft className="size-4" aria-hidden /> All messages
                  </Button>
                  <h2 id="message-subject" className="text-lg tracking-tight">
                    {selected.subject || "(no subject)"}
                  </h2>
                  <p className="mt-1 text-sm">
                    <span className="font-medium">{selected.name}</span>{" "}
                    <span className="text-muted">&lt;{selected.email}&gt;</span>
                  </p>
                  <p className="mt-0.5 flex flex-wrap items-center gap-2 text-xs text-muted">
                    {formatDateTime(selected.createdAt)}
                    {selected.state === "ARCHIVED" && <Badge>Archived</Badge>}
                    {!selected.notified && <Badge>No email notification sent</Badge>}
                  </p>
                </div>
                <p className="whitespace-pre-wrap px-5 py-5 text-sm leading-relaxed break-words">{selected.message}</p>
                <div className="flex flex-wrap gap-2 border-t border-border px-5 py-4">
                  <a
                    className={buttonClasses("primary", "sm")}
                    href={`mailto:${selected.email}?subject=${encodeURIComponent(`Re: ${selected.subject || "Your message"}`)}`}
                  >
                    <Reply className="size-4" aria-hidden /> Reply by email
                  </a>
                  {selected.state === "UNREAD" ? (
                    <Button variant="outline" size="sm" disabled={setState.isPending} onClick={() => setState.mutate({ id: selected.id, state: "READ" })}>
                      <MailOpen className="size-4" aria-hidden /> Mark read
                    </Button>
                  ) : (
                    <Button variant="outline" size="sm" disabled={setState.isPending} onClick={() => setState.mutate({ id: selected.id, state: "UNREAD" })}>
                      <Mail className="size-4" aria-hidden /> Mark unread
                    </Button>
                  )}
                  {selected.state === "ARCHIVED" ? (
                    <Button variant="outline" size="sm" disabled={setState.isPending} onClick={() => setState.mutate({ id: selected.id, state: "READ" })}>
                      <ArchiveRestore className="size-4" aria-hidden /> Move to inbox
                    </Button>
                  ) : (
                    <Button variant="outline" size="sm" disabled={setState.isPending} onClick={() => setState.mutate({ id: selected.id, state: "ARCHIVED" })}>
                      <Archive className="size-4" aria-hidden /> Archive
                    </Button>
                  )}
                  <Button variant="ghost" size="sm" className="text-danger hover:text-danger" onClick={() => setConfirmDelete(true)}>
                    <Trash2 className="size-4" aria-hidden /> Delete
                  </Button>
                </div>
              </article>
            ) : (
              <EmptyPanel title="Select a message">Choose a message from the list to read it.</EmptyPanel>
            )}
          </div>
        </div>
      )}

      <ConfirmDialog
        open={confirmDelete && !!selected}
        title="Delete message?"
        description={selected ? `The message from ${selected.name} will be deleted. This cannot be undone.` : ""}
        confirmLabel="Delete"
        danger
        pending={remove.isPending}
        onConfirm={() => selected && remove.mutate(selected.id)}
        onClose={() => setConfirmDelete(false)}
      />
    </>
  );
}
