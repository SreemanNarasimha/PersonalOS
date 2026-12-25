"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import {
  Award,
  Briefcase,
  ExternalLink,
  FolderKanban,
  GraduationCap,
  History,
  LayoutDashboard,
  Loader2,
  LogOut,
  Mail,
  Menu,
  Settings,
  Sparkles,
  X,
  GitBranch,
  PenLine,
} from "lucide-react";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { keys } from "@/lib/admin/keys";
import { cn } from "@/lib/utils";
import { auth, dashboard } from "@/services/admin";
import type { AdminMe } from "@/types/admin";
import { useToast } from "./toast";
import { ErrorPanel } from "./ui";

const NAV = [
  { href: "/admin", label: "Overview", icon: LayoutDashboard, exact: true },
  { href: "/admin/projects", label: "Projects", icon: FolderKanban },
  { href: "/admin/skills", label: "Skills", icon: Sparkles },
  { href: "/admin/experience", label: "Experience", icon: Briefcase },
  { href: "/admin/education", label: "Education", icon: GraduationCap },
  { href: "/admin/achievements", label: "Achievements", icon: Award },
  { href: "/admin/blog", label: "Blog", icon: PenLine },
  { href: "/admin/github", label: "GitHub", icon: GitBranch },
  { href: "/admin/messages", label: "Messages", icon: Mail, badge: "unread" as const },
  { href: "/admin/activity", label: "Activity", icon: History },
  { href: "/admin/settings", label: "Settings", icon: Settings },
];

/** Dashboard shell: session check, dark sidebar (drawer below 1024 px), content area (UI_DESIGN.md §4.1). */
export function AdminShell({ children }: { children: React.ReactNode }) {
  const me = useQuery({ queryKey: keys.me, queryFn: ({ signal }) => auth.me(signal), staleTime: 5 * 60_000 });
  const [drawerOpen, setDrawerOpen] = useState(false);

  if (me.isPending || (me.isError && isUnauthorized(me.error))) {
    return (
      <div className="flex min-h-dvh items-center justify-center" aria-busy="true">
        <Loader2 className="size-6 animate-spin text-muted" aria-label="Checking your session" />
      </div>
    );
  }
  if (me.isError) {
    return (
      <div className="mx-auto max-w-lg p-8">
        <ErrorPanel error={me.error} onRetry={() => me.refetch()} />
      </div>
    );
  }

  return (
    <div className="min-h-dvh lg:grid lg:grid-cols-[248px_1fr]">
      <a
        href="#admin-main"
        className="sr-only z-50 rounded-md bg-accent px-3 py-2 text-accent-foreground focus:not-sr-only focus:fixed focus:top-3 focus:left-3"
      >
        Skip to content
      </a>

      {/* Desktop sidebar */}
      <aside className="hidden lg:block">
        <div className="sticky top-0 h-dvh">
          <Sidebar me={me.data} />
        </div>
      </aside>

      {/* Mobile top bar + drawer */}
      <div className="sticky top-0 z-30 flex h-14 items-center justify-between border-b-2 border-foreground bg-surface-raised px-4 text-foreground lg:hidden">
        <Link href="/admin" className="font-display text-2xl font-bold">
          SreemanOS<span className="text-accent">.</span>
        </Link>
        <button
          type="button"
          onClick={() => setDrawerOpen(true)}
          className="rounded-md p-2 hover:bg-foreground/10"
          aria-label="Open navigation"
          aria-expanded={drawerOpen}
        >
          <Menu className="size-5" aria-hidden />
        </button>
      </div>
      <Drawer open={drawerOpen} onClose={() => setDrawerOpen(false)}>
        <Sidebar me={me.data} onClose={() => setDrawerOpen(false)} />
      </Drawer>

      <main id="admin-main" tabIndex={-1} className="min-w-0 outline-none">
        <div className="mx-auto w-full max-w-[1120px] px-4 py-8 sm:px-8 lg:py-10">{children}</div>
      </main>
    </div>
  );
}

function isUnauthorized(error: unknown) {
  return typeof error === "object" && error !== null && "status" in error && (error as { status: number }).status === 401;
}

