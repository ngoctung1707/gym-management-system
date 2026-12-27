import { Clock } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "@/lib/cn";

const styles = {
  active: { box: "bg-status-active-bg text-status-active-fg", dot: "bg-status-active-fg" },
  upcoming: { box: "bg-status-upcoming-bg text-status-upcoming-fg", dot: "bg-status-upcoming-fg" },
  pending: { box: "bg-status-pending-bg text-status-pending-fg", dot: "bg-status-pending-fg" },
  /** Sắp hết hạn: cùng màu với `pending`, thay chấm bằng đồng hồ. */
  expiring: { box: "bg-status-pending-bg text-status-pending-fg", dot: null },
  expired: { box: "bg-status-expired-bg text-status-expired-fg", dot: "bg-status-expired-fg" },
  paused: { box: "bg-status-paused-bg text-status-paused-fg", dot: "bg-status-paused-fg" },
  neutral: { box: "bg-status-neutral-bg text-status-neutral-fg", dot: "bg-status-neutral-fg" },
} as const;

export type BadgeStatus = keyof typeof styles;

/** Trạng thái luôn có chữ, không chỉ phân biệt bằng màu. */
export function StatusBadge({ status, children }: { status: BadgeStatus; children: ReactNode }) {
  const { box, dot } = styles[status];
  return (
    <span className={cn("inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 type-label-badge", box)}>
      {dot ? (
        <span aria-hidden className={cn("size-1.5 rounded-full", dot)} />
      ) : (
        <Clock aria-hidden className="size-3" />
      )}
      {children}
    </span>
  );
}
