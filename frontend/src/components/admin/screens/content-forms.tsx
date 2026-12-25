"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery } from "@tanstack/react-query";
import { useEffect } from "react";
import { Controller, useForm, useWatch } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { applyProblem, errorMessage, type SaveIntent, textOrNull, useIntentSubmit } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { achievementTypeLabel, employmentTypeLabel, workModeLabel } from "@/lib/labels";
import { formatRange } from "@/lib/utils";
import { type ContentResource, contentApi, type ResourceItem, type ResourceRequest, technologies } from "@/services/admin";
import type { AchievementType, ContentStatus, EmploymentType, WorkMode } from "@/types/api";
import type { AdminAchievement, AdminBlogPost, AdminEducation, AdminExperience } from "@/types/admin";
import { MarkdownField } from "../markdown-field";
import { MediaField } from "../media-field";
import type { Media } from "@/types/api";
import { TagInput } from "../tag-input";
import { type ToastApi, useToast } from "../toast";
import { Field, fieldAria, Input, Select, SubmitButton, Textarea } from "../ui";
import { type ContentConfig, type ContentFormProps, ContentListScreen } from "./content-list";

// ===== Shared =====
const httpUrl = z
  .string()
  .trim()
  .max(500)
  .refine((v) => v === "" || /^https?:\/\/.+/.test(v), "Use a full http(s):// URL");

const keysOf = <T extends Record<string, string>>(labels: T) => Object.keys(labels) as (keyof T & string)[];

/** Creates or updates, then publishes when asked. Field errors are thrown back to the form. */
async function saveContent<R extends ContentResource>(
  resource: R,
  item: ResourceItem<R> | null,
  body: ResourceRequest<R>,
  intent: SaveIntent,
  label: (saved: ResourceItem<R>) => string,
  toast: ToastApi,
) {
  const api = contentApi(resource);
  let saved = item ? await api.update(item.id, body) : await api.create(body);
  if (intent === "publish" && saved.status !== "PUBLISHED") {
    try {
      saved = await api.transition(saved.id, "publish");
      toast.success(`“${label(saved)}” saved and published`);
    } catch (e) {
      toast.error(`Saved, but publishing failed: ${errorMessage(e)}`);
    }
  } else {
    toast.success(item ? `“${label(saved)}” saved` : `Draft “${label(saved)}” created`);
  }
  return saved;
}

function FormFooter({
  status,
  isNew,
  pending,
  intent,
  submitAs,
  onCancel,
}: {
  status: ContentStatus | null;
  isNew: boolean;
  pending: boolean;
  intent: SaveIntent;
  submitAs: (i: SaveIntent) => void;
  onCancel: () => void;
}) {
  const published = status === "PUBLISHED";
  return (
    <div className="sticky -bottom-5 -mx-5 mt-6 flex flex-wrap justify-end gap-2 border-t border-border bg-background px-5 py-4">
      <Button type="button" variant="outline" size="sm" onClick={onCancel} disabled={pending}>
        Cancel
      </Button>
      {!published && (
        <SubmitButton
          type="button"
          variant="outline"
          pending={pending && intent === "save"}
          pendingLabel="Saving…"
          disabled={pending}
          onClick={() => submitAs("save")}
        >
          {isNew ? "Save draft" : "Save"}
        </SubmitButton>
      )}
      <SubmitButton
        type="button"
        pending={pending && intent === (published ? "save" : "publish")}
        pendingLabel={published ? "Saving…" : "Publishing…"}
        disabled={pending}
        onClick={() => submitAs(published ? "save" : "publish")}
      >
        {published ? "Save and update site" : "Save and publish"}
      </SubmitButton>
    </div>
  );
}

function useTechSuggestions() {
  return useQuery({
    queryKey: keys.technologies,
    queryFn: ({ signal }) => technologies.list(signal),
    staleTime: 5 * 60_000,
    select: (list) => list.map((t) => t.name),
  });
}

// ===== Experience =====
const EMPLOYMENT = keysOf(employmentTypeLabel) as EmploymentType[];
const WORK_MODES = keysOf(workModeLabel) as WorkMode[];

