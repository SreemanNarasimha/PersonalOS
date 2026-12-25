import { redirect } from "next/navigation";

/** Education now lives on the About page. */
export default function EducationPage() {
  redirect("/about#education");
}