import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { KiosksScreen } from "./kiosks-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const LIST = "GET /admin/kiosk-devices";
const CREATE = "POST /admin/kiosk-devices";
const PATCH = "PATCH /admin/kiosk-devices/5";
const device = (over: object = {}) => ({
  id: 5,
  name: "Quầy chính",
  isActive: true,
  lastSeenAt: "2026-12-30T11:02:00Z",
  ...over,
});

let backend: FakeBackend;
let stored: ReturnType<typeof device>[];
beforeEach(() => {
  backend = resetHarness("/admin/kiosks").signedInAs(user({ permissions: ["checkin:read:any", "kiosk:manage"] }));
  stored = [device()];
  backend.replies[LIST] = () => ({ status: 200, body: stored });
});

async function open() {
  renderApp(
    {
      "/admin/kiosks": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <KiosksScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  await screen.findByRole("button", { name: "Tạo thiết bị" });
}
const row = async (name: string) => (await screen.findByText(name)).closest("tr")!;
const inDialog = (name: string) => within(screen.getByRole("dialog")).getByRole("button", { name });
const bodyOf = (key: string) => backend.calls.find(({ method, path }) => `${method} ${path}` === key)?.body;

test("danh sách và lối sang máy Kiosk tải lại cả trang", async () => {
  stored = [device(), device({ id: 6, name: "Cửa sau", isActive: false, lastSeenAt: null })];
  await open();
  expect((await row("Quầy chính")).textContent).toContain("18:02 ngày 30/12/2026");
  expect((await row("Quầy chính")).textContent).toContain("Đang dùng");
  expect((await row("Cửa sau")).textContent).toContain("Chưa kết nối lần nào");
  expect((await row("Cửa sau")).textContent).toContain("Đã vô hiệu hóa");
  const setup = screen.getByRole("link", { name: "Cài đặt máy này làm Kiosk" });
  expect(setup.getAttribute("href")).toBe("/kiosk/setup");
  expect(setup.getAttribute("target")).toBe("_blank");
});

test("tạo thiết bị: khóa hiện một lần, đóng là mất", async () => {
  const writeText = vi.fn(async () => {});
  Object.defineProperty(navigator, "clipboard", { configurable: true, value: { writeText } });
  backend.replies[CREATE] = () => ({ status: 201, body: { id: 9, name: "Quầy B", apiKey: "khoa-bi-mat" } });
  await open();
  fireEvent.click(screen.getByRole("button", { name: "Tạo thiết bị" }));
  fireEvent.click(inDialog("Tạo và lấy khóa"));
  await screen.findByText("Hãy nhập tên thiết bị");
  expect(backend.count(CREATE)).toBe(0);
  fireEvent.change(screen.getByLabelText("Tên thiết bị"), { target: { value: " Quầy B " } });
  fireEvent.click(inDialog("Tạo và lấy khóa"));

  const key = await screen.findByLabelText<HTMLInputElement>("Khóa thiết bị");
  expect(key.value).toBe("khoa-bi-mat");
  expect(bodyOf(CREATE)).toEqual({ name: "Quầy B" });
  fireEvent.click(inDialog("Sao chép khóa"));
  await screen.findByText("Đã sao chép.");
  expect(writeText).toHaveBeenCalledWith("khoa-bi-mat");

  fireEvent.keyDown(screen.getByRole("dialog"), { key: "Escape" });
  expect(screen.getByLabelText("Khóa thiết bị")).toBeDefined();
  fireEvent.click(inDialog("Tôi đã lưu khóa"));
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
  expect(document.body.innerHTML).not.toContain("khoa-bi-mat");
});

test("trình duyệt không cho sao chép thì chỉ cách làm tay", async () => {
  Object.defineProperty(navigator, "clipboard", { configurable: true, value: undefined });
  backend.replies[CREATE] = () => ({ status: 201, body: { id: 9, name: "Quầy B", apiKey: "khoa-bi-mat" } });
  await open();
  fireEvent.click(screen.getByRole("button", { name: "Tạo thiết bị" }));
  fireEvent.change(screen.getByLabelText("Tên thiết bị"), { target: { value: "Quầy B" } });
  fireEvent.click(inDialog("Tạo và lấy khóa"));
  await screen.findByLabelText("Khóa thiết bị");
  fireEvent.click(inDialog("Sao chép khóa"));
  await screen.findByText(/nhấn Ctrl\+C/);
});

test("vô hiệu hóa phải xác nhận, bật lại thì không", async () => {
  backend.replies[PATCH] = ({ body }) => {
    stored = [device(body as object)];
    return { status: 200, body: stored[0] };
  };
  await open();
  await row("Quầy chính");
  fireEvent.click(screen.getByRole("button", { name: "Vô hiệu hóa Quầy chính" }));
  expect(backend.count(PATCH)).toBe(0);
  fireEvent.click(inDialog("Vô hiệu hóa"));
  fireEvent.click(await screen.findByRole("button", { name: "Bật lại Quầy chính" }));
  await screen.findByRole("button", { name: "Vô hiệu hóa Quầy chính" });
  expect(backend.calls.filter(({ method }) => method === "PATCH").map(({ body }) => body)).toEqual([
    { isActive: false },
    { isActive: true },
  ]);
});

test("đổi tên, lỗi của ô hiện ngay dưới ô", async () => {
  backend.replies[PATCH] = () =>
    problem(400, "VALIDATION_FAILED", { fieldErrors: [{ field: "name", message: "Có ký tự không hợp lệ" }] });
  await open();
  await row("Quầy chính");
  fireEvent.click(screen.getByRole("button", { name: "Đổi tên Quầy chính" }));
  fireEvent.change(screen.getByLabelText("Tên thiết bị"), { target: { value: "Quầy mới" } });
  fireEvent.click(inDialog("Lưu tên"));
  await screen.findByText("Có ký tự không hợp lệ");

  backend.replies[PATCH] = () => ({ status: 200, body: device({ name: "Quầy mới" }) });
  fireEvent.click(inDialog("Lưu tên"));
  await screen.findByText("Đã đổi tên thành Quầy mới.");
});

test("chưa có thiết bị, hoặc không tải được", async () => {
  stored = [];
  await open();
  await screen.findByText("Chưa có thiết bị nào");
});
