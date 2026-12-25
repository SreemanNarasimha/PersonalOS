import { Loader2 } from "lucide-react";
import { Suspense } from "react";
import { AdminShell } from "@/components/admin/admin-shell";

/**
 * The dashboard is rendered in the browser after the session check, and it reads the URL
 * (active nav item, record ids). The Suspense boundary gives the prerendered shell a fallback.
 */
export default function DashboardLayout({ children }: LayoutProps<"/admin">) {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-dvh items-center justify-center" aria-busy="true">
          <Loader2 className="size-6 animate-spin text-muted" aria-label="Loading" />
        </div>
      }
    >
      <AdminShell>{children}</AdminShell>
    </Suspense>
  );
}
