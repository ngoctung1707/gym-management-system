"use client";

import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";

export default function AdminLayout({ children }: LayoutProps<"/admin">) {
  return (
    <AuthGate area="admin">
      <AppShell title="Quản trị phòng tập" nav={adminNav}>
        {children}
      </AppShell>
    </AuthGate>
  );
}
