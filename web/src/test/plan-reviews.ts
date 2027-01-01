import type { PlanCheck, PlanIssue, PlanReviewItem, TrainerPlanDetail } from "@/lib/plan-reviews";
import { managedExercise } from "./exercises";

const member = { memberId: 7, memberCode: "GYM0007", fullName: "Phạm An", phone: null, avatarUrl: null };

export const planExercise = (id: number, name: string, over: object = {}) => ({
  exercise: managedExercise({ summary: { id, name, nameVi: `Bài ${id}` } }).detail.summary,
  order: 1,
  sets: 3,
  repMin: 8,
  repMax: 10,
  durationSeconds: null,
  restSeconds: 90,
  overrideReason: null,
  ...over,
});

export const okCheck: PlanCheck = { canSave: true, issues: [], estimatedMinutes: [41, 38] };
export const issue = (over: Partial<PlanIssue>): PlanIssue => ({
  severity: "WARNING",
  code: "MEASUREMENT_STALE",
  sessionOrder: null,
  exerciseId: null,
  message: "Chỉ số cơ thể đã quá 90 ngày, nên đo lại",
  ...over,
});

/** Hai buổi thứ Hai, thứ Năm; rảnh thứ Hai, Ba, Năm, Bảy. */
export function trainerPlan(over: Partial<TrainerPlanDetail> = {}, status = "PENDING_REVIEW"): TrainerPlanDetail {
  return {
    plan: {
      summary: {
        id: 31,
        goal: { id: 2, code: "MUSCLE_GAIN", name: "Tăng cơ" },
        splitName: "Trên – Dưới",
        status: status as TrainerPlanDetail["plan"]["summary"]["status"],
        generatedBy: "AI",
        sessionsPerWeek: 2,
        maxSessionMinutes: 60,
        totalWeeks: 8,
        createdAt: "2030-03-04T01:12:00Z",
      },
      basedOnMeasuredAt: "2030-03-01T01:00:00Z",
      measurementStale: false,
      disclaimer: "Kế hoạch chỉ để tham khảo.",
      sessions: [
        {
          id: 1,
          templateId: 11,
          order: 1,
          dayOfWeek: 1,
          name: "Thân trên",
          estimatedMinutes: 41,
          exercises: [planExercise(101, "Bench Press"), planExercise(102, "Face Pull", { order: 2 })],
        },
        {
          id: 2,
          templateId: 12,
          order: 2,
          dayOfWeek: 4,
          name: "Thân dưới",
          estimatedMinutes: 38,
          exercises: [planExercise(201, "Goblet Squat")],
        },
      ],
    },
    splitId: 5,
    member,
    gender: "MALE",
    age: 27,
    trainingProfile: {
      goal: { id: 2, code: "MUSCLE_GAIN", name: "Tăng cơ" },
      level: "INTERMEDIATE",
      availableDays: [1, 2, 4, 6],
      maxSessionMinutes: 60,
      injuredRegions: ["SHOULDER"],
      focusMuscleGroups: [],
      note: "Đau vai phải nhẹ",
      updatedAt: "2030-03-04T01:00:00Z",
      planImpact: "NONE",
    },
    assessment: {
      id: 3,
      assessedAt: "2030-03-01T01:00:00Z",
      bmi: 23.4,
      maxImpactLevel: "HIGH",
      findings: [],
      suggestedGoals: [],
      suggestMeasure: false,
      disclaimer: "Đánh giá không thay cho tư vấn y tế.",
    },
    lockedDays: [3, 5, 7],
    check: okCheck,
    ...over,
  };
}

export const reviewItem = (over: Partial<PlanReviewItem> = {}): PlanReviewItem => ({
  planId: 31,
  member,
  goalName: "Tăng cơ",
  splitName: "Trên – Dưới",
  sessionsPerWeek: 2,
  submittedAt: "2030-03-04T01:12:00Z",
  warnings: [],
  ...over,
});
