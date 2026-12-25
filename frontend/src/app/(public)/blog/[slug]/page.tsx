import type { Metadata } from "next";
import Image from "next/image";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { Container } from "@/components/shared/container";
import { MarkdownContent } from "@/components/shared/markdown-content";
import { formatDate } from "@/lib/utils";
import { getBlogPost, getBlogSlugs } from "@/services/portfolio";

export async function generateStaticParams() {
  const slugs = await getBlogSlugs();
  // Cache Components requires at least one param; the placeholder renders a 404.
  return slugs.length > 0 ? slugs.map((slug) => ({ slug })) : [{ slug: "__none__" }];
}

export async function generateMetadata({ params }: PageProps<"/blog/[slug]">): Promise<Metadata> {
  const { slug } = await params;
  const post = await getBlogPost(slug);
  if (!post) return { title: "Post not found" };
  const description = post.seoDescription ?? post.excerpt;
  return {
    title: post.seoTitle ?? post.title,
    description,
    alternates: { canonical: `/blog/${post.slug}` },
    openGraph: {
      type: "article",
      title: post.title,
      description,
      publishedTime: post.publishedAt,
      images: post.cover ? [{ url: post.cover.url, alt: post.cover.altText ?? post.title }] : undefined,
    },
  };
}

export default function BlogPostPage({ params }: PageProps<"/blog/[slug]">) {
  return (
    <Suspense fallback={<Container className="py-24 text-muted">Loading…</Container>}>
      <PostDetails params={params} />
    </Suspense>
  );
}

async function PostDetails({ params }: Pick<PageProps<"/blog/[slug]">, "params">) {
  const { slug } = await params;
  const post = await getBlogPost(slug);
  if (!post) notFound();

  return (
    <article>
      <Container className="max-w-3xl pt-10 md:pt-14">
        <Link href="/blog" className="nb-link text-muted hover:text-accent">
          ← All posts
        </Link>
        <h1 className="mt-6 text-4xl font-bold md:text-5xl">{post.title}</h1>
        <p className="nb-link mt-3 text-muted">
          {formatDate(post.publishedAt)} · {post.readingMinutes} min read
        </p>
        {post.tags.length > 0 && (
          <ul className="mt-3 flex flex-wrap gap-1.5" aria-label="Tags">
            {post.tags.map((t) => (
              <li key={t} className="border border-dashed border-border px-2 py-0.5 font-mono text-xs text-muted">
                {t}
              </li>
            ))}
          </ul>
        )}
        {post.cover && (
          <div className="relative mt-8 aspect-[2/1] overflow-hidden border border-[#c9bf9f]">
            <Image src={post.cover.url} alt={post.cover.altText ?? ""} fill priority sizes="768px" className="object-cover" />
          </div>
        )}
      </Container>
      <Container className="max-w-3xl py-10 md:py-14">
        <MarkdownContent markdown={post.bodyMarkdown} />
      </Container>
    </article>
  );
}