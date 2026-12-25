import { NextResponse, type NextRequest } from "next/server";

/**
 * Optimistic admin guard (SYSTEM_ARCHITECTURE.md §5): without a SESSION cookie, /admin/* redirects
 * to the login page. This is only for navigation comfort. The backend checks the session on every
 * API call, and the dashboard shell sends you to the login page when /api/auth/me answers 401.
 */
export function proxy(request: NextRequest) {
  const { pathname, search } = request.nextUrl;
  if (pathname === "/admin/login" || request.cookies.has("SESSION")) return NextResponse.next();

  const login = new URL("/admin/login", request.url);
  if (pathname !== "/admin") login.searchParams.set("next", `${pathname}${search}`);
  return NextResponse.redirect(login);
}

export const config = {
  matcher: ["/admin/:path*"],
};
