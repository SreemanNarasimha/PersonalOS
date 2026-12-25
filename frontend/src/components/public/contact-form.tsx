"use client";

import { zodResolver } from "@hookform/resolvers/zod";
import { CheckCircle2, Loader2 } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { Button } from "@/components/ui/button";
import { cn } from "@/lib/utils";
import { ApiError, sendContactMessage } from "@/services/contact";

// Mirrors the backend ContactRequest validation (API_CONTRACT.md §4)
const schema = z.object({
  name: z.string().trim().min(2, "Please enter your name").max(100),
  email: z.email("Please enter a valid email address").max(254),
  subject: z.string().trim().max(150, "Keep the subject under 150 characters"),
  message: z.string().trim().min(10, "Please write at least 10 characters").max(5000, "Keep it under 5000 characters"),
  website: z.string().max(0), // honeypot
});

type FormValues = z.infer<typeof schema>;

const inputClass =
  "w-full rounded-lg border border-border bg-background px-3.5 py-2.5 text-[0.97rem] outline-none transition-colors placeholder:text-muted/70 focus:border-accent focus-visible:outline-none aria-[invalid=true]:border-danger";

function Field({
  id,
  label,
  error,
  optional,
  children,
}: {
  id: string;
  label: string;
  error?: string;
  optional?: boolean;
  children: React.ReactNode;
}) {
  return (
    <div className="space-y-1.5">
      <label htmlFor={id} className="text-sm font-medium">
        {label} {optional && <span className="font-normal text-muted">(optional)</span>}
      </label>
      {children}
      {error && (
        <p id={`${id}-error`} className="text-sm text-danger">
          {error}
        </p>
      )}
    </div>
  );
}

export function ContactForm() {
  const [status, setStatus] = useState<"idle" | "sent" | "error">("idle");
  const [serverError, setServerError] = useState<string | null>(null);
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: "", email: "", subject: "", message: "", website: "" },
  });

  const onSubmit = async (values: FormValues) => {
    setServerError(null);
    try {
      await sendContactMessage(values);
      reset();
      setStatus("sent");
    } catch (e) {
      if (e instanceof ApiError) {
        for (const fe of e.problem.errors ?? []) {
          if (fe.field in values) setError(fe.field as keyof FormValues, { message: fe.message });
        }
        setServerError(
          e.problem.status === 429
            ? "Too many messages sent from this network. Please try again later."
            : (e.problem.detail ?? "Your message could not be sent. Please try again."),
        );
      } else {
        setServerError("Your message could not be sent. Check your connection and try again.");
      }
      setStatus("error");
    }
  };

  if (status === "sent") {
    return (
      <div role="status" className="rounded-[14px] border border-border bg-surface p-8">
        <CheckCircle2 className="size-8 text-success" aria-hidden />
        <h2 className="sub-title mt-4">Message sent</h2>
        <p className="mt-2 text-muted">Thanks for reaching out. I&apos;ll get back to you soon.</p>
        <Button variant="outline" size="sm" className="mt-6" onClick={() => setStatus("idle")}>
          Send another message
        </Button>
      </div>
    );
  }

  const aria = (name: keyof FormValues) => ({
    "aria-invalid": errors[name] ? true : undefined,
    "aria-describedby": errors[name] ? `${name}-error` : undefined,
  });

  return (
    <form onSubmit={handleSubmit(onSubmit)} noValidate className="space-y-5">
      <div className="grid gap-5 sm:grid-cols-2">
        <Field id="name" label="Name" error={errors.name?.message}>
          <input id="name" autoComplete="name" className={inputClass} {...aria("name")} {...register("name")} />
        </Field>
        <Field id="email" label="Email" error={errors.email?.message}>
          <input
            id="email"
            type="email"
            autoComplete="email"
            className={inputClass}
            {...aria("email")}
            {...register("email")}
          />
        </Field>
      </div>
      <Field id="subject" label="Subject" optional error={errors.subject?.message}>
        <input id="subject" className={inputClass} {...aria("subject")} {...register("subject")} />
      </Field>
      <Field id="message" label="Message" error={errors.message?.message}>
        <textarea
          id="message"
          rows={6}
          className={cn(inputClass, "resize-y")}
          {...aria("message")}
          {...register("message")}
        />
      </Field>

      {/* Honeypot: hidden from people, tempting for bots */}
      <div aria-hidden className="absolute left-[-10000px] top-auto size-px overflow-hidden">
        <label htmlFor="website">Website</label>
        <input id="website" tabIndex={-1} autoComplete="off" {...register("website")} />
      </div>

      {serverError && (
        <p role="alert" className="rounded-lg border border-danger/30 bg-danger/5 px-4 py-3 text-sm text-danger">
          {serverError}
        </p>
      )}

      <Button type="submit" size="lg" disabled={isSubmitting} className="w-full sm:w-auto">
        {isSubmitting && <Loader2 className="size-4 animate-spin" aria-hidden />}
        {isSubmitting ? "Sending…" : "Send message"}
      </Button>
    </form>
  );
}
