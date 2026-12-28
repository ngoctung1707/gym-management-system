import { fireEvent, screen, waitFor } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { DemoClockScreen } from "./demo-clock-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

let backend: FakeBackend;
beforeEach(() => {
  backend = resetHarness("/admin/demo").signedInAs(user());
});

const clock = (now: string, overridden: boolean) => ({ status: 200, body: { now, overridden } });
const open = () =>
  renderApp(
    {
      "/admin/demo": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <DemoClockScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );

test("giờ thật và giờ giả lập được ghi rõ bằng chữ, đặt giờ kèm +07:00 rồi về giờ thật", async () => {
  backend.replies["GET /demo/clock"] = () => clock("2026-12-27T01:30:00Z", false);
  backend.replies["PUT /demo/clock"] = ({ body }) => {
    const { now } = body as { now: string | null };
    return now ? clock(now, true) : clock("2026-12-27T01:31:00Z", false);
  };
  open();
  expect(await screen.findByText("Giờ thật")).toBeDefined();
  expect(screen.getByText("08:30")).toBeDefined();
  expect(screen.getByText("27/12/2026")).toBeDefined();
  expect(screen.queryByRole("button", { name: "Về giờ thật" })).toBeNull();
  expect(screen.getByRole("link", { name: "Bảng điều khiển demo" }).getAttribute("aria-current")).toBe("page");

  fireEvent.change(screen.getByLabelText("Ngày giờ (giờ Việt Nam)"), { target: { value: "2027-01-05T18:02" } });
  expect(screen.getByText("Sẽ đặt: 05/01/2027, 18:02")).toBeDefined();
  fireEvent.click(screen.getByRole("button", { name: "Đặt giờ" }));
  expect(await screen.findByText("Giờ giả lập")).toBeDefined();
  expect(screen.getByText("05/01/2027")).toBeDefined();

  fireEvent.click(screen.getByRole("button", { name: "Về giờ thật" }));
  expect(await screen.findByText("Giờ thật")).toBeDefined();
  expect(backend.calls.filter(({ method }) => method === "PUT").map(({ body }) => body)).toEqual([
    { now: "2027-01-05T18:02:00+07:00" },
    { now: null },
  ]);
});

test("chưa chọn giờ thì báo ở ô, không gọi API", async () => {
  backend.replies["GET /demo/clock"] = () => clock("2026-12-27T01:30:00Z", false);
  open();
  fireEvent.click(await screen.findByRole("button", { name: "Đặt giờ" }));
  expect(await screen.findByText(/năm từ 2000 đến 2100/)).toBeDefined();
  expect(backend.count("PUT /demo/clock")).toBe(0);
});

test("tắt demo: ẩn mục menu, màn báo đang tắt", async () => {
  open();
  expect(await screen.findByText("Chế độ demo đang tắt")).toBeDefined();
  expect(screen.getByRole("link", { name: "Tổng quan" })).toBeDefined();
  expect(screen.queryByRole("link", { name: "Bảng điều khiển demo" })).toBeNull();
});

test("lỗi khi tải: Admin thấy mã tra cứu, thử lại được", async () => {
  backend.replies["GET /demo/clock"] = () => problem(500, "INTERNAL_ERROR");
  open();
  expect((await screen.findByRole("alert")).textContent).toContain("trace-123");
  backend.replies["GET /demo/clock"] = () => clock("2026-12-27T01:30:00Z", false);
  fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
  await waitFor(() => expect(screen.queryByRole("alert")).toBeNull());
  expect(await screen.findByText("Giờ thật")).toBeDefined();
});
