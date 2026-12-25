"use client";

import { ApiError, toApiError } from "@/lib/api-error";

/**
 * Browser-side client for the admin and auth APIs. Requests go to same-origin /api/*,
 * which Next.js rewrites to the backend, so the HttpOnly SESSION cookie stays first-party
 * and is sent automatically. Writes carry the CSRF token: the backend sets the readable
 * XSRF-TOKEN cookie and expects it back in the X-XSRF-TOKEN header (API_CONTRACT.md §1).
 */

const CSRF_COOKIE = "XSRF-TOKEN";

function readCookie(name: string): string | null {
  const match = document.cookie.split("; ").find((c) => c.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.slice(name.length + 1)) : null;
}

let csrfRequest: Promise<void> | null = null;

/** Makes sure an XSRF-TOKEN cookie exists; `force` asks the server for a fresh one. */
async function ensureCsrf(force: boolean): Promise<string | null> {
  if (force || !readCookie(CSRF_COOKIE)) {
    csrfRequest ??= fetch("/api/auth/csrf", { credentials: "same-origin", cache: "no-store" })
      .then(() => undefined)
      .finally(() => {
        csrfRequest = null;
      });
    await csrfRequest;
  }
  return readCookie(CSRF_COOKIE);
}

type Method = "GET" | "POST" | "PUT" | "PATCH" | "DELETE";

export interface RequestOptions {
  method?: Method;
  body?: unknown;
  signal?: AbortSignal;
}

/**
 * Calls `/api{path}` and returns the parsed JSON (or undefined for 204).
 * Throws ApiError with the Problem Details on any non-2xx response.
 */
export async function api<T>(path: string, { method = "GET", body, signal }: RequestOptions = {}): Promise<T> {
  const write = method !== "GET";

  for (let attempt = 0; ; attempt++) {
    const headers: Record<string, string> = { Accept: "application/json" };
    if (body !== undefined && !(body instanceof FormData)) headers["Content-Type"] = "application/json";
    if (write) {
      const token = await ensureCsrf(attempt > 0);
      if (token) headers["X-XSRF-TOKEN"] = token;
    }

    let res: Response;
    try {
      res = await fetch(`/api${path}`, {
        method,
        headers,
        body: body === undefined ? undefined : body instanceof FormData ? body : JSON.stringify(body),
        credentials: "same-origin",
        cache: "no-store",
        signal,
      });
    } catch (e) {
      if (signal?.aborted) throw e;
      throw new ApiError({ type: "about:blank", title: "Network error", status: 0, detail: "Could not reach the server. Check your connection." });
    }

    // A 403 on a write means a missing or stale CSRF token (the only role is ADMIN). Retry once with a fresh token.
    if (res.status === 403 && write && attempt === 0) continue;
    if (!res.ok) throw await toApiError(res);
    if (res.status === 204) return undefined as T;
    const text = await res.text();
    return (text ? JSON.parse(text) : undefined) as T;
  }
}

/** Only same-site admin paths are allowed as a post-login destination (no open redirect). */
export function safeAdminPath(next: string | null | undefined): string {
  if (!next || !next.startsWith("/admin") || next.startsWith("//") || next.startsWith("/admin/login")) return "/admin";
  return next;
}

export function loginUrl(): string {
  const here = `${window.location.pathname}${window.location.search}`;
  return `/admin/login?next=${encodeURIComponent(safeAdminPath(here))}`;
}

export { ApiError };
