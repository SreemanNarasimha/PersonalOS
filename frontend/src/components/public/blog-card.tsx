import Image from "next/image";
import Link from "next/link";
import { formatDate } from "@/lib/utils";
import type { BlogSummary } from "@/types/api";

export function BlogCard({ post }: { post: BlogSummary }) {
  return (
    <article className="group relative flex h-full flex-col overflow-hidden rounded-[14px] border border-border bg-surface-raised p-4 md:p-5">
      {post.cover && (
        <div className="relative mb-4 aspect-[2/1] overflow-hidden border border-[#c9bf9f]">
          <Image src={post.cover.url} alt={post.cover.altText ?? ""} fill sizes="(min-width: 1024px) 380px, 100vw" className="object-cover" />
        </div>
      )}
      <p className="nb-link text-muted">
        {formatDate(post.publishedAt)} · {post.readingMinutes} min read
      </p>
      <h2 className="mt-1 text-xl font-bold">
        <Link href={`/blog/${post.slug}`} className="after:absolute after:inset-0">
          {post.title}
        </Link>
      </h2>
      <p className="mt-2 text-sm text-muted">{post.excerpt}</p>
      {post.tags.length > 0 && (
        <ul className="mt-auto flex flex-wrap gap-1.5 pt-4" aria-label="Tags">
          {post.tags.map((t) => (
            <li key={t} className="border border-dashed border-border px-2 py-0.5 font-mono text-xs text-muted">
              {t}
            </li>
          ))}
        </ul>
      )}
    </article>
  );
}