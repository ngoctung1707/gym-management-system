"use client";

import { TriangleAlert } from "lucide-react";
import { useId } from "react";
import { cn } from "@/lib/cn";

/** Chọn nhiều mục. `disabledValues` là các mục đang không chọn được. */
export function CheckboxGroup<Value extends string | number>({
  legend,
  name,
  helper,
  error,
  options,
  values,
  disabledValues = [],
  onChange,
}: {
  legend: string;
  name: string;
  helper?: string;
  error?: string;
  options: readonly { value: Value; label: string }[];
  values: readonly Value[];
  disabledValues?: readonly Value[];
  onChange: (values: Value[]) => void;
}) {
  const noteId = useId();
  const note = error ?? helper;
  return (
    <fieldset aria-describedby={note ? noteId : undefined} className="flex min-w-0 flex-col gap-1.5">
      <legend className="mb-1.5 type-body-m-strong">{legend}</legend>
      <div className="flex flex-wrap gap-2">
        {options.map(({ value, label }) => {
          const checked = values.includes(value);
          const disabled = disabledValues.includes(value);
          return (
            <label
              key={value}
              className={cn(
                "flex min-h-12 items-center gap-2 rounded-md border px-3 has-focus-visible:shadow-focus-ring",
                disabled ? "bg-bg-surface-muted text-text-secondary" : "cursor-pointer",
                checked ? "border-brand-indicator bg-brand-subtle" : "border-border-strong",
                error && !checked && "border-border-error",
              )}
            >
              <input
                type="checkbox"
                name={name}
                checked={checked}
                disabled={disabled}
                onChange={() => onChange(checked ? values.filter((other) => other !== value) : [...values, value])}
                className="size-5 accent-brand-primary"
              />
              {label}
            </label>
          );
        })}
      </div>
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
    </fieldset>
  );
}
