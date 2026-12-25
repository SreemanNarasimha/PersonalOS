import type { Metadata } from "next";
import { BlogBrowser } from "@/components/public/blog-browser";
import { Container, EmptyState, PageHeader } from "@/components/shared/container";
import { getBlogPosts } from "@/services/portfolio";

export const metadata: Metadata = { title: "Blog", alternates: { types: { "application/rss+xml": "/blog/feed.xml" } } };

export default async function BlogPage() {
  const posts = await getBlogPosts();
  return (
    <Container className="py-16 md:py-24">
      <PageHeader eyebrow="Writing" title="Blog" intro="Short notes on things I build and learn along the way." />
      {posts.length > 0 ? <BlogBrowser posts={posts} /> : <div className="mt-14"><EmptyState title="No posts yet" /></div>}
    </Container>
  );
}