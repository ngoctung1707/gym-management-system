"use client";

import { cva, type VariantProps } from "class-variance-authority";
import { LoaderCircle } from "lucide-react";
import { Slot } from "radix-ui";
import type { ComponentProps, MouseEvent } from "react";
import { cn } from "@/lib/cn";

// `<a>` không bao giờ khớp `:disabled` hay `:enabled`, nên trạng thái khóa phải xét cả `aria-disabled`.
export const buttonVariants = cva(
  "relative inline-flex min-h-12 min-w-12 items-center justify-center gap-2 rounded-md px-5 py-3 text-center type-label-button select-none aria-disabled:cursor-default disabled:cursor-default cursor-pointer disabled:border-transparent disabled:bg-bg-disabled disabled:text-text-disabled aria-disabled:not-aria-busy:border-transparent aria-disabled:not-aria-busy:bg-bg-disabled aria-disabled:not-aria-busy:text-text-disabled",
  {
    variants: {
      variant: {
        primary:
          "bg-brand-primary text-text-on-brand not-disabled:not-aria-disabled:hover:bg-brand-primary-hover not-disabled:not-aria-disabled:active:bg-brand-primary-pressed",
        secondary:
          "border border-border-strong bg-bg-surface text-text-primary not-disabled:not-aria-disabled:active:bg-bg-surface-muted",
        ghost:
          "text-text-brand not-disabled:not-aria-disabled:active:bg-brand-subtle disabled:bg-transparent aria-disabled:not-aria-busy:bg-transparent",
        danger: "bg-danger-solid text-text-on-danger not-disabled:not-aria-disabled:active:opacity-88",
      },
    },
    defaultVariants: { variant: "primary" },
  },
);

interface ButtonProps extends ComponentProps<"button">, VariantProps<typeof buttonVariants> {
  /** Dùng kiểu của nút cho phần tử con, ví dụ `Link`. Kèm `disabled` thì liên kết mờ đi và không mở được. */
  asChild?: boolean;
  /** Đang xử lý: giữ nguyên bề rộng, khóa bấm lặp. Không dùng `disabled` để nút không mất tiêu điểm bàn phím. */
  loading?: boolean;
}

export function Button({
  className,
  variant,
  asChild = false,
  loading = false,
  type = "button",
  onClick,
  disabled,
  children,
  ...props
}: ButtonProps) {
  const classes = cn(buttonVariants({ variant }), className);
  if (asChild) {
    return (
      <Slot.Root
        className={classes}
        aria-disabled={disabled || undefined}
        onClick={disabled ? (event: MouseEvent) => event.preventDefault() : onClick}
        {...props}
      >
        {children}
      </Slot.Root>
    );
  }
  const handleClick = (event: MouseEvent<HTMLButtonElement>) => {
    if (loading) {
      event.preventDefault();
      return;
    }
    onClick?.(event);
  };
  return (
    <button
      type={type}
      className={classes}
      disabled={disabled}
      aria-disabled={loading || undefined}
      aria-busy={loading || undefined}
      onClick={handleClick}
      {...props}
    >
      <span className={cn("inline-flex items-center gap-2", loading && "invisible")} aria-hidden={loading || undefined}>
        {children}
      </span>
      {loading && (
        <span className="absolute inset-0 flex items-center justify-center gap-2">
          <LoaderCircle aria-hidden className="size-5 animate-spin" />
          Đang xử lý…
        </span>
      )}
    </button>
  );
}
