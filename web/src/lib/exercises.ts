import { keepPreviousData, queryOptions } from "@tanstack/react-query";
import { ApiError, getApi, type Schemas } from "@/lib/api";
import { formatDate, formatNumber, formatTime } from "@/lib/format";

export type ExerciseSummary = Schemas["ExerciseSummary"];
export type ExerciseDetail = Schemas["ExerciseDetail"];
export type ManagedExercise = Schemas["ManagedExercise"];
export type ExerciseRef = Schemas["ExerciseRef"];
export type StoredFile = Schemas["StoredFile"];

/** Khóa chung để tải lại mọi danh sách bài tập. */
export const exercisesKey = ["exercises"];
const PAGE_SIZE = 20;

export interface LibraryFilter {
  q: string;
  muscleGroup: string;
  equipmentId: string;
  difficulty: Schemas["Level"] | "";
}

/** Bài đã công khai. */
export const libraryQuery = ({ q, muscleGroup, equipmentId, difficulty }: LibraryFilter, page: number) =>
  queryOptions({
    queryKey: [...exercisesKey, "library", q, muscleGroup, equipmentId, difficulty, page],
    queryFn: ({ signal }) =>
      getApi().request("get", "/exercises", {
        query: {
          ...(q && { q }),
          ...(muscleGroup && { muscleGroup }),
          ...(equipmentId && { equipmentId: Number(equipmentId) }),
          ...(difficulty && { difficulty }),
          page,
          size: PAGE_SIZE,
        },
        signal,
      }),
    placeholderData: keepPreviousData,
  });

/** Bài mình quản lý: Trainer là bài của mình, Admin là mọi bài. Bài chờ duyệt lâu nhất đứng đầu. */
export const managedQuery = (status: Schemas["ExerciseStatus"] | null, q: string, page: number) =>
  queryOptions({
    queryKey: [...exercisesKey, "managed", status, q, page],
    queryFn: ({ signal }) =>
      getApi().request("get", "/managed-exercises", {
        query: { ...(status && { status }), ...(q && { q }), page, size: PAGE_SIZE },
        signal,
      }),
    placeholderData: keepPreviousData,
  });

export const exerciseQuery = (id: number) =>
  queryOptions({
    queryKey: [...exercisesKey, "detail", id],
    queryFn: ({ signal }) => getApi().request("get", "/exercises/{id}", { path: { id }, signal }),
  });

/** Danh mục gần như không đổi trong một phiên làm việc. */
const CATALOG_STALE_MS = 5 * 60_000;

export const muscleGroupsQuery = queryOptions({
  queryKey: ["muscle-groups"],
  queryFn: ({ signal }) => getApi().request("get", "/muscle-groups", { signal }),
  staleTime: CATALOG_STALE_MS,
});

export const equipmentQuery = queryOptions({
  queryKey: ["equipment"],
  queryFn: ({ signal }) => getApi().request("get", "/equipment", { signal }),
  staleTime: CATALOG_STALE_MS,
});

export const categoryText: Record<Schemas["ExerciseCategory"], string> = {
  STRENGTH: "Sức mạnh",
  CARDIO: "Tim mạch",
  HYBRID: "Kết hợp",
  RECOVERY: "Phục hồi",
};
export const mechanicText: Record<Schemas["Mechanic"], string> = {
  COMPOUND: "Phức hợp (nhiều khớp)",
  ISOLATION: "Cô lập (một khớp)",
};
export const levelText: Record<Schemas["Level"], string> = {
  BEGINNER: "Mới bắt đầu",
  INTERMEDIATE: "Trung cấp",
  ADVANCED: "Nâng cao",
};
export const impactText: Record<Schemas["ImpactLevel"], string> = { LOW: "Thấp", MODERATE: "Vừa", HIGH: "Cao" };
export const measurementText: Record<Schemas["MeasurementType"], string> = {
  REPS: "Theo số lần",
  DURATION: "Theo thời gian",
};
export const regionText: Record<Schemas["BodyRegion"], string> = {
  NECK: "Cổ",
  SHOULDER: "Vai",
  ELBOW: "Khuỷu tay",
  WRIST: "Cổ tay",
  LOWER_BACK: "Lưng dưới",
  HIP: "Hông",
  KNEE: "Gối",
  ANKLE: "Cổ chân",
};

export function optionsOf<Value extends string>(labels: Record<Value, string>) {
  return (Object.keys(labels) as Value[]).map((value) => ({ value, label: labels[value] }));
}

