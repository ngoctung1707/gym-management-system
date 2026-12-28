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
// Như khi hai tác vụ này đã được hiện thực.
vi.mock("@/lib/demo-jobs", async (original) => {
  const actual = await original<typeof import("@/lib/demo-jobs")>();
  return {
    ...actual,
    demoJobs: actual.demoJobs.map((job) => ({
      ...job,
      available: job.name === "closeDay" || job.name === "weeklyCycle",
    })),
  };
});

const CLOSE_DAY = "POST /demo/jobs/closeDay/run";
let backend: FakeBackend;
beforeEach(() => {
  backend = resetHarness("/admin/demo").signedInAs(user());
  // 00:30 ngày 29/12 ở Việt Nam, còn là ngày 28 theo UTC.
  backend.replies["GET /demo/clock"] = () => ({
    status: 200,
    body: { now: "2026-12-28T17:30:00Z", overridden: true },
  });
});

const jobRun = (over: object = {}) => ({
  status: 200,
  body: {
    jobName: "closeDay",
    businessDate: "2026-12-29",
    status: "SUCCEEDED",
    processedCount: 12,
    failedCount: 0,
    finishedAt: "2026-12-29T00:31:00+07:00",
    ...over,
  },
});

async function open() {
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
  await screen.findByRole("heading", { name: "Chạy tác vụ định kỳ" });
}
const runButton = (label: string) => screen.getByRole<HTMLButtonElement>("button", { name: `Chạy: ${label}` });
const dateInput = () => screen.getByLabelText<HTMLInputElement>("Ngày nghiệp vụ");

test("tác vụ chưa hiện thực ghi rõ Chưa có và không bấm được", async () => {
  await open();
  const missing = screen.getAllByRole<HTMLButtonElement>("button", { name: /^Chưa có: / });
  expect(missing).toHaveLength(4);
  for (const button of missing) {
    expect(button.disabled).toBe(true);
    expect(button.textContent).toBe("Chưa có");
    fireEvent.click(button);
  }
  expect(backend.calls.filter(({ path }) => path.startsWith("/demo/jobs"))).toEqual([]);
});

test("chạy cho hôm nay theo giờ Việt Nam rồi hiện kết quả", async () => {
  backend.replies[CLOSE_DAY] = () => jobRun();
  await open();
  expect(dateInput().value).toBe("2026-12-29");

  fireEvent.click(runButton("Chốt chuyên cần cuối ngày"));

  expect(await screen.findByText("Thành công")).toBeDefined();
  expect(screen.getByText("Chốt chuyên cần cuối ngày, ngày 29/12/2026")).toBeDefined();
  expect(screen.getByText("Đã xử lý 12, lỗi 0. Xong lúc 00:31.")).toBeDefined();
  expect(backend.calls.find(({ path }) => path === "/demo/jobs/closeDay/run")?.body).toEqual({
    businessDate: "2026-12-29",
  });
});

test.each([
  [{ status: "PARTIAL", failedCount: 2 }, "Có mục bị lỗi", /lỗi 2.*log của backend/],
  [{ status: "FAILED", processedCount: 0 }, "Thất bại", /log của backend/],
  [{ status: "RUNNING", processedCount: 0, finishedAt: null }, "Đang chạy", /không chạy thêm/],
])("kết quả %j hiện bằng chữ", async (over, badge, detail) => {
  backend.replies[CLOSE_DAY] = () => jobRun(over);
  await open();
  fireEvent.click(runButton("Chốt chuyên cần cuối ngày"));
  expect(await screen.findByText(badge)).toBeDefined();
  expect(screen.getByText(detail)).toBeDefined();
});

test("ngày sai thì báo ở ô ngày, không gọi API, sửa xong chạy được", async () => {
  backend.replies["POST /demo/jobs/weeklyCycle/run"] = () =>
    jobRun({ jobName: "weeklyCycle", businessDate: "2026-12-28" });
  await open();
  fireEvent.click(runButton("Chốt tuần và sinh lịch tuần"));
  expect(screen.getByText("Tác vụ này chỉ chạy cho ngày thứ Hai")).toBeDefined();
  expect(document.activeElement).toBe(dateInput());
  expect(backend.count("POST /demo/jobs/weeklyCycle/run")).toBe(0);

  fireEvent.change(dateInput(), { target: { value: "2026-12-28" } });
  fireEvent.click(runButton("Chốt tuần và sinh lịch tuần"));
  expect(await screen.findByText("Thành công")).toBeDefined();
  expect(screen.queryByText("Tác vụ này chỉ chạy cho ngày thứ Hai")).toBeNull();
});

test("lỗi của API: lỗi ở ô ngày, lỗi chung kèm mã tra cứu, và kết quả cũ bị xóa", async () => {
  backend.replies[CLOSE_DAY] = () => jobRun();
  await open();
  const button = runButton("Chốt chuyên cần cuối ngày");
  fireEvent.click(button);
  await screen.findByText("Thành công");

  backend.replies[CLOSE_DAY] = () =>
    problem(400, "VALIDATION_FAILED", { fieldErrors: [{ field: "businessDate", message: "Ngày không dùng được" }] });
  fireEvent.click(button);
  expect(await screen.findByText("Ngày không dùng được")).toBeDefined();
  expect(screen.queryByText("Thành công")).toBeNull();

  backend.replies[CLOSE_DAY] = () => problem(404, "JOB_UNKNOWN");
  fireEvent.click(button);
  const alert = await screen.findByRole("alert");
  expect(alert.textContent).toContain("Không có tác vụ này");
  expect(alert.textContent).toContain("trace-123");
});

test("đang chạy thì bấm tiếp không gửi thêm yêu cầu", async () => {
  let finish = () => {};
  backend.replies[CLOSE_DAY] = () => new Promise((resolve) => (finish = () => resolve(jobRun())));
  await open();
  const button = runButton("Chốt chuyên cần cuối ngày");
  fireEvent.click(button);
  await waitFor(() => expect(button.getAttribute("aria-busy")).toBe("true"));
  fireEvent.click(button);
  fireEvent.click(runButton("Chốt tuần và sinh lịch tuần"));
  finish();
  expect(await screen.findByText("Thành công")).toBeDefined();
  expect(backend.calls.filter(({ path }) => path.startsWith("/demo/jobs"))).toHaveLength(1);
});
