import type { ComponentProps } from "react";
import { cn } from "@/lib/cn";

export function Card({ className, ...props }: ComponentProps<"section">) {
  return (
    <section
      className={cn(
        "flex flex-col gap-2 rounded-lg border border-border-default bg-bg-surface p-4 shadow-elevation-1",
        className,
      )}
      {...props}
    />
  );
}
