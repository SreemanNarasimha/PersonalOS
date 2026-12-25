"use client";

import { Loader2, X } from "lucide-react";
import { useEffect, useId, useRef } from "react";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";

/**
 * Modal built on the native <dialog> element: focus is trapped and restored, Escape and the
 * backdrop close it, and the rest of the page is inert while it is open.
 * `variant="sheet"` slides in from the right (editors for small entities, UI_DESIGN.md §4.2).
 */
export function Modal({
  open,
  onClose,
  title,
  description,
  variant = "dialog",
  footer,
  children,
  className,
}: {
  open: boolean;
  onClose: () => void;
  title: string;
  description?: React.ReactNode;
  variant?: "dialog" | "sheet";
  footer?: React.ReactNode;
  children?: React.ReactNode;
  className?: string;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  const descId = useId();

  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    if (open && !el.open) {
      el.showModal();
      // showModal() focuses the first focusable element (the Close button); prefer a marked one.
      el.querySelector<HTMLElement>("[data-autofocus]")?.focus();
    }
    if (!open && el.open) el.close();
  }, [open]);

  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      aria-describedby={description ? descId : undefined}
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose(); // backdrop click
      }}
      className={cn(
        "m-0 bg-background p-0 text-foreground backdrop:bg-black/50 open:flex open:flex-col",
        variant === "sheet"
          ? "ml-auto h-dvh max-h-dvh w-full max-w-xl border-l border-border"
          : "m-auto max-h-[85dvh] w-[calc(100%-2rem)] max-w-md rounded-[14px] border border-border shadow-raised",
        className,
      )}
    >
      <div className="flex items-start justify-between gap-4 border-b border-border px-5 py-4">
        <div>
          <h2 id={titleId} className="text-lg tracking-tight">
            {title}
          </h2>
          {description && (
            <div id={descId} className="mt-1 text-sm text-muted">
              {description}
            </div>
          )}
        </div>
        <button
          type="button"
          onClick={onClose}
          className="-m-1 rounded-md p-1 text-muted hover:bg-surface hover:text-foreground"
          aria-label="Close"
        >
          <X className="size-5" aria-hidden />
        </button>
      </div>
      {children && <div className="flex-1 overflow-y-auto px-5 py-5">{children}</div>}
      {footer && <div className="flex justify-end gap-2 border-t border-border px-5 py-4">{footer}</div>}
    </dialog>
  );
}

/** "Delete project 'HRMS'? This cannot be undone." (UI_DESIGN.md §4.3) */
export function ConfirmDialog({
  open,
  title,
  description,
  confirmLabel,
  danger,
  pending,
  onConfirm,
  onClose,
}: {
  open: boolean;
  title: string;
  description: React.ReactNode;
  confirmLabel: string;
  danger?: boolean;
  pending?: boolean;
  onConfirm: () => void;
  onClose: () => void;
}) {
  return (
    <Modal
      open={open}
      onClose={() => !pending && onClose()}
      title={title}
      description={description}
      footer={
        <>
          <Button variant="outline" size="sm" onClick={onClose} disabled={pending} data-autofocus>
            Cancel
          </Button>
          <Button
            size="sm"
            onClick={onConfirm}
            disabled={pending}
            className={danger ? "bg-danger text-white hover:bg-danger/90" : undefined}
          >
            {pending && <Loader2 className="size-4 animate-spin" aria-hidden />}
            {confirmLabel}
          </Button>
        </>
      }
    />
  );
}
