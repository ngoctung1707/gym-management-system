import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import type { ManagedExercise } from "@/lib/exercises";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { equipment, managedExercise, muscleGroups, pageOf } from "@/test/exercises";
import { ExercisesScreen } from "./exercises-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const PENDING = "GET /managed-exercises?status=PENDING_REVIEW&page=0&size=20";
const ALL = "GET /managed-exercises?page=0&size=20";
const APPROVE = "POST /exercises/101/approve";

let backend: FakeBackend;
let stored: ManagedExercise[];
beforeEach(() => {
  backend = resetHarness("/admin/exercises").signedInAs(
    user({ permissions: ["exercise:read", "exercise:create", "exercise:approve"] }),
  );
  stored = [managedExercise()];
  backend.replies[PENDING] = () => pageOf(stored);
  backend.replies[ALL] = () => pageOf(stored);
  backend.replies["GET /muscle-groups"] = () => ({ status: 200, body: muscleGroups });
  backend.replies["GET /equipment"] = () => ({ status: 200, body: equipment });
});

async function open(exerciseId: number | null = null) {
  renderApp(
    {
      "/admin/exercises": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <ExercisesScreen exerciseId={exerciseId} />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  await waitFor(() => expect(document.querySelector("main")).not.toBeNull());
}
const click = async (name: string) => fireEvent.click(await screen.findByRole("button", { name }));
const dialog = (name: string | RegExp) => screen.findByRole("dialog", { name });
const sent = (key: string) => backend.calls.filter(({ method, path }) => `${method} ${path}` === key).map(({ body }) => body);

test("mở ra là hàng chờ duyệt kèm số bài, người đăng và cảnh báo trùng tên", async () => {
  stored = [managedExercise({ duplicateOf: [{ id: 7, name: "Zottman Curl" }] })];
  await open();
  const row = (await screen.findByRole("rowheader", { name: /Zottman Curl/ })).closest("tr")!;
  expect(row.textContent).toContain("Trần Quang Minh");
  expect(row.textContent).toContain("Trùng tên bài khác");
  expect(screen.getByRole("button", { name: "Chờ duyệt (1)" }).getAttribute("aria-pressed")).toBe("true");
});

test("không còn bài chờ thì nói rõ, lỗi tải thì có mã tra cứu và thử lại được", async () => {
  stored = [];
  await open();
  expect(await screen.findByText("Không có bài nào chờ duyệt")).toBeDefined();
  backend.replies[ALL] = () => problem(500, "INTERNAL_ERROR");
  await click("Tất cả");
  expect((await screen.findByRole("alert")).textContent).toContain("trace-123");
  stored = [managedExercise({ status: "PUBLISHED" })];
  backend.replies[ALL] = () => pageOf(stored);
  await click("Thử lại");
  expect(await screen.findByText("Đã công khai")).toBeDefined();
});

test("chi tiết đủ thông tin để duyệt, video và bài trùng mở ở thẻ mới", async () => {
  const url = "https://www.youtube.com/watch?v=dQw4w9WgXcQ";
  stored = [
    managedExercise({ detail: { videoSource: "YOUTUBE", videoUrl: url }, duplicateOf: [{ id: 7, name: "Zottman Curl" }] }),
  ];
  await open();
  await click("Xem Zottman Curl");
  const view = await dialog("Zottman Curl");
  for (const text of ["Cuốn tạ xoay cổ tay", "Tay trước", "Ngực", "Tạ đơn", "Cổ tay", "Trung cấp", "Thấp", "Đứng thẳng, cầm tạ đơn."]) {
    expect(view.textContent).toContain(text);
  }
  expect(view.textContent).toContain("gửi lúc 08:15, 30/12/2026");
  expect(view.querySelector("iframe")).toBeNull();
  const links = within(view).getAllByRole("link");
  expect(links.map((link) => link.getAttribute("href"))).toEqual(["/admin/exercises?exercise=7", url]);
  expect(links.every((link) => link.getAttribute("target") === "_blank")).toBe(true);
});

test("duyệt gửi nguyên thời điểm gửi duyệt đang thấy, bấm hai lần vẫn một yêu cầu", async () => {
  backend.replies[APPROVE] = () => {
    const [approved] = stored;
    stored = [];
    return { status: 200, body: { ...approved, status: "PUBLISHED" } };
  };
  await open();
  await click("Xem Zottman Curl");
  const approve = await screen.findByRole("button", { name: "Duyệt bài" });
  fireEvent.click(approve);
  fireEvent.click(approve);
  expect(await screen.findByText("Đã duyệt Zottman Curl.")).toBeDefined();
  expect(await screen.findByText("Không có bài nào chờ duyệt")).toBeDefined();
  expect(sent(APPROVE)).toEqual([{ submittedAt: "2026-12-30T01:15:30.123456Z" }]);
});

test("bài vừa bị sửa: không duyệt được bản cũ, danh sách tải lại", async () => {
  backend.replies[APPROVE] = () => {
    stored = [managedExercise({ summary: { name: "Zottman Curl v2" }, submittedAt: "2026-12-30T02:00:00Z" })];
    return problem(409, "EXERCISE_STATE_CHANGED");
  };
  await open();
  await click("Xem Zottman Curl");
  await click("Duyệt bài");
  expect(await screen.findByText(/Bài vừa được sửa hoặc đã có người xử lý/)).toBeDefined();
  expect(await screen.findByRole("button", { name: "Xem Zottman Curl v2" })).toBeDefined();
  expect(screen.queryByRole("dialog")).toBeNull();
});

test("lỗi khác khi duyệt thì giữ hộp thoại và hiện mã tra cứu", async () => {
  backend.replies[APPROVE] = () => problem(500, "INTERNAL_ERROR");
  await open();
  await click("Xem Zottman Curl");
  await click("Duyệt bài");
  expect((await screen.findByRole("alert")).textContent).toContain("trace-123");
  expect(await dialog("Zottman Curl")).toBeDefined();
});

test("trả lại phải có lý do", async () => {
  const REJECT = "POST /exercises/101/reject";
  backend.replies[REJECT] = () => {
    stored = [];
    return { status: 200, body: managedExercise({ status: "DRAFT", reviewNote: "Thiếu nhịp thở" }) };
  };
  await open();
  await click("Xem Zottman Curl");
  await click("Trả lại");
  await click("Trả lại bài");
  expect(await screen.findByText("Hãy nhập lý do, ít nhất 3 ký tự")).toBeDefined();
  expect(document.activeElement).toBe(screen.getByLabelText("Lý do"));
  expect(sent(REJECT)).toEqual([]);
  fireEvent.change(screen.getByLabelText("Lý do"), { target: { value: " Thiếu nhịp thở " } });
  await click("Trả lại bài");
  expect(await screen.findByText("Đã trả lại Zottman Curl.")).toBeDefined();
  expect(sent(REJECT)).toEqual([{ reason: "Thiếu nhịp thở" }]);
  expect(screen.queryByRole("dialog")).toBeNull();
});

test("sửa bài chờ duyệt gửi kèm bản đang thấy, lưu xong mở lại để duyệt", async () => {
  const UPDATE = "PUT /exercises/101";
  backend.replies[UPDATE] = () => {
    stored = [managedExercise({ summary: { nameVi: "Cuốn tạ Zottman" } })];
    return { status: 200, body: stored[0] };
  };
  await open();
  await click("Sửa Zottman Curl");
  fireEvent.change(await screen.findByLabelText("Tên tiếng Việt"), { target: { value: "Cuốn tạ Zottman" } });
  expect(screen.queryByRole("button", { name: "Lưu nháp" })).toBeNull();
  await click("Lưu thay đổi");
  const view = await dialog("Zottman Curl");
  expect(view.textContent).toContain("Cuốn tạ Zottman");
  expect(within(view).getByRole("button", { name: "Duyệt bài" })).toBeDefined();
  expect(sent(UPDATE)).toEqual([
    expect.objectContaining({ nameVi: "Cuốn tạ Zottman", equipmentIds: [3], submittedAt: "2026-12-30T01:15:30.123456Z" }),
  ]);
});

test("huấn luyện viên vừa sửa trong lúc Admin nhập: báo rõ và giữ chữ đang nhập", async () => {
  backend.replies["PUT /exercises/101"] = () => problem(409, "EXERCISE_STATE_CHANGED");
  await open();
  await click("Sửa Zottman Curl");
  fireEvent.change(await screen.findByLabelText("Hướng dẫn"), { target: { value: "Bản của Admin" } });
  await click("Lưu thay đổi");
  expect((await screen.findByRole("alert")).textContent).toContain("Bài vừa được người khác sửa");
  expect(screen.getByLabelText<HTMLTextAreaElement>("Hướng dẫn").value).toBe("Bản của Admin");
});

test("mở từ liên kết bài trùng thì hiện chi tiết ngay, bài không xem được thì báo lỗi", async () => {
  backend.replies["GET /exercises/7"] = () => ({
    status: 200,
    body: managedExercise({ summary: { id: 7, name: "Curl gốc" } }).detail,
  });
  await open(7);
  expect((await dialog("Curl gốc")).textContent).toContain("Đứng thẳng, cầm tạ đơn.");
  backend.replies["GET /exercises/7"] = () => problem(404, "NOT_FOUND");
});
