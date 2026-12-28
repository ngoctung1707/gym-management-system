"use client";

import { TriangleAlert } from "lucide-react";
import { type ComponentProps, type ReactNode, useId } from "react";
import { cn } from "@/lib/cn";

interface FieldProps {
  label: string;
  helper?: string;
  error?: string;
}

const controlStyle = cn(
  "w-full rounded-md border border-border-input bg-bg-surface px-4 type-body-l placeholder:text-text-tertiary",
  "focus:border-border-focus focus:shadow-focus-ring focus:outline-1 focus:-outline-offset-2 focus:outline-border-focus",
  "aria-invalid:not-focus:border-border-error disabled:border-border-default disabled:bg-bg-disabled disabled:text-text-disabled",
);

export function TextField({
  label,
  helper,
  error,
  className,
  ...props
}: Omit<ComponentProps<"input">, "id"> & FieldProps) {
  return (
    <Field label={label} helper={helper} error={error} disabled={props.disabled} className={className}>
      {(control) => <input {...control} className={cn("h-12", controlStyle)} {...props} />}
    </Field>
  );
}

/** Ô nhiều dòng. */
export function TextArea({
  label,
  helper,
  error,
  className,
  ...props
}: Omit<ComponentProps<"textarea">, "id"> & FieldProps) {
  return (
    <Field label={label} helper={helper} error={error} disabled={props.disabled} className={className}>
      {(control) => <textarea rows={3} {...control} className={cn("py-3", controlStyle)} {...props} />}
    </Field>
  );
}

function Field({
  label,
  helper,
  error,
  disabled,
  className,
  children,
}: FieldProps & {
  disabled?: boolean;
  className?: string;
  children: (control: { id: string; "aria-invalid"?: true; "aria-describedby"?: string }) => ReactNode;
}) {
  const id = useId();
  const noteId = `${id}-note`;
  const note = error ?? helper;
  return (
    <div className={cn("flex w-full flex-col gap-1.5", className)}>
      <label htmlFor={id} className={cn("type-body-m-strong", disabled && "text-text-disabled")}>
        {label}
      </label>
      {children({
        id,
        "aria-invalid": error ? true : undefined,
        "aria-describedby": note ? noteId : undefined,
      })}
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