/** `08:30, 21/12/2026`. */
export function formatMoment(instant: string) {
  const at = new Date(instant);
  return `${formatTime(at)}, ${formatDate(at)}`;
}

/** Bài bị trả lại quay về nháp và còn giữ lý do. */
export const isReturned = ({ status, reviewNote }: ManagedExercise) => status === "DRAFT" && Boolean(reviewNote);

/** Các bài trùng tên trong lỗi `DUPLICATE_NAME_UNCONFIRMED`, `null` khi là lỗi khác. */
export function duplicatesIn(error: unknown): ExerciseRef[] | null {
  if (!(error instanceof ApiError) || error.code !== "DUPLICATE_NAME_UNCONFIRMED") {
    return null;
  }
  const found: unknown = error.meta.duplicateOf;
  return Array.isArray(found)
    ? found.filter(
        (item): item is ExerciseRef => typeof item?.id === "number" && typeof item?.name === "string",
      )
    : [];
}

export const isStale = (error: unknown) => error instanceof ApiError && error.code === "EXERCISE_STATE_CHANGED";

const MEGABYTE = 1024 * 1024;
export const media = {
  image: { types: ["image/jpeg", "image/png"], limit: 5 * MEGABYTE, wrongType: "Chỉ nhận ảnh JPEG hoặc PNG" },
  video: { types: ["video/mp4"], limit: 100 * MEGABYTE, wrongType: "Chỉ nhận video MP4" },
} as const;
export type MediaKind = keyof typeof media;

/** Kiểm trước khi gửi: tệp dài hơn giới hạn chuyển tiếp của Next.js bị cắt và không nhận được mã lỗi. */
export function checkMedia(kind: MediaKind, { type, size }: Pick<File, "type" | "size">): string | null {
  const { types, limit, wrongType } = media[kind];
  if (!(types as readonly string[]).includes(type)) {
    return wrongType;
  }
  return size > limit
    ? `Tệp nặng ${formatNumber(Math.ceil((size / MEGABYTE) * 10) / 10)} MB, tối đa ${limit / MEGABYTE} MB`
    : null;
}

/**
 * Hỏi `/me` trước để phiên hết hạn được làm mới ngay. Gửi thẳng tệp lớn thì Next.js ngắt kết nối khi backend từ chối giữa
 * chừng, trình duyệt không đọc được 401 nên không biết phải làm mới.
 */
export async function uploadMedia(file: File, signal: AbortSignal): Promise<StoredFile> {
  await getApi().request("get", "/me", { signal });
  const body = new FormData();
  body.append("file", file);
  return getApi().request("post", "/exercise-media", { body, signal });
}

const FILE_URL_PREFIX = "/api/files/";

/** API trả địa chỉ để hiển thị nhưng nhận đường dẫn trong kho tệp. */
function storedFile(url: string | null | undefined): StoredFile | null {
  return url?.startsWith(FILE_URL_PREFIX) ? { url, path: url.slice(FILE_URL_PREFIX.length) } : null;
}

/** Theo thứ tự trên biểu mẫu, để ô sai đầu tiên nhận tiêu điểm. */
export const EXERCISE_FIELDS = [
  "name",
  "nameVi",
  "category",
  "mechanic",
  "difficulty",
  "impactLevel",
  "measurementType",
  "primaryMuscleIds",
  "secondaryMuscleIds",
  "equipmentIds",
  "contraindications",
  "instructions",
  "imagePath",
  "videoUrl",
] as const;
export type ExerciseField = (typeof EXERCISE_FIELDS)[number];

export interface ExerciseForm {
  name: string;
  nameVi: string;
  instructions: string;
  category: Schemas["ExerciseCategory"] | "";
  mechanic: Schemas["Mechanic"] | "";
  difficulty: Schemas["Level"] | "";
  impactLevel: Schemas["ImpactLevel"] | "";
  measurementType: Schemas["MeasurementType"] | "";
  perSide: boolean;
  primaryMuscleIds: number[];
  secondaryMuscleIds: number[];
  contraindications: Schemas["BodyRegion"][];
  equipmentIds: number[];
  image: StoredFile | null;
  videoSource: Schemas["VideoSource"] | null;
  videoFile: StoredFile | null;
  youtubeUrl: string;
}

