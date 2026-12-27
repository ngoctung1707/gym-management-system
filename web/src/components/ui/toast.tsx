"use client";

import { Check, Info, type LucideIcon, TriangleAlert, X } from "lucide-react";
import { Toast as RadixToast } from "radix-ui";
import { createContext, type ReactNode, use, useCallback, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { IconButton } from "./icon-button";

type ToastKind = "success" | "warning" | "error" | "info";

const kinds: Record<ToastKind, { box: string; tone: string; icon: LucideIcon }> = {
  success: { box: "bg-status-active-bg", tone: "text-status-active-fg", icon: Check },
  warning: { box: "bg-status-pending-bg", tone: "text-status-pending-fg", icon: TriangleAlert },
  error: { box: "bg-status-expired-bg", tone: "text-status-expired-fg", icon: Info },
  info: { box: "bg-status-upcoming-bg", tone: "text-status-upcoming-fg", icon: Info },
};

const ToastContext = createContext<((kind: ToastKind, message: string) => void) | null>(null);

/** Hiện một thông báo nhanh rồi tự ẩn sau 4 giây. */
export function useToast() {
  const show = use(ToastContext);
  if (!show) {
    throw new Error("useToast() cần nằm trong ToastProvider");
  }
  return show;
}

export function ToastProvider({ children }: { children: ReactNode }) {
  const [toasts, setToasts] = useState<{ id: number; kind: ToastKind; message: string }[]>([]);
  const nextId = useRef(0);
  const show = useCallback((kind: ToastKind, message: string) => {
    const id = nextId.current++;
    setToasts((current) => [...current, { id, kind, message }]);
  }, []);

  return (
    <ToastContext value={show}>
      <RadixToast.Provider duration={4000} label="Thông báo" swipeDirection="right">
        {children}
        {toasts.map(({ id, kind, message }) => {
          const { box, tone, icon: Icon } = kinds[kind];
          return (
            <RadixToast.Root
              key={id}
              onOpenChange={(open) => {
                if (!open) setToasts((current) => current.filter((toast) => toast.id !== id));
              }}
              className={cn("flex items-center gap-3 rounded-md py-1 pr-1 pl-4 shadow-elevation-3", box)}
            >
              <Icon aria-hidden className={cn("size-5 shrink-0", tone)} />
              <RadixToast.Description className="grow py-2 type-body-m-strong">{message}</RadixToast.Description>
              <RadixToast.Close asChild>
                <IconButton icon={X} label="Đóng thông báo" className="hover:bg-transparent" />
              </RadixToast.Close>
            </RadixToast.Root>
          );
        })}
        <RadixToast.Viewport
          label="Thông báo ({hotkey})"
          className="fixed top-3 right-3 z-60 flex w-[calc(100vw-1.5rem)] max-w-115 flex-col gap-2"
        />
      </RadixToast.Provider>
    </ToastContext>
  );
}
