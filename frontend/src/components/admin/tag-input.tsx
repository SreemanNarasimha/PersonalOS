"use client";

import { X } from "lucide-react";
import { useId, useState } from "react";
import { cn } from "@/lib/utils";
import { inputClass } from "./ui";

/**
 * Technology picker: type a name and press Enter or comma. Known names are suggested;
 * unknown names are created in the catalogue by the backend when the form is saved.
 */
export function TagInput({
  id,
  value,
  onChange,
  suggestions,
  max = 30,
  invalid,
  describedBy,
}: {
  id: string;
  value: string[];
  onChange: (next: string[]) => void;
  suggestions: string[];
  max?: number;
  invalid?: boolean;
  describedBy?: string;
}) {
  const [draft, setDraft] = useState("");
  const listId = useId();

  const add = (raw: string) => {
    const name = raw.trim().replace(/\s+/g, " ").slice(0, 60);
    if (!name || value.length >= max) return;
    if (value.some((v) => v.toLowerCase() === name.toLowerCase())) return;
    // Reuse the catalogue's spelling when the name matches case-insensitively
    const known = suggestions.find((s) => s.toLowerCase() === name.toLowerCase());
    onChange([...value, known ?? name]);
    setDraft("");
  };

  return (
    <div>
      <div className={cn(inputClass, "flex min-h-10 flex-wrap items-center gap-1.5 py-1.5 focus-within:border-accent")} aria-invalid={invalid || undefined}>
        {value.map((tag) => (
          <span key={tag} className="inline-flex items-center gap-1 rounded-full bg-surface py-0.5 pr-1 pl-2.5 font-mono text-xs">
            {tag}
            <button
              type="button"
              onClick={() => onChange(value.filter((v) => v !== tag))}
              className="rounded-full p-0.5 text-muted hover:bg-border hover:text-foreground"
              aria-label={`Remove ${tag}`}
            >
              <X className="size-3" aria-hidden />
            </button>
          </span>
        ))}
        <input
          id={id}
          list={listId}
          value={draft}
          aria-describedby={describedBy}
          placeholder={value.length ? "" : "Type a technology and press Enter"}
          disabled={value.length >= max}
          onChange={(e) => {
            const v = e.target.value;
            if (v.endsWith(",")) add(v.slice(0, -1));
            else setDraft(v);
          }}
          onKeyDown={(e) => {
            if (e.key === "Enter") {
              e.preventDefault();
              add(draft);
            } else if (e.key === "Backspace" && !draft && value.length) {
              onChange(value.slice(0, -1));
            }
          }}
          onBlur={() => add(draft)}
          className="min-w-32 flex-1 bg-transparent py-0.5 text-sm outline-none"
        />
      </div>
      <datalist id={listId}>
        {suggestions
          .filter((s) => !value.some((v) => v.toLowerCase() === s.toLowerCase()))
          .map((s) => (
            <option key={s} value={s} />
          ))}
      </datalist>
    </div>
  );
}
