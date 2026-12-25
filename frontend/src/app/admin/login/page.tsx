import type { Metadata } from "next";
import { Suspense } from "react";
import { LoginForm } from "@/components/admin/login-form";

export const metadata: Metadata = { title: "Sign in" };

export default function LoginPage() {
  return (
    <main className="flex min-h-dvh items-center justify-center px-4 py-12">
      <div className="w-full max-w-sm rounded-[14px] border-2 border-foreground bg-surface-raised p-7 shadow-raised">
        <p className="font-display text-4xl font-bold">
          SreemanOS<span className="text-accent">.</span>
        </p>
        <h1 className="mt-4">Sign in to the dashboard</h1>
        {/* The form reads ?next= from the URL, so it renders on the client */}
        <Suspense fallback={<div className="mt-6 h-[13.5rem]" aria-hidden />}>
          <LoginForm />
        </Suspense>
      </div>
    </main>
  );
}
