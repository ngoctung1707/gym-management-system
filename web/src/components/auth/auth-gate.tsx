"use client";

import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { type ReactNode, Suspense, useEffect } from "react";
import { ErrorState } from "@/components/ui/state-block";
import { useAuth } from "@/lib/auth/auth-provider";
import { type Area, decide } from "@/lib/auth/routing";
import { GateSkeleton } from "./gate-skeleton";

/**
 * Chỉ dựng nội dung khi đã biết chắc người dùng được xem khu vực này. Kiểm tra chạy ở trình duyệt vì access token nằm
 * trong bộ nhớ; dữ liệu do backend bảo vệ.
 */
export function AuthGate({ area, children }: { area: Area; children: ReactNode }) {
  return (
    <Suspense fallback={<GateSkeleton area={area} />}>
      <Gate area={area}>{children}</Gate>
    </Suspense>
  );
}

function Gate({ area, children }: { area: Area; children: ReactNode }) {
  const { state, mustChangePassword, loggedOutByUser, restoreError, restoring, restore } = useAuth();
  const router = useRouter();
  const pathname = usePathname();
  const search = useSearchParams();

  const query = search.toString();
  const here = area === "guest" || area === "password" ? search.get("next") : pathname + (query && `?${query}`);
  const decision = decide(area, {
    state,
    mustChangePassword,
    returnTo: loggedOutByUser ? null : here,
  });

  const waiting = state.status === "unknown";
  useEffect(() => {
    if (waiting) {
      void restore();
    }
  }, [waiting, restore]);

  const target = decision.kind === "redirect" ? decision.to : null;
  useEffect(() => {
    if (target) {
      router.replace(target);
    }
  }, [target, router]);

  if (decision.kind === "allow") {
    return children;
  }
  if (waiting && restoreError) {
    return (
      <main className="mx-auto flex w-full max-w-128 flex-1 items-center p-4">
        <ErrorState title="Chưa kết nối được" error={restoreError} onRetry={restore} retrying={restoring} />
      </main>
    );
  }
  return <GateSkeleton area={area} />;
}
