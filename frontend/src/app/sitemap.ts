import type { MetadataRoute } from "next";
import { siteUrl } from "@/lib/config";
import { getBlogSlugs, getProjectSlugs } from "@/services/portfolio";

const staticRoutes = ["", "/about", "/projects", "/experience", "/achievements", "/contact"];

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const [slugs, posts] = await Promise.all([getProjectSlugs(), getBlogSlugs()]);
  return [
    ...staticRoutes.map((path) => ({ url: `${siteUrl}${path}`, changeFrequency: "monthly" as const, priority: path ? 0.7 : 1 })),
    ...slugs.map((slug) => ({ url: `${siteUrl}/projects/${slug}`, changeFrequency: "monthly" as const, priority: 0.8 })),
    ...(posts.length > 0 ? [{ url: `${siteUrl}/blog`, changeFrequency: "weekly" as const, priority: 0.7 }] : []),
    ...posts.map((slug) => ({ url: `${siteUrl}/blog/${slug}`, changeFrequency: "monthly" as const, priority: 0.6 })),
  ];
}
