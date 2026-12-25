import type { ProblemDetail } from "@/types/api";

/** An RFC 9457 Problem Details response from the backend (API_CONTRACT.md §2). */
export class ApiError extends Error {
  constructor(public readonly problem: ProblemDetail) {
    super(problem.detail ?? problem.title);
  }

  get status() {
    return this.problem.status;
  }
}

/** Builds an ApiError from a failed response, tolerating non-JSON bodies (e.g. the backend is down and the proxy answered). */
export async function toApiError(res: Response): Promise<ApiError> {
  let problem: ProblemDetail = {
    type: "about:blank",
    title: res.status >= 500 ? "The server could not complete the request." : "Something went wrong",
    status: res.status,
  };
  try {
    const body = (await res.json()) as Partial<ProblemDetail>;
    if (body && typeof body === "object" && typeof body.title === "string") problem = { ...problem, ...body };
  } catch {
    // keep the generic problem
  }
  return new ApiError(problem);
}
