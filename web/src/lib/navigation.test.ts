import { expect, test } from "vitest";
import { user } from "@/test/app-harness";
import { activeHref, adminNav, trainerNav, visibleNav } from "./navigation";

const labels = (permissions: string[], demo: boolean) =>
  visibleNav(adminNav, user({ permissions }), demo).map(({ label }) => label);

test("mục Bảng điều khiển demo cần cả quyền và backend bật demo", () => {
  expect(labels(["demo:control"], true)).toEqual(["Tổng quan", "Bảng điều khiển demo"]);
  expect(labels(["demo:control"], false)).toEqual(["Tổng quan"]);
  expect(labels([], true)).toEqual(["Tổng quan"]);
});

test("mục Gói tập cần quyền quản lý gói", () => {
  expect(labels(["package:manage"], false)).toEqual(["Tổng quan", "Gói tập"]);
});

test("mục Thu tiền tại quầy cần quyền thu tiền", () => {
  expect(labels(["payment:counter", "package:manage"], false)).toEqual(["Tổng quan", "Thu tiền tại quầy", "Gói tập"]);
});

test("mục Huấn luyện viên cần quyền quản lý PT", () => {
  expect(labels(["trainer:manage"], false)).toEqual(["Tổng quan", "Huấn luyện viên"]);
});

test("mục Check-in trực tiếp cần quyền xem nhật ký", () => {
  expect(labels(["checkin:read:any"], false)).toEqual(["Tổng quan", "Check-in trực tiếp"]);
});

test("mục Bài tập của Admin cần quyền duyệt, Trainer chỉ cần quyền đăng", () => {
  expect(labels(["exercise:approve"], false)).toEqual(["Tổng quan", "Bài tập"]);
  expect(labels(["exercise:create"], false)).toEqual(["Tổng quan"]);
  const trainer = user({ role: "TRAINER", permissions: ["exercise:create"] });
  expect(visibleNav(trainerNav, trainer, false).map(({ label }) => label)).toEqual(["Thư viện bài tập"]);
});

test("mục Kế hoạch chờ duyệt cần quyền duyệt và sáng cả khi đang mở một kế hoạch", () => {
  const trainer = user({ role: "TRAINER", permissions: ["plan:approve:assigned"] });
  expect(visibleNav(trainerNav, trainer, false).map(({ label }) => label)).toEqual(["Kế hoạch chờ duyệt"]);
  expect(activeHref(trainerNav, "/trainer/plans/7")).toBe("/trainer/reviews");
  expect(activeHref(trainerNav, "/trainer/exercises")).toBe("/trainer/exercises");
});

test("mỗi lúc chỉ một mục đang mở", () => {
  expect(activeHref(adminNav, "/admin")).toBe("/admin");
  expect(activeHref(adminNav, "/admin/demo")).toBe("/admin/demo");
  expect(activeHref(adminNav, "/admin/demo/x")).toBe("/admin/demo");
  expect(activeHref(adminNav, "/administrator")).toBeUndefined();
});
