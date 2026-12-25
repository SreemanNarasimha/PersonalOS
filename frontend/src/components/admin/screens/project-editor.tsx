"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ExternalLink, Lock, Trash2 } from "lucide-react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useRef, useState } from "react";
import { MediaField } from "../media-field";
import type { Media } from "@/types/api";
import { Controller, useForm, useWatch } from "react-hook-form";
import { z } from "zod";
import { Button, buttonClasses } from "@/components/ui/button";
import { ApiError } from "@/lib/api-error";
import { applyProblem, confirmDiscard, errorMessage, textOrNull, useUnsavedChangesWarning } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { SLUG_PATTERN, slugify, transitionDone, transitionsFor } from "@/lib/admin/lifecycle";
import { projectCategoryLabel } from "@/lib/labels";
import { projects, technologies, type Transition } from "@/services/admin";
import type { ProjectCategory } from "@/types/api";
import type { AdminProject, ProjectRequest } from "@/types/admin";
import { ConfirmDialog } from "../dialog";
import { MarkdownField } from "../markdown-field";
import { TagInput } from "../tag-input";
import { useToast } from "../toast";
import {
  AdminPageHeader,
  Card,
  Checkbox,
  EmptyPanel,
  ErrorPanel,
  Field,
  fieldAria,
  Input,
  Select,
  Skeleton,
  StatusBadge,
  SubmitButton,
  Textarea,
  TimeAgo,
} from "../ui";

const CATEGORIES = Object.keys(projectCategoryLabel) as ProjectCategory[];
const httpUrl = z
  .string()
  .trim()
  .max(500)
  .refine((v) => v === "" || /^https?:\/\/.+/.test(v), "Use a full http(s):// URL");

// Mirrors ProjectRequest validation (backend ProjectDtos)
const schema = z
  .object({
    title: z.string().trim().min(1, "Enter a title").max(200),
    slug: z
      .string()
      .trim()
      .max(220)
      .refine((v) => v === "" || SLUG_PATTERN.test(v), "Use lowercase letters, numbers and single hyphens"),
    summary: z.string().trim().min(1, "Write a one-line summary").max(300),
    bodyMarkdown: z.string().max(50_000),
    category: z.enum(CATEGORIES as [ProjectCategory, ...ProjectCategory[]]),
    role: z.string().trim().max(120),
    githubUrl: httpUrl,
    liveUrl: httpUrl,
    technologies: z.array(z.string()).max(30, "At most 30 technologies"),
    startedOn: z.string(),
    completedOn: z.string(),
    seoTitle: z.string().trim().max(70),
    seoDescription: z.string().trim().max(160),
  thumbnail: z.custom<Media | null>(),
    confirmSlugChange: z.boolean(),
  })
  .refine((v) => !v.startedOn || !v.completedOn || v.completedOn >= v.startedOn, {
    path: ["completedOn"],
    message: "Must not be before the start date",
  });
type Values = z.infer<typeof schema>;
const FIELDS = ["title", "slug", "summary", "bodyMarkdown", "category", "role", "githubUrl", "liveUrl", "technologies", "startedOn", "completedOn", "seoTitle", "seoDescription", "confirmSlugChange"];

function toValues(p: AdminProject | null): Values {
  return {
    title: p?.title ?? "",
    slug: p?.slug ?? "",
    summary: p?.summary ?? "",
    bodyMarkdown: p?.bodyMarkdown ?? "",
    category: p?.category ?? "FULL_STACK",
    role: p?.role ?? "",
    githubUrl: p?.githubUrl ?? "",
    liveUrl: p?.liveUrl ?? "",
    technologies: p?.technologies.map((t) => t.name) ?? [],
    startedOn: p?.startedOn ?? "",
    completedOn: p?.completedOn ?? "",
    seoTitle: p?.seoTitle ?? "",
    seoDescription: p?.seoDescription ?? "",
  thumbnail: p?.thumbnail ?? null,
    confirmSlugChange: false,
  };
}

