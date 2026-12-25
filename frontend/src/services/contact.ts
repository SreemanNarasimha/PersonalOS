import { toApiError } from "@/lib/api-error";
import type { ContactRequest } from "@/types/api";

export { ApiError } from "@/lib/api-error";

/** Sends a contact message through the /api rewrite to the backend (202 on success). */
export async function sendContactMessage(body: ContactRequest): Promise<void> {
  const res = await fetch("/api/public/contact", {
    method: "POST",
    headers: { "Content-Type": "application/json", Accept: "application/json" },
    body: JSON.stringify(body),
  });
  if (!res.ok) throw await toApiError(res);
}
