import { queryOptions } from "@tanstack/react-query";
import { getApi, type Schemas } from "@/lib/api";
import { formatMoney, formatNumber } from "@/lib/format";

export const PACKAGE_FIELDS = [
  "name",
  "description",
  "durationDays",
  "price",
  "ptSessionCount",
  "maxFreezeDays",
] as const;
export type PackageField = (typeof PACKAGE_FIELDS)[number];
export type PackageForm = Record<PackageField, string>;

/** Khóa chung để tải lại mọi bộ lọc. */
export const adminPackagesKey = ["admin-packages"];

export const adminPackagesQuery = (status: Schemas["PackageStatus"] | null) =>
  queryOptions({
    queryKey: [...adminPackagesKey, status],
    queryFn: ({ signal }) =>
      getApi().request("get", "/admin/packages", { query: status ? { status } : {}, signal }),
  });

export function toPackageForm(source: Schemas["AdminPackage"] | null): PackageForm {
  return {
    name: source?.name ?? "",
    description: source?.description ?? "",
    durationDays: source ? String(source.durationDays) : "",
    price: source ? String(source.price) : "",
    ptSessionCount: String(source?.ptSessionCount ?? 0),
    maxFreezeDays: String(source?.maxFreezeDays ?? 0),
  };
}

/** Số nguyên không âm, cho phép dấu chấm ngăn hàng nghìn như `1.500.000`. Sai mẫu thì `null`. */
export function parseWhole(text: string): number | null {
  const trimmed = text.trim();
  return /^(\d+|\d{1,3}(\.\d{3})+)$/.test(trimmed) ? Number(trimmed.replaceAll(".", "")) : null;
}

/** Cùng giới hạn với `PackageRequest` trong 04-api.yaml. */
const ranges = {
  durationDays: { min: 1, max: 3650, text: (n: number) => `${formatNumber(n)} ngày` },
  price: { min: 5000, max: 999_999_999, text: formatMoney },
  ptSessionCount: { min: 0, max: 365, text: (n: number) => `${formatNumber(n)} buổi` },
  maxFreezeDays: { min: 0, max: 365, text: (n: number) => `${formatNumber(n)} ngày` },
};

/** Dữ liệu để gửi, hoặc lỗi của từng ô. */
export function toPackageRequest(
  form: PackageForm,
): { request: Schemas["PackageRequest"] } | { errors: Partial<PackageForm> } {
  const errors: Partial<PackageForm> = {};
  const name = form.name.trim();
  const description = form.description.trim();
  if (!name) {
    errors.name = "Hãy nhập tên gói";
  } else if (name.length > 120) {
    errors.name = "Tối đa 120 ký tự";
  }
  if (description.length > 1000) {
    errors.description = "Tối đa 1.000 ký tự";
  }
  const number = (field: keyof typeof ranges) => {
    const { min, max, text } = ranges[field];
    const value = parseWhole(form[field]);
    if (value === null || value < min || value > max) {
      errors[field] = `Nhập số nguyên từ ${text(min)} đến ${text(max)}`;
    }
    return value ?? 0;
  };
  const request = {
    name,
    description: description || null,
    durationDays: number("durationDays"),
    price: number("price"),
    ptSessionCount: number("ptSessionCount"),
    maxFreezeDays: number("maxFreezeDays"),
  };
  return Object.keys(errors).length > 0 ? { errors } : { request };
}
