import { expect, test } from "vitest";
import {
  availableDaysText,
  type PendingAssignment,
  preferredTrainer,
  toTrainerForm,
  toTrainerRequest,
  trainerDetail,
  type TrainerRow,
} from "./trainers";

const valid = { ...toTrainerForm(null), fullName: " Quang Minh ", email: "minh@example.com", phone: "0912345678" };

test("biểu mẫu PT: ô trống gửi null, số đọc đúng", () => {
  expect(toTrainerRequest(valid)).toEqual({
    request: {
      fullName: "Quang Minh",
      email: "minh@example.com",
      phone: "0912345678",
      specialties: null,
      experienceYears: null,
      maxMembers: 20,
      certificates: null,
      bio: null,
      isPublic: true,
    },
  });
});

test("biểu mẫu PT: giới hạn như 04-api.yaml", () => {
  const wrong = { ...valid, fullName: " ", specialties: "a".repeat(256), bio: "a".repeat(2001), experienceYears: "61", maxMembers: "0" };
  const result = toTrainerRequest(wrong);
  expect("errors" in result && Object.keys(result.errors).sort()).toEqual([
    "bio",
    "experienceYears",
    "fullName",
    "maxMembers",
    "specialties",
  ]);
  expect("request" in toTrainerRequest({ ...valid, experienceYears: "0", maxMembers: "200" })).toBe(true);
});

test("chưa khai lịch thì không ghi trùng 0 ngày", () => {
  const trainer = { specialties: "Giảm mỡ", memberCount: 3, maxMembers: 20 };
  expect(trainerDetail({ ...trainer, matchingDays: 0 })).toBe("Giảm mỡ · 3/20 học viên");
  expect(trainerDetail({ ...trainer, specialties: null, matchingDays: 2 })).toBe("3/20 học viên · Trùng 2 ngày rảnh");
  expect(availableDaysText([])).toBe("Hội viên chưa khai ngày rảnh");
  expect(availableDaysText([1, 7])).toBe("Rảnh Thứ 2, Chủ nhật");
});

test("PT mong muốn: chỉ chọn sẵn khi còn hoạt động và còn chỗ, luôn nói rõ lý do", () => {
  const suggestion = { trainerId: 5, fullName: "Quang Minh", memberCount: 3, maxMembers: 20, matchingDays: 0 };
  const pending = (preferredTrainerId: number | null, suggestions = [suggestion]) =>
    ({ preferredTrainerId, suggestions }) as PendingAssignment;
  expect(preferredTrainer(pending(null), [])).toEqual({ selectable: null, note: null });
  expect(preferredTrainer(pending(5), [])).toEqual({ selectable: 5, note: "Hội viên muốn tập với Quang Minh." });
  expect(preferredTrainer(pending(5, [{ ...suggestion, memberCount: 20 }]), [])).toEqual({
    selectable: null,
    note: "Hội viên muốn tập với Quang Minh, nhưng PT này đã đủ học viên.",
  });
  expect(preferredTrainer(pending(6), [{ id: 6, fullName: "Lan" } as TrainerRow])).toEqual({
    selectable: null,
    note: "Hội viên muốn tập với Lan, nhưng tài khoản của PT này đang bị khóa.",
  });
});
