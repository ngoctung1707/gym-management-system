import { errorMessages, type ErrorCode } from "./generated/error-messages";
import type { components } from "./generated/schema";

type Problem = components["schemas"]["Problem"];

/** Lỗi khi gọi API. Không giữ yêu cầu gốc: trong đó có thể có mật khẩu, token. */
export class ApiError extends Error {
  override readonly name = "ApiError";

  private constructor(
    /** `null` khi không nhận được phản hồi. */
    readonly status: number | null,
    /** `null` khi phản hồi không theo mẫu `Problem`, ví dụ trang HTML 400 của Tomcat. */
    readonly code: string | null,
    readonly traceId: string | null = null,
    readonly detail: string | null = null,
    readonly fieldErrors: NonNullable<Problem["fieldErrors"]> = [],
    readonly meta: NonNullable<Problem["meta"]> = {},
  ) {
    super(status === null ? "Không nhận được phản hồi" : `${status} ${code ?? "không rõ mã lỗi"}`);
  }

  static network() {
    return new ApiError(null, null);
  }

  static fromBody(status: number, body: unknown) {
    if (!isProblem(body)) {
      return new ApiError(status, null);
    }
    return new ApiError(
      status,
      body.code,
      body.traceId ?? null,
      body.detail ?? null,
      body.fieldErrors ?? [],
      body.meta ?? {},
    );
  }
}

function isProblem(body: unknown): body is Problem {
  return typeof body === "object" && body !== null && "code" in body && typeof body.code === "string";
}

function isKnownCode(code: string): code is ErrorCode {
  return Object.hasOwn(errorMessages, code);
}

/**
 * Câu hiện cho người dùng, chọn theo `code`. Mã lạ dùng câu chung. Riêng màn Admin được hiện thêm `ApiError.traceId`
 * (06 mục 2).
 */
export function describeError(error: unknown): string {
  if (!(error instanceof ApiError)) {
    return errorMessages.INTERNAL_ERROR;
  }
  if (error.status === null) {
    return "Không kết nối được tới máy chủ, hãy kiểm tra mạng rồi thử lại";
  }
  return errorMessages[error.code !== null && isKnownCode(error.code) ? error.code : "INTERNAL_ERROR"];
}