/** /admin/projects/[id] */
export function ProjectEditRoute() {
  const params = useParams<{ id: string }>();
  const id = Number(params.id);
  const project = useQuery({
    queryKey: keys.project(id),
    queryFn: ({ signal }) => projects.get(id, signal),
    enabled: Number.isInteger(id) && id > 0,
  });

  if (!Number.isInteger(id) || id <= 0 || (project.error instanceof ApiError && project.error.status === 404)) {
    return (
      <EmptyPanel title="Project not found" action={<Link href="/admin/projects" className={buttonClasses("outline", "sm")}>Back to projects</Link>}>
        It may have been deleted.
      </EmptyPanel>
    );
  }
  if (project.isError) return <ErrorPanel error={project.error} onRetry={() => project.refetch()} />;
  if (!project.data) {
    return (
      <div className="space-y-4" aria-busy="true">
        <Skeleton className="h-10 w-1/2" />
        <Skeleton className="h-96" />
      </div>
    );
  }
  return <ProjectForm key={project.data.id} project={project.data} />;
}

/** /admin/projects/new */
export function ProjectCreateRoute() {
  return <ProjectForm project={null} />;
}

function ProjectForm({ project }: { project: AdminProject | null }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const toast = useToast();
  const isNew = project === null;
  const [slugEdited, setSlugEdited] = useState(!isNew);
  // The ref is read by onSubmit in the same click; the state only drives the button spinners.
  const intentRef = useRef<"save" | "publish">("save");
  const [intent, setIntentState] = useState<"save" | "publish">("save");
  const setIntent = (value: "save" | "publish") => {
    intentRef.current = value;
    setIntentState(value);
  };
  const [confirmDelete, setConfirmDelete] = useState(false);

  const techSuggestions = useQuery({
    queryKey: keys.technologies,
    queryFn: ({ signal }) => technologies.list(signal),
    staleTime: 5 * 60_000,
    select: (list) => list.map((t) => t.name),
  });

  const {
    register,
    control,
    handleSubmit,
    reset,
    setError,
    setValue,
    formState: { errors, isDirty, isSubmitting },
  } = useForm<Values>({ resolver: zodResolver(schema), defaultValues: toValues(project) });
  useUnsavedChangesWarning(isDirty && !isSubmitting);

  const [title, slug, summary, body, seoTitle, seoDescription] = useWatch({
    control,
    name: ["title", "slug", "summary", "bodyMarkdown", "seoTitle", "seoDescription"],
  });
  const autoSlug = slugify(title);
  const effectiveSlug = slugEdited ? slug : autoSlug;
  const slugChangedOnPublished = !!project && project.status === "PUBLISHED" && slug.trim() !== project.slug;

  const afterWrite = (saved: AdminProject) => {
    queryClient.setQueryData(keys.project(saved.id), saved);
    queryClient.invalidateQueries({ queryKey: keys.projects() });
    queryClient.invalidateQueries({ queryKey: keys.dashboard });
    queryClient.invalidateQueries({ queryKey: keys.technologies });
  };

  const onSubmit = async (v: Values) => {
    if (slugChangedOnPublished && !v.confirmSlugChange) {
      setError("confirmSlugChange", { message: "Confirm the URL change, or put the old slug back." }, { shouldFocus: true });
      return;
    }
    const body: ProjectRequest = {
      title: v.title.trim(),
      // On create, an untouched slug is left to the server, which makes it unique.
      slug: isNew && !slugEdited ? null : textOrNull(v.slug),
      summary: v.summary.trim(),
      bodyMarkdown: textOrNull(v.bodyMarkdown),
      category: v.category,
      role: textOrNull(v.role),
      githubUrl: textOrNull(v.githubUrl),
      liveUrl: textOrNull(v.liveUrl),
      thumbnailMediaId: v.thumbnail?.id ?? null,
      technologies: v.technologies,
      startedOn: v.startedOn || null,
      completedOn: v.completedOn || null,
      seoTitle: textOrNull(v.seoTitle),
      seoDescription: textOrNull(v.seoDescription),
      confirmSlugChange: v.confirmSlugChange,
    };

    let saved: AdminProject;
    try {
      saved = isNew ? await projects.create(body) : await projects.update(project.id, body);
    } catch (e) {
      if (e instanceof ApiError && e.status === 409 && /slug/i.test(e.problem.detail ?? "")) {
        setSlugEdited(true);
        if (isNew) setValue("slug", effectiveSlug);
        setError("slug", { message: e.problem.detail }, { shouldFocus: true });
        return;
      }
      const message = applyProblem(e, setError, FIELDS, { dateRangeValid: "completedOn" });
      if (message) toast.error(message);
      return;
    }

    if (intentRef.current === "publish" && saved.status !== "PUBLISHED") {
      try {
        saved = await projects.transition(saved.id, "publish");
        toast.success(`“${saved.title}” saved and published`);
      } catch (e) {
        toast.error(`Saved, but publishing failed: ${errorMessage(e)}`);
      }
    } else {
      toast.success(isNew ? `Draft “${saved.title}” created` : "Changes saved");
    }
    afterWrite(saved);
    reset(toValues(saved));
    if (isNew) router.replace(`/admin/projects/${saved.id}`);
  };

  // Buttons are type="button": pressing Enter in a field must never publish by accident.
  const submitAs = (value: "save" | "publish") => {
    setIntent(value);
    void handleSubmit(onSubmit)();
  };

  const transition = useMutation({
    mutationFn: (action: Transition) => projects.transition(project!.id, action),
    onSuccess: (saved, action) => {
      afterWrite(saved);
      toast.success(`“${saved.title}” ${transitionDone[action]}`);
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const featured = useMutation({
    mutationFn: (value: boolean) => projects.featured(project!.id, value),
    onSuccess: (saved) => {
      afterWrite(saved);
      toast.success(saved.featured ? "Marked as featured" : "No longer featured");
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const remove = useMutation({
    mutationFn: () => projects.remove(project!.id),
    onSuccess: () => {
      toast.success(`“${project!.title}” deleted`);
      queryClient.removeQueries({ queryKey: keys.project(project!.id) });
      queryClient.invalidateQueries({ queryKey: keys.projects() });
      queryClient.invalidateQueries({ queryKey: keys.dashboard });
      router.replace("/admin/projects");
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const e = errors;

  return (
    <>
      <AdminPageHeader
        title={isNew ? "New project" : project.title}
        breadcrumbs={[{ label: "Projects", href: "/admin/projects" }, { label: isNew ? "New" : project.title }]}
        description={
          isNew ? "Projects are saved as drafts. They appear on the site once published." : (
            <>
              Last updated <TimeAgo iso={project.updatedAt} />
            </>
          )
        }
      />

      <form
        onSubmit={(ev) => {
          ev.preventDefault();
          submitAs("save");
        }}
        noValidate
        className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_300px] lg:items-start">
        <div className="space-y-6">
          <Card title="Basics">
            <div className="grid gap-5 sm:grid-cols-2">
              <Field label="Title" htmlFor="title" className="sm:col-span-2" error={e.title?.message}>
                <Input {...fieldAria("title", e.title?.message)} {...register("title")} />
              </Field>

              <Field
                label="URL slug"
                htmlFor="slug"
                className="sm:col-span-2"
                error={e.slug?.message}
                hint={
                  <>
                    The page will be at <span className="font-mono">/projects/{effectiveSlug || "…"}</span>
                    {isNew && !slugEdited && " (created from the title)"}
                  </>
                }
              >
                <div className="relative">
                  <Input
                    className="pr-9 font-mono"
                    placeholder={autoSlug}
                    {...fieldAria("slug", e.slug?.message, true)}
                    {...register("slug", { onChange: () => setSlugEdited(true) })}
                    value={slugEdited ? slug : autoSlug}
                  />
                  {project?.status === "PUBLISHED" && (
                    <Lock className="absolute top-1/2 right-3 size-4 -translate-y-1/2 text-muted" aria-label="Published: changing it breaks links" />
                  )}
                </div>
              </Field>
              {slugChangedOnPublished && (
                <div className="rounded-lg border border-warning/40 bg-warning/5 p-3 sm:col-span-2">
                  <Checkbox
                    label="Change the URL of this published project"
                    description={`Links to /projects/${project.slug} will stop working.`}
                    aria-invalid={e.confirmSlugChange ? true : undefined}
                    {...register("confirmSlugChange")}
                  />
                  {e.confirmSlugChange && <p className="mt-2 text-sm text-danger">{e.confirmSlugChange.message}</p>}
                </div>
              )}

              <Field
                label="Summary"
                htmlFor="summary"
                className="sm:col-span-2"
                error={e.summary?.message}
                counter={{ value: summary.length, max: 300 }}
                hint="Shown on project cards and as the page description."
              >
                <Textarea rows={2} {...fieldAria("summary", e.summary?.message, true)} {...register("summary")} />
              </Field>

              <Field label="Category" htmlFor="category" error={e.category?.message}>
                <Select {...fieldAria("category", e.category?.message)} {...register("category")}>
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>
                      {projectCategoryLabel[c]}
                    </option>
                  ))}
                </Select>
              </Field>
              <Field label="Your role" htmlFor="role" optional error={e.role?.message}>
                <Input placeholder="e.g. Full-stack developer" {...fieldAria("role", e.role?.message)} {...register("role")} />
              </Field>

              <Field
                label="Technologies"
                htmlFor="technologies"
                className="sm:col-span-2"
                error={e.technologies?.message}
                hint="Press Enter after each one. New names are added to the catalogue."
              >
                <Controller
                  control={control}
                  name="technologies"
                  render={({ field }) => (
                    <TagInput
                      id="technologies"
                      value={field.value}
                      onChange={field.onChange}
                      suggestions={techSuggestions.data ?? []}
                      invalid={!!e.technologies}
                      describedBy={e.technologies ? "technologies-error" : "technologies-hint"}
                    />
                  )}
                />
              </Field>

              <Field label="Started" htmlFor="startedOn" optional error={e.startedOn?.message}>
                <Input type="date" {...fieldAria("startedOn", e.startedOn?.message)} {...register("startedOn")} />
              </Field>
              <Field label="Completed" htmlFor="completedOn" optional error={e.completedOn?.message} hint="Leave empty if ongoing.">
                <Input type="date" {...fieldAria("completedOn", e.completedOn?.message, true)} {...register("completedOn")} />
              </Field>

              <Field label="Source code URL" htmlFor="githubUrl" optional error={e.githubUrl?.message}>
                <Input type="url" placeholder="https://github.com/…" {...fieldAria("githubUrl", e.githubUrl?.message)} {...register("githubUrl")} />
              </Field>
              <Field label="Live demo URL" htmlFor="liveUrl" optional error={e.liveUrl?.message}>
                <Input type="url" placeholder="https://" {...fieldAria("liveUrl", e.liveUrl?.message)} {...register("liveUrl")} />
              </Field>
            </div>
          </Card>

          <Card title="Write-up" description="Markdown. Describe the problem, what you built and how. Only include what is true.">
            <Field label="Body" htmlFor="bodyMarkdown" optional error={e.bodyMarkdown?.message}>
              <MarkdownField value={body} rows={16} {...fieldAria("bodyMarkdown", e.bodyMarkdown?.message)} {...register("bodyMarkdown")} />
            </Field>
          </Card>

          <Card title="Search and sharing" description="Optional overrides for this page. Defaults: the title and summary.">
            <div className="grid gap-5">
              <Field label="SEO title" htmlFor="seoTitle" optional error={e.seoTitle?.message} counter={{ value: seoTitle.length, max: 70 }}>
                <Input {...fieldAria("seoTitle", e.seoTitle?.message)} {...register("seoTitle")} />
              </Field>
              <Field
                label="SEO description"
                htmlFor="seoDescription"
                optional
                error={e.seoDescription?.message}
                counter={{ value: seoDescription.length, max: 160 }}
              >
                <Textarea rows={2} {...fieldAria("seoDescription", e.seoDescription?.message)} {...register("seoDescription")} />
              </Field>
            </div>
          </Card>
        </div>

        {/* Side panel */}
        <div className="space-y-6 lg:sticky lg:top-6">
          <Card title="Publishing">
            <div className="space-y-4 text-sm">
              <div className="flex items-center justify-between">
                <span className="text-muted">Status</span>
                <StatusBadge status={project?.status ?? "DRAFT"} />
              </div>

              <div className="flex flex-col gap-2">
                {(isNew || project.status !== "PUBLISHED") && (
                  <SubmitButton
                    type="button"
                    pending={isSubmitting && intent === "publish"}
                    pendingLabel="Publishing…"
                    disabled={isSubmitting}
                    onClick={() => submitAs("publish")}
                  >
                    {isNew || isDirty ? "Save and publish" : "Publish"}
                  </SubmitButton>
                )}
                <SubmitButton
                  type="button"
                  variant={isNew || project.status !== "PUBLISHED" ? "outline" : "primary"}
                  pending={isSubmitting && intent === "save"}
                  pendingLabel="Saving…"
                  disabled={isSubmitting || (!isNew && !isDirty)}
                  onClick={() => submitAs("save")}
                >
                  {isNew ? "Save draft" : project.status === "PUBLISHED" ? "Save and update site" : "Save draft"}
                </SubmitButton>
                {!isNew && isDirty && <p className="text-xs text-muted">You have unsaved changes.</p>}
              </div>

              {!isNew && (
                <>
                  <div className="flex flex-wrap gap-2 border-t border-border pt-4">
                    {transitionsFor(project.status)
                      .filter((t) => t.action !== "publish")
                      .map((t) => (
                        <Button
                          key={t.action}
                          type="button"
                          variant="outline"
                          size="sm"
                          disabled={transition.isPending || isDirty}
                          title={isDirty ? "Save or discard your changes first" : undefined}
                          onClick={() => transition.mutate(t.action)}
                        >
                          {t.label}
                        </Button>
                      ))}
                  </div>
                  <Checkbox
                    label="Featured"
                    description="Featured projects appear first and on the home page."
                    checked={project.featured}
                    disabled={featured.isPending}
                    onChange={(ev) => featured.mutate(ev.target.checked)}
                  />
                  {project.status === "PUBLISHED" && (
                    <a
                      href={`/projects/${project.slug}`}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="inline-flex items-center gap-1.5 text-accent-strong hover:underline"
                    >
                      View on site <ExternalLink className="size-3.5" aria-hidden />
                      <span className="sr-only">(opens in a new tab)</span>
                    </a>
                  )}
                </>
              )}
            </div>
          </Card>

          <Card title="Thumbnail">
            <Controller control={control} name="thumbnail" render={({ field }) => <MediaField value={field.value} onChange={field.onChange} purpose="PROJECT" label="Thumbnail" />} />
            <p className="mt-3 text-xs text-muted">Shown on project cards and the project page. Without one, the site shows a lettered cover.</p>
          </Card>

          {!isNew && (
            <div className="flex items-center justify-between">
              <Link
                href="/admin/projects"
                onClick={(ev) => !confirmDiscard(isDirty) && ev.preventDefault()}
                className="text-sm text-muted hover:text-foreground"
              >
                ← All projects
              </Link>
              <Button type="button" variant="ghost" size="sm" className="text-danger hover:text-danger" onClick={() => setConfirmDelete(true)}>
                <Trash2 className="size-4" aria-hidden /> Delete
              </Button>
            </div>
          )}
        </div>
      </form>

      {!isNew && (
        <ConfirmDialog
          open={confirmDelete}
          title="Delete project?"
          description={`Delete project “${project.title}”? This cannot be undone.`}
          confirmLabel="Delete project"
          danger
          pending={remove.isPending}
          onConfirm={() => remove.mutate()}
          onClose={() => setConfirmDelete(false)}
        />
      )}
    </>
  );
}
