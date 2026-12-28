import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { type Call, FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { CounterScreen } from "./counter-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const COLLECT = "POST /admin/counter-payments";
const SEARCH = "GET /admin/members?q=ha&size=10";
const row = (over: object = {}, member: object = {}) => ({
  member: { memberId: 7, memberCode: "HV-7", fullName: "Vũ Thu Hà", phone: "0912345678", avatarUrl: null, ...member },
  userStatus: "ACTIVE",
  membershipStatus: "ACTIVE",
  packageName: "Gói 1 tháng",
  membershipEndDate: "2026-12-31",
  lastCheckInDate: null,
  ...over,
});
const packages = [
  { id: 2, name: "Gói 3 tháng", durationDays: 90, price: 1500000, ptSessionCount: 0, maxFreezeDays: 0 },
  { id: 3, name: "Gói kèm PT", durationDays: 90, price: 3900000, ptSessionCount: 8, maxFreezeDays: 0 },
];
const payment = {
  id: 11,
  transactionRef: "TQ261228ABCDEFGH23",
  method: "CASH",
  status: "SUCCESS",
  amount: 1500000,
  originalAmount: 1500000,
  discountAmount: 0,
  refundRequired: false,
  createdAt: "2026-12-28T09:00:00+07:00",
  membership: {
    id: 5,
    package: packages[0],
    status: "UPCOMING",
    price: 1500000,
    startDate: "2027-01-01",
    endDate: "2027-03-31",
    createdAt: "2026-12-28T09:00:00+07:00",
  },
};

let backend: FakeBackend;
let found: object[];
beforeEach(() => {
  backend = resetHarness("/admin/counter").signedInAs(user({ permissions: ["payment:counter"] }));
  found = [row()];
  backend.replies["GET /packages"] = () => ({ status: 200, body: packages });
  backend.replies[SEARCH] = () => ({
    status: 200,
    body: { items: found, page: 0, size: 10, totalItems: found.length, totalPages: 1 },
  });
  backend.replies[COLLECT] = () => ({ status: 201, body: payment });
});

async function search() {
  renderApp(
    {
      "/admin/counter": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <CounterScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  fireEvent.change(await screen.findByLabelText("Hội viên"), { target: { value: " ha " } });
  return within(await screen.findByRole("list", { name: "Kết quả tìm" }));
}

async function fill() {
  const list = await search();
  const pick = list.getByRole("button", { name: "Chọn Vũ Thu Hà, HV-7" });
  await waitFor(() => expect(pick.hasAttribute("disabled")).toBe(false));
  fireEvent.click(pick);
  fireEvent.click(await screen.findByRole("radio", { name: /Gói 3 tháng/ }));
  fireEvent.click(screen.getByRole("radio", { name: "Tiền mặt" }));
}
const openDialog = async () => {
  fireEvent.click(screen.getByRole("button", { name: "Xác nhận đã thu tiền" }));
  return within(await screen.findByRole("dialog"));
};
const calls = () => backend.calls.filter(({ method }: Call) => method === "POST").filter(({ path }) => path.includes("counter"));

test("chưa chọn đủ thì chưa xác nhận được, gói và hình thức không chọn sẵn", async () => {
  await search();
  await screen.findByRole("radio", { name: /Gói 3 tháng/ });
  expect(screen.getAllByRole("radio").every((radio) => !(radio as HTMLInputElement).checked)).toBe(true);
  expect(screen.queryByRole("radio", { name: /thẻ/i })).toBeNull();
  expect(screen.getByRole("button", { name: "Xác nhận đã thu tiền" }).hasAttribute("disabled")).toBe(true);
  expect(screen.getByText("Hãy chọn hội viên")).toBeDefined();
});

test("xác nhận tóm tắt rồi mới gửi, xong hiện kết quả của backend", async () => {
  await fill();
  fireEvent.change(screen.getByLabelText("Ghi chú"), { target: { value: " Đưa 2 triệu " } });
  const dialog = await openDialog();
  expect(dialog.getByRole("heading", { name: "Xác nhận đã thu 1.500.000đ?" })).toBeDefined();
  for (const text of ["Gia hạn", "Vũ Thu Hà · HV-7 · 0912345678", "01/01/2027, ngay sau gói đang dùng", "Tiền mặt"]) {
    expect(dialog.getByText(text)).toBeDefined();
  }
  expect(calls()).toEqual([]);

  fireEvent.click(dialog.getByRole("button", { name: "Đã thu tiền" }));
  await screen.findByRole("heading", { name: "Đã thu 1.500.000đ" });
  expect(calls().map(({ body }) => body)).toEqual([
    { memberId: 7, packageId: 2, method: "CASH", note: "Đưa 2 triệu" },
  ]);
  expect(screen.getByText("01/01/2027 – 31/03/2027")).toBeDefined();
  expect(screen.getByText("TQ261228ABCDEFGH23")).toBeDefined();

  fireEvent.click(screen.getByRole("button", { name: "Thu khoản khác" }));
  expect((await screen.findByLabelText<HTMLInputElement>("Hội viên")).value).toBe("");
});

test("bấm hai lần khi đang gửi chỉ thu một lần", async () => {
  let finish = () => {};
  backend.replies[COLLECT] = () =>
    new Promise((resolve) => {
      finish = () => resolve({ status: 201, body: payment });
    });
  await fill();
  const dialog = await openDialog();
  const button = dialog.getByRole("button", { name: "Đã thu tiền" });
  fireEvent.click(button);
  fireEvent.click(button);
  await waitFor(() => expect(button.getAttribute("aria-busy")).toBe("true"));
  fireEvent.click(button);
  expect(calls()).toHaveLength(1);
  finish();
  await screen.findByRole("heading", { name: "Đã thu 1.500.000đ" });
});

test("mất phản hồi: không gửi lại, bỏ hội viên đã chọn và nhắc kiểm tra gói", async () => {
  backend.replies[COLLECT] = () => "offline";
  await fill();
  fireEvent.click((await openDialog()).getByRole("button", { name: "Đã thu tiền" }));

  const alert = await screen.findByRole("alert");
  expect(alert.textContent).toContain("Đừng thu lại ngay");
  expect(alert.textContent).toContain("Vũ Thu Hà");
  expect(screen.queryByRole("dialog")).toBeNull();
  expect(calls()).toHaveLength(1);
  expect(screen.getByRole("button", { name: "Xác nhận đã thu tiền" }).hasAttribute("disabled")).toBe(true);

  const before = backend.count(SEARCH);
  fireEvent.change(screen.getByLabelText("Hội viên"), { target: { value: "ha" } });
  await waitFor(() => expect(backend.count(SEARCH)).toBeGreaterThan(before));
});

test("backend từ chối thì nói lý do, giữ lựa chọn", async () => {
  backend.replies[COLLECT] = () => problem(422, "PT_PACKAGE_NOT_ALLOWED");
  await fill();
  fireEvent.click((await openDialog()).getByRole("button", { name: "Đã thu tiền" }));

  expect((await screen.findByRole("alert")).textContent).toContain("trace-123");
  expect(screen.getByRole("button", { name: "Đổi hội viên" })).toBeDefined();
});

test("tài khoản khóa không chọn được, không thấy ai thì nói rõ", async () => {
  found = [row({ userStatus: "LOCKED" })];
  const list = await search();
  expect(list.getByText("Tài khoản đang bị khóa")).toBeDefined();
  expect(list.queryByRole("button")).toBeNull();

  backend.replies["GET /admin/members?q=xyz&size=10"] = () => ({
    status: 200,
    body: { items: [], page: 0, size: 10, totalItems: 0, totalPages: 0 },
  });
  fireEvent.change(screen.getByLabelText("Hội viên"), { target: { value: "xyz" } });
  expect(await screen.findByText("Không tìm thấy hội viên")).toBeDefined();
});
