import { expect, test } from "vitest";
import { ApiError } from "@/lib/api";
import { cannotSellTo, isUnknownOutcome, type MemberRow, membershipText, salePreview } from "./counter";

const row = (over: Partial<MemberRow> = {}): MemberRow => ({
  member: { memberId: 1, memberCode: "HV-1", fullName: "Vũ Thu Hà" },
  userStatus: "ACTIVE",
  membershipStatus: null,
  ...over,
});
const active = row({ membershipStatus: "ACTIVE", packageName: "Gói 3 tháng", membershipEndDate: "2026-12-31" });
const waiting = row({ membershipStatus: "PENDING_PAYMENT", packageName: "Gói 1 tháng" });

test("đang dùng gói thì là gia hạn, nối tiếp ngày hết hạn", () => {
  expect(salePreview(active)).toMatchObject({ kind: "Gia hạn", start: "01/01/2027, ngay sau gói đang dùng" });
  expect(salePreview(row())).toEqual({ kind: "Mua mới", start: "Ngay hôm nay", warning: null });
  expect(salePreview(row({ membershipStatus: "EXPIRED", membershipEndDate: "2026-12-01" })).kind).toBe("Mua mới");
});

test("nói rõ gói chờ nào sẽ bị hủy, không biết chắc thì nói chung", () => {
  expect(salePreview(waiting).warning).toBe("Gói 1 tháng đang chờ thanh toán trên ứng dụng sẽ bị hủy.");
  expect(salePreview(active).warning).toMatch(/^Nếu hội viên có gói đang chờ/);
});

test("khóa và chưa xác thực thì không bán, 16–17 tuổi vẫn bán", () => {
  expect(cannotSellTo(row({ userStatus: "LOCKED" }))).toMatch(/khóa/);
  expect(cannotSellTo(row({ userStatus: "PENDING_VERIFICATION" }))).toMatch(/xác thực/);
  expect(cannotSellTo(row({ userStatus: "NO_LOGIN" }))).toBeNull();
});

test("trạng thái gói bằng chữ", () => {
  expect(membershipText(active)).toBe("Đang dùng Gói 3 tháng, hết hạn 31/12/2026");
  expect(membershipText(waiting)).toBe("Gói 1 tháng đang chờ thanh toán trên ứng dụng");
  expect(membershipText(row())).toBe("Chưa có gói");
});

test("chỉ lỗi có mã của backend mới chắc là chưa ghi nhận", () => {
  expect(isUnknownOutcome(ApiError.network())).toBe(true);
  expect(isUnknownOutcome(ApiError.fromBody(502, "Bad Gateway"))).toBe(true);
  expect(isUnknownOutcome(ApiError.fromBody(409, { code: "PACKAGE_UNAVAILABLE" }))).toBe(false);
});
