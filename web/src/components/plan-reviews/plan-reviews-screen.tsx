"use client";

import { useQuery } from "@tanstack/react-query";
import { ClipboardCheck, Search } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { TextField } from "@/components/ui/text-field";
import { formatMoment } from "@/lib/exercises";
import { type PlanReviewItem, planReviewsQuery } from "@/lib/plan-reviews";

/** TP-01. */
export function PlanReviewsScreen() {
  // Học viên có thể gửi lúc đang mở màn khác: vào lại là tải lại.
  const reviews = useQuery({ ...planReviewsQuery, refetchOnMount: "always" });
  const [text, setText] = useState("");
  if (!reviews.data) {
    return (
      <Page title="Kế hoạch chờ duyệt">
        {reviews.isError ? (
          <ErrorState
            title="Chưa tải được danh sách chờ duyệt"
            error={reviews.error}
            onRetry={() => void reviews.refetch()}
            retrying={reviews.isFetching}
          />
        ) : (
          <BlockSkeleton label="Đang tải danh sách chờ duyệt" />
        )}
      </Page>
    );
  }
  const query = searchable(text.trim());
  const found = reviews.data.filter(({ member }) => searchable(`${member.fullName} ${member.memberCode}`).includes(query));
  return (
    <Page title="Kế hoạch chờ duyệt">
      {reviews.data.length === 0 ? (
        <EmptyState
          icon={ClipboardCheck}
          title="Không còn kế hoạch nào chờ duyệt"
          description="Bạn đã xử lý hết. Kế hoạch mới của học viên sẽ hiện ở đây."
        />
      ) : (
        <>
          <div className="flex flex-wrap items-end justify-between gap-3">
            <p className="type-body-m-strong">{reviews.data.length} kế hoạch đang chờ</p>
            <div className="w-full sm:w-80">
              <TextField
                label="Tìm học viên"
                type="search"
                autoComplete="off"
                maxLength={120}
                placeholder="Tên hoặc mã hội viên"
                value={text}
                onChange={(event) => setText(event.target.value)}
              />
            </div>
          </div>
          {found.length > 0 ? (
            <ReviewTable items={found} />
          ) : (
            <EmptyState icon={Search} title="Không tìm thấy học viên" description="Hãy thử tên hoặc mã khác." />
          )}
        </>
      )}
    </Page>
  );
}

function ReviewTable({ items }: { items: readonly PlanReviewItem[] }) {
  const cell = "px-4 py-3 align-top";
  return (
    <div
      role="region"
      aria-label="Kế hoạch chờ duyệt"
      tabIndex={0}
      className="relative overflow-x-auto rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
    >
      <table className="w-full min-w-220 text-left">
        <thead className="bg-bg-surface-muted type-body-m-strong text-text-secondary">
          <tr>
            {["Học viên", "Mục tiêu", "Kiểu lịch", "Gửi lúc", "Cảnh báo"].map((heading) => (
              <th key={heading} scope="col" className={cell}>
                {heading}
              </th>
            ))}
            <th scope="col" className={cell}>
              <span className="sr-only">Thao tác</span>
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-border-default">
          {items.map(({ planId, member, goalName, splitName, sessionsPerWeek, submittedAt, warnings }) => (
            <tr key={planId}>
              <th scope="row" className={`${cell} max-w-60 min-w-40 break-words`}>
                <span className="block type-body-m-strong">{member.fullName}</span>
                <span className="block type-body-m text-text-secondary">{member.memberCode}</span>
              </th>
              <td className={cell}>{goalName}</td>
              <td className={cell}>{`${splitName}, ${sessionsPerWeek} buổi/tuần`}</td>
              <td className={`${cell} whitespace-nowrap`}>{formatMoment(submittedAt)}</td>
              <td className={`${cell} max-w-80`}>
                {warnings.length > 0 ? (
                  <ul className="flex flex-col gap-1">
                    {warnings.map((warning) => (
                      <li key={warning}>{warning}</li>
                    ))}
                  </ul>
                ) : (
                  <span className="text-text-secondary">Không có</span>
                )}
              </td>
              <td className="px-4 py-3 text-right align-middle whitespace-nowrap">
                <Button asChild variant="ghost">
                  <Link href={`/trainer/plans/${planId}`} aria-label={`Xem kế hoạch của ${member.fullName}`}>
                    Xem
                  </Link>
                </Button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Bỏ dấu để gõ "pham an" vẫn thấy "Phạm An". */
function searchable(text: string) {
  return text.normalize("NFD").replace(/\p{Diacritic}/gu, "").replace(/đ/gi, "d").toLowerCase();
}
