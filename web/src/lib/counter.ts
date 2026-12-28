import { keepPreviousData, queryOptions } from "@tanstack/react-query";
import { ApiError, getApi, type Schemas } from "@/lib/api";
import { formatNumber } from "@/lib/format";

export type MemberRow = Schemas["MemberRow"];
export type CounterMethod = Schemas["CounterPaymentRequest"]["method"];

export const counterMethods: readonly { value: CounterMethod; label: string }[] = [
  { value: "CASH", label: "Tiền mặt" },
  { value: "BANK_TRANSFER", label: "Chuyển khoản" },
];

export const membersKey = ["admin-members"];

export const memberSearchQuery = (text: string) =>
  queryOptions({
    queryKey: [...membersKey, text],
    queryFn: ({ signal }) => getApi().request("get", "/admin/members", { query: { q: text, size: 10 }, signal }),
    enabled: text !== "",
    placeholderData: keepPreviousData,
  });

export const packagesOnSaleQuery = queryOptions({
  queryKey: ["packages"],
  queryFn: ({ signal }) => getApi().request("get", "/packages", { signal }),
});

export const memberContact = ({ memberCode, phone }: Schemas["MemberRef"]) =>
  [memberCode, phone].filter(Boolean).join(" · ");

/** Vì sao chưa bán được cho người này, `null` nếu bán được. 16–17 tuổi (`NO_LOGIN`) vẫn mua được (BR-49). */
export function cannotSellTo({ userStatus }: MemberRow): string | null {
  switch (userStatus) {
    case "LOCKED":
      return "Tài khoản đang bị khóa";
    case "PENDING_VERIFICATION":
      return "Chưa xác thực email";
    default:
      return null;
  }
}

export function membershipText({ membershipStatus, packageName, membershipEndDate }: MemberRow): string {
  const until = membershipEndDate ? ` ${formatDay(membershipEndDate)}` : "";
  switch (membershipStatus) {
    case "ACTIVE":
      return `Đang dùng ${packageName}, hết hạn${until}`;
    case "PAUSED":
      return `Đang bảo lưu ${packageName}`;
    case "UPCOMING":
      return `${packageName} chưa tới ngày bắt đầu`;
    case "PENDING_PAYMENT":
      return `${packageName} đang chờ thanh toán trên ứng dụng`;
    case "EXPIRED":
      return `${packageName} đã hết hạn${until}`;
    default:
      return "Chưa có gói";
  }
}

/** Những điều Admin phải đọc trước khi xác nhận. Ngày chính xác do backend tính, theo lịch của hệ thống. */
export function salePreview(row: MemberRow): { kind: string; start: string; warning: string | null } {
  const renewing = row.membershipStatus === "ACTIVE" && row.membershipEndDate;
  return {
    kind: renewing ? "Gia hạn" : "Mua mới",
    start: renewing
      ? `${formatDay(addDays(row.membershipEndDate!, 1))}, ngay sau gói đang dùng`
      : "Ngay hôm nay",
    warning:
      row.membershipStatus === "PENDING_PAYMENT"
        ? `${row.packageName} đang chờ thanh toán trên ứng dụng sẽ bị hủy.`
        : renewing
          ? "Nếu hội viên có gói đang chờ thanh toán trên ứng dụng thì gói đó sẽ bị hủy."
          : null,
  };
}

/** Không biết backend đã ghi nhận chưa: mất phản hồi, hoặc lỗi do máy chủ trung gian trả. */
export function isUnknownOutcome(error: unknown): boolean {
  return !(error instanceof ApiError) || error.code === null;
}

/** `2026-12-21` thành `21/12/2026`. Ngày không có giờ nên không quy đổi múi giờ. */
export function formatDay(date: string): string {
  return date.split("-").reverse().join("/");
}

function addDays(date: string, days: number): string {
  const result = new Date(`${date}T00:00:00Z`);
  result.setUTCDate(result.getUTCDate() + days);
  return result.toISOString().slice(0, 10);
}

export function packageSummary({ durationDays, ptSessionCount }: Schemas["MembershipPackage"]): string {
  return `${formatNumber(durationDays)} ngày${ptSessionCount > 0 ? `, ${formatNumber(ptSessionCount)} buổi PT` : ""}`;
}
