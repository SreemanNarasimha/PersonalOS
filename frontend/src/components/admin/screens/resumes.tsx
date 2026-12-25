"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FileText, Trash2, Upload } from "lucide-react";
import { useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { errorMessage } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { resumes } from "@/services/admin";
import type { AdminResume } from "@/types/admin";
import { ConfirmDialog } from "../dialog";
import { useToast } from "../toast";
import { Badge, Card, EmptyPanel, ErrorPanel, Field, Input, Skeleton, SubmitButton, TimeAgo } from "../ui";

/** Upload and manage resumes. Lives in Settings. */
export function ResumesPanel() {
  const qc = useQueryClient();
  const toast = useToast();
  const fileRef = useRef<HTMLInputElement>(null);
  const [label, setLabel] = useState("");
  const [file, setFile] = useState<File | null>(null);
  const [activate, setActivate] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [toDelete, setToDelete] = useState<AdminResume | null>(null);

  const list = useQuery({ queryKey: keys.resumes, queryFn: ({ signal }) => resumes.list(signal) });
  const refresh = () => {
    qc.invalidateQueries({ queryKey: keys.resumes });
    qc.invalidateQueries({ queryKey: keys.profile });
  };

  const create = useMutation({
    mutationFn: () => resumes.create(file!, label.trim(), activate),
    onSuccess: (r) => {
      toast.success(`“${r.label}” uploaded${r.active ? " and now shown on the site" : ""}`);
      setLabel("");
      setFile(null);
      setError(null);
      refresh();
    },
    onError: (e) => setError(errorMessage(e)),
  });
  const activateMut = useMutation({
    mutationFn: (r: AdminResume) => resumes.activate(r.id),
    onSuccess: (r) => {
      toast.success(`“${r.label}” is now the resume on the site`);
      refresh();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });
  const remove = useMutation({
    mutationFn: (r: AdminResume) => resumes.remove(r.id),
    onSuccess: () => {
      toast.success("Resume deleted");
      setToDelete(null);
      refresh();
    },
    onError: (e) => {
      setToDelete(null);
      toast.error(errorMessage(e));
    },
  });

  return (
    <>
      <Card title="Upload a resume" description="PDF, up to 10 MB. The active resume is the one visitors download from the site header." className="mb-6">
        <form
          className="space-y-4"
          onSubmit={(e) => {
            e.preventDefault();
            if (!file) return setError("Choose a PDF first.");
            if (!label.trim()) return setError("Give it a label, for example “Java Full Stack - Dec 2026”.");
            create.mutate();
          }}
        >
          <Field label="Label" htmlFor="resume-label">
            <Input id="resume-label" value={label} maxLength={100} onChange={(e) => setLabel(e.target.value)} />
          </Field>
          <div className="flex flex-wrap items-center gap-3">
            <input ref={fileRef} type="file" accept="application/pdf" className="sr-only" aria-label="Resume PDF" onChange={(e) => setFile(e.target.files?.[0] ?? null)} />
            <Button type="button" variant="outline" size="sm" onClick={() => fileRef.current?.click()}>
              <Upload className="size-4" aria-hidden /> {file ? "Change file" : "Choose PDF"}
            </Button>
            <span className="text-sm text-muted">{file ? file.name : "PDF, max 10 MB"}</span>
          </div>
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" checked={activate} onChange={(e) => setActivate(e.target.checked)} className="size-4 accent-[var(--accent)]" />
            Show this one on the site now
          </label>
          {error && (
            <p role="alert" className="text-sm text-danger">
              {error}
            </p>
          )}
          <SubmitButton type="submit" pending={create.isPending} pendingLabel="Uploading…">
            Upload resume
          </SubmitButton>
        </form>
      </Card>

      {list.isError ? (
        <ErrorPanel error={list.error} onRetry={() => list.refetch()} />
      ) : !list.data ? (
        <Skeleton className="h-24 w-full" />
      ) : list.data.length === 0 ? (
        <EmptyPanel title="No resume yet">Until one is active, the site hides the resume button.</EmptyPanel>
      ) : (
        <ul className="divide-y divide-border rounded-[14px] border border-border bg-background">
          {list.data.map((r) => (
            <li key={r.id} className="flex flex-wrap items-center gap-3 px-4 py-3">
              <FileText className="size-5 text-muted" aria-hidden />
              <div className="min-w-0 flex-1">
                <p className="truncate text-sm font-medium">
                  {r.label} {r.active && <Badge className="ml-1 bg-success/15 text-success">Active</Badge>}
                </p>
                <p className="text-xs text-muted">
                  Uploaded <TimeAgo iso={r.createdAt} /> ·{" "}
                  <a href={r.file.url} target="_blank" rel="noreferrer" className="underline">
                    Open PDF
                  </a>
                </p>
              </div>
              {!r.active && (
                <Button size="sm" variant="outline" disabled={activateMut.isPending} onClick={() => activateMut.mutate(r)}>
                  Make active
                </Button>
              )}
              <Button size="sm" variant="outline" disabled={r.active} title={r.active ? "Activate another resume first" : undefined} onClick={() => setToDelete(r)}>
                <Trash2 className="size-4" aria-hidden /> Delete
              </Button>
            </li>
          ))}
        </ul>
      )}

      <ConfirmDialog
        open={!!toDelete}
        title="Delete resume?"
        description={toDelete ? `Delete “${toDelete.label}”? This cannot be undone.` : ""}
        confirmLabel="Delete"
        danger
        pending={remove.isPending}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
        onClose={() => setToDelete(null)}
      />
    </>
  );
}