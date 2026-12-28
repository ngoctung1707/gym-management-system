import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { PackagesScreen } from "./packages-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const LIST = "GET /admin/packages";
const item = (over: object = {}) => ({
  id: 2,
  name: "Gói 3 tháng",
  description: "Tập 90 ngày",
  durationDays: 90,
  price: 1500000,
  ptSessionCount: 0,
  maxFreezeDays: 15,
  status: "ACTIVE",
  activeMemberCount: 141,
  ...over,
});

let backend: FakeBackend;
let stored: ReturnType<typeof item>[];
beforeEach(() => {
  backend = resetHarness("/admin/packages").signedInAs(user({ permissions: ["package:manage"] }));
  stored = [
    item(),
    item({ id: 3, name: "Gói 3 tháng + 8 PT", price: 3900000, ptSessionCount: 8, status: "HIDDEN", activeMemberCount: 22 }),
  ];
  backend.replies[LIST] = () => ({ status: 200, body: stored });
});

async function open() {
  renderApp(
    {
      "/admin/packages": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <PackagesScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  await screen.findByRole("button", { name: "Tạo gói" });
}
const row = async (name: string) => (await screen.findByRole("rowheader", { name })).closest("tr")!;
const type = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
const dialogButton = (name: string) => within(screen.getByRole("dialog")).getByRole("button", { name });

test("bảng gói: tiền, thời hạn, PT, trạng thái bằng chữ và số người đang dùng", async () => {
  await open();
  const cells = async (name: string) => [...(await row(name)).querySelectorAll("td")].map((td) => td.textContent);
  expect((await cells("Gói 3 tháng")).slice(0, 5)).toEqual(["90 ngày", "1.500.000đ", "Không", "Đang bán", "141"]);
  expect((await cells("Gói 3 tháng + 8 PT")).slice(1, 5)).toEqual(["3.900.000đ", "8 buổi", "Đã ẩn", "22"]);
});

test("lọc theo trạng thái, không có gói nào thì nói rõ", async () => {
  backend.replies["GET /admin/packages?status=HIDDEN"] = () => ({ status: 200, body: [] });
  await open();
  await row("Gói 3 tháng");
  const hidden = screen.getByRole("button", { name: "Đã ẩn" });
  fireEvent.click(hidden);
  expect(await screen.findByText("Không có gói nào ở trạng thái này")).toBeDefined();
  expect(hidden.getAttribute("aria-pressed")).toBe("true");
});

test("không tải được: có mã tra cứu, thử lại thì hiện bảng", async () => {
  backend.replies[LIST] = () => problem(500, "INTERNAL_ERROR");
  await open();
  const alert = await screen.findByRole("alert");
  expect(alert.textContent).toContain("Chưa tải được danh sách gói");
  expect(alert.textContent).toContain("trace-123");
  backend.replies[LIST] = () => ({ status: 200, body: stored });
  fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
  await row("Gói 3 tháng");
});

test("tạo gói: ô sai báo tại chỗ, sửa xong gửi đúng dữ liệu rồi tải lại bảng", async () => {
  backend.replies["POST /admin/packages"] = ({ body }) => {
    const created = item({ ...(body as object), id: 9, activeMemberCount: 0 });
    stored = [...stored, created];
    return { status: 201, body: created };
  };
  await open();
  fireEvent.click(screen.getByRole("button", { name: "Tạo gói" }));
  type("Giá (đồng)", "4.999");
  fireEvent.click(dialogButton("Tạo gói"));
  expect(await screen.findByText("Hãy nhập tên gói")).toBeDefined();
  expect(screen.getByText("Nhập số nguyên từ 5.000đ đến 999.999.999đ")).toBeDefined();
  expect(document.activeElement).toBe(screen.getByLabelText("Tên gói"));
  expect(backend.count("POST /admin/packages")).toBe(0);

  type("Tên gói", "Gói tuần");
  type("Thời hạn (ngày)", "7");
  type("Giá (đồng)", "200.000");
  fireEvent.click(dialogButton("Tạo gói"));

  await row("Gói tuần");
  expect(screen.queryByRole("dialog")).toBeNull();
  expect(backend.calls.find(({ method, path }) => method === "POST" && path === "/admin/packages")?.body).toEqual({
    name: "Gói tuần",
    description: null,
    durationDays: 7,
    price: 200000,
    ptSessionCount: 0,
    maxFreezeDays: 0,
  });
});

test("sửa gói: điền sẵn, nhắc không đổi gói đã bán, lỗi của API về đúng ô và giữ chữ đã nhập", async () => {
  backend.replies["PUT /admin/packages/2"] = () =>
    problem(400, "VALIDATION_FAILED", { fieldErrors: [{ field: "name", message: "Tên này không dùng được" }] });
  await open();
  fireEvent.click(within(await row("Gói 3 tháng")).getByRole("button", { name: "Sửa Gói 3 tháng" }));
  expect(screen.getByText(/Không đổi giá của gói đã bán/)).toBeDefined();
  expect(screen.getByLabelText<HTMLInputElement>("Giá (đồng)").value).toBe("1500000");
  expect(screen.getByLabelText<HTMLTextAreaElement>("Mô tả").value).toBe("Tập 90 ngày");

  type("Giá (đồng)", "1700000");
  fireEvent.click(dialogButton("Lưu gói"));
  expect(await screen.findByText("Tên này không dùng được")).toBeDefined();
  expect(screen.getByLabelText<HTMLInputElement>("Giá (đồng)").value).toBe("1700000");

  backend.replies["PUT /admin/packages/2"] = ({ body }) => {
    stored = [item(body as object)];
    return { status: 200, body: stored[0] };
  };
  fireEvent.click(dialogButton("Lưu gói"));
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
  expect(await screen.findByText("1.700.000đ")).toBeDefined();
});

test("ẩn gói phải hỏi lại; bán lại thì làm ngay", async () => {
  const change = (id: number) => (call: { body: unknown }) => {
    stored = stored.map((entry) => (entry.id === id ? { ...entry, ...(call.body as object) } : entry));
    return { status: 200, body: stored.find((entry) => entry.id === id) };
  };
  backend.replies["PATCH /admin/packages/2/status"] = change(2);
  backend.replies["PATCH /admin/packages/3/status"] = change(3);
  await open();

  fireEvent.click(within(await row("Gói 3 tháng")).getByRole("button", { name: "Ẩn Gói 3 tháng" }));
  fireEvent.click(dialogButton("Giữ lại"));
  expect(backend.count("PATCH /admin/packages/2/status")).toBe(0);

  fireEvent.click(within(await row("Gói 3 tháng")).getByRole("button", { name: "Ẩn Gói 3 tháng" }));
  fireEvent.click(dialogButton("Ẩn gói"));
  await waitFor(async () => expect((await row("Gói 3 tháng")).textContent).toContain("Đã ẩn"));

  fireEvent.click(within(await row("Gói 3 tháng + 8 PT")).getByRole("button", { name: "Bán lại Gói 3 tháng + 8 PT" }));
  await waitFor(async () => expect((await row("Gói 3 tháng + 8 PT")).textContent).toContain("Đang bán"));
  expect(screen.queryByRole("dialog")).toBeNull();
});
