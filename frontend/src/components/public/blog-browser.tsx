"use client";

import Image from "next/image";
import Link from "next/link";
import { useId, useMemo, useState } from "react";
import { formatDate } from "@/lib/utils";
import type { BlogSummary } from "@/types/api";
import { BlogCard } from "./blog-card";

const PAGE = 12;

function FeaturedPost({ post }: { post: BlogSummary }) {
  return (
    <section aria-labelledby="featured-heading" className="mt-12">
      <p id="featured-heading" className="nb-link mb-4 text-muted">
        Featured
      </p>
      <article className="relative overflow-hidden rounded-[14px] border border-border bg-surface-raised p-6 md:p-8">
        <div className={post.cover ? "grid gap-6 md:grid-cols-[1.1fr_1fr] md:items-center" : ""}>
          <div className="flex flex-col gap-3">
            <p className="nb-link text-muted">
              {formatDate(post.publishedAt)} · {post.readingMinutes} min read
            </p>
            <h2 className="text-3xl font-bold md:text-4xl">
              <Link href={`/blog/${post.slug}`} className="hover:text-accent">
                {post.title}
              </Link>
            </h2>
            <p className="max-w-xl text-base leading-relaxed text-muted md:text-lg">{post.excerpt}</p>
            {post.tags.length > 0 && (
              <ul className="flex flex-wrap gap-1.5" aria-label="Tags">
                {post.tags.map((t) => (
                  <li key={t} className="border border-dashed border-border px-2 py-0.5 font-mono text-xs text-muted">
                    {t}
                  </li>
                ))}
              </ul>
            )}
            <Link
              href={`/blog/${post.slug}`}
              className="nb-link mt-1 self-start text-accent underline underline-offset-4 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
            >
              Read article <span aria-hidden>→</span>
              <span className="sr-only">: {post.title}</span>
            </Link>
          </div>
          {post.cover && (
            <div className="relative aspect-[3/2] overflow-hidden border border-[#c9bf9f]">
              <Image src={post.cover.url} alt={post.cover.altText ?? ""} fill sizes="(min-width: 768px) 420px, 100vw" className="object-cover" />
            </div>
          )}
        </div>
      </article>
    </section>
  );
}

/** Featured post, search, category filter and the list of recent posts. */
export function BlogBrowser({ posts }: { posts: BlogSummary[] }) {
  const searchId = useId();
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<string | null>(null);
  const [shown, setShown] = useState(PAGE);

  const categories = useMemo(() => [...new Set(posts.flatMap((p) => p.tags))].sort(), [posts]);
  const filtering = query.trim() !== "" || category !== null;
  const [featured, ...others] = posts;

  const list = useMemo(() => {
    const base = filtering ? posts : others;
    const q = query.trim().toLowerCase();
    return base.filter(
      (p) =>
        (category === null || p.tags.includes(category)) &&
        (q === "" || `${p.title} ${p.excerpt} ${p.tags.join(" ")}`.toLowerCase().includes(q)),
    );
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [posts, query, category, filtering]);

  const visible = list.slice(0, shown);
  const showBrowse = posts.length > 1;

  return (
    <>
      {showBrowse && (
        <div className="mt-10 flex flex-col gap-4">
          <div>
            <label htmlFor={searchId} className="nb-link mb-1 block text-muted">
              Search posts
            </label>
            <input
              id={searchId}
              type="search"
              value={query}
              onChange={(e) => {
                setQuery(e.target.value);
                setShown(PAGE);
              }}
              placeholder="Type a word from a title or tag"
              className="h-10 w-full max-w-md border-2 border-foreground bg-surface-raised px-3 font-mono text-sm text-foreground focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
            />
          </div>
          {categories.length > 0 && (
            <div role="group" aria-label="Filter by category" className="flex flex-wrap gap-2">
              {[null, ...categories].map((c) => (
                <button
                  key={c ?? "all"}
                  type="button"
                  aria-pressed={category === c}
                  onClick={() => {
                    setCategory(c);
                    setShown(PAGE);
                  }}
                  className="border-2 border-foreground px-3 py-1.5 font-mono text-sm text-foreground transition-colors hover:bg-foreground/10 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent aria-pressed:bg-foreground aria-pressed:text-background aria-pressed:hover:bg-foreground"
                >
                  {c ?? "All"}
                </button>
              ))}
            </div>
          )}
        </div>
      )}

      {!filtering && featured && <FeaturedPost post={featured} />}

      {(filtering || others.length > 0) && (
        <section aria-labelledby="recent-heading" className="mt-12">
          <p id="recent-heading" className="nb-link text-muted">
            {filtering ? "Results" : "Recent posts"}
          </p>
          <p className="nb-link mt-1 text-muted" aria-live="polite" aria-atomic="true">
            {list.length === 1 ? "Showing 1 post" : `Showing ${list.length} posts`}
          </p>
          {list.length === 0 ? (
            <p className="mt-6 text-muted">No posts match. Clear the search or pick All.</p>
          ) : (
            <div className="mt-6 grid gap-8 sm:grid-cols-2 lg:grid-cols-3">
              {visible.map((p) => (
                <BlogCard key={p.id} post={p} />
              ))}
            </div>
          )}
          {list.length > shown && (
            <button
              type="button"
              onClick={() => setShown((n) => n + PAGE)}
              className="nb-link mt-8 border-2 border-foreground px-4 py-2 text-foreground hover:bg-foreground/10 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-accent"
            >
              Show more posts
            </button>
          )}
        </section>
      )}

      <p className="nb-link mt-14 text-muted">
        <a href="/blog/feed.xml" className="text-accent underline underline-offset-4">
          Subscribe with RSS
        </a>
      </p>
    </>
  );
}