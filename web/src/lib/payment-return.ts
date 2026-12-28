/** Liên kết mở lại ứng dụng. Mã lấy từ URL nên phải đúng dạng mã giao dịch mới được ghép vào. */
export function appLink(ref: unknown): string | null {
  return typeof ref === "string" && /^[A-Za-z0-9-]{1,40}$/.test(ref) ? `gym://payment/${ref}` : null;
}
