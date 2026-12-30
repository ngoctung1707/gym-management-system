"use client";

import { Dialog as RadixDialog } from "radix-ui";
import type { ReactNode } from "react";
import { cn } from "@/lib/cn";

/** Hộp thoại giữa màn. `actions` đặt nút an toàn trước, nút thực hiện sau và ghi rõ hành động. */
export function Dialog({
  open,
  onOpenChange,
  title,
  description,
  wide = false,
  children,
  actions,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  title: string;
  description?: string;
  /** Cho biểu mẫu dài hoặc nội dung nhiều cột. */
  wide?: boolean;
  children?: ReactNode;
  actions: ReactNode;
}) {
  return (
    <RadixDialog.Root open={open} onOpenChange={onOpenChange}>
      <RadixDialog.Portal>
        <RadixDialog.Overlay className="fixed inset-0 z-40 bg-text-primary/50" />
        <RadixDialog.Content
          {...(description ? {} : { "aria-describedby": undefined })}
          className={cn(
            "fixed top-1/2 left-1/2 z-50 flex max-h-[calc(100dvh-2rem)] w-[calc(100vw-2rem)] -translate-x-1/2 -translate-y-1/2 flex-col gap-4 overflow-y-auto rounded-xl bg-bg-surface p-6 shadow-elevation-3 lg:p-8",
            wide ? "max-w-220" : "max-w-140",
          )}
        >
          <RadixDialog.Title className="type-web-h2">{title}</RadixDialog.Title>
          {description && (
            <RadixDialog.Description className="text-text-secondary">{description}</RadixDialog.Description>
          )}
          {children}
          <div className="flex flex-col-reverse gap-3 sm:flex-row sm:justify-end">{actions}</div>
        </RadixDialog.Content>
      </RadixDialog.Portal>
    </RadixDialog.Root>
  );
}
