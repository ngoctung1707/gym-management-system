import { expect, test } from "vitest";
import { ApiError } from "@/lib/api";
import { checkMedia, duplicatesIn, exerciseIdOf, toExerciseContent, toExerciseForm } from "./exercises";
import { managedExercise } from "@/test/exercises";

const MB = 1024 * 1024;
const equipment = [
  { id: 3, name: "Tạ đơn", exerciseCount: 9 },
  { id: 5, name: "Ghế tập", exerciseCount: 4 },
];

test("chặn tệp sai loại, quá lớn trước khi gửi; đúng bằng giới hạn thì nhận", () => {
  expect(checkMedia("video", { type: "video/mp4", size: 100 * MB })).toBeNull();
  expect(checkMedia("video", { type: "video/mp4", size: 100 * MB + 1 })).toBe("Tệp nặng 100,1 MB, tối đa 100 MB");
  expect(checkMedia("video", { type: "video/quicktime", size: 1 })).toBe("Chỉ nhận video MP4");
  expect(checkMedia("image", { type: "image/png", size: 5 * MB })).toBeNull();
  expect(checkMedia("image", { type: "image/jpeg", size: 6 * MB })).toBe("Tệp nặng 6 MB, tối đa 5 MB");
  expect(checkMedia("image", { type: "image/heic", size: 1 })).toBe("Chỉ nhận ảnh JPEG hoặc PNG");
});

test("sửa bài mà không đổi gì thì gửi lại đúng nội dung cũ", () => {
  const source = managedExercise({
    summary: { equipmentNames: ["Ghế tập"], imageUrl: "/api/files/exercises/a.png" },
    detail: { videoSource: "UPLOAD", videoUrl: "/api/files/exercises/b.mp4" },
  });
  expect(toExerciseContent(toExerciseForm(source, equipment))).toEqual({
    content: {
      name: "Zottman Curl",
      nameVi: "Cuốn tạ xoay cổ tay",
      instructions: "Đứng thẳng, cầm tạ đơn.",
      category: "STRENGTH",
      mechanic: "ISOLATION",
      difficulty: "INTERMEDIATE",
      impactLevel: "LOW",
      measurementType: "REPS",
      perSide: false,
      primaryMuscleIds: [4],
      secondaryMuscleIds: [1],
      contraindications: ["WRIST"],
      equipmentIds: [5],
      imagePath: "exercises/a.png",
      videoSource: "UPLOAD",
      videoUrl: "exercises/b.mp4",
    },
  });
});

test("bài mới còn trống thì chỉ ra mọi ô thiếu, bài không phải sức mạnh không cần loại động tác", () => {
  const empty = toExerciseForm(null, equipment);
  const errorsOf = (form: typeof empty) => {
    const parsed = toExerciseContent(form);
    return "errors" in parsed ? Object.keys(parsed.errors) : [];
  };
  const missing = ["name", "nameVi", "instructions", "category", "difficulty", "impactLevel", "measurementType", "primaryMuscleIds"];
  expect(errorsOf(empty)).toEqual(missing);
  expect(errorsOf({ ...empty, category: "STRENGTH" })).toContain("mechanic");
  expect(errorsOf({ ...empty, category: "CARDIO" })).not.toContain("mechanic");
  expect(errorsOf({ ...empty, videoSource: "YOUTUBE", youtubeUrl: " " })).toContain("videoUrl");
  expect(errorsOf({ ...empty, videoSource: "UPLOAD" })).toContain("videoUrl");
});

test("đọc danh sách bài trùng từ lỗi, lỗi khác thì bỏ qua", () => {
  const error = (code: string, meta: object) => ApiError.fromBody(409, { code, meta });
  expect(duplicatesIn(error("DUPLICATE_NAME_UNCONFIRMED", { duplicateOf: [{ id: 7, name: "Curl" }, "lạ"] }))).toEqual([
    { id: 7, name: "Curl" },
  ]);
  expect(duplicatesIn(error("DUPLICATE_NAME_UNCONFIRMED", {}))).toEqual([]);
  expect(duplicatesIn(error("EXERCISE_STATE_CHANGED", {}))).toBeNull();
  expect(duplicatesIn(new Error())).toBeNull();
});

test("mã bài trên địa chỉ trang", () => {
  expect(exerciseIdOf("12")).toBe(12);
  for (const param of [undefined, "", "abc", "-1", "0", "1.5", ["1", "2"]]) {
    expect(exerciseIdOf(param)).toBeNull();
  }
});
