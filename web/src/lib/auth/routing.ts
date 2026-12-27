import type { Schemas, SessionState } from "@/lib/api";

type Role = Schemas["RoleCode"];

/** `guest` là màn đăng nhập, `password` là màn đổi mật khẩu bắt buộc. */
export type Area = "guest" | "password" | "admin" | "trainer";

const areaRole = { admin: "ADMIN", trainer: "TRAINER" } as const;

/** Trang đầu của mỗi vai trò. Member dùng ứng dụng trên điện thoại nên không có khu vực web. */
const homes: Record<Role, "/admin" | "/trainer" | null> = {
  ADMIN: "/admin",
  TRAINER: "/trainer",
  MEMBER: null,
};

export function homeOf(role: Role) {
  return homes[role];
}

/**
 * Trang để quay lại sau khi đăng nhập. Giá trị nằm trên URL nên ai cũng sửa được: chỉ nhận đường dẫn thuộc khu vực của
 * đúng vai trò, còn lại trả `null`.
 */
export function safeReturnPath(raw: string | null, role: Role): string | null {
  const home = homes[role];
  if (!raw?.startsWith("/") || !home) {
    return null;
  }
  let url: URL;
  try {
    // Trình duyệt hiểu `//evil.com`, `/\evil.com`, `/<tab>/evil.com` là tên miền khác, nên để chính bộ đọc URL xét.
    url = new URL(raw, "http://internal.invalid");
  } catch {
    return null;
  }
  const inside = url.pathname === home || url.pathname.startsWith(`${home}/`);
  return url.origin === "http://internal.invalid" && inside ? url.pathname + url.search : null;
}

export type Decision =
  | { kind: "wait" }
  | { kind: "allow" }
  | { kind: "redirect"; to: string };

/** Người đang ở khu vực `area` được xem, phải chờ hay phải sang trang khác. */
export function decide(
  area: Area,
  {
    state,
    mustChangePassword,
    returnTo,
  }: { state: SessionState; mustChangePassword: boolean; returnTo: string | null },
): Decision {
  if (state.status === "unknown") {
    return { kind: "wait" };
  }
  if (state.status === "signedOut") {
    return area === "guest" ? { kind: "allow" } : redirect("/login", returnTo);
  }
  const { role } = state.user;
  const home = homes[role];
  if (!home) {
    // Màn đăng nhập hiện lời hướng dẫn dùng ứng dụng.
    return area === "guest" ? { kind: "allow" } : redirect("/login", null);
  }
  const back = safeReturnPath(returnTo, role);
  if (mustChangePassword) {
    return area === "password" ? { kind: "allow" } : redirect("/change-password", back);
  }
  if (area !== "guest" && area !== "password" && areaRole[area] === role) {
    return { kind: "allow" };
  }
  return { kind: "redirect", to: back ?? home };
}

function redirect(path: string, next: string | null): Decision {
  return { kind: "redirect", to: next ? `${path}?${new URLSearchParams({ next })}` : path };
}
