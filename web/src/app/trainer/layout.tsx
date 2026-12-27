"use client";

import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { trainerNav } from "@/lib/navigation";

export default function TrainerLayout({ children }: LayoutProps<"/trainer">) {
  return (
    <AuthGate area="trainer">
      <AppShell title="Trainer Portal" nav={trainerNav}>
        {children}
      </AppShell>
    </AuthGate>
  );
}
