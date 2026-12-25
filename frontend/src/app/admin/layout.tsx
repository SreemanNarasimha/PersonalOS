import type { Metadata } from "next";
import { AdminProviders } from "@/components/admin/providers";

export const metadata: Metadata = {
  title: { default: "Admin", template: "%s · Admin" },
  robots: { index: false, follow: false },
};

// The admin is behind a login and rendered in the browser, so instant-navigation validation does not apply.
export const instant = false;

/** Admin screens are client-rendered against /api/admin/* (SYSTEM_ARCHITECTURE.md §2.2). */
export default function AdminLayout({ children }: LayoutProps<"/admin">) {
  return (
    <div className="notebook admin-nb">
      <AdminProviders>{children}</AdminProviders>
    </div>
  );
}
