import type { ExerciseDetail, ExerciseSummary, ManagedExercise } from "@/lib/exercises";

/** Một bài chờ duyệt, đổi từng phần khi cần. */
export function managedExercise({
  summary,
  detail,
  ...over
}: {
  summary?: Partial<ExerciseSummary>;
  detail?: Partial<ExerciseDetail>;
} & Partial<Omit<ManagedExercise, "detail">> = {}): ManagedExercise {
  return {
    detail: {
      summary: {
        id: 101,
        name: "Zottman Curl",
        nameVi: "Cuốn tạ xoay cổ tay",
        category: "STRENGTH",
        mechanic: "ISOLATION",
        difficulty: "INTERMEDIATE",
        impactLevel: "LOW",
        measurementType: "REPS",
        primaryMuscles: [{ id: 4, code: "BICEPS", name: "Tay trước" }],
        equipmentNames: ["Tạ đơn"],
        imageUrl: null,
        hasVideo: false,
        isFavorite: false,
        ...summary,
      },
      instructions: "Đứng thẳng, cầm tạ đơn.",
      perSide: false,
      secondaryMuscles: [{ id: 1, code: "CHEST", name: "Ngực" }],
      contraindications: ["WRIST"],
      videoSource: null,
      videoUrl: null,
      ...detail,
    },
    status: "PENDING_REVIEW",
    createdByName: "Trần Quang Minh",
    submittedAt: "2026-12-30T01:15:30.123456Z",
    reviewedByName: null,
    reviewedAt: null,
    reviewNote: null,
    duplicateOf: [],
    canEdit: true,
    ...over,
  };
}

export const muscleGroups = [
  { id: 1, code: "CHEST", name: "Ngực" },
  { id: 4, code: "BICEPS", name: "Tay trước" },
];
export const equipment = [
  { id: 3, name: "Tạ đơn", exerciseCount: 9 },
  { id: 5, name: "Ghế tập", exerciseCount: 4 },
];

export const pageOf = <Item>(items: Item[], page = 0, totalPages = 1) => ({
  status: 200,
  body: { items, page, size: 20, totalItems: items.length, totalPages },
});
