"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { ScanFace } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { StatusBadge } from "@/components/ui/status-badge";
import { TextField } from "@/components/ui/text-field";
import { ApiError, describeError } from "@/lib/api";
import { useAuth } from "@/lib/auth/auth-provider";
import {
  CHECK_IN_TOPIC,
  type CheckInFeedItem,
  checkInListQuery,
  type CheckInResult,
  checkInsKey,
  checkInSummaryQuery,
  resultText,
  sourceText,
} from "@/lib/check-ins";
import { cn } from "@/lib/cn";
import { formatNumber, formatTime } from "@/lib/format";
import { useTopic } from "@/lib/realtime";

const results: readonly { label: string; value: CheckInResult | null }[] = [
  { label: "Tất cả", value: null },
  { label: "Đã vào", value: "ACCEPTED" },
  { label: "Bị từ chối", value: "REJECTED" },
];

/** AD-04. Tin trên kênh chỉ là hiệu lệnh tải lại, nên danh sách luôn đúng với bộ lọc và trang đang xem. */
export function CheckInsScreen() {
  const [date, setDate] = useState("");
  const [result, setResult] = useState<CheckInResult | null>(null);
  const [page, setPage] = useState(0);
  const queryClient = useQueryClient();
  const reload = () => void queryClient.invalidateQueries({ queryKey: checkInsKey });
  const live = useTopic(CHECK_IN_TOPIC, reload, reload);
  const summary = useQuery(checkInSummaryQuery(live));
  const list = useQuery(checkInListQuery({ date, result, page }, live));
  const { state } = useAuth();
  const canManageKiosks = state.status === "signedIn" && state.user.permissions.includes("kiosk:manage");

  return (
    <Page title="Check-in trực tiếp">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <p role="status" className="text-text-secondary">
          {live ? "Đang cập nhật trực tiếp" : "Chưa có kết nối trực tiếp, tự tải lại mỗi 10 giây"}
        </p>
        {canManageKiosks && (
          <Button asChild variant="secondary">
            <Link href="/admin/kiosks">Thiết bị Kiosk</Link>
          </Button>
        )}
      </div>
      {summary.isError && !summary.data ? (
        <FormError
          message={`Chưa tải được số liệu. ${describeError(summary.error)}`}
          traceId={summary.error instanceof ApiError ? summary.error.traceId : null}
        />
      ) : (
        <div className="grid gap-4 sm:grid-cols-3">
          <Metric label="Lượt vào hôm nay" value={summary.data?.todayCount} />
          <Metric label="Check-in trong 2 giờ qua" value={summary.data?.lastTwoHoursCount} />
          <Metric label="Bị từ chối hôm nay" value={summary.data?.rejectedTodayCount} />
        </div>
      )}
      <div className="flex flex-wrap items-end justify-between gap-4">
        <FilterButtons
          label="Lọc theo kết quả"
          options={results}
          value={result}
          onChange={(value) => {
            setResult(value);
            setPage(0);
          }}
        />
        <TextField
          label="Ngày"
          type="date"
          helper="Để trống là hôm nay"
          className="w-full sm:w-56"
          value={date}
          onChange={(event) => {
            setDate(event.target.value);
            setPage(0);
          }}
        />
      </div>
      {list.isError && !list.data ? (
        <ErrorState
          title="Chưa tải được nhật ký check-in"
          error={list.error}
          onRetry={() => void list.refetch()}
          retrying={list.isFetching}
          showTraceId
        />
      ) : !list.data ? (
        <BlockSkeleton label="Đang tải nhật ký check-in" />
      ) : list.data.totalItems === 0 ? (
        <EmptyState
          icon={ScanFace}
          title="Chưa có lượt check-in nào"
          description={
            date || result ? "Hãy chọn ngày hoặc kết quả khác." : "Lượt check-in ở Kiosk sẽ tự hiện ở đây."
          }
        />
      ) : (
        <>
          <CheckInTable items={list.data.items} stale={list.isPlaceholderData} />
          {(list.data.totalPages > 1 || page > 0) && (
            <nav aria-label="Phân trang" className="flex flex-wrap items-center gap-3">
              <Button
                variant="secondary"
                disabled={page === 0 || list.isPlaceholderData}
                onClick={() => setPage(page - 1)}
              >
                Mới hơn
              </Button>
              <p>
                Trang {list.data.page + 1}/{list.data.totalPages}
              </p>
              <Button
                variant="secondary"
                disabled={page + 1 >= list.data.totalPages || list.isPlaceholderData}
                onClick={() => setPage(page + 1)}
              >
                Cũ hơn
              </Button>
            </nav>
          )}
        </>
      )}
    </Page>
  );
}

function Metric({ label, value }: { label: string; value: number | undefined }) {
  return (
    <Card aria-label={label}>
      <p className="text-text-secondary">{label}</p>
      <p className="type-web-h1">{value === undefined ? "…" : formatNumber(value)}</p>
    </Card>
  );
}

function CheckInTable({ items, stale }: { items: CheckInFeedItem[]; stale: boolean }) {
  const cell = "px-4 py-3";
  return (
    <div
      role="region"
      aria-label="Nhật ký check-in"
      aria-busy={stale}
      tabIndex={0}
      className="overflow-x-auto rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
    >
      <table className="w-full min-w-180 text-left">
        <thead className="bg-bg-surface-muted type-body-m-strong text-text-secondary">
          <tr>
            {["Giờ", "Hội viên", "Kết quả", "Cách check-in"].map((heading) => (
              <th key={heading} scope="col" className={cn(cell, "whitespace-nowrap")}>
                {heading}
              </th>
            ))}
          </tr>
        </thead>
        <tbody className="divide-y divide-border-default">
          {items.map((item, index) => (
            <tr key={`${item.occurredAt} ${item.member?.memberId} ${index}`}>
              <td className={cn(cell, "whitespace-nowrap")}>{formatTime(new Date(item.occurredAt))}</td>
              <td className={cn(cell, "max-w-80 min-w-48 break-words")}>
                {item.member ? (
                  <>
                    <p className="type-body-m-strong">{item.member.fullName}</p>
                    <p className="text-text-secondary">
                      {[item.member.memberCode, item.member.phone].filter(Boolean).join(" · ")}
                    </p>
                  </>
                ) : (
                  <span className="text-text-secondary">Không rõ</span>
                )}
              </td>
              <td className={cell}>
                <StatusBadge status={item.result === "ACCEPTED" ? "active" : "expired"}>{resultText(item)}</StatusBadge>
              </td>
              <td className={cn(cell, "max-w-80 break-words")}>{sourceText(item)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
