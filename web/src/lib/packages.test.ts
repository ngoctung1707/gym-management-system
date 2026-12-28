import { expect, test } from "vitest";
import { formatMoney } from "./format";
import { type PackageForm, parseWhole, toPackageRequest } from "./packages";

const valid: PackageForm = {
  name: " Gói 3 tháng ",
  description: " ",
  durationDays: "90",
  price: "1.500.000",
  ptSessionCount: "8",
  maxFreezeDays: "0",
};
const errorsOf = (over: Partial<PackageForm>) => {
  const result = toPackageRequest({ ...valid, ...over });
  return "errors" in result ? Object.keys(result.errors) : [];
};

test("tiền viết theo mẫu 1.500.000đ", () => {
  expect(formatMoney(1500000)).toBe("1.500.000đ");
  expect(formatMoney(5000)).toBe("5.000đ");
});

test.each([
  ["90", 90],
  [" 1.500.000 ", 1500000],
  ["1500000", 1500000],
  ["1.5", null],
  ["1,5", null],
  ["-1", null],
  ["1e3", null],
  ["", null],
])("đọc số %j ra %j", (text, expected) => {
  expect(parseWhole(text)).toBe(expected);
});

test("dữ liệu gửi đi đã bỏ khoảng trắng, mô tả trống thành null", () => {
  expect(toPackageRequest(valid)).toEqual({
    request: {
      name: "Gói 3 tháng",
      description: null,
      durationDays: 90,
      price: 1500000,
      ptSessionCount: 8,
      maxFreezeDays: 0,
    },
  });
});

test("giới hạn từng ô giống 04-api.yaml", () => {
  for (const ok of [
    { name: "x".repeat(120), description: "x".repeat(1000) },
    { durationDays: "1", price: "5000", ptSessionCount: "0", maxFreezeDays: "0" },
    { durationDays: "3650", price: "999999999", ptSessionCount: "365", maxFreezeDays: "365" },
  ]) {
    expect(errorsOf(ok)).toEqual([]);
  }
  for (const [field, values] of Object.entries({
    name: [" ", "x".repeat(121)],
    description: ["x".repeat(1001)],
    durationDays: ["0", "3651", ""],
    price: ["4999", "1000000000", "abc"],
    ptSessionCount: ["366", "-1"],
    maxFreezeDays: ["366", "1.5"],
  })) {
    for (const value of values) {
      expect(errorsOf({ [field]: value })).toEqual([field]);
    }
  }
});
