import { expect, test } from "vitest";
import { managedExercise } from "@/test/exercises";
import { trainerPlan } from "@/test/plan-reviews";
import { editedExerciseOf, editedSessionsOf, moveSession, targetText, toPlanRequest, toRejectReason, toTarget } from "./plan-reviews";

const sessions = editedSessionsOf(trainerPlan());
const days = (items: typeof sessions) => items.map(({ dayOfWeek }) => dayOfWeek);

test("chuyển sang ngày trống, hoặc đổi chỗ với buổi đang ở ngày đó", () => {
  expect(days(moveSession(sessions, 1, 2))).toEqual([2, 4]);
  expect(days(moveSession(sessions, 1, 4))).toEqual([4, 1]);
  expect(days(sessions)).toEqual([1, 4]);
});

test("bản gửi đi bỏ lý do toàn dấu cách", () => {
  const edited = structuredClone(sessions);
  edited[0].exercises[0].overrideReason = "  ";
  edited[0].exercises[1].overrideReason = " Có kèm ";
  const { exercises } = toPlanRequest(5, edited).sessions[0];
  expect(exercises.map(({ overrideReason }) => overrideReason)).toEqual([null, "Có kèm"]);
  expect(exercises[0]).toEqual({
    exerciseId: 101, sets: 3, repMin: 8, repMax: 10, durationSeconds: null, restSeconds: 90, overrideReason: null,
  });
});

test("đổi bài cùng cách ghi thì giữ số hiệp, khác cách ghi thì dùng mặc định, luôn bỏ lý do cũ", () => {
  const old = { ...sessions[0].exercises[0], overrideReason: "Có kèm" };
  const reps = managedExercise({ summary: { id: 9 } }).detail.summary;
  expect(editedExerciseOf(reps, old)).toEqual({ exercise: reps, target: old.target, overrideReason: "" });
  const timed = { ...reps, measurementType: "DURATION" as const };
  expect(editedExerciseOf(timed, old).target).toMatchObject({ repMin: null, durationSeconds: 30 });
});

test("số hiệp, số lần, nghỉ theo giới hạn của API", () => {
  const form = { sets: "4", repMin: "8", repMax: "8", durationSeconds: "", restSeconds: "0" };
  const ok = toTarget("REPS", form);
  expect(ok).toEqual({ target: { sets: 4, repMin: 8, repMax: 8, durationSeconds: null, restSeconds: 0 } });
  expect(toTarget("REPS", { ...form, repMin: "9" })).toEqual({
    errors: { repMax: "Không được nhỏ hơn số lần tối thiểu" },
  });
  expect(toTarget("REPS", { ...form, sets: "11", restSeconds: "1.5" })).toEqual({
    errors: { sets: "Nhập số nguyên từ 1 đến 10", restSeconds: "Nhập số nguyên từ 0 đến 600" },
  });
  expect(toTarget("DURATION", { ...form, durationSeconds: "" })).toHaveProperty("errors.durationSeconds");
});

test("cách đọc số hiệp", () => {
  expect(targetText({ sets: 3, repMin: 8, repMax: 12, durationSeconds: null, restSeconds: 60 })).toBe("3 hiệp × 8–12 lần");
  expect(targetText({ sets: 3, repMin: 8, repMax: 8, durationSeconds: null, restSeconds: 60 })).toBe("3 hiệp × 8 lần");
  expect(targetText({ sets: 2, repMin: null, repMax: null, durationSeconds: 30, restSeconds: 15 })).toBe("2 hiệp × 30 giây");
});

test("lý do trả lại ghép từ mục chọn nhanh và lời nhắn, tối đa 255 ký tự", () => {
  expect(toRejectReason("Chỉ số đã cũ", "")).toEqual({ reason: "Chỉ số đã cũ" });
  expect(toRejectReason("Quá sức", " Giảm còn\n3 buổi ")).toEqual({ reason: "Quá sức: Giảm còn 3 buổi" });
  expect(toRejectReason("Khác", " a ")).toHaveProperty("error");
  expect(toRejectReason("Khác", "x".repeat(255))).toHaveProperty("reason");
  expect(toRejectReason("Quá sức", "x".repeat(247))).toEqual({ error: "Lời nhắn dài quá 1 ký tự" });
});
