import type { ReactNode } from "react";
import { Logo } from "@/components/logo";

/** Khung giữa màn của W-01, W-02. */
export function AuthCard({
  title,
  description,
  children,
}: {
  title: string;
  description: string;
  children: ReactNode;
}) {
  return (
    <main className="mx-auto flex w-full max-w-128 flex-1 flex-col justify-center p-4">
      <div className="flex flex-col gap-5 rounded-xl border border-border-default bg-bg-surface p-6 shadow-elevation-1 sm:p-10">
        <Logo />
        <div className="flex flex-col gap-2">
          <h1 className="type-web-h2">{title}</h1>
          <p className="text-text-secondary">{description}</p>
        </div>
        {children}
      </div>
    </main>
  );
}
