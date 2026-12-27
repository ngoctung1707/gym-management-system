import { LoadingRegion, Skeleton } from "@/components/ui/skeleton";
import type { Area } from "@/lib/auth/routing";

/** Khung giữ chỗ trong lúc khôi phục phiên. Không có chữ nào của khu vực cần đăng nhập. */
export function GateSkeleton({ area }: { area: Area }) {
  if (area === "guest" || area === "password") {
    return (
      <LoadingRegion className="mx-auto flex w-full max-w-128 flex-1 flex-col justify-center gap-5 p-4">
        <div className="flex flex-col gap-5 rounded-xl border border-border-default bg-bg-surface p-6 sm:p-10">
          <Skeleton className="h-8 w-40" />
          <Skeleton className="h-12 w-full rounded-md" />
          <Skeleton className="h-12 w-full rounded-md" />
          <Skeleton className="h-12 w-full rounded-md" />
        </div>
      </LoadingRegion>
    );
  }
  return (
    <LoadingRegion className="flex flex-1">
      <div className="hidden w-62 shrink-0 flex-col gap-4 border-r border-border-default bg-bg-surface px-4 py-6 lg:flex">
        <Skeleton className="h-8 w-36" />
        <Skeleton className="mt-4 h-12 w-full rounded-md" />
        <Skeleton className="h-12 w-full rounded-md" />
      </div>
      <div className="flex min-w-0 flex-1 flex-col">
        <div className="flex h-18 items-center border-b border-border-default bg-bg-surface px-4 lg:px-8">
          <Skeleton className="h-6 w-48" />
        </div>
        <div className="flex flex-col gap-4 p-4 lg:p-8">
          <Skeleton className="h-24 w-full rounded-lg bg-bg-surface" />
          <Skeleton className="h-48 w-full rounded-lg bg-bg-surface" />
        </div>
      </div>
    </LoadingRegion>
  );
}
