import { expect, test } from "vitest";
import { newPasswordError } from "./password-rules";

test.each([
  ["1234567", "cần từ 8 ký tự"],
  // 7 emoji là 14 đơn vị UTF-16 nhưng chỉ là 7 ký tự.
  ["😀".repeat(7), "cần từ 8 ký tự"],
  ["a".repeat(73), "quá dài"],
  // 25 chữ "ộ" chỉ có 25 ký tự nhưng là 75 byte.
  ["ộ".repeat(25), "quá dài"],
  ["mat-khau-cu", "phải khác"],
])("từ chối %s", (password, message) => {
  expect(newPasswordError(password, "mat-khau-cu")).toContain(message);
});

test.each(["12345678", "😀".repeat(8), "a".repeat(72), "ộ".repeat(24)])("nhận %s", (password) => {
  expect(newPasswordError(password, "mat-khau-cu")).toBeUndefined();
});
