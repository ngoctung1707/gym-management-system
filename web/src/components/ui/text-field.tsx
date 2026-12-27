"use client";

import { TriangleAlert } from "lucide-react";
import { type ComponentProps, useId } from "react";
import { cn } from "@/lib/cn";

interface TextFieldProps extends Omit<ComponentProps<"input">, "id"> {
  label: string;
  helper?: string;
  error?: string;
}

export function TextField({ label, helper, error, className, ...props }: TextFieldProps) {
  const id = useId();
  const noteId = `${id}-note`;
  const note = error ?? helper;
  return (
    <div className={cn("flex w-full flex-col gap-1.5", className)}>
      <label htmlFor={id} className={cn("type-body-m-strong", props.disabled && "text-text-disabled")}>
        {label}
      </label>
      <input
        id={id}
        aria-invalid={error ? true : undefined}
        aria-describedby={note ? noteId : undefined}
        className={cn(
          "h-12 w-full rounded-md border border-border-input bg-bg-surface px-4 type-body-l placeholder:text-text-tertiary",
          "focus:border-border-focus focus:shadow-focus-ring focus:outline-1 focus:-outline-offset-2 focus:outline-border-focus",
          "aria-invalid:not-focus:border-border-error disabled:border-border-default disabled:bg-bg-disabled disabled:text-text-disabled",
        )}
        {...props}
      />
      {note && (
        <p
          id={noteId}
          className={cn(
            "flex items-start gap-1.5 type-caption",
            error ? "text-status-expired-fg" : "text-text-tertiary",
          )}
        >
          {error && <TriangleAlert aria-hidden className="size-3.5 shrink-0 translate-y-px" />}
          {note}
        </p>
      )}
    </div>
  );
}
