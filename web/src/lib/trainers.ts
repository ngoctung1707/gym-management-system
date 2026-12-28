import { keepPreviousData, queryOptions } from "@tanstack/react-query";
import { getApi, type Schemas } from "@/lib/api";
import { membersKey } from "@/lib/counter";
import { formatNumber } from "@/lib/format";
import { parseWhole } from "@/lib/packages";

export type TrainerRow = Schemas["TrainerRow"];
export type PendingAssignment = Schemas["PendingAssignment"];
export type TrainerSuggestion = Schemas["TrainerSuggestion"];

export const trainersQuery = queryOptions({
  queryKey: ["admin-trainers"],
  queryFn: ({ signal }) => getApi().request("get", "/admin/trainers", { signal }),
});

export const pendingAssignmentsQuery = queryOptions({
  queryKey: ["pending-assignments"],
  queryFn: ({ signal }) => getApi().request("get", "/admin/assignments/pending", { signal }),
});

export const ASSIGNED_PAGE_SIZE = 20;

/** Học viên của một PT, hoặc hội viên theo tên. Chưa chọn gì thì không tải: danh sách hội viên có thể rất dài. */
export const assignedMembersQuery = (trainerId: number | null, text: string, page: number) =>
  queryOptions({
    queryKey: [...membersKey, "assigned", trainerId, text, page],
    queryFn: ({ signal }) =>
      getApi().request("get", "/admin/members", {
        query: { ...(trainerId && { trainerId }), ...(text && { q: text }), page, size: ASSIGNED_PAGE_SIZE },
        signal,
      }),
    enabled: trainerId !== null || text !== "",
    placeholderData: keepPreviousData,
  });

export const TRAINER_TEXT_FIELDS = [
  "fullName",
  "email",
  "phone",
  "specialties",
  "experienceYears",
  "maxMembers",
  "certificates",
  "bio",
] as const;
export type TrainerField = (typeof TRAINER_TEXT_FIELDS)[number];
export type TrainerForm = Record<TrainerField, string> & { isPublic: boolean };

export function toTrainerForm(source: TrainerRow | null): TrainerForm {
  return {
    fullName: source?.fullName ?? "",
    email: source?.email ?? "",
    phone: source?.phone ?? "",
    specialties: source?.specialties ?? "",
    experienceYears: source?.experienceYears == null ? "" : String(source.experienceYears),
    maxMembers: String(source?.maxMembers ?? 20),
    certificates: source?.certificates ?? "",
    bio: source?.bio ?? "",
    isPublic: source?.isPublic ?? true,
  };
}

/** Cùng giới hạn với `TrainerRequest` trong 04-api.yaml. Mẫu của email và SĐT để backend xét. */
export function toTrainerRequest(
  form: TrainerForm,
): { request: Schemas["TrainerRequest"] } | { errors: Partial<Record<TrainerField, string>> } {
  const errors: Partial<Record<TrainerField, string>> = {};
  const text = (field: TrainerField, max: number, missing?: string) => {
    const value = form[field].trim();
    if (!value && missing) {
      errors[field] = missing;
    } else if (value.length > max) {
      errors[field] = `Tối đa ${formatNumber(max)} ký tự`;
    }
    return value;
  };
  const whole = (field: TrainerField, min: number, max: number, unit: string) => {
    const value = parseWhole(form[field]);
    if (value === null || value < min || value > max) {
      errors[field] = `Nhập số nguyên từ ${min} đến ${max} ${unit}`;
    }
    return value ?? 0;
  };
  const request = {
    fullName: text("fullName", 120, "Hãy nhập họ tên"),
    email: text("email", 160, "Hãy nhập email"),
    phone: text("phone", 20, "Hãy nhập số điện thoại"),
    specialties: text("specialties", 255) || null,
    experienceYears: form.experienceYears.trim() ? whole("experienceYears", 0, 60, "năm") : null,
    maxMembers: whole("maxMembers", 1, 200, "học viên"),
    certificates: text("certificates", 2000) || null,
    bio: text("bio", 2000) || null,
    isPublic: form.isPublic,
  };
  return Object.keys(errors).length > 0 ? { errors } : { request };
}

export const isFull = ({ memberCount, maxMembers }: Pick<TrainerSuggestion, "memberCount" | "maxMembers">) =>
  memberCount >= maxMembers;

const DAYS = ["Thứ 2", "Thứ 3", "Thứ 4", "Thứ 5", "Thứ 6", "Thứ 7", "Chủ nhật"];

export function availableDaysText(days: readonly number[]): string {
  return days.length > 0 ? `Rảnh ${days.map((day) => DAYS[day - 1]).join(", ")}` : "Hội viên chưa khai ngày rảnh";
}

/** Không ghi "Trùng 0 ngày": có thể chỉ vì một trong hai bên chưa khai lịch. */
export function trainerDetail(
  trainer: Pick<TrainerSuggestion, "specialties" | "memberCount" | "maxMembers"> & { matchingDays?: number },
): string {
  return [
    trainer.specialties,
    `${trainer.memberCount}/${trainer.maxMembers} học viên`,
    trainer.matchingDays ? `Trùng ${trainer.matchingDays} ngày rảnh` : null,
  ]
    .filter(Boolean)
    .join(" · ");
}

/** Nguyện vọng của hội viên: chọn sẵn được không, và nói gì với Admin. */
export function preferredTrainer(
  { preferredTrainerId, suggestions }: PendingAssignment,
  trainers: readonly TrainerRow[],
): { selectable: number | null; note: string | null } {
  if (preferredTrainerId == null) {
    return { selectable: null, note: null };
  }
  const suggestion = suggestions.find(({ trainerId }) => trainerId === preferredTrainerId);
  const name = suggestion?.fullName ?? trainers.find(({ id }) => id === preferredTrainerId)?.fullName ?? "một PT khác";
  if (!suggestion) {
    return { selectable: null, note: `Hội viên muốn tập với ${name}, nhưng tài khoản của PT này đang bị khóa.` };
  }
  return isFull(suggestion)
    ? { selectable: null, note: `Hội viên muốn tập với ${name}, nhưng PT này đã đủ học viên.` }
    : { selectable: preferredTrainerId, note: `Hội viên muốn tập với ${name}.` };
}
