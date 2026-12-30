import { type BadgeStatus, StatusBadge } from "@/components/ui/status-badge";
import { isReturned, type ManagedExercise } from "@/lib/exercises";

const styles: Record<ManagedExercise["status"], { status: BadgeStatus; text: string }> = {
  DRAFT: { status: "neutral", text: "Bản nháp" },
  PENDING_REVIEW: { status: "pending", text: "Chờ duyệt" },
  PUBLISHED: { status: "active", text: "Đã công khai" },
  ARCHIVED: { status: "neutral", text: "Đã ẩn" },
};

export function ExerciseStatusBadge({ exercise }: { exercise: ManagedExercise }) {
  if (isReturned(exercise)) {
    return <StatusBadge status="expired">Bị trả lại</StatusBadge>;
  }
  const { status, text } = styles[exercise.status];
  return <StatusBadge status={status}>{text}</StatusBadge>;
}
