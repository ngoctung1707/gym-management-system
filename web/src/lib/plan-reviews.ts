import { queryOptions } from "@tanstack/react-query";
import { getApi, type Schemas } from "@/lib/api";
import type { ExerciseSummary } from "@/lib/exercises";
import { formatNumber } from "@/lib/format";

export type PlanReviewItem = Schemas["PlanReviewItem"];
export type TrainerPlanDetail = Schemas["TrainerPlanDetail"];
export type PlanCheck = Schemas["PlanCheck"];
export type PlanIssue = Schemas["PlanIssue"];

const planReviewsKey = ["plan-reviews"];

export const planReviewsQuery = queryOptions({
  queryKey: planReviewsKey,
  queryFn: ({ signal }) => getApi().request("get", "/trainer/plan-reviews", { signal }),
});

export const trainerPlanQuery = (id: number) =>
  queryOptions({
    queryKey: ["trainer-plan", id],
    queryFn: ({ signal }) => getApi().request("get", "/trainer/workout-plans/{id}", { path: { id }, signal }),
  });

/** Kết quả gắn với đúng bản đã gửi, nên trả lời về muộn của bản cũ không bao giờ hiện cho bản mới. */
export const planCheckQuery = (body: Schemas["TrainerPlanCheckRequest"]) =>
  queryOptions({
    queryKey: ["plan-check", body],
    queryFn: ({ signal }) => getApi().request("post", "/trainer/workout-plans/check", { body, signal }),
  });

export interface EditedExercise {
  exercise: ExerciseSummary;
  target: Target;
  overrideReason: string;
}
export type Target = Pick<
  Schemas["TrainerPlanExercise"],
  "sets" | "repMin" | "repMax" | "durationSeconds" | "restSeconds"
>;
export interface EditedSession {
  templateId: number;
  /** Từ 1, không đổi khi chuyển ngày. */
  order: number;
  name: string;
  dayOfWeek: number;
  exercises: EditedExercise[];
}

export function editedSessionsOf({ plan }: TrainerPlanDetail): EditedSession[] {
  return plan.sessions.map(({ templateId, order, name, dayOfWeek, exercises }) => ({
    templateId,
    order,
    name,
    dayOfWeek,
    exercises: exercises.map(
      ({ exercise, sets, repMin, repMax, durationSeconds, restSeconds, overrideReason }) => ({
        exercise,
        target: { sets, repMin, repMax, durationSeconds, restSeconds },
        overrideReason: overrideReason ?? "",
      }),
    ),
  }));
}

export function toPlanRequest(splitId: number, sessions: readonly EditedSession[]): Schemas["TrainerPlanRequest"] {
  return {
    splitId,
    sessions: sessions.map(({ templateId, dayOfWeek, exercises }) => ({
      templateId,
      dayOfWeek,
      exercises: exercises.map(({ exercise, target, overrideReason }) => ({
        exerciseId: exercise.id,
        sets: target.sets,
        repMin: target.repMin ?? null,
        repMax: target.repMax ?? null,
        durationSeconds: target.durationSeconds ?? null,
        restSeconds: target.restSeconds,
        overrideReason: overrideReason.trim() || null,
      })),
    })),
  };
}

/** Chuyển buổi sang ngày khác. Ngày đó đang có buổi thì hai buổi đổi ngày cho nhau. */
export function moveSession(sessions: readonly EditedSession[], order: number, day: number): EditedSession[] {
  const from = sessions.find((session) => session.order === order)?.dayOfWeek;
  return sessions.map((session) =>
    from === undefined
      ? session
      : session.order === order
        ? { ...session, dayOfWeek: day }
        : session.dayOfWeek === day
          ? { ...session, dayOfWeek: from }
          : session,
  );
}

const DEFAULT_TARGETS: Record<Schemas["MeasurementType"], Target> = {
  REPS: { sets: 3, repMin: 8, repMax: 12, durationSeconds: null, restSeconds: 60 },
  DURATION: { sets: 3, repMin: null, repMax: null, durationSeconds: 30, restSeconds: 45 },
};

/** Đổi sang bài cùng cách ghi thì giữ số hiệp, số lần. Lý do của bài cũ không còn đúng cho bài mới. */
export function editedExerciseOf(exercise: ExerciseSummary, replaced?: EditedExercise): EditedExercise {
  const sameType = replaced?.exercise.measurementType === exercise.measurementType;
  return {
    exercise,
    target: sameType && replaced ? replaced.target : DEFAULT_TARGETS[exercise.measurementType],
    overrideReason: "",
  };
}

export const MAX_EXERCISES = 30;
export const MAX_REASON = 255;

