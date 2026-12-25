"use client";

import { useEffect, useRef, useState } from "react";
import type { FieldValues, Path, SubmitHandler, UseFormHandleSubmit, UseFormSetError } from "react-hook-form";
import { ApiError } from "@/lib/api-error";

/**
 * Maps a Problem Details response onto form fields (UI_DESIGN.md §4.3).
 * `socialLinks[0].url` becomes `socialLinks.0.url`; pseudo-fields such as
 * `dateRangeValid` are routed to a real field through `aliases`.
 * Returns the message to show in a toast, or null when every error landed on a field.
 */
export function applyProblem<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fields: readonly string[],
  aliases: Record<string, string> = {},
  /** Friendlier text for a field's server error, keyed by form path. */
  overrides: Record<string, string> = {},
): string | null {
  if (!(error instanceof ApiError)) return "Something went wrong. Please try again.";
  const problem = error.problem;
  const fieldErrors = problem.errors ?? [];
  let unmapped = fieldErrors.length === 0;
  let first = true;

  for (const fe of fieldErrors) {
    const path = (aliases[fe.field] ?? fe.field).replace(/\[(\d+)\]/g, ".$1");
    const root = path.split(".")[0];
    if (fields.includes(root)) {
      setError(path as Path<T>, { type: "server", message: overrides[path] ?? sentence(fe.message) }, { shouldFocus: first });
      first = false;
    } else {
      unmapped = true;
    }
  }
  if (!unmapped) return null;
  if (problem.status === 409) return problem.detail ?? "This conflicts with existing data.";
  return problem.detail ?? problem.title;
}

/** Bean Validation messages are fragments ("must not be blank"); make them read as sentences. */
function sentence(message: string): string {
  return /^[a-z]/.test(message) ? `This field ${message}.` : message;
}

/** Message for a toast from any thrown value. */
export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.problem.detail ?? error.problem.title;
  return "Something went wrong. Please try again.";
}

/** Trimmed text or null (the API wants null, never "", for absent optional values). */
export function textOrNull(value: string | null | undefined): string | null {
  const v = value?.trim();
  return v ? v : null;
}

/** Warns before closing or reloading the tab while a form has unsaved changes. */
export function useUnsavedChangesWarning(dirty: boolean) {
  useEffect(() => {
    if (!dirty) return;
    const handler = (e: BeforeUnloadEvent) => {
      e.preventDefault();
    };
    window.addEventListener("beforeunload", handler);
    return () => window.removeEventListener("beforeunload", handler);
  }, [dirty]);
}

export type SaveIntent = "save" | "publish";

/**
 * Two save buttons ("Save draft" / "Save and publish") on one form. The buttons are type="button",
 * so pressing Enter in a field never publishes by accident; the ref carries the intent into the
 * submit handler within the same click.
 */
export function useIntentSubmit<T extends FieldValues>(
  handleSubmit: UseFormHandleSubmit<T>,
  onSubmit: (values: T, intent: SaveIntent) => Promise<void>,
) {
  const intentRef = useRef<SaveIntent>("save");
  const [intent, setIntent] = useState<SaveIntent>("save");
  const submitAs = (value: SaveIntent) => {
    intentRef.current = value;
    setIntent(value);
    const handler: SubmitHandler<T> = (values) => onSubmit(values, intentRef.current);
    void handleSubmit(handler)();
  };
  return { intent, submitAs };
}

/** For in-app links away from a dirty form. */
export function confirmDiscard(dirty: boolean): boolean {
  return !dirty || window.confirm("You have unsaved changes. Leave without saving?");
}