const experienceSchema = z
  .object({
    company: z.string().trim().min(1, "Enter the company").max(150),
    roleTitle: z.string().trim().min(1, "Enter your role").max(150),
    employmentType: z.enum(EMPLOYMENT as [EmploymentType, ...EmploymentType[]]),
    location: z.string().trim().max(120),
    workMode: z.union([z.enum(WORK_MODES as [WorkMode, ...WorkMode[]]), z.literal("")]),
    logo: z.custom<Media | null>(),
    startDate: z.string().min(1, "Enter the start date"),
    endDate: z.string(),
    descriptionMarkdown: z.string().max(20_000),
    companyUrl: httpUrl,
    technologies: z.array(z.string()).max(30, "At most 30 technologies"),
  })
  .refine((v) => !v.endDate || v.endDate >= v.startDate, { path: ["endDate"], message: "Must not be before the start date" });
type ExperienceValues = z.infer<typeof experienceSchema>;
const EXPERIENCE_FIELDS = Object.keys(experienceSchema.shape);

function ExperienceForm({ item, onSaved, onCancel, onDirtyChange }: ContentFormProps<"experience">) {
  const toast = useToast();
  const suggestions = useTechSuggestions();
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors: e, isSubmitting, isDirty },
  } = useForm<ExperienceValues>({
    resolver: zodResolver(experienceSchema),
    defaultValues: {
      company: item?.company ?? "",
      roleTitle: item?.roleTitle ?? "",
      employmentType: item?.employmentType ?? "INTERNSHIP",
      location: item?.location ?? "",
      workMode: item?.workMode ?? "",
      logo: item?.logo ?? null,
      startDate: item?.startDate ?? "",
      endDate: item?.endDate ?? "",
      descriptionMarkdown: item?.descriptionMarkdown ?? "",
      companyUrl: item?.companyUrl ?? "",
      technologies: item?.technologies.map((t) => t.name) ?? [],
    },
  });
  const descriptionMarkdown = useWatch({ control, name: "descriptionMarkdown" });
  useEffect(() => onDirtyChange(isDirty), [isDirty, onDirtyChange]);

  const { intent, submitAs } = useIntentSubmit(handleSubmit, async (v, intentValue) => {
    try {
      await saveContent(
        "experience",
        item,
        {
          company: v.company.trim(),
          roleTitle: v.roleTitle.trim(),
          employmentType: v.employmentType,
          location: textOrNull(v.location),
          workMode: v.workMode || null,
          startDate: v.startDate,
          endDate: v.endDate || null,
          descriptionMarkdown: textOrNull(v.descriptionMarkdown),
          companyUrl: textOrNull(v.companyUrl),
          logoMediaId: v.logo?.id ?? null,
          technologies: v.technologies,
        },
        intentValue,
        experienceConfig.label,
        toast,
      );
      onSaved();
    } catch (err) {
      const message = applyProblem(err, setError, EXPERIENCE_FIELDS, { dateRangeValid: "endDate" });
      if (message) toast.error(message);
    }
  });

  return (
    <form onSubmit={(ev) => { ev.preventDefault(); submitAs("save"); }} noValidate className="space-y-5">
      <div className="grid gap-5 sm:grid-cols-2">
        <Field label="Company" htmlFor="x-company" error={e.company?.message}>
          <Input data-autofocus {...fieldAria("x-company", e.company?.message)} {...register("company")} />
        </Field>
        <Field label="Role" htmlFor="x-roleTitle" error={e.roleTitle?.message}>
          <Input {...fieldAria("x-roleTitle", e.roleTitle?.message)} {...register("roleTitle")} />
        </Field>
        <Field label="Type" htmlFor="x-employmentType" error={e.employmentType?.message}>
          <Select {...fieldAria("x-employmentType", e.employmentType?.message)} {...register("employmentType")}>
            {EMPLOYMENT.map((t) => (
              <option key={t} value={t}>
                {employmentTypeLabel[t]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Work mode" htmlFor="x-workMode" optional>
          <Select {...fieldAria("x-workMode")} {...register("workMode")}>
            <option value="">Not shown</option>
            {WORK_MODES.map((m) => (
              <option key={m} value={m}>
                {workModeLabel[m]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Start date" htmlFor="x-startDate" error={e.startDate?.message}>
          <Input type="date" {...fieldAria("x-startDate", e.startDate?.message)} {...register("startDate")} />
        </Field>
        <Field label="End date" htmlFor="x-endDate" optional error={e.endDate?.message} hint="Leave empty for your current role.">
          <Input type="date" {...fieldAria("x-endDate", e.endDate?.message, true)} {...register("endDate")} />
        </Field>
        <Field label="Location" htmlFor="x-location" optional error={e.location?.message}>
          <Input {...fieldAria("x-location", e.location?.message)} {...register("location")} />
        </Field>
        <Field label="Company website" htmlFor="x-companyUrl" optional error={e.companyUrl?.message}>
          <Input type="url" placeholder="https://" {...fieldAria("x-companyUrl", e.companyUrl?.message)} {...register("companyUrl")} />
        </Field>
      </div>
      <Field label="What you did (Markdown)" htmlFor="x-descriptionMarkdown" optional error={e.descriptionMarkdown?.message} hint="3–5 factual bullet points work well.">
        <MarkdownField
          value={descriptionMarkdown}
          rows={8}
          {...fieldAria("x-descriptionMarkdown", e.descriptionMarkdown?.message, true)}
          {...register("descriptionMarkdown")}
        />
      </Field>
      <Field label="Technologies" htmlFor="x-technologies" optional error={e.technologies?.message}>
        <Controller
          control={control}
          name="technologies"
          render={({ field }) => (
            <TagInput id="x-technologies" value={field.value} onChange={field.onChange} suggestions={suggestions.data ?? []} invalid={!!e.technologies} />
          )}
        />
      </Field>
      <Field label="Logo" htmlFor="logo" optional>
        <Controller control={control} name="logo" render={({ field }) => <MediaField value={field.value} onChange={field.onChange} purpose="LOGO" label="Logo" />} />
      </Field>
      <FormFooter status={item?.status ?? null} isNew={!item} pending={isSubmitting} intent={intent} submitAs={submitAs} onCancel={onCancel} />
    </form>
  );
}

export const experienceConfig: ContentConfig<"experience"> = {
  resource: "experience",
  singular: "Experience",
  plural: "Experience",
  description: "Shown on the Experience timeline: current roles first, then by start date.",
  emptyHint: "Add your internship and any other roles.",
  reorderable: false,
  label: (x: AdminExperience) => `${x.roleTitle} · ${x.company}`,
  meta: (x: AdminExperience) => `${employmentTypeLabel[x.employmentType]} · ${formatRange(x.startDate, x.endDate)}`,
  Form: ExperienceForm,
};

// ===== Education =====
const year = z.string().trim().regex(/^\d{4}$/, "Enter a four-digit year");

const educationSchema = z
  .object({
    institution: z.string().trim().min(1, "Enter the institution").max(200),
    degree: z.string().trim().min(1, "Enter the degree").max(150),
    fieldOfStudy: z.string().trim().max(150),
    startYear: year.refine((v) => +v >= 1950 && +v <= 2100, "Between 1950 and 2100"),
    endYear: z.union([z.literal(""), year.refine((v) => +v >= 1950 && +v <= 2100, "Between 1950 and 2100")]),
    grade: z.string().trim().max(50),
    logo: z.custom<Media | null>(),
    location: z.string().trim().max(120),
    description: z.string().trim().max(1000),
  })
  .refine((v) => !v.endYear || +v.endYear >= +v.startYear, { path: ["endYear"], message: "Must not be before the start year" });
type EducationValues = z.infer<typeof educationSchema>;
const EDUCATION_FIELDS = Object.keys(educationSchema.shape);

function EducationForm({ item, onSaved, onCancel, onDirtyChange }: ContentFormProps<"education">) {
  const toast = useToast();
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors: e, isSubmitting, isDirty },
  } = useForm<EducationValues>({
    resolver: zodResolver(educationSchema),
    defaultValues: {
      institution: item?.institution ?? "",
      degree: item?.degree ?? "",
      fieldOfStudy: item?.fieldOfStudy ?? "",
      startYear: item ? String(item.startYear) : "",
      endYear: item?.endYear ? String(item.endYear) : "",
      grade: item?.grade ?? "",
      logo: item?.logo ?? null,
      location: item?.location ?? "",
      description: item?.description ?? "",
    },
  });
  const description = useWatch({ control, name: "description" });
  useEffect(() => onDirtyChange(isDirty), [isDirty, onDirtyChange]);

  const { intent, submitAs } = useIntentSubmit(handleSubmit, async (v, intentValue) => {
    try {
      await saveContent(
        "education",
        item,
        {
          institution: v.institution.trim(),
          degree: v.degree.trim(),
          fieldOfStudy: textOrNull(v.fieldOfStudy),
          startYear: Number(v.startYear),
          endYear: v.endYear ? Number(v.endYear) : null,
          grade: textOrNull(v.grade),
          description: textOrNull(v.description),
          location: textOrNull(v.location),
          logoMediaId: v.logo?.id ?? null,
        },
        intentValue,
        educationConfig.label,
        toast,
      );
      onSaved();
    } catch (err) {
      const message = applyProblem(err, setError, EDUCATION_FIELDS, { yearRangeValid: "endYear" });
      if (message) toast.error(message);
    }
  });

  return (
    <form onSubmit={(ev) => { ev.preventDefault(); submitAs("save"); }} noValidate className="space-y-5">
      <Field label="Institution" htmlFor="ed-institution" error={e.institution?.message}>
        <Input data-autofocus {...fieldAria("ed-institution", e.institution?.message)} {...register("institution")} />
      </Field>
      <div className="grid gap-5 sm:grid-cols-2">
        <Field label="Degree" htmlFor="ed-degree" error={e.degree?.message}>
          <Input placeholder="e.g. B.Tech" {...fieldAria("ed-degree", e.degree?.message)} {...register("degree")} />
        </Field>
        <Field label="Field of study" htmlFor="ed-fieldOfStudy" optional error={e.fieldOfStudy?.message}>
          <Input {...fieldAria("ed-fieldOfStudy", e.fieldOfStudy?.message)} {...register("fieldOfStudy")} />
        </Field>
        <Field label="Start year" htmlFor="ed-startYear" error={e.startYear?.message}>
          <Input inputMode="numeric" maxLength={4} {...fieldAria("ed-startYear", e.startYear?.message)} {...register("startYear")} />
        </Field>
        <Field label="End year" htmlFor="ed-endYear" optional error={e.endYear?.message} hint="Expected year is fine.">
          <Input inputMode="numeric" maxLength={4} {...fieldAria("ed-endYear", e.endYear?.message, true)} {...register("endYear")} />
        </Field>
        <Field label="Grade" htmlFor="ed-grade" optional error={e.grade?.message}>
          <Input placeholder="e.g. 8.2 CGPA" {...fieldAria("ed-grade", e.grade?.message)} {...register("grade")} />
        </Field>
        <Field label="Location" htmlFor="ed-location" optional error={e.location?.message}>
          <Input {...fieldAria("ed-location", e.location?.message)} {...register("location")} />
        </Field>
      </div>
      <Field label="Description" htmlFor="ed-description" optional error={e.description?.message} counter={{ value: description.length, max: 1000 }}>
        <Textarea rows={3} {...fieldAria("ed-description", e.description?.message)} {...register("description")} />
      </Field>
      <Field label="Logo" htmlFor="logo" optional>
        <Controller control={control} name="logo" render={({ field }) => <MediaField value={field.value} onChange={field.onChange} purpose="LOGO" label="Logo" />} />
      </Field>
      <FormFooter status={item?.status ?? null} isNew={!item} pending={isSubmitting} intent={intent} submitAs={submitAs} onCancel={onCancel} />
    </form>
  );
}

export const educationConfig: ContentConfig<"education"> = {
  resource: "education",
  singular: "Education",
  plural: "Education",
  description: "Shown on the Education page in this order.",
  emptyHint: "Add your degree.",
  reorderable: true,
  label: (x: AdminEducation) => `${x.degree} · ${x.institution}`,
  meta: (x: AdminEducation) => [x.fieldOfStudy, `${x.startYear}–${x.endYear ?? "present"}`].filter(Boolean).join(" · "),
  Form: EducationForm,
};

// ===== Achievements =====
const ACHIEVEMENT_TYPES = keysOf(achievementTypeLabel) as AchievementType[];

const achievementSchema = z
  .object({
    title: z.string().trim().min(1, "Enter a title").max(200),
    type: z.enum(ACHIEVEMENT_TYPES as [AchievementType, ...AchievementType[]]),
    issuer: z.string().trim().min(1, "Enter who issued it").max(150),
    issuedOn: z.string().min(1, "Enter the date"),
    expiresOn: z.string(),
    certificate: z.custom<Media | null>(),
    credentialId: z.string().trim().max(120),
    credentialUrl: httpUrl,
    description: z.string().trim().max(1000),
  })
  .refine((v) => !v.expiresOn || v.expiresOn >= v.issuedOn, { path: ["expiresOn"], message: "Must not be before the issue date" });
type AchievementValues = z.infer<typeof achievementSchema>;
const ACHIEVEMENT_FIELDS = Object.keys(achievementSchema.shape);

function AchievementForm({ item, onSaved, onCancel, onDirtyChange }: ContentFormProps<"achievements">) {
  const toast = useToast();
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors: e, isSubmitting, isDirty },
  } = useForm<AchievementValues>({
    resolver: zodResolver(achievementSchema),
    defaultValues: {
      title: item?.title ?? "",
      type: item?.type ?? "CERTIFICATION",
      issuer: item?.issuer ?? "",
      issuedOn: item?.issuedOn ?? "",
      expiresOn: item?.expiresOn ?? "",
      credentialId: item?.credentialId ?? "",
      credentialUrl: item?.credentialUrl ?? "",
      certificate: item?.certificate ?? null,
      description: item?.description ?? "",
    },
  });
  const description = useWatch({ control, name: "description" });
  useEffect(() => onDirtyChange(isDirty), [isDirty, onDirtyChange]);

  const { intent, submitAs } = useIntentSubmit(handleSubmit, async (v, intentValue) => {
    try {
      await saveContent(
        "achievements",
        item,
        {
          title: v.title.trim(),
          type: v.type,
          issuer: v.issuer.trim(),
          issuedOn: v.issuedOn,
          expiresOn: v.expiresOn || null,
          credentialId: textOrNull(v.credentialId),
          credentialUrl: textOrNull(v.credentialUrl),
          description: textOrNull(v.description),
          certificateMediaId: v.certificate?.id ?? null,
        },
        intentValue,
        achievementsConfig.label,
        toast,
      );
      onSaved();
    } catch (err) {
      const message = applyProblem(err, setError, ACHIEVEMENT_FIELDS, { dateRangeValid: "expiresOn" });
      if (message) toast.error(message);
    }
  });

  return (
    <form onSubmit={(ev) => { ev.preventDefault(); submitAs("save"); }} noValidate className="space-y-5">
      <Field label="Title" htmlFor="ac-title" error={e.title?.message}>
        <Input data-autofocus {...fieldAria("ac-title", e.title?.message)} {...register("title")} />
      </Field>
      <div className="grid gap-5 sm:grid-cols-2">
        <Field label="Type" htmlFor="ac-type" error={e.type?.message}>
          <Select {...fieldAria("ac-type", e.type?.message)} {...register("type")}>
            {ACHIEVEMENT_TYPES.map((t) => (
              <option key={t} value={t}>
                {achievementTypeLabel[t]}
              </option>
            ))}
          </Select>
        </Field>
        <Field label="Issuer" htmlFor="ac-issuer" error={e.issuer?.message}>
          <Input {...fieldAria("ac-issuer", e.issuer?.message)} {...register("issuer")} />
        </Field>
        <Field label="Issued on" htmlFor="ac-issuedOn" error={e.issuedOn?.message}>
          <Input type="date" {...fieldAria("ac-issuedOn", e.issuedOn?.message)} {...register("issuedOn")} />
        </Field>
        <Field label="Expires on" htmlFor="ac-expiresOn" optional error={e.expiresOn?.message}>
          <Input type="date" {...fieldAria("ac-expiresOn", e.expiresOn?.message)} {...register("expiresOn")} />
        </Field>
        <Field label="Credential ID" htmlFor="ac-credentialId" optional error={e.credentialId?.message}>
          <Input {...fieldAria("ac-credentialId", e.credentialId?.message)} {...register("credentialId")} />
        </Field>
        <Field label="Credential URL" htmlFor="ac-credentialUrl" optional error={e.credentialUrl?.message}>
          <Input type="url" placeholder="https://" {...fieldAria("ac-credentialUrl", e.credentialUrl?.message)} {...register("credentialUrl")} />
        </Field>
      </div>
      <Field label="Description" htmlFor="ac-description" optional error={e.description?.message} counter={{ value: description.length, max: 1000 }}>
        <Textarea rows={3} {...fieldAria("ac-description", e.description?.message)} {...register("description")} />
      </Field>
      <Field label="Certificate" htmlFor="certificate" optional>
        <Controller control={control} name="certificate" render={({ field }) => <MediaField value={field.value} onChange={field.onChange} purpose="CERTIFICATE" label="Certificate" allowPdf />} />
      </Field>
      <FormFooter status={item?.status ?? null} isNew={!item} pending={isSubmitting} intent={intent} submitAs={submitAs} onCancel={onCancel} />
    </form>
  );
}

export const achievementsConfig: ContentConfig<"achievements"> = {
  resource: "achievements",
  singular: "Achievement",
  plural: "Achievements",
  description: "Certifications, awards and competitions. The site lists them by date, newest first.",
  emptyHint: "Add only achievements you can back with a credential or source.",
  reorderable: false,
  label: (x: AdminAchievement) => x.title,
  meta: (x: AdminAchievement) => `${achievementTypeLabel[x.type]} · ${x.issuer} · ${x.issuedOn}`,
  Form: AchievementForm,
};

// Client entry points: the configs hold components and functions, which cannot cross from a server page.
export function ExperienceScreen() {
  return <ContentListScreen config={experienceConfig} />;
}

export function EducationScreen() {
  return <ContentListScreen config={educationConfig} />;
}

export function AchievementsScreen() {
  return <ContentListScreen config={achievementsConfig} />;
}

// ===== Blog =====
const blogSchema = z.object({
  title: z.string().trim().min(1, "Enter a title").max(200),
  slug: z.string().trim().max(220).refine((v) => v === "" || /^[a-z0-9]+(-[a-z0-9]+)*$/.test(v), "Use lowercase letters, numbers and single hyphens"),
  excerpt: z.string().trim().min(1, "Enter a short excerpt").max(300),
  bodyMarkdown: z.string().trim().min(1, "Write the post").max(100000),
  cover: z.custom<Media | null>(),
  tags: z.array(z.string()).max(10),
  seoTitle: z.string().trim().max(70),
  seoDescription: z.string().trim().max(160),
});
type BlogValues = z.infer<typeof blogSchema>;
const BLOG_FIELDS = Object.keys(blogSchema.shape);

function BlogForm({ item, onSaved, onCancel, onDirtyChange }: ContentFormProps<"blog">) {
  const toast = useToast();
  const {
    register,
    control,
    handleSubmit,
    setError,
    formState: { errors: e, isSubmitting, isDirty },
  } = useForm<BlogValues>({
    resolver: zodResolver(blogSchema),
    defaultValues: {
      title: item?.title ?? "",
      slug: item?.slug ?? "",
      excerpt: item?.excerpt ?? "",
      bodyMarkdown: item?.bodyMarkdown ?? "",
      cover: item?.cover ?? null,
      tags: item?.tags ?? [],
      seoTitle: item?.seoTitle ?? "",
      seoDescription: item?.seoDescription ?? "",
    },
  });
  const excerpt = useWatch({ control, name: "excerpt" });
  const body = useWatch({ control, name: "bodyMarkdown" });
  useEffect(() => onDirtyChange(isDirty), [isDirty, onDirtyChange]);

  const { intent, submitAs } = useIntentSubmit(handleSubmit, async (v, intentValue) => {
    try {
      await saveContent(
        "blog",
        item,
        {
          title: v.title.trim(),
          slug: textOrNull(v.slug),
          excerpt: v.excerpt.trim(),
          bodyMarkdown: v.bodyMarkdown.trim(),
          coverMediaId: v.cover?.id ?? null,
          tags: v.tags,
          seoTitle: textOrNull(v.seoTitle),
          seoDescription: textOrNull(v.seoDescription),
        },
        intentValue,
        blogConfig.label,
        toast,
      );
      onSaved();
    } catch (err) {
      const message = applyProblem(err, setError, BLOG_FIELDS);
      if (message) toast.error(message);
    }
  });

  return (
    <form onSubmit={(ev) => { ev.preventDefault(); submitAs("save"); }} noValidate className="space-y-5">
      <Field label="Title" htmlFor="bl-title" error={e.title?.message}>
        <Input data-autofocus {...fieldAria("bl-title", e.title?.message)} {...register("title")} />
      </Field>
      <Field label="Slug" htmlFor="bl-slug" optional error={e.slug?.message} hint="Part of the post address. Leave empty to build it from the title.">
        <Input className="font-mono" {...fieldAria("bl-slug", e.slug?.message, true)} {...register("slug")} />
      </Field>
      <Field label="Excerpt" htmlFor="bl-excerpt" error={e.excerpt?.message} counter={{ value: excerpt.length, max: 300 }}>
        <Textarea rows={2} {...fieldAria("bl-excerpt", e.excerpt?.message)} {...register("excerpt")} />
      </Field>
      <Field label="Post (Markdown)" htmlFor="bl-body" error={e.bodyMarkdown?.message}>
        <MarkdownField value={body} rows={14} {...fieldAria("bl-body", e.bodyMarkdown?.message)} {...register("bodyMarkdown")} />
      </Field>
      <Field label="Tags" htmlFor="bl-tags" optional error={e.tags?.message} hint="Up to 10. Stored in lowercase.">
        <Controller control={control} name="tags" render={({ field }) => <TagInput id="bl-tags" value={field.value} onChange={field.onChange} suggestions={[]} max={10} />} />
      </Field>
      <Field label="Cover image" htmlFor="cover" optional>
        <Controller control={control} name="cover" render={({ field }) => <MediaField value={field.value} onChange={field.onChange} purpose="BLOG" label="Cover image" />} />
      </Field>
      <div className="grid gap-5 sm:grid-cols-2">
        <Field label="SEO title" htmlFor="bl-seoTitle" optional error={e.seoTitle?.message}>
          <Input {...fieldAria("bl-seoTitle", e.seoTitle?.message)} {...register("seoTitle")} />
        </Field>
        <Field label="SEO description" htmlFor="bl-seoDescription" optional error={e.seoDescription?.message}>
          <Input {...fieldAria("bl-seoDescription", e.seoDescription?.message)} {...register("seoDescription")} />
        </Field>
      </div>
      <FormFooter status={item?.status ?? null} isNew={!item} pending={isSubmitting} intent={intent} submitAs={submitAs} onCancel={onCancel} />
    </form>
  );
}

export const blogConfig: ContentConfig<"blog"> = {
  resource: "blog",
  singular: "Post",
  plural: "Blog",
  description: "Articles in Markdown. A post appears on the site, and in the RSS feed, only once it is published.",
  emptyHint: "Write about things you actually built or learned.",
  reorderable: false,
  label: (x: AdminBlogPost) => x.title,
  meta: (x: AdminBlogPost) => `${x.readingMinutes} min read${x.tags.length ? ` · ${x.tags.join(", ")}` : ""}`,
  Form: BlogForm,
};

export function BlogScreen() {
  return <ContentListScreen config={blogConfig} />;
}