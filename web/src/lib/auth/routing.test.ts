import { describe, expect, test } from "vitest";
import type { SessionState } from "@/lib/api";
import { user } from "@/test/app-harness";
import { type Area, decide, safeReturnPath } from "./routing";

const signedIn = (role: "ADMIN" | "TRAINER" | "MEMBER"): SessionState => ({
  status: "signedIn",
  user: user({ role }),
});
const at = (
  area: Area,
  state: SessionState,
  { mustChangePassword = false, returnTo = null as string | null } = {},
) => {
  const decision = decide(area, { state, mustChangePassword, returnTo });
  return decision.kind === "redirect" ? decision.to : decision.kind;
};

const areas = ["guest", "password", "admin", "trainer"] as const;

test("chưa biết phiên thì mọi khu vực đều chờ", () => {
  for (const area of areas) {
    expect(at(area, { status: "unknown" }, { mustChangePassword: true })).toBe("wait");
  }
});

test.each([
  // vai trò, mật khẩu tạm, /login, /change-password, /admin, /trainer
  ["ADMIN", false, "/admin", "/admin", "allow", "/admin"],
  ["ADMIN", true, "/change-password", "allow", "/change-password", "/change-password"],
  ["TRAINER", false, "/trainer", "/trainer", "/trainer", "allow"],
  ["TRAINER", true, "/change-password", "allow", "/change-password", "/change-password"],
  ["MEMBER", false, "allow", "/login", "/login", "/login"],
  ["MEMBER", true, "allow", "/login", "/login", "/login"],
] as const)("%s, mật khẩu tạm: %s", (role, mustChangePassword, ...expected) => {
  expect(areas.map((area) => at(area, signedIn(role), { mustChangePassword }))).toEqual(expected);
});

test("chưa đăng nhập thì chỉ vào được màn đăng nhập, nhớ trang đang mở", () => {
  const signedOut = { status: "signedOut" } as const;
  expect(at("guest", signedOut)).toBe("allow");
  expect(at("password", signedOut)).toBe("/login");
  expect(at("admin", signedOut, { returnTo: "/admin/demo?a=1&b=2" })).toBe(
    "/login?next=%2Fadmin%2Fdemo%3Fa%3D1%26b%3D2",
  );
});

test("đăng nhập xong quay lại trang cũ, đi qua màn đổi mật khẩu vẫn nhớ", () => {
  const returnTo = "/admin/demo";
  expect(at("guest", signedIn("ADMIN"), { returnTo })).toBe("/admin/demo");
  expect(at("guest", signedIn("ADMIN"), { returnTo, mustChangePassword: true })).toBe(
    "/change-password?next=%2Fadmin%2Fdemo",
  );
  expect(at("password", signedIn("ADMIN"), { returnTo })).toBe("/admin/demo");
  expect(at("guest", signedIn("TRAINER"), { returnTo })).toBe("/trainer");
});

describe("trang quay lại", () => {
  test.each([
    ["/admin", "/admin"],
    ["/admin/demo?x=1#y", "/admin/demo?x=1"],
    ["/admin/a/../demo", "/admin/demo"],
  ])("nhận %s", (raw, expected) => {
    expect(safeReturnPath(raw, "ADMIN")).toBe(expected);
  });

  test.each([
    null,
    "",
    "//evil.com",
    "//evil.com/admin",
    "/\\evil.com/admin",
    "\\\\evil.com/admin",
    "/\t/evil.com/admin",
    "/\n/evil.com/admin",
    "/.//evil.com/admin",
    "/admin/..//evil.com",
    "https://evil.com/admin",
    "javascript:alert(1)",
    " //evil.com/admin",
    "@evil.com/admin",
    "/administrator",
    "/admin/../trainer",
    "/admin/%2e%2e/trainer",
    "/trainer/reviews",
    "/login",
    "/",
    "//",
  ])("chặn %j", (raw) => {
    expect(safeReturnPath(raw, "ADMIN")).toBeNull();
  });

  test("Member không có trang web nào để quay lại", () => {
    expect(safeReturnPath("/admin", "MEMBER")).toBeNull();
  });
});
