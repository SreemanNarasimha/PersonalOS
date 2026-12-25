"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Trash2 } from "lucide-react";
import { Controller, useFieldArray, useForm, useWatch } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { applyProblem, textOrNull, useUnsavedChangesWarning } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { auth, profile as profileApi } from "@/services/admin";
import type { Media, SocialPlatform } from "@/types/api";
import type { AdminProfile, ProfileRequest } from "@/types/admin";
import { MarkdownField } from "../markdown-field";
import { MediaField } from "../media-field";
import { ResumesPanel } from "./resumes";
import { useToast } from "../toast";
import {
  AdminPageHeader,
  Card,
  Checkbox,
  ErrorPanel,
  Field,
  fieldAria,
  IconButton,
  Input,
  Select,
  Skeleton,
  SubmitButton,
  Textarea,
} from "../ui";

const PLATFORMS: { value: SocialPlatform; label: string }[] = [
  { value: "GITHUB", label: "GitHub" },
  { value: "LINKEDIN", label: "LinkedIn" },
  { value: "LEETCODE", label: "LeetCode" },
  { value: "HACKERRANK", label: "HackerRank" },
  { value: "X", label: "X" },
  { value: "EMAIL", label: "Email" },
  { value: "WEBSITE", label: "Website" },
  { value: "OTHER", label: "Other" },
];

const optionalEmail = z
  .string()
  .trim()
  .max(254)
  .refine((v) => v === "" || z.email().safeParse(v).success, "Enter a valid email address");

// Mirrors ProfileRequest validation (backend ProfileDtos)
const profileSchema = z.object({
  fullName: z.string().trim().min(1, "Enter your name").max(120),
  headline: z.string().trim().min(1, "Enter a one-line headline").max(200),
  shortBio: z.string().trim().max(500),
  aboutMarkdown: z.string().max(50_000),
  location: z.string().trim().max(120),
  publicEmail: optionalEmail,
  socialLinks: z
    .array(
      z.object({
        platform: z.enum(["GITHUB", "LINKEDIN", "LEETCODE", "HACKERRANK", "X", "EMAIL", "WEBSITE", "OTHER"]),
        url: z
          .string()
          .trim()
          .max(500)
          .regex(/^(https?:\/\/|mailto:).+/, "Use an https:// or mailto: link"),
        label: z.string().trim().min(1, "Enter a label").max(40),
      }),
    )
    .max(12, "At most 12 links"),
  openToWork: z.boolean(),
  seoTitle: z.string().trim().max(70),
  seoDescription: z.string().trim().max(160),
  photo: z.custom<Media | null>(),
});
type ProfileValues = z.infer<typeof profileSchema>;
const PROFILE_FIELDS = Object.keys(profileSchema.shape);

function toValues(p: AdminProfile | null): ProfileValues {
  return {
    fullName: p?.fullName ?? "",
    headline: p?.headline ?? "",
    shortBio: p?.shortBio ?? "",
    aboutMarkdown: p?.aboutMarkdown ?? "",
    location: p?.location ?? "",
    publicEmail: p?.publicEmail ?? "",
    socialLinks: p?.socialLinks ?? [],
    openToWork: p?.openToWork ?? false,
    seoTitle: p?.seoTitle ?? "",
    seoDescription: p?.seoDescription ?? "",
    photo: p?.photo ?? null,
  };
}

export function SettingsScreen() {
  const profile = useQuery({ queryKey: keys.profile, queryFn: ({ signal }) => profileApi.get(signal) });

  return (
    <>
      <AdminPageHeader title="Settings" description="Your public profile, social links, search defaults, resume and password." />
      {profile.isError ? (
        <ErrorPanel error={profile.error} onRetry={() => profile.refetch()} />
      ) : profile.isPending ? (
        <div className="space-y-4" aria-busy="true">
          <Skeleton className="h-64" />
          <Skeleton className="h-40" />
        </div>
      ) : (
        <ProfileForm initial={profile.data} />
      )}
      <div className="mt-6">
        <ResumesPanel />
      </div>
      <PasswordForm />
    </>
  );
}

function ProfileForm({ initial }: { initial: AdminProfile | null }) {
  const queryClient = useQueryClient();
  const toast = useToast();
  const {
    register,
    control,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isDirty, isSubmitting },
  } = useForm<ProfileValues>({ resolver: zodResolver(profileSchema), defaultValues: toValues(initial) });
  const links = useFieldArray({ control, name: "socialLinks" });
  useUnsavedChangesWarning(isDirty);

  const save = useMutation({
    mutationFn: (body: ProfileRequest) => profileApi.save(body),
  });

  const onSubmit = async (v: ProfileValues) => {
    const body: ProfileRequest = {
      fullName: v.fullName.trim(),
      headline: v.headline.trim(),
      shortBio: textOrNull(v.shortBio),
      aboutMarkdown: textOrNull(v.aboutMarkdown),
      location: textOrNull(v.location),
      publicEmail: textOrNull(v.publicEmail),
      photoMediaId: v.photo?.id ?? null,
      socialLinks: v.socialLinks.map((l) => ({ platform: l.platform, url: l.url.trim(), label: l.label.trim() })),
      openToWork: v.openToWork,
      seoTitle: textOrNull(v.seoTitle),
      seoDescription: textOrNull(v.seoDescription),
    };
    try {
      const saved = await save.mutateAsync(body);
      queryClient.setQueryData(keys.profile, saved);
      reset(toValues(saved));
      toast.success(initial ? "Profile saved" : "Profile created. It is now live on the site.");
    } catch (e) {
      const message = applyProblem(e, setError, PROFILE_FIELDS);
      if (message) toast.error(message);
    }
  };

  const e = errors;
  const [headline, shortBio, about, seoTitle, seoDescription] = useWatch({ control, name: ["headline", "shortBio", "aboutMarkdown", "seoTitle", "seoDescription"] });

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-6">
      {!initial && (
        <p className="rounded-lg border border-warning/40 bg-warning/5 px-4 py-3 text-sm">
          No profile is saved yet, so the site shows a placeholder name. Saving this form publishes your profile.
        </p>
      )}

      <Card title="Profile" description="Shown in the site header, home page and About page.">
        <div className="grid gap-5 sm:grid-cols-2">
          <Field label="Full name" htmlFor="fullName" error={e.fullName?.message}>
            <Input autoComplete="name" {...fieldAria("fullName", e.fullName?.message)} {...register("fullName")} />
          </Field>
          <Field label="Location" htmlFor="location" optional error={e.location?.message}>
            <Input {...fieldAria("location", e.location?.message)} {...register("location")} />
          </Field>
          <Field
            label="Headline"
            htmlFor="headline"
            className="sm:col-span-2"
            error={e.headline?.message}
            counter={{ value: headline.length, max: 200 }}
          >
            <Input {...fieldAria("headline", e.headline?.message)} {...register("headline")} />
          </Field>
          <Field
            label="Short bio"
            htmlFor="shortBio"
            optional
            className="sm:col-span-2"
            error={e.shortBio?.message}
            counter={{ value: shortBio.length, max: 500 }}
            hint="One or two sentences under your name on the home page."
          >
            <Textarea rows={3} {...fieldAria("shortBio", e.shortBio?.message, true)} {...register("shortBio")} />
          </Field>
          <Field label="About (Markdown)" htmlFor="aboutMarkdown" optional className="sm:col-span-2" error={e.aboutMarkdown?.message}>
            <MarkdownField value={about} {...fieldAria("aboutMarkdown", e.aboutMarkdown?.message)} {...register("aboutMarkdown")} />
          </Field>
          <Field label="Portrait photo" htmlFor="photo" optional className="sm:col-span-2">
              <Controller control={control} name="photo" render={({ field }) => <MediaField value={field.value} onChange={field.onChange} purpose="PROFILE" label="Photo" />} />
            </Field>
            <Field label="Public email" htmlFor="publicEmail" optional error={e.publicEmail?.message} hint="Shown on the contact page. Leave empty to hide it.">
            <Input type="email" {...fieldAria("publicEmail", e.publicEmail?.message, true)} {...register("publicEmail")} />
          </Field>
          <div className="flex items-end pb-2">
            <Checkbox label="Open to work" description="Adds “open to work” to the home page." {...register("openToWork")} />
          </div>
        </div>
      </Card>

      <Card
        title="Social links"
        description="Shown in the footer and on the About page, in this order."
        actions={
          <Button
            type="button"
            variant="outline"
            size="sm"
            disabled={links.fields.length >= 12}
            onClick={() => links.append({ platform: "GITHUB", url: "", label: "" })}
          >
            <Plus className="size-4" aria-hidden /> Add link
          </Button>
        }
      >
        {links.fields.length === 0 ? (
          <p className="text-sm text-muted">No social links yet.</p>
        ) : (
          <ul className="space-y-4">
            {links.fields.map((f, i) => {
              const le = e.socialLinks?.[i];
              return (
                <li key={f.id} className="grid gap-3 rounded-lg border border-border p-3 sm:grid-cols-[150px_minmax(0,1fr)_160px_auto] sm:items-start">
                  <Field label="Platform" htmlFor={`socialLinks.${i}.platform`}>
                    <Select id={`socialLinks.${i}.platform`} {...register(`socialLinks.${i}.platform`)}>
                      {PLATFORMS.map((p) => (
                        <option key={p.value} value={p.value}>
                          {p.label}
                        </option>
                      ))}
                    </Select>
                  </Field>
                  <Field label="URL" htmlFor={`socialLinks.${i}.url`} error={le?.url?.message}>
                    <Input
                      type="url"
                      placeholder="https://"
                      {...fieldAria(`socialLinks.${i}.url`, le?.url?.message)}
                      {...register(`socialLinks.${i}.url`)}
                    />
                  </Field>
                  <Field label="Label" htmlFor={`socialLinks.${i}.label`} error={le?.label?.message}>
                    <Input {...fieldAria(`socialLinks.${i}.label`, le?.label?.message)} {...register(`socialLinks.${i}.label`)} />
                  </Field>
                  <IconButton label={`Remove link ${i + 1}`} className="sm:mt-7" onClick={() => links.remove(i)}>
                    <Trash2 className="size-4" aria-hidden />
                  </IconButton>
                </li>
              );
            })}
          </ul>
        )}
        {e.socialLinks?.root?.message && <p className="mt-2 text-sm text-danger">{e.socialLinks.root.message}</p>}
      </Card>

      <Card title="Search and sharing" description="Defaults for the home page title and description. Leave empty to use your name and headline.">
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

      <div className="sticky bottom-0 z-10 -mx-4 flex items-center justify-end gap-3 border-t border-border bg-background/95 px-4 py-3 backdrop-blur sm:-mx-8 sm:px-8">
        {isDirty && <span className="text-sm text-muted">Unsaved changes</span>}
        <Button type="button" variant="outline" size="sm" disabled={!isDirty || isSubmitting} onClick={() => reset()}>
          Discard
        </Button>
        <SubmitButton type="submit" pending={isSubmitting} pendingLabel="Saving…" disabled={!isDirty && !!initial}>
          Save profile
        </SubmitButton>
      </div>
    </form>
  );
}

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, "Enter your current password").max(128),
    newPassword: z.string().min(12, "Use at least 12 characters").max(128, "Use at most 128 characters"),
    confirmPassword: z.string(),
  })
  .refine((v) => v.newPassword === v.confirmPassword, { path: ["confirmPassword"], message: "The passwords do not match" });
