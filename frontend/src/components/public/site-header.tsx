import { getBlogPosts, getProfile, getResume } from "@/services/portfolio";
import { SiteNav } from "./site-nav";

export async function SiteHeader() {
  const [resume, posts, profile] = await Promise.all([getResume(), getBlogPosts(), getProfile()]);
  return <SiteNav resumeUrl={resume?.url ?? null} hasBlog={posts.length > 0} brand={profile.fullName.split(" ")[0]} />;
}
