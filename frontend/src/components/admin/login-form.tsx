"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { ApiError, safeAdminPath } from "@/lib/admin/api";
import { keys } from "@/lib/admin/keys";
import { auth } from "@/services/admin";
import { Field, fieldAria, Input, SubmitButton } from "./ui";

const schema = z.object({
  email: z.email("Enter the admin email address").max(254),
  password: z.string().min(1, "Enter your password").max(128),
});
type Values = z.infer<typeof schema>;

export function LoginForm() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const next = safeAdminPath(useSearchParams().get("next"));
  const [formError, setFormError] = useState<string | null>(null);

  // Already signed in (e.g. opened /admin/login from a bookmark)? Go straight on.
  const me = useQuery({ queryKey: keys.me, queryFn: ({ signal }) => auth.me(signal), retry: false });
  useEffect(() => {
    if (me.data) router.replace(next);
  }, [me.data, next, router]);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<Values>({ resolver: zodResolver(schema), defaultValues: { email: "", password: "" } });

  const onSubmit = async ({ email, password }: Values) => {
    setFormError(null);
    try {
      const user = await auth.login(email.trim(), password);
      queryClient.clear();
      queryClient.setQueryData(keys.me, user);
      router.replace(next);
    } catch (e) {
      if (e instanceof ApiError && e.status === 429) {
        setFormError("Too many sign-in attempts. Wait a few minutes and try again.");
      } else if (e instanceof ApiError && (e.status === 401 || e.status === 400)) {
        setFormError("The email or password is incorrect.");
      } else if (e instanceof ApiError && e.status === 0) {
        setFormError(e.problem.detail ?? "Could not reach the server.");
      } else {
        setFormError("Sign-in is unavailable right now. Please try again.");
      }
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="mt-6 space-y-4">
      <Field label="Email" htmlFor="email" error={errors.email?.message}>
        <Input type="email" autoComplete="username" {...fieldAria("email", errors.email?.message)} {...register("email")} />
      </Field>
      <Field label="Password" htmlFor="password" error={errors.password?.message}>
        <Input
          type="password"
          autoComplete="current-password"
          {...fieldAria("password", errors.password?.message)}
          {...register("password")}
        />
      </Field>
      {formError && (
        <p role="alert" className="rounded-lg border border-danger/30 bg-danger/5 px-3 py-2 text-sm text-danger">
          {formError}
        </p>
      )}
      <SubmitButton type="submit" pending={isSubmitting} pendingLabel="Signing in…" className="w-full">
        Sign in
      </SubmitButton>
    </form>
  );
}