function Drawer({ open, onClose, children }: { open: boolean; onClose: () => void; children: React.ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const el = ref.current;
    if (!el) return;
    if (open && !el.open) el.showModal();
    if (!open && el.open) el.close();
  }, [open]);
  return (
    <dialog
      ref={ref}
      aria-label="Navigation"
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
      onClick={(e) => e.target === e.currentTarget && onClose()}
      className="m-0 h-dvh max-h-dvh w-[272px] max-w-[85vw] bg-transparent p-0 backdrop:bg-black/50 lg:hidden"
    >
      {children}
    </dialog>
  );
}

function Sidebar({ me, onClose }: { me: AdminMe; onClose?: () => void }) {
  const pathname = usePathname();
  const router = useRouter();
  const queryClient = useQueryClient();
  const toast = useToast();
  const [signingOut, setSigningOut] = useState(false);
  const summary = useQuery({
    queryKey: keys.dashboard,
    queryFn: ({ signal }) => dashboard.summary(signal),
    refetchInterval: 60_000,
  });
  const unread = summary.data?.unreadMessages ?? 0;

  const signOut = async () => {
    setSigningOut(true);
    try {
      await auth.logout();
    } catch {
      // The session may already be gone; the login page is the right place either way.
    }
    queryClient.clear();
    toast.success("Signed out");
    router.replace("/admin/login");
  };

  return (
    <div className="flex h-full flex-col border-r-2 border-foreground bg-surface-raised text-foreground">
      <div className="flex h-16 items-center justify-between px-5">
        <Link href="/admin" className="font-display text-3xl font-bold">
          SreemanOS<span className="text-accent">.</span>
        </Link>
        {onClose && (
          <button type="button" onClick={onClose} className="rounded-md p-1.5 hover:bg-foreground/10" aria-label="Close navigation">
            <X className="size-5" aria-hidden />
          </button>
        )}
      </div>

      <nav aria-label="Admin" className="flex-1 overflow-y-auto px-3 py-2">
        <ul className="space-y-0.5">
          {NAV.map(({ href, label, icon: Icon, exact, badge }) => {
            const active = exact ? pathname === href : pathname === href || pathname.startsWith(`${href}/`);
            return (
              <li key={href}>
                <Link
                  href={href}
                  onClick={onClose}
                  aria-current={active ? "page" : undefined}
                  className={cn(
                    "nb-link flex items-center gap-3 rounded-md border-l-2 px-3 py-2 transition-colors",
                    active
                      ? "border-accent bg-foreground/10 font-medium text-foreground"
                      : "border-transparent text-foreground/70 hover:bg-foreground/5 hover:text-foreground",
                  )}
                >
                  <Icon className="size-4 shrink-0" aria-hidden />
                  <span className="flex-1">{label}</span>
                  {badge === "unread" && unread > 0 && (
                    <span className="rounded-full bg-accent px-1.5 text-xs font-semibold text-accent-foreground tabular-nums">
                      {unread}
                      <span className="sr-only"> unread</span>
                    </span>
                  )}
                </Link>
              </li>
            );
          })}
        </ul>
      </nav>

      <div className="space-y-0.5 border-t border-dashed border-foreground/40 px-3 py-3 text-sm">
        <p className="truncate px-3 pb-2 text-xs text-muted" title={me.email}>
          {me.displayName}
        </p>
        <a
          href="/"
          target="_blank"
          rel="noopener noreferrer"
          className="flex items-center gap-3 rounded-md px-3 py-2 text-foreground/70 hover:bg-foreground/5 hover:text-foreground"
        >
          <ExternalLink className="size-4" aria-hidden /> View site
          <span className="sr-only">(opens in a new tab)</span>
        </a>
        <button
          type="button"
          onClick={signOut}
          disabled={signingOut}
          className="flex w-full items-center gap-3 rounded-md px-3 py-2 text-foreground/70 hover:bg-foreground/5 hover:text-foreground disabled:opacity-60"
        >
          {signingOut ? <Loader2 className="size-4 animate-spin" aria-hidden /> : <LogOut className="size-4" aria-hidden />}
          Log out
        </button>
      </div>
    </div>
  );
}
