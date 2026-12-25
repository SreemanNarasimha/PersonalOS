import { redirect } from "next/navigation";

/** Skills now live on the About page. */
export default function SkillsPage() {
  redirect("/about#skills");
}