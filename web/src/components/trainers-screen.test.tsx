import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { TrainersScreen } from "./trainers-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const LIST = "GET /admin/trainers";
const trainer = (over: object = {}) => ({
  id: 5,
  fullName: "Quang Minh",
  email: "minh@example.com",
  phone: "0912345678",
  avatarUrl: null,
  specialties: "Giảm mỡ",
  bio: null,
  certificates: null,
  experienceYears: 5,
  maxMembers: 20,
  memberCount: 18,
  isPublic: true,
  status: "ACTIVE",
  ...over,
});

let backend: FakeBackend;
let stored: ReturnType<typeof trainer>[];
beforeEach(() => {
  backend = resetHarness("/admin/trainers").signedInAs(user({ permissions: ["trainer:manage", "trainer:assign"] }));
  stored = [trainer(), trainer({ id: 6, fullName: "Lan", specialties: null, memberCount: 20, status: "LOCKED" })];
  backend.replies[LIST] = () => ({ status: 200, body: stored });
  backend.replies["GET /admin/assignments/pending"] = () => ({ status: 200, body: [{}, {}, {}] });
});

async function open() {
  renderApp(
    {
      "/admin/trainers": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <TrainersScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  await screen.findByRole("button", { name: "Tạo PT" });
}
const row = async (name: string) => (await screen.findByText(name)).closest("tr")!;
const type = (label: string, value: string) => fireEvent.change(screen.getByLabelText(label), { target: { value } });
const inDialog = (name: string) => within(screen.getByRole("dialog")).getByRole("button", { name });
const bodyOf = (key: string) => backend.calls.find(({ method, path }) => `${method} ${path}` === key)?.body;

test("bảng PT, số người chờ phân công và lọc theo trạng thái", async () => {
  await open();
  expect((await row("Quang Minh")).textContent).toContain("18/20");
  expect((await row("Quang Minh")).textContent).toContain("Đang hoạt động");
  expect((await row("Lan")).textContent).toContain("Đã khóa");
  const link = await screen.findByRole("link", { name: "Phân công PT (3 người chờ)" });
  expect(link.getAttribute("href")).toBe("/admin/assignments");

  fireEvent.click(screen.getByRole("button", { name: "Đã khóa" }));
  expect(screen.queryByText("Quang Minh")).toBeNull();
  await row("Lan");
});

test("chưa có PT nào, và không tải được", async () => {
  backend.replies[LIST] = () => problem(500, "INTERNAL_ERROR");
  await open();
  expect((await screen.findByRole("alert")).textContent).toContain("trace-123");
  stored = [];
  backend.replies[LIST] = () => ({ status: 200, body: stored });
  fireEvent.click(screen.getByRole("button", { name: "Thử lại" }));
  await screen.findByText("Chưa có huấn luyện viên");
});

test("tạo PT: báo lỗi tại ô, gửi email hỏng thì giữ dữ liệu, thành công thì nói đã gửi tới đâu", async () => {
  backend.replies["POST /admin/trainers"] = () => problem(503, "EMAIL_UNAVAILABLE");
  await open();
  await row("Quang Minh");
  fireEvent.click(screen.getByRole("button", { name: "Tạo PT" }));
  fireEvent.click(inDialog("Tạo và gửi email"));
  await screen.findByText("Hãy nhập họ tên");
  expect(document.activeElement).toBe(screen.getByLabelText("Họ tên"));
  expect(backend.count("POST /admin/trainers")).toBe(0);

  type("Họ tên", "Tùng");
  type("Email", "tung@example.com");
  type("Số điện thoại", "0987654321");
  fireEvent.click(screen.getByRole("checkbox"));
  fireEvent.click(inDialog("Tạo và gửi email"));
  await within(screen.getByRole("dialog")).findByText(/Chưa gửi được email/);
  expect((screen.getByLabelText("Họ tên") as HTMLInputElement).value).toBe("Tùng");

  backend.replies["POST /admin/trainers"] = () => {
    stored = [...stored, trainer({ id: 7, fullName: "Tùng", email: "tung@example.com" })];
    return { status: 201, body: stored.at(-1) };
  };
  fireEvent.click(inDialog("Tạo và gửi email"));
  await screen.findByText("Đã tạo Tùng, mật khẩu tạm gửi tới tung@example.com.");
  await row("Tùng");
  expect(bodyOf("POST /admin/trainers")).toMatchObject({ fullName: "Tùng", maxMembers: 20, isPublic: false, bio: null });
});

test("sửa PT: điền sẵn dữ liệu, lỗi của backend về đúng ô", async () => {
  backend.replies["PUT /admin/trainers/5"] = () =>
    problem(400, "VALIDATION_FAILED", { fieldErrors: [{ field: "phone", message: "Số điện thoại gồm 10 chữ số" }] });
  await open();
  fireEvent.click(within(await row("Quang Minh")).getByRole("button", { name: "Sửa Quang Minh" }));
  expect((screen.getByLabelText("Số năm kinh nghiệm") as HTMLInputElement).value).toBe("5");
  type("Số điện thoại", "1");
  fireEvent.click(inDialog("Lưu hồ sơ"));
  await screen.findByText("Số điện thoại gồm 10 chữ số");
  expect(bodyOf("PUT /admin/trainers/5")).toMatchObject({ email: "minh@example.com", phone: "1", experienceYears: 5 });
});

test("khóa PT còn học viên: có lối sang danh sách học viên của người đó", async () => {
  backend.replies["POST /admin/trainers/5/lock"] = () => problem(409, "TRAINER_HAS_MEMBERS");
  await open();
  fireEvent.click(within(await row("Quang Minh")).getByRole("button", { name: "Khóa Quang Minh" }));
  fireEvent.click(inDialog("Khóa tài khoản"));
  await screen.findByText("Hãy nhập lý do, ít nhất 3 ký tự");
  type("Lý do", " Nghỉ việc ");
  fireEvent.click(inDialog("Khóa tài khoản"));
  const link = await screen.findByRole("link", { name: "Xem học viên của Quang Minh" });
  expect(link.getAttribute("href")).toBe("/admin/assignments?trainer=5");
  expect(bodyOf("POST /admin/trainers/5/lock")).toEqual({ reason: "Nghỉ việc" });
});

test("khóa rồi mở khóa", async () => {
  backend.replies["POST /admin/trainers/5/lock"] = () => {
    stored = [trainer({ status: "LOCKED" })];
    return { status: 200, body: stored[0] };
  };
  backend.replies["POST /admin/trainers/5/unlock"] = () => {
    stored = [trainer()];
    return { status: 200, body: stored[0] };
  };
  await open();
  fireEvent.click(within(await row("Quang Minh")).getByRole("button", { name: "Khóa Quang Minh" }));
  type("Lý do", "Nghỉ việc");
  fireEvent.click(inDialog("Khóa tài khoản"));
  fireEvent.click(await screen.findByRole("button", { name: "Mở khóa Quang Minh" }));
  await screen.findByRole("button", { name: "Khóa Quang Minh" });
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
});
