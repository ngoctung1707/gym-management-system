import { act, fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { CheckInsScreen } from "./check-ins-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

/** Kênh giả; phần nối thật có kiểm thử ở lib/realtime.test.ts. */
const topic = vi.hoisted(() => ({
  name: "",
  setConnected: (() => {}) as (now: boolean) => void,
  message: (() => {}) as (body: unknown) => void,
}));
vi.mock("@/lib/realtime", async () => {
  const { useEffect, useState } = await import("react");
  return {
    useTopic(name: string, onMessage: (body: unknown) => void, onReady: () => void) {
      const [connected, setConnected] = useState(false);
      useEffect(() => {
        topic.name = name;
        topic.message = onMessage;
        topic.setConnected = (now) => {
          setConnected(now);
          if (now) {
            onReady();
          }
        };
      });
      return connected;
    },
  };
});

const LIST = (query = "page=0&size=20") => `GET /admin/check-ins?${query}`;
const SUMMARY = "GET /admin/check-ins/summary";
const accepted = {
  occurredAt: "2026-12-30T11:02:00Z",
  result: "ACCEPTED",
  method: "FACE",
  member: { memberId: 7, memberCode: "HV0007", fullName: "Vũ Thu Hà", phone: "0912345678", avatarUrl: null },
  reasonCode: null,
  note: null,
  kioskName: "Quầy chính",
};
const refused = { ...accepted, occurredAt: "2026-12-30T11:01:00Z", result: "REJECTED", member: null, reasonCode: "NOT_RECOGNIZED" };
const pageOf = (items: object[], over: object = {}) => ({
  status: 200,
  body: { items, page: 0, size: 20, totalItems: items.length, totalPages: 1, ...over },
});

let backend: FakeBackend;
let items: object[];
beforeEach(() => {
  backend = resetHarness("/admin/check-ins").signedInAs(user({ permissions: ["checkin:read:any", "kiosk:manage"] }));
  items = [refused];
  backend.replies[LIST()] = () => pageOf(items);
  backend.replies[SUMMARY] = () => ({
    status: 200,
    body: { todayCount: 1200 + items.length, lastTwoHoursCount: 5, rejectedTodayCount: 1 },
  });
});

async function open() {
  renderApp(
    {
      "/admin/check-ins": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <CheckInsScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  await screen.findByRole("heading", { name: "Check-in trực tiếp" });
}

const row = async (text: string) => (await screen.findByText(text)).closest("tr")!;
const settle = (task: () => void) => act(async () => task());

test("ba số liệu và nhật ký gồm cả lượt bị từ chối", async () => {
  items = [accepted, refused];
  await open();
  const shown = (await row("Vũ Thu Hà")).textContent;
  expect(shown).toContain("18:02");
  expect(shown).toContain("HV0007 · 0912345678");
  expect(shown).toContain("Đã vào");
  expect(shown).toContain("Khuôn mặt · Quầy chính");
  expect((await row("Không rõ")).textContent).toContain("Không nhận ra khuôn mặt");
  expect(screen.getByLabelText("Lượt vào hôm nay").textContent).toContain("1.202");
  expect(screen.getByLabelText("Check-in trong 2 giờ qua").textContent).toContain("5");
  expect(screen.getByLabelText("Bị từ chối hôm nay").textContent).toContain("1");
  expect(screen.queryByText("Check-in thủ công")).toBeNull();
  expect(screen.getByRole("link", { name: "Thiết bị Kiosk" }).getAttribute("href")).toBe("/admin/kiosks");
});

test("có tin mới thì hiện thêm dòng và số liệu mới, không cần bấm gì", async () => {
  await open();
  await row("Không rõ");
  expect(topic.name).toBe("/topic/admin/check-ins");
  await settle(() => topic.setConnected(true));
  await screen.findByText("Đang cập nhật trực tiếp");

  items = [accepted, refused];
  await settle(() => topic.message(accepted));
  await row("Vũ Thu Hà");
  await waitFor(() => expect(screen.getByLabelText("Lượt vào hôm nay").textContent).toContain("1.202"));
});

test("nối lại sau khi mất kết nối thì tải lại phần đã lỡ", async () => {
  await open();
  await row("Không rõ");
  await settle(() => topic.setConnected(true));
  await settle(() => topic.setConnected(false));
  await screen.findByText(/Chưa có kết nối trực tiếp/);

  items = [accepted, refused];
  await settle(() => topic.setConnected(true));
  await row("Vũ Thu Hà");
});

test("đang mất kết nối thì tải lại mỗi 10 giây", async () => {
  await open();
  await row("Không rõ");
  vi.useFakeTimers({ shouldAdvanceTime: true });
  // Hẹn giờ của lần tải đầu dùng đồng hồ thật: đổi bộ lọc để đặt lại.
  backend.replies[LIST("result=REJECTED&page=0&size=20")] = () => pageOf(items);
  fireEvent.click(screen.getByRole("button", { name: "Bị từ chối" }));
  await act(() => vi.advanceTimersByTimeAsync(100));
  const before = backend.count(LIST("result=REJECTED&page=0&size=20"));
  await act(() => vi.advanceTimersByTimeAsync(10_500));
  expect(backend.count(LIST("result=REJECTED&page=0&size=20"))).toBe(before + 1);

  await settle(() => topic.setConnected(true));
  await act(() => vi.advanceTimersByTimeAsync(100));
  const live = backend.count(LIST("result=REJECTED&page=0&size=20"));
  await act(() => vi.advanceTimersByTimeAsync(30_000));
  expect(backend.count(LIST("result=REJECTED&page=0&size=20"))).toBe(live);
  vi.useRealTimers();
});

test("lọc theo ngày và chuyển trang", async () => {
  backend.replies[LIST()] = () => pageOf(items, { totalItems: 30, totalPages: 2 });
  backend.replies[LIST("page=1&size=20")] = () => pageOf([accepted], { page: 1, totalItems: 30, totalPages: 2 });
  backend.replies[LIST("date=2026-12-29&page=0&size=20")] = () => pageOf([]);
  await open();
  const paging = within(await screen.findByRole("navigation", { name: "Phân trang" }));
  expect(paging.getByRole<HTMLButtonElement>("button", { name: "Mới hơn" }).disabled).toBe(true);
  fireEvent.click(paging.getByRole("button", { name: "Cũ hơn" }));
  await row("Vũ Thu Hà");
  expect(paging.getByText("Trang 2/2")).toBeDefined();

  fireEvent.change(screen.getByLabelText("Ngày"), { target: { value: "2026-12-29" } });
  await screen.findByText("Hãy chọn ngày hoặc kết quả khác.");
});

test("không tải được thì báo lỗi kèm mã tra cứu", async () => {
  backend.replies[LIST()] = () => problem(500, "INTERNAL_ERROR");
  backend.replies[SUMMARY] = () => problem(500, "INTERNAL_ERROR");
  await open();
  await screen.findByText("Chưa tải được nhật ký check-in");
  expect(screen.getAllByText("trace-123").length).toBe(2);
});

test("không có quyền quản lý thiết bị thì không thấy lối vào", async () => {
  backend.signedInAs(user({ permissions: ["checkin:read:any"] }));
  await open();
  await row("Không rõ");
  expect(screen.queryByRole("link", { name: "Thiết bị Kiosk" })).toBeNull();
});
