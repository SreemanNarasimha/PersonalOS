"use client";

import { ChevronDown, Menu, X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { buttonClasses } from "@/components/ui/button";
import { cn } from "@/lib/utils";

interface NavLink {
  href: string;
  label: string;
}
type NavEntry = NavLink | { label: string; children: NavLink[] };

const work: NavLink[] = [
  { href: "/projects", label: "Projects" },
  { href: "/experience", label: "Experience" },
  { href: "/achievements", label: "Achievements" },
];

function buildNav(hasBlog: boolean): NavEntry[] {
  return [
    { href: "/", label: "Home" },
    { label: "Work", children: work },
    { href: "/about", label: "About" },
    ...(hasBlog ? [{ href: "/blog", label: "Blog" }] : []),
    { href: "/contact", label: "Contact" },
  ];
}

function isActive(pathname: string, href: string) {
  if (href === "/") return pathname === "/";
  return pathname === href || pathname.startsWith(`${href}/`);
}

export function SiteNav({ resumeUrl, hasBlog = false, brand }: { resumeUrl: string | null; hasBlog?: boolean; brand: string }) {
  const pathname = usePathname();
  const items = buildNav(hasBlog);
  const [scrolled, setScrolled] = useState(false);
  const [open, setOpen] = useState(false);
  const [workOpen, setWorkOpen] = useState(false);
  const [lastPath, setLastPath] = useState(pathname);
  const workRef = useRef<HTMLLIElement>(null);

  // Close menus after navigating
  if (pathname !== lastPath) {
    setLastPath(pathname);
    setOpen(false);
    setWorkOpen(false);
  }

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 24);
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  useEffect(() => {
    if (!open) return;
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && setOpen(false);
    document.addEventListener("keydown", onKey);
    document.body.style.overflow = "hidden";
    return () => {
      document.removeEventListener("keydown", onKey);
      document.body.style.overflow = "";
    };
  }, [open]);

  useEffect(() => {
    if (!workOpen) return;
    const onKey = (e: KeyboardEvent) => e.key === "Escape" && setWorkOpen(false);
    const onDown = (e: MouseEvent) => {
      if (workRef.current && !workRef.current.contains(e.target as Node)) setWorkOpen(false);
    };
    document.addEventListener("keydown", onKey);
    document.addEventListener("mousedown", onDown);
    return () => {
      document.removeEventListener("keydown", onKey);
      document.removeEventListener("mousedown", onDown);
    };
  }, [workOpen]);

  const linkClass = (active: boolean) =>
    cn("nb-link relative px-3 py-2 transition-colors", active ? "text-accent" : "text-[#4a4a48] hover:text-accent");
  const underline = <span aria-hidden className="absolute inset-x-3 bottom-0.5 h-0.5 rounded bg-accent" />;

  return (
    <header
      className={cn(
        "nb-top sticky top-0 z-40 transition-shadow duration-300",
        scrolled || open ? "shadow-[0_6px_14px_rgb(0_0_0/0.08)]" : "",
      )}
    >
      <div className="mx-auto flex h-16 w-full max-w-[1200px] items-center justify-between px-5 sm:px-8">
        <Link href="/" className="group flex items-baseline gap-3">
          <span className="hand text-[2rem] font-bold leading-none text-foreground transition-colors group-hover:text-accent">{brand}</span>
          <span className="nb-link hidden whitespace-nowrap text-muted xl:inline">Field Notes · Vol. 1</span>
        </Link>

        <nav aria-label="Main" className="hidden lg:block">
          <ul className="flex items-center gap-1">
            {items.map((item) =>
              "children" in item ? (
                <li key={item.label} ref={workRef} className="relative">
                  {(() => {
                    const active = item.children.some((c) => isActive(pathname, c.href));
                    return (
                      <button
                        type="button"
                        aria-expanded={workOpen}
                        aria-controls="work-menu"
                        onClick={() => setWorkOpen((v) => !v)}
                        className={cn(linkClass(active), "inline-flex items-center gap-1 focus-visible:outline focus-visible:outline-2 focus-visible:outline-accent")}
                      >
                        {item.label}
                        <ChevronDown className={cn("size-3.5 transition-transform", workOpen && "rotate-180")} aria-hidden />
                        {active && underline}
                      </button>
                    );
                  })()}
                  {workOpen && (
                    <ul id="work-menu" className="absolute left-0 top-full z-50 mt-1 min-w-48 border-2 border-foreground bg-surface-raised py-1 shadow-[4px_4px_0_rgba(29,58,122,.25)]">
                      {item.children.map((c) => (
                        <li key={c.href}>
                          <Link
                            href={c.href}
                            aria-current={isActive(pathname, c.href) ? "page" : undefined}
                            className={cn("nb-link block px-4 py-2 hover:bg-foreground/10", isActive(pathname, c.href) ? "text-accent" : "text-foreground")}
                          >
                            {c.label}
                          </Link>
                        </li>
                      ))}
                    </ul>
                  )}
                </li>
              ) : (
                <li key={item.href}>
                  <Link href={item.href} aria-current={isActive(pathname, item.href) ? "page" : undefined} className={linkClass(isActive(pathname, item.href))}>
                    {item.label}
                    {isActive(pathname, item.href) && underline}
                  </Link>
                </li>
              ),
            )}
          </ul>
        </nav>

        <div className="flex items-center gap-1.5">
          {resumeUrl && (
            <a href={resumeUrl} target="_blank" rel="noopener noreferrer" className={buttonClasses("outline", "sm", "hidden sm:inline-flex")}>
              Resume
            </a>
          )}
          <button
            type="button"
            className="inline-flex size-9 items-center justify-center text-foreground hover:text-accent lg:hidden"
            aria-label={open ? "Close menu" : "Open menu"}
            aria-expanded={open}
            aria-controls="mobile-menu"
            onClick={() => setOpen((v) => !v)}
          >
            {open ? <X className="size-5" aria-hidden /> : <Menu className="size-5" aria-hidden />}
          </button>
        </div>
      </div>

      {open && (
        <div id="mobile-menu" className="h-[calc(100dvh-4rem)] overflow-y-auto border-t border-border bg-background lg:hidden">
          <nav aria-label="Mobile" className="mx-auto flex max-w-[1200px] flex-col px-5 py-6 sm:px-8">
            {items.map((item) =>
              "children" in item ? (
                <div key={item.label} className="border-b border-dashed border-border py-3">
                  <p className="font-display text-4xl font-bold text-foreground">{item.label}</p>
                  <ul className="mt-2 flex flex-col gap-1 pl-4">
                    {item.children.map((c) => (
                      <li key={c.href}>
                        <Link
                          href={c.href}
                          aria-current={isActive(pathname, c.href) ? "page" : undefined}
                          className={cn("nb-link block py-1.5 text-base", isActive(pathname, c.href) ? "text-accent" : "text-foreground")}
                        >
                          {c.label}
                        </Link>
                      </li>
                    ))}
                  </ul>
                </div>
              ) : (
                <Link
                  key={item.href}
                  href={item.href}
                  aria-current={isActive(pathname, item.href) ? "page" : undefined}
                  className={cn("border-b border-dashed border-border py-3 font-display text-4xl font-bold", isActive(pathname, item.href) ? "text-accent" : "text-foreground")}
                >
                  {item.label}
                </Link>
              ),
            )}
            {resumeUrl && (
              <a href={resumeUrl} target="_blank" rel="noopener noreferrer" className={buttonClasses("primary", "lg", "mt-8")}>
                Download resume
              </a>
            )}
          </nav>
        </div>
      )}
    </header>
  );
}