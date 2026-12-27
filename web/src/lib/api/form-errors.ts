import { ApiError, describeError } from "./errors";

export interface FormErrors<Field extends string> {
  fields: Partial<Record<Field, string>>;
  /** Lỗi chung của biểu mẫu, `null` khi mọi lỗi đã nằm ở từng ô. */
  message: string | null;
}

/** Đưa lỗi của API về đúng ô nhập. Lỗi ở ô mà biểu mẫu không có thì thành lỗi chung. */
export function toFormErrors<Field extends string>(
  error: unknown,
  names: readonly Field[],
): FormErrors<Field> {
  if (!(error instanceof ApiError) || error.code !== "VALIDATION_FAILED") {
    return { fields: {}, message: describeError(error) };
  }
  const fields: Partial<Record<Field, string>> = {};
  for (const { field, message } of error.fieldErrors) {
    const name = names.find((candidate) => candidate === field);
    if (name) {
      fields[name] ??= message;
    }
  }
  const placed = Object.keys(fields).length > 0;
  return { fields, message: placed ? null : "Dữ liệu chưa hợp lệ, hãy kiểm tra lại" };
}
