"use client";

import { forwardRef, useId, useState } from "react";
import { MarkdownContent } from "@/components/shared/markdown-content";
import { cn } from "@/lib/utils";
import { Textarea } from "./ui";

/** Markdown textarea with an Edit / Preview switch. The preview uses the same renderer as the public site. */
export const MarkdownField = forwardRef<
  HTMLTextAreaElement,
  React.TextareaHTMLAttributes<HTMLTextAreaElement> & { value: string; rows?: number }
>(function MarkdownField({ value, rows = 14, className, ...props }, ref) {
  const [tab, setTab] = useState<"edit" | "preview">("edit");
  const base = useId();

  const tabButton = (id: "edit" | "preview", label: string) => (
    <button
      type="button"
      role="tab"
      id={`${base}-${id}`}
      aria-selected={tab === id}
      aria-controls={`${base}-${id}-panel`}
      tabIndex={tab === id ? 0 : -1}
      onClick={() => setTab(id)}
      onKeyDown={(e) => {
        if (e.key === "ArrowRight" || e.key === "ArrowLeft") {
          const other = id === "edit" ? "preview" : "edit";
          setTab(other);
          document.getElementById(`${base}-${other}`)?.focus();
        }
      }}
      className={cn(
        "rounded-md px-3 py-1 text-xs font-medium transition-colors",
        tab === id ? "bg-background text-foreground shadow-sm" : "text-muted hover:text-foreground",
      )}
    >
      {label}
    </button>
  );

  return (
    <div className="space-y-2">
      <div role="tablist" aria-label="Markdown editor" className="inline-flex gap-1 rounded-lg bg-surface p-1">
        {tabButton("edit", "Edit")}
        {tabButton("preview", "Preview")}
      </div>
      <div id={`${base}-edit-panel`} role="tabpanel" aria-labelledby={`${base}-edit`} hidden={tab !== "edit"}>
        <Textarea ref={ref} value={value} rows={rows} className={cn("font-mono text-[0.82rem]", className)} {...props} />
      </div>
      <div
        id={`${base}-preview-panel`}
        role="tabpanel"
        aria-labelledby={`${base}-preview`}
        hidden={tab !== "preview"}
        className="min-h-24 rounded-lg border border-border px-4 py-3"
      >
        {value.trim() ? (
          <MarkdownContent markdown={value} className="text-[0.95rem]" />
        ) : (
          <p className="text-sm text-muted">Nothing to preview.</p>
        )}
      </div>
    </div>
  );
});
