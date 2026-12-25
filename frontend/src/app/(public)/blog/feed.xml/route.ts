import { siteUrl } from "@/lib/config";
import { getBlogPosts, getProfile } from "@/services/portfolio";

const esc = (s: string) => s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

/** RSS 2.0 feed of published posts. */
export async function GET() {
  const [posts, profile] = await Promise.all([getBlogPosts(), getProfile()]);
  const items = posts
    .map(
      (p) =>
        `<item><title>${esc(p.title)}</title><link>${siteUrl}/blog/${p.slug}</link><guid>${siteUrl}/blog/${p.slug}</guid><pubDate>${new Date(p.publishedAt).toUTCString()}</pubDate><description>${esc(p.excerpt)}</description></item>`,
    )
    .join("");
  const xml = `<?xml version="1.0" encoding="UTF-8"?><rss version="2.0"><channel><title>${esc(profile.fullName)} — Blog</title><link>${siteUrl}/blog</link><description>${esc(profile.fullName)}'s blog</description>${items}</channel></rss>`;
  return new Response(xml, { headers: { "Content-Type": "application/rss+xml; charset=utf-8" } });
}