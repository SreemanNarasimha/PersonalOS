"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowDown, ArrowUp, Eye, EyeOff, Pencil, Plus, Trash2 } from "lucide-react";
import { useEffect, useRef, useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { ApiError } from "@/lib/api-error";
import { applyProblem, confirmDiscard, errorMessage, textOrNull } from "@/lib/admin/forms";
import { keys } from "@/lib/admin/keys";
import { moveItem } from "@/lib/admin/lifecycle";
import { proficiencyLabel, skillCategoryLabel } from "@/lib/labels";
import { skills as skillsApi } from "@/services/admin";
import type { Proficiency, SkillCategory } from "@/types/api";
import type { AdminSkill, SkillRequest } from "@/types/admin";
import { ConfirmDialog, Modal } from "../dialog";
import { useToast } from "../toast";
import {
  AdminPageHeader,
  Badge,
  Checkbox,
  EmptyPanel,
  ErrorPanel,
  Field,
  fieldAria,
  IconButton,
  Input,
  Select,
  SubmitButton,
  TableSkeleton,
} from "../ui";

const CATEGORIES = Object.keys(skillCategoryLabel) as SkillCategory[];
const PROFICIENCIES = Object.keys(proficiencyLabel) as Proficiency[];

function toRequest(s: AdminSkill, patch: Partial<SkillRequest> = {}): SkillRequest {
  return {
    name: s.name,
    category: s.category,
    proficiency: s.proficiency,
    iconMediaId: s.icon?.id ?? null,
    iconKey: s.iconKey,
    visible: s.visible,
    ...patch,
  };
}

export function SkillsScreen() {
  const queryClient = useQueryClient();
  const toast = useToast();
  const [editing, setEditing] = useState<AdminSkill | "new" | null>(null);
  const dirtyRef = useRef(false);
  const openEditor = (value: AdminSkill | "new") => {
    dirtyRef.current = false;
    setEditing(value);
  };
  const closeEditor = () => {
    if (confirmDiscard(dirtyRef.current)) setEditing(null);
  };
  const [toDelete, setToDelete] = useState<AdminSkill | null>(null);
  const list = useQuery({ queryKey: keys.skills, queryFn: ({ signal }) => skillsApi.list(signal) });

  const invalidate = () => {
    queryClient.invalidateQueries({ queryKey: keys.skills });
    queryClient.invalidateQueries({ queryKey: keys.dashboard });
  };

  const toggleVisible = useMutation({
    mutationFn: (s: AdminSkill) => skillsApi.update(s.id, toRequest(s, { visible: !s.visible })),
    onSuccess: (s) => {
      toast.success(s.visible ? `“${s.name}” is visible on the site` : `“${s.name}” is hidden from the site`);
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const remove = useMutation({
    mutationFn: (s: AdminSkill) => skillsApi.remove(s.id),
    onSuccess: (_, s) => {
      toast.success(`“${s.name}” deleted`);
      setToDelete(null);
      invalidate();
    },
    onError: (e) => toast.error(errorMessage(e)),
  });

  const reorder = useMutation({
    mutationFn: (ids: number[]) => skillsApi.reorder(ids),
    onMutate: (ids) => {
      const previous = queryClient.getQueryData<AdminSkill[]>(keys.skills);
      if (previous) queryClient.setQueryData(keys.skills, ids.map((id) => previous.find((s) => s.id === id)!));
      return { previous };
    },
    onError: (e, _ids, ctx) => {
      if (ctx?.previous) queryClient.setQueryData(keys.skills, ctx.previous);
      toast.error(errorMessage(e));
    },
    onSettled: invalidate,
  });

  const all = list.data ?? [];
  const groups = CATEGORIES.map((c) => ({ category: c, skills: all.filter((s) => s.category === c) })).filter((g) => g.skills.length);

  // The order is global; moving within a category swaps two neighbours and resends the full list.
  const move = (group: AdminSkill[], index: number, delta: -1 | 1) => {
    const moved = moveItem(group, index, delta);
    const ordered = CATEGORIES.flatMap((c) => (c === group[0].category ? moved : all.filter((s) => s.category === c)));
    reorder.mutate(ordered.map((s) => s.id));
  };

  return (
    <>
      <AdminPageHeader
        title="Skills"
        description="Grouped by category on the Skills page. Hidden skills stay here but are not shown."
        actions={
          <Button size="sm" onClick={() => openEditor("new")}>
            <Plus className="size-4" aria-hidden /> New skill
          </Button>
        }
      />

      {list.isError ? (
        <ErrorPanel error={list.error} onRetry={() => list.refetch()} />
      ) : !list.data ? (
        <TableSkeleton />
      ) : groups.length === 0 ? (
        <EmptyPanel
          title="No skills yet"
          action={
            <Button size="sm" onClick={() => openEditor("new")}>
              <Plus className="size-4" aria-hidden /> Add a skill
            </Button>
          }
        >
          Add only the tools and languages you have actually used.
        </EmptyPanel>
      ) : (
        <div className="space-y-6">
          {groups.map((g) => (
            <section key={g.category} aria-labelledby={`cat-${g.category}`} className="rounded-[14px] border border-border bg-background">
              <h2 id={`cat-${g.category}`} className="border-b border-border px-4 py-3 text-sm tracking-tight">
                {skillCategoryLabel[g.category]} <span className="font-normal text-muted">· {g.skills.length}</span>
              </h2>
              <ul>
                {g.skills.map((s, i) => (
                  <li key={s.id} className="flex items-center gap-2 border-b border-border px-2 py-1.5 last:border-b-0 sm:px-4">
                    <div className="flex">
                      <IconButton label={`Move ${s.name} up`} disabled={i === 0 || reorder.isPending} onClick={() => move(g.skills, i, -1)}>
                        <ArrowUp className="size-4" aria-hidden />
                      </IconButton>
                      <IconButton
                        label={`Move ${s.name} down`}
                        disabled={i === g.skills.length - 1 || reorder.isPending}
                        onClick={() => move(g.skills, i, 1)}
                      >
                        <ArrowDown className="size-4" aria-hidden />
                      </IconButton>
                    </div>
                    <span className={`flex-1 text-sm font-medium ${s.visible ? "" : "text-muted line-through decoration-muted/50"}`}>
                      {s.name}
                    </span>
                    {s.proficiency && <Badge className="hidden sm:inline-flex">{proficiencyLabel[s.proficiency]}</Badge>}
                    {!s.visible && <Badge>Hidden</Badge>}
                    <IconButton
                      label={s.visible ? `Hide ${s.name}` : `Show ${s.name}`}
                      disabled={toggleVisible.isPending}
                      onClick={() => toggleVisible.mutate(s)}
                    >
                      {s.visible ? <Eye className="size-4" aria-hidden /> : <EyeOff className="size-4" aria-hidden />}
                    </IconButton>
                    <IconButton label={`Edit ${s.name}`} onClick={() => openEditor(s)}>
                      <Pencil className="size-4" aria-hidden />
                    </IconButton>
                    <IconButton label={`Delete ${s.name}`} className="hover:text-danger" onClick={() => setToDelete(s)}>
                      <Trash2 className="size-4" aria-hidden />
                    </IconButton>
                  </li>
                ))}
              </ul>
            </section>
          ))}
        </div>
      )}

      <Modal
        open={editing !== null}
        onClose={closeEditor}
        title={editing === "new" ? "New skill" : "Edit skill"}
        variant="sheet"
      >
        {editing !== null && (
          <SkillForm
            key={editing === "new" ? "new" : editing.id}
            skill={editing === "new" ? null : editing}
            onDone={() => {
              setEditing(null);
              invalidate();
            }}
            onCancel={closeEditor}
            onDirtyChange={(dirty) => {
              dirtyRef.current = dirty;
            }}
          />
        )}
      </Modal>

      <ConfirmDialog
        open={!!toDelete}
        title="Delete skill?"
        description={toDelete ? `Delete skill “${toDelete.name}”? This cannot be undone.` : ""}
        confirmLabel="Delete skill"
        danger
        pending={remove.isPending}
        onConfirm={() => toDelete && remove.mutate(toDelete)}
        onClose={() => setToDelete(null)}
      />
    </>
  );
}

const schema = z.object({
  name: z.string().trim().min(1, "Enter a name").max(60),
  category: z.enum(CATEGORIES as [SkillCategory, ...SkillCategory[]]),
  proficiency: z.union([z.enum(PROFICIENCIES as [Proficiency, ...Proficiency[]]), z.literal("")]),
  iconKey: z
    .string()
    .trim()
    .max(60)
    .regex(/^[a-z0-9-]*$/, "Lowercase letters, numbers and hyphens only"),
  visible: z.boolean(),
});
type Values = z.infer<typeof schema>;

function SkillForm({
  skill,
  onDone,
  onCancel,
  onDirtyChange,
}: {
  skill: AdminSkill | null;
  onDone: () => void;
  onCancel: () => void;
  onDirtyChange: (dirty: boolean) => void;
}) {
  const toast = useToast();
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<Values>({
    resolver: zodResolver(schema),
    defaultValues: {
      name: skill?.name ?? "",
      category: skill?.category ?? "LANGUAGE",
      proficiency: skill?.proficiency ?? "",
      iconKey: skill?.iconKey ?? "",
      visible: skill?.visible ?? true,
    },
  });
  useEffect(() => onDirtyChange(isDirty), [isDirty, onDirtyChange]);

  const onSubmit = async (v: Values) => {
    const body: SkillRequest = {
      name: v.name.trim(),
      category: v.category,
      proficiency: v.proficiency || null,
      iconMediaId: skill?.icon?.id ?? null,
      iconKey: textOrNull(v.iconKey),
      visible: v.visible,
    };
    try {
      const saved = skill ? await skillsApi.update(skill.id, body) : await skillsApi.create(body);
      toast.success(skill ? `“${saved.name}” saved` : `“${saved.name}” added`);
      onDone();
    } catch (e) {
      if (e instanceof ApiError && e.status === 409) {
        setError("name", { message: `${skillCategoryLabel[v.category]} already has a skill with this name.` }, { shouldFocus: true });
        return;
      }
      const message = applyProblem(e, setError, ["name", "category", "proficiency", "iconKey", "visible"]);
      if (message) toast.error(message);
    }
  };

  const e = errors;
  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
      <Field label="Name" htmlFor="skill-name" error={e.name?.message}>
        <Input data-autofocus {...fieldAria("skill-name", e.name?.message)} {...register("name")} />
      </Field>
      <Field label="Category" htmlFor="skill-category" error={e.category?.message}>
        <Select {...fieldAria("skill-category", e.category?.message)} {...register("category")}>
          {CATEGORIES.map((c) => (
            <option key={c} value={c}>
              {skillCategoryLabel[c]}
            </option>
          ))}
        </Select>
      </Field>
      <Field label="Proficiency" htmlFor="skill-proficiency" optional hint="Shown as a word, never as a percentage. Leave unset if unsure.">
        <Select {...fieldAria("skill-proficiency", undefined, true)} {...register("proficiency")}>
          <option value="">Not shown</option>
          {PROFICIENCIES.map((p) => (
            <option key={p} value={p}>
              {proficiencyLabel[p]}
            </option>
          ))}
        </Select>
      </Field>
      <Field label="Icon key" htmlFor="skill-iconKey" optional error={e.iconKey?.message} hint="e.g. java, spring, react. Reserved for icons later.">
        <Input className="font-mono" {...fieldAria("skill-iconKey", e.iconKey?.message, true)} {...register("iconKey")} />
      </Field>
      <Checkbox label="Visible on the site" {...register("visible")} />
      <div className="flex justify-end gap-2 border-t border-border pt-5">
        <Button type="button" variant="outline" size="sm" onClick={onCancel}>
          Cancel
        </Button>
        <SubmitButton type="submit" pending={isSubmitting} pendingLabel="Saving…">
          {skill ? "Save skill" : "Add skill"}
        </SubmitButton>
      </div>
    </form>
  );
}
