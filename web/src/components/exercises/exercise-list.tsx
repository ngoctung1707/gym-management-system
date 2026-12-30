"use client";

import type { UseQueryResult } from "@tanstack/react-query";
import { BicepsFlexed } from "lucide-react";
import type { ReactNode } from "react";
import { Button } from "@/components/ui/button";
import { Pager } from "@/components/ui/pager";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { cn } from "@/lib/cn";
import { type ExerciseSummary, isReturned, levelText, type ManagedExercise } from "@/lib/exercises";
import { ExerciseStatusBadge } from "./exercise-status";

interface PageOf<Item> {
  items: Item[];
  page: number;
  totalPages: number;
}

interface ListProps<Item> {
  list: UseQueryResult<PageOf<Item>>;
  page: number;
  onPage: (page: number) => void;
  empty: { title: string; description: string; action?: ReactNode };
  showTraceId?: boolean;
  onView: (item: Item) => void;
}

/** Bài đã công khai, chỉ xem. */
export function LibraryList(props: ListProps<ExerciseSummary>) {
  return <ExerciseList {...props} columns={[]} summaryOf={(item) => item} />;
}

export function ManagedList({
  showAuthor = false,
  onEdit,
  ...props
}: ListProps<ManagedExercise> & { showAuthor?: boolean; onEdit: (item: ManagedExercise) => void }) {
  return (
    <ExerciseList
      {...props}
      summaryOf={({ detail }) => detail.summary}
      columns={[
        ...(showAuthor ? [{ heading: "Người đăng", cell: (item: ManagedExercise) => item.createdByName }] : []),
        {
          heading: "Trạng thái",
          cell: (item: ManagedExercise) => (
            <>
              <ExerciseStatusBadge exercise={item} />
              {isReturned(item) && <p className="mt-1 break-words text-text-secondary">{item.reviewNote}</p>}
              {item.duplicateOf.length > 0 && <p className="mt-1 text-text-secondary">Trùng tên bài khác</p>}
            </>
          ),
        },
      ]}
      actions={(item) =>
        item.canEdit && (
          <Button variant="ghost" aria-label={`Sửa ${item.detail.summary.name}`} onClick={() => onEdit(item)}>
            Sửa
          </Button>
        )
      }
    />
  );
}

function ExerciseList<Item>({
  list,
  page,
  onPage,
  empty,
  showTraceId,
  onView,
  summaryOf,
  columns,
  actions,
}: ListProps<Item> & {
  summaryOf: (item: Item) => ExerciseSummary;
  columns: { heading: string; cell: (item: Item) => ReactNode }[];
  actions?: (item: Item) => ReactNode;
}) {
  if (list.isError) {
    return (
      <ErrorState
        title="Chưa tải được danh sách bài tập"
        error={list.error}
        onRetry={() => void list.refetch()}
        retrying={list.isFetching}
        showTraceId={showTraceId}
      />
    );
  }
  if (!list.data) {
    return <BlockSkeleton label="Đang tải danh sách bài tập" />;
  }
  if (list.data.items.length === 0 && page === 0) {
    return <EmptyState icon={BicepsFlexed} {...empty} />;
  }
  // Khung cuộn cần `relative`: chữ `sr-only` trong bảng định vị tuyệt đối, thoát ra ngoài sẽ kéo rộng cả trang ở màn hẹp.
  const cell = "px-4 py-3 align-top";
  const headings = ["Bài tập", "Cơ chính", "Thiết bị", "Độ khó", ...columns.map(({ heading }) => heading)];
  return (
    <>
      <div
        role="region"
        aria-label="Danh sách bài tập"
        aria-busy={list.isPlaceholderData}
        tabIndex={0}
        className="relative overflow-x-auto rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
      >
        <table className="w-full min-w-220 text-left">
          <thead className="bg-bg-surface-muted type-body-m-strong text-text-secondary">
            <tr>
              {headings.map((heading) => (
                <th key={heading} scope="col" className={cn(cell, "whitespace-nowrap")}>
                  {heading}
                </th>
              ))}
              <th scope="col" className={cell}>
                <span className="sr-only">Thao tác</span>
              </th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border-default">
            {list.data.items.map((item) => {
              const summary = summaryOf(item);
              return (
                <tr key={summary.id}>
                  <th scope="row" className={cn(cell, "max-w-80 min-w-48 break-words")}>
                    <span className="block type-body-m-strong">{summary.name}</span>
                    <span className="block type-body-m text-text-secondary">{summary.nameVi}</span>
                  </th>
                  <td className={cn(cell, "max-w-60")}>{summary.primaryMuscles.map(({ name }) => name).join(", ")}</td>
                  <td className={cn(cell, "max-w-60 break-words")}>{summary.equipmentNames.join(", ") || "Không cần"}</td>
                  <td className={cn(cell, "whitespace-nowrap")}>{levelText[summary.difficulty]}</td>
                  {columns.map((column) => (
                    <td key={column.heading} className={cn(cell, "max-w-60")}>
                      {column.cell(item)}
                    </td>
                  ))}
                  <td className="px-4 py-3 text-right align-middle whitespace-nowrap">
                    <Button variant="ghost" aria-label={`Xem ${summary.name}`} onClick={() => onView(item)}>
                      Xem
                    </Button>
                    {actions?.(item)}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      <Pager page={page} result={list.data} busy={list.isPlaceholderData} onChange={onPage} />
    </>
  );
}
