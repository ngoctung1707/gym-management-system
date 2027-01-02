import { Check, CircleX, TriangleAlert } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { FormError } from "@/components/ui/form-error";
import type { Schemas } from "@/lib/api";
import { describeError } from "@/lib/api";
import type { PlanCheck } from "@/lib/plan-reviews";

const groups: readonly { severity: Schemas["IssueSeverity"]; title: string; tone: string }[] = [
  { severity: "BLOCKING", title: "Phải sửa", tone: "text-status-expired-fg" },
  { severity: "NEEDS_REASON", title: "Cần ghi lý do nếu giữ", tone: "text-status-expired-fg" },
  { severity: "WARNING", title: "Nên xem lại", tone: "text-status-pending-fg" },
];

export function PlanCheckCard({
  check,
  checking,
  error,
  onRetry,
}: {
  check: PlanCheck;
  checking: boolean;
  error: unknown;
  onRetry: () => void;
}) {
  return (
    <Card aria-labelledby="da-kiem-tra" aria-busy={checking}>
      <h2 id="da-kiem-tra" className="type-web-h3">
        Hệ thống đã kiểm tra
      </h2>
      <p role="status" className="text-text-secondary">
        {checking ? "Đang kiểm tra…" : error ? "" : check.canSave ? "Duyệt được" : "Chưa duyệt được"}
      </p>
      {error !== null && !checking && (
        <>
          <FormError message={`Chưa kiểm tra được bản đang sửa. ${describeError(error)}`} />
          <Button variant="secondary" className="self-start" onClick={onRetry}>
            Kiểm tra lại
          </Button>
        </>
      )}
      {check.issues.length === 0 && !checking && error === null && (
        <p className="flex items-start gap-2">
          <Check aria-hidden className="size-5 shrink-0 text-status-active-fg" />
          Không có cảnh báo nào.
        </p>
      )}
      {groups.map(({ severity, title, tone }) => {
        const issues = check.issues.filter((issue) => issue.severity === severity);
        const Icon = severity === "WARNING" ? TriangleAlert : CircleX;
        return (
          issues.length > 0 && (
            <section key={severity} className="flex flex-col gap-1">
              <h3 className="type-body-m-strong">{title}</h3>
              <ul className="flex flex-col gap-1">
                {issues.map(({ code, sessionOrder, exerciseId, message }) => (
                  <li key={`${code}-${sessionOrder}-${exerciseId}`} className="flex items-start gap-2">
                    <Icon aria-hidden className={`size-5 shrink-0 ${tone}`} />
                    <span className="min-w-0 break-words">{message}</span>
                  </li>
                ))}
              </ul>
            </section>
          )
        );
      })}
    </Card>
  );
}