export function toExerciseForm(
  source: ManagedExercise | null,
  equipment: readonly Schemas["Equipment"][],
): ExerciseForm {
  const detail = source?.detail;
  const summary = detail?.summary;
  return {
    name: summary?.name ?? "",
    nameVi: summary?.nameVi ?? "",
    instructions: detail?.instructions ?? "",
    category: summary?.category ?? "",
    mechanic: summary?.mechanic ?? "",
    difficulty: summary?.difficulty ?? "",
    impactLevel: summary?.impactLevel ?? "",
    measurementType: summary?.measurementType ?? "",
    perSide: detail?.perSide ?? false,
    primaryMuscleIds: summary?.primaryMuscles.map(({ id }) => id) ?? [],
    secondaryMuscleIds: detail?.secondaryMuscles.map(({ id }) => id) ?? [],
    contraindications: detail?.contraindications ?? [],
    // API trả tên thiết bị nhưng nhận mã.
    equipmentIds: equipment.filter(({ name }) => summary?.equipmentNames.includes(name)).map(({ id }) => id),
    image: storedFile(summary?.imageUrl),
    videoSource: detail?.videoSource ?? null,
    videoFile: detail?.videoSource === "UPLOAD" ? storedFile(detail.videoUrl) : null,
    youtubeUrl: detail?.videoSource === "YOUTUBE" ? (detail.videoUrl ?? "") : "",
  };
}

type Content = Omit<Schemas["ExerciseRequest"], "submit" | "confirmDuplicateName" | "submittedAt">;

/** Cùng giới hạn với `ExerciseRequest` trong 04-api.yaml. Liên kết YouTube đúng mẫu hay không để backend xét. */
export function toExerciseContent(
  form: ExerciseForm,
): { content: Content } | { errors: Partial<Record<ExerciseField, string>> } {
  const errors: Partial<Record<ExerciseField, string>> = {};
  const text = (field: "name" | "nameVi" | "instructions", max: number, missing: string) => {
    const value = form[field].trim();
    if (!value) {
      errors[field] = missing;
    } else if (value.length > max) {
      errors[field] = `Tối đa ${formatNumber(max)} ký tự`;
    }
    return value;
  };
  const name = text("name", 160, "Hãy nhập tên tiếng Anh");
  const nameVi = text("nameVi", 160, "Hãy nhập tên tiếng Việt");
  const instructions = text("instructions", 5000, "Hãy nhập hướng dẫn tập");
  const { category, difficulty, impactLevel, measurementType } = form;
  const mechanic = form.mechanic || null;
  if (!category) errors.category = "Hãy chọn loại bài";
  if (category === "STRENGTH" && !mechanic) errors.mechanic = "Bài sức mạnh cần chọn loại động tác";
  if (!difficulty) errors.difficulty = "Hãy chọn độ khó";
  if (!impactLevel) errors.impactLevel = "Hãy chọn mức va đập";
  if (!measurementType) errors.measurementType = "Hãy chọn cách ghi";
  if (form.primaryMuscleIds.length === 0) errors.primaryMuscleIds = "Chọn ít nhất một nhóm cơ chính";
  const youtubeUrl = form.youtubeUrl.trim();
  if (form.videoSource === "YOUTUBE" && !youtubeUrl) errors.videoUrl = "Hãy dán liên kết YouTube";
  if (form.videoSource === "UPLOAD" && !form.videoFile) errors.videoUrl = "Hãy chọn video";
  if (Object.keys(errors).length > 0 || !category || !difficulty || !impactLevel || !measurementType) {
    return { errors };
  }
  return {
    content: {
      name,
      nameVi,
      instructions,
      category,
      mechanic,
      difficulty,
      impactLevel,
      measurementType,
      perSide: form.perSide,
      primaryMuscleIds: form.primaryMuscleIds,
      secondaryMuscleIds: form.secondaryMuscleIds,
      contraindications: form.contraindications,
      equipmentIds: form.equipmentIds,
      imagePath: form.image?.path ?? null,
      videoSource: form.videoSource,
      videoUrl:
        form.videoSource === "YOUTUBE" ? youtubeUrl : form.videoSource === "UPLOAD" ? form.videoFile!.path : null,
    },
  };
}

/** Mã bài trên địa chỉ trang, `null` khi không có hoặc không phải số. */
export function exerciseIdOf(param: string | string[] | undefined): number | null {
  const id = Number(param);
  return Number.isSafeInteger(id) && id > 0 ? id : null;
}
