import type { LucideIcon } from "lucide-react";
import type { ComponentProps } from "react";
import { cn } from "@/lib/cn";

interface IconButtonProps extends Omit<ComponentProps<"button">, "children" | "aria-label"> {
  icon: LucideIcon;
  /** Nhãn cho trình đọc màn hình, bắt buộc vì nút không có chữ. */
  label: string;
}

export function IconButton({ icon: Icon, label, className, type = "button", ...props }: IconButtonProps) {
  return (
    <button
      type={type}
      aria-label={label}
      className={cn(
        "inline-flex size-12 shrink-0 cursor-pointer items-center justify-center rounded-full text-icon-default hover:bg-bg-surface-muted disabled:bg-transparent aria-disabled:bg-transparent",
        className,
      )}
      {...props}
    >
      <Icon aria-hidden className="size-6" />
    </button>
  );
}
