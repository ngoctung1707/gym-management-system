"use client";

import { cn } from "@/lib/cn";

/** Dãy nút lọc, luôn có đúng một nút đang chọn. */
export function FilterButtons<Value extends string | null>({
  label,
  options,
  value,
  onChange,
}: {
  label: string;
  options: readonly { label: string; value: Value }[];
  value: Value;
  onChange: (value: Value) => void;
}) {
  return (
    <div role="group" aria-label={label} className="flex flex-wrap gap-2">
      {options.map((option) => (
        <button
          key={option.value ?? ""}
          type="button"
          aria-pressed={option.value === value}
          onClick={() => onChange(option.value)}
          className={cn(
            "min-h-12 cursor-pointer rounded-full border px-4 type-body-m-strong",
            option.value === value
              ? "border-brand-indicator bg-brand-subtle text-text-brand"
              : "border-border-strong bg-bg-surface",
          )}
        >
          {option.label}
        </button>
      ))}
    </div>
  );
}
