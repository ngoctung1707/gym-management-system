import type { ReactNode } from "react";
import { cn } from "@/lib/cn";

/** Một khối xám giữ chỗ, chỉ để nhìn. Bọc trong {@link LoadingRegion} để trình đọc màn hình biết đang tải. */
export function Skeleton({ className }: { className?: string }) {
  return <div aria-hidden className={cn("animate-pulse rounded-sm bg-bg-surface-muted", className)} />;
}

export function LoadingRegion({
  label = "Đang tải",
  className,
  children,
}: {
  label?: string;
  className?: string;
  children: ReactNode;
}) {
  return (
    <div role="status" className={className}>
      <span className="sr-only">{label}</span>
      {children}
    </div>
  );
}

/** Khung giữ chỗ mặc định của một khối nội dung. */
export function BlockSkeleton({ label }: { label?: string }) {
  return (
    <LoadingRegion
      label={label}
      className="flex w-full flex-col items-center gap-3 rounded-lg border border-border-default bg-bg-surface px-6 py-8"
    >
      <Skeleton className="h-4 w-full max-w-80" />
      <Skeleton className="h-4 w-3/4 max-w-60" />
      <Skeleton className="h-4 w-5/6 max-w-70" />
      <Skeleton className="h-18 w-full max-w-80 rounded-md" />
    </LoadingRegion>
  );
}
