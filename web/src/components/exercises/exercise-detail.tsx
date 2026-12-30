"use client";

import { useQuery } from "@tanstack/react-query";
import type { ReactNode } from "react";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/state-block";
import {
  categoryText,
  type ExerciseDetail,
  exerciseQuery,
  formatMoment,
  impactText,
  isReturned,
  levelText,
  type ManagedExercise,
  measurementText,
  mechanicText,
  regionText,
} from "@/lib/exercises";
import { DuplicateLinks } from "./duplicate-links";
import { ExerciseImage, UploadedVideo, YoutubeButton } from "./exercise-media";
import { ExerciseStatusBadge } from "./exercise-status";

/** Chi tiết bài trong danh sách quản lý, có trạng thái, người đăng và bài trùng tên. */
export function ManagedExerciseDialog({
  exercise,
  actions,
  busy = false,
  children,
  onClose,
}: {
  exercise: ManagedExercise;
  actions?: ReactNode;
  busy?: boolean;
  children?: ReactNode;
  onClose: () => void;
}) {
  const { detail, submittedAt, reviewedByName, reviewedAt, duplicateOf } = exercise;
  return (
    <Dialog
      open
      wide
      onOpenChange={(open) => !open && !busy && onClose()}
      title={detail.summary.name}
      description={detail.summary.nameVi}
      actions={
        <>
          <Button variant="secondary" disabled={busy} onClick={onClose}>
            Đóng
          </Button>
          {actions}
        </>
      }
    >
      {children}
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
        <ExerciseStatusBadge exercise={exercise} />
        <p className="text-text-secondary">
          {[
            `Người đăng: ${exercise.createdByName}`,
            exercise.status === "PENDING_REVIEW" && submittedAt && `gửi lúc ${formatMoment(submittedAt)}`,
            exercise.status !== "PENDING_REVIEW" &&
              reviewedByName &&
              reviewedAt &&
              `${reviewedByName} xem lúc ${formatMoment(reviewedAt)}`,
          ]
            .filter(Boolean)
            .join(" · ")}
        </p>
      </div>
      {isReturned(exercise) && (
        <p className="rounded-md bg-status-pending-bg px-4 py-3 break-words">
          <span className="type-body-m-strong">Lý do trả lại:</span> {exercise.reviewNote}
        </p>
      )}
      {duplicateOf.length > 0 && (
        <div className="rounded-md bg-status-pending-bg px-4 pt-3">
          <p className="type-body-m-strong">Trùng tên với bài khác</p>
          <DuplicateLinks items={duplicateOf} />
        </div>
      )}
      <ExerciseContent detail={detail} />
    </Dialog>
  );
}

/** Chi tiết theo mã bài: bài trong thư viện chung, hoặc mở từ liên kết. */
export function ExerciseDialog({
  id,
  showTraceId = false,
  onClose,
}: {
  id: number;
  showTraceId?: boolean;
  onClose: () => void;
}) {
  const exercise = useQuery(exerciseQuery(id));
  return (
    <Dialog
      open
      wide
      onOpenChange={(open) => !open && onClose()}
      title={exercise.data?.summary.name ?? "Chi tiết bài tập"}
      description={exercise.data?.summary.nameVi}
      actions={
        <Button variant="secondary" onClick={onClose}>
          Đóng
        </Button>
      }
    >
      {exercise.data ? (
        <ExerciseContent detail={exercise.data} />
      ) : exercise.isError ? (
        <ErrorState
          title="Chưa mở được bài tập"
          error={exercise.error}
          onRetry={() => void exercise.refetch()}
          retrying={exercise.isFetching}
          showTraceId={showTraceId}
        />
      ) : (
        <BlockSkeleton label="Đang tải bài tập" />
      )}
    </Dialog>
  );
}

function ExerciseContent({ detail }: { detail: ExerciseDetail }) {
  const { summary, videoSource, videoUrl } = detail;
  const names = (items: readonly { name: string }[]) => items.map(({ name }) => name).join(", ");
  const facts: [string, string][] = [
    ["Loại bài", categoryText[summary.category]],
    ...(summary.mechanic ? [["Loại động tác", mechanicText[summary.mechanic]] as [string, string]] : []),
    ["Độ khó", levelText[summary.difficulty]],
    ["Mức va đập", impactText[summary.impactLevel]],
    ["Cách ghi", measurementText[summary.measurementType] + (detail.perSide ? ", tính mỗi bên" : "")],
    ["Cơ chính", names(summary.primaryMuscles)],
    ["Cơ phụ", names(detail.secondaryMuscles) || "Không"],
    ["Thiết bị", summary.equipmentNames.join(", ") || "Không cần"],
    ["Chống chỉ định", detail.contraindications.map((region) => regionText[region]).join(", ") || "Không ghi"],
  ];
  return (
    <>
      <dl className="grid gap-x-6 gap-y-3 sm:grid-cols-2">
        {facts.map(([term, text]) => (
          <div key={term} className="min-w-0">
            <dt className="text-text-secondary">{term}</dt>
            <dd className="break-words">{text}</dd>
          </div>
        ))}
      </dl>
      <section className="flex flex-col gap-1">
        <h3 className="type-body-m-strong">Hướng dẫn</h3>
        <p className="break-words whitespace-pre-line">{detail.instructions}</p>
      </section>
      {summary.imageUrl && <ExerciseImage url={summary.imageUrl} name={summary.name} />}
      {videoUrl && videoSource === "UPLOAD" && <UploadedVideo url={videoUrl} name={summary.name} />}
      {videoUrl && videoSource === "YOUTUBE" && <YoutubeButton url={videoUrl} />}
      {!videoUrl && <p className="text-text-secondary">Bài này chưa có video.</p>}
    </>
  );
}
