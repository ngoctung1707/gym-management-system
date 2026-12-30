"use client";

import { type ReactNode, useId } from "react";
import { cn } from "@/lib/cn";

export interface Choice<Value> {
  value: Value;
  label: string;
  detail?: ReactNode;
  end?: string;
  /** Vẫn đọc được, không chọn được. Nêu lý do trong `detail` hoặc `end`. */
  disabled?: boolean;
}

/** Chọn một trong vài mục, mỗi mục là một thẻ. */
export function Choices<Value extends string | number>({
  legend,
  options,
  value,
  onChange,
}: {
  legend: string;
  options: readonly Choice<Value>[];
  value: Value | null;
  onChange: (value: Value) => void;
}) {
  const name = useId();
  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-2 type-body-m-strong">{legend}</legend>
      {options.map((option) => (
        <label
          key={option.value}
          className={cn(
            "flex min-h-12 items-center gap-3 rounded-md border px-4 py-3 has-focus-visible:shadow-focus-ring",
            option.disabled ? "bg-bg-surface-muted" : "cursor-pointer bg-bg-surface",
            option.value === value ? "border-brand-indicator bg-brand-subtle" : "border-border-strong",
          )}
        >
          <input
            type="radio"
            name={name}
            checked={option.value === value}
            disabled={option.disabled}
            onChange={() => onChange(option.value)}
            className="size-5 accent-brand-primary"
          />
          <span className="min-w-0 grow">
            <span className="type-body-m-strong break-words">{option.label}</span>
            {option.detail && <span className="block text-text-secondary">{option.detail}</span>}
          </span>
          {option.end && <span className="type-body-m-strong whitespace-nowrap">{option.end}</span>}
        </label>
      ))}
    </fieldset>
  );
}