type PasswordValues = z.infer<typeof passwordSchema>;

function PasswordForm() {
  const toast = useToast();
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<PasswordValues>({
    resolver: zodResolver(passwordSchema),
    defaultValues: { currentPassword: "", newPassword: "", confirmPassword: "" },
  });

  const onSubmit = async (v: PasswordValues) => {
    try {
      await auth.changePassword({ currentPassword: v.currentPassword, newPassword: v.newPassword });
      reset();
      toast.success("Password changed. Any other signed-in sessions were signed out.");
    } catch (e) {
      const message = applyProblem(e, setError, ["currentPassword", "newPassword"], {}, {
        currentPassword: "The current password is incorrect.",
        newPassword: "Choose a password different from the current one.",
      });
      if (message) toast.error(message);
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-10">
      <Card title="Change password" description="At least 12 characters. Changing it signs out every other session.">
        <div className="grid max-w-md gap-4">
          {/* Lets password managers associate the new password with the right account */}
          <input type="text" autoComplete="username" hidden readOnly />
          <Field label="Current password" htmlFor="currentPassword" error={errors.currentPassword?.message}>
            <Input
              type="password"
              autoComplete="current-password"
              {...fieldAria("currentPassword", errors.currentPassword?.message)}
              {...register("currentPassword")}
            />
          </Field>
          <Field label="New password" htmlFor="newPassword" error={errors.newPassword?.message}>
            <Input
              type="password"
              autoComplete="new-password"
              {...fieldAria("newPassword", errors.newPassword?.message)}
              {...register("newPassword")}
            />
          </Field>
          <Field label="Confirm new password" htmlFor="confirmPassword" error={errors.confirmPassword?.message}>
            <Input
              type="password"
              autoComplete="new-password"
              {...fieldAria("confirmPassword", errors.confirmPassword?.message)}
              {...register("confirmPassword")}
            />
          </Field>
          <div>
            <SubmitButton type="submit" pending={isSubmitting} pendingLabel="Changing…">
              Change password
            </SubmitButton>
          </div>
        </div>
      </Card>
    </form>
  );
}
