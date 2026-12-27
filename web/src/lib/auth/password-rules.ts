const MIN_LENGTH = 8;
/** Giới hạn của BCrypt, tính theo byte UTF-8. */
const MAX_BYTES = 72;

export const PASSWORD_HINT = "Từ 8 ký tự";

/** Cùng quy tắc với `PasswordPolicy` của backend. Trả `undefined` khi hợp lệ. */
export function newPasswordError(next: string, current: string): string | undefined {
  if ([...next].length < MIN_LENGTH) {
    return "Mật khẩu mới cần từ 8 ký tự";
  }
  if (new TextEncoder().encode(next).length > MAX_BYTES) {
    return "Mật khẩu mới quá dài, hãy bớt vài ký tự";
  }
  if (next === current) {
    return "Mật khẩu mới phải khác mật khẩu hiện tại";
  }
  return undefined;
}
