import { type LucideIcon, Sparkles, TriangleAlert } from "lucide-react";
import type { ReactNode } from "react";
import { ApiError, describeError } from "@/lib/api";
import { cn } from "@/lib/cn";
import { Button } from "./button";

function StateBlock({
  icon: Icon,
  tone,
  title,
  children,
  action,
}: {
  icon: LucideIcon;
  tone: string;
  title: string;
  children?: ReactNode;
  action?: ReactNode;
}) {
  return (
    <div className="flex w-full flex-col items-center gap-3 rounded-lg border border-border-default bg-bg-surface px-6 py-8 text-center">
      <span className={cn("flex size-14 items-center justify-center rounded-full", tone)}>
        <Icon aria-hidden className="size-6" />
      </span>
      <h2 className="type-web-h3">{title}</h2>
      {children}
      {action}
    </div>
  );
}

/** Không có dữ liệu: một câu giải thích và nhiều nhất một nút hành động. */
export function EmptyState({
  icon = Sparkles,
  title,
  description,
  action,
}: {
  icon?: LucideIcon;
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <StateBlock icon={icon} tone="bg-brand-subtle text-icon-brand" title={title} action={action}>
      <p className="max-w-md text-text-secondary">{description}</p>
    </StateBlock>
  );
}

/** Không tải được. `showTraceId` chỉ bật ở web Admin (06 mục 2). */
export function ErrorState({
  title = "Chưa tải được dữ liệu",
  error,
  onRetry,
  retrying = false,
  showTraceId = false,
}: {
  title?: string;
  error: unknown;
  onRetry: () => void;
  retrying?: boolean;
  showTraceId?: boolean;
}) {
  const traceId = showTraceId && error instanceof ApiError ? error.traceId : null;
  return (
    <div role="alert" className="w-full">
      <StateBlock
        icon={TriangleAlert}
        tone="bg-status-expired-bg text-status-expired-fg"
        title={title}
        action={
          <Button variant="secondary" loading={retrying} onClick={onRetry}>
            Thử lại
          </Button>
        }
      >
        <p className="max-w-md text-text-secondary">{describeError(error)}</p>
        {traceId && <TraceId value={traceId} />}
      </StateBlock>
    </div>
  );
}

export function TraceId({ value }: { value: string }) {
  return (
    <p className="type-caption text-text-secondary">
      Mã tra cứu: <span className="break-all select-all">{value}</span>
    </p>
  );
}