export type TargetField = "sets" | "repMin" | "repMax" | "durationSeconds" | "restSeconds";
export const TARGET_FIELDS: Record<Schemas["MeasurementType"], readonly TargetField[]> = {
  REPS: ["sets", "repMin", "repMax", "restSeconds"],
  DURATION: ["sets", "durationSeconds", "restSeconds"],
};
/** Cùng giới hạn với `TrainerPlanExercise` trong 04-api.yaml. */
export const targetInputs: Record<TargetField, { label: string; min: number; max: number }> = {
  sets: { label: "Số hiệp", min: 1, max: 10 },
  repMin: { label: "Số lần tối thiểu", min: 1, max: 100 },
  repMax: { label: "Số lần tối đa", min: 1, max: 100 },
  durationSeconds: { label: "Thời gian mỗi hiệp (giây)", min: 5, max: 7200 },
  restSeconds: { label: "Nghỉ giữa hiệp (giây)", min: 0, max: 600 },
};

export function toTarget(
  type: Schemas["MeasurementType"],
  form: Record<TargetField, string>,
): { target: Target } | { errors: Partial<Record<TargetField, string>> } {
  const errors: Partial<Record<TargetField, string>> = {};
  const target: Target = { sets: 0, repMin: null, repMax: null, durationSeconds: null, restSeconds: 0 };
  for (const field of TARGET_FIELDS[type]) {
    const { min, max } = targetInputs[field];
    const text = form[field].trim();
    const value = Number(text);
    if (!/^\d+$/.test(text) || value < min || value > max) {
      errors[field] = `Nhập số nguyên từ ${min} đến ${max}`;
    } else {
      target[field] = value;
    }
  }
  if (!errors.repMin && !errors.repMax && (target.repMin ?? 0) > (target.repMax ?? 0)) {
    errors.repMax = "Không được nhỏ hơn số lần tối thiểu";
  }
  return Object.keys(errors).length > 0 ? { errors } : { target };
}

/** `3 hiệp × 8–12 lần`, `3 hiệp × 30 giây`. */
export function targetText({ sets, repMin, repMax, durationSeconds }: Target): string {
  const amount = durationSeconds
    ? `${durationSeconds} giây`
    : repMin === repMax
      ? `${repMax} lần`
      : `${repMin}–${repMax} lần`;
  return `${sets} hiệp × ${amount}`;
}

const SHORT_DAYS = ["T2", "T3", "T4", "T5", "T6", "T7", "CN"];
const LONG_DAYS = ["Thứ Hai", "Thứ Ba", "Thứ Tư", "Thứ Năm", "Thứ Sáu", "Thứ Bảy", "Chủ nhật"];
export const shortDay = (day: number) => SHORT_DAYS[day - 1];
export const longDay = (day: number) => LONG_DAYS[day - 1];

export const genderText: Record<Schemas["Gender"], string> = { MALE: "Nam", FEMALE: "Nữ" };

/** Tên trung tính như trên ứng dụng, chỉ nói số nào đã tới ngưỡng nào (NFR-04). */
export function findingTitle({ type, thresholdValue }: Schemas["BodyFinding"]): string {
  const threshold = formatNumber(thresholdValue);
  switch (type) {
    case "HIGH_BMI":
      return `BMI từ ngưỡng ${threshold}`;
    case "HIGH_BODY_FAT":
      return `% mỡ từ ngưỡng ${threshold}`;
    case "HIGH_VISCERAL_FAT":
      return `Mỡ nội tạng từ ngưỡng ${threshold}`;
    case "LOW_MUSCLE_MASS":
      return `Khối cơ xương dưới ${threshold} % chuẩn`;
  }
}

export function findingValue({ type, measuredValue }: Schemas["BodyFinding"]): string {
  const percent = type === "HIGH_BODY_FAT" || type === "LOW_MUSCLE_MASS";
  return formatNumber(measuredValue) + (percent ? " %" : "");
}

/** Hai cảnh báo mà PT được giữ bài nếu ghi lý do. */
export const needsReason = ({ code }: PlanIssue) => code === "CONTRAINDICATED" || code === "IMPACT_TOO_HIGH";

/** Lý do chọn nhanh khi trả lại. Kèm lời nhắn thì nối sau dấu hai chấm. */
export const REJECT_REASONS = ["Chỉ số đã cũ", "Quá sức", "Không hợp chấn thương", "Khác"] as const;
export type RejectReason = (typeof REJECT_REASONS)[number];

export function toRejectReason(picked: RejectReason, message: string): { reason: string } | { error: string } {
  const text = message.trim().replace(/\s+/g, " ");
  if (picked === "Khác" && text.length < 3) {
    return { error: "Hãy viết lý do để học viên biết cần sửa gì" };
  }
  const reason = picked === "Khác" ? text : text ? `${picked}: ${text}` : picked;
  return reason.length > MAX_REASON
    ? { error: `Lời nhắn dài quá ${reason.length - MAX_REASON} ký tự` }
    : { reason };
}
