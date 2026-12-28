import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { adminNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { AssignmentsScreen } from "./assignments-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const ASSIGN = "POST /admin/assignments";
const PENDING = "GET /admin/assignments/pending";
const members = (query: string) => `GET /admin/members?${query}`;
const ha = { memberId: 7, memberCode: "HV-7", fullName: "Vũ Thu Hà", phone: "0912345678", avatarUrl: null };
const trainer = (id: number, fullName: string, memberCount: number, status = "ACTIVE") => ({
  id,
  fullName,
  email: `${id}@example.com`,
  specialties: null,
  maxMembers: 20,
  memberCount,
  isPublic: true,
  status,
});
const suggestion = (trainerId: number, fullName: string, memberCount: number, matchingDays = 0) => ({
  trainerId,
  fullName,
  specialties: null,
  memberCount,
  maxMembers: 20,
  matchingDays,
});
const waiting = (over: object = {}) => ({
  member: ha,
  membershipId: 3,
  packageName: "Gói kèm PT",
  startDate: "2026-12-28",
  goalName: null,
  availableDays: [],
  preferredTrainerId: null,
  suggestions: [suggestion(5, "Minh", 18), suggestion(6, "Lan", 20)],
  ...over,
});
const assigned = (over: object = {}) => ({
  member: ha,
  userStatus: "ACTIVE",
  membershipStatus: "ACTIVE",
  packageName: "Gói kèm PT",
  membershipEndDate: "2027-01-26",
  lastCheckInDate: null,
  trainerId: 5,
  trainerName: "Minh",
  ...over,
});
const pageOf = (items: object[], page = 0, totalPages = 1) => ({
  status: 200,
  body: { items, page, size: 20, totalItems: items.length, totalPages },
});

let backend: FakeBackend;
let pending: object[];
beforeEach(() => {
  backend = resetHarness("/admin/assignments").signedInAs(user({ permissions: ["trainer:assign", "trainer:manage"] }));
  pending = [waiting()];
  backend.replies[PENDING] = () => ({ status: 200, body: pending });
  backend.replies["GET /admin/trainers"] = () => ({
    status: 200,
    body: [trainer(5, "Minh", 18), trainer(6, "Lan", 20), trainer(8, "Tùng", 0), trainer(9, "Khoa", 0, "LOCKED")],
  });
});

function open(trainerId: number | null = null) {
  renderApp(
    {
      "/admin/assignments": (
        <AuthGate area="admin">
          <AppShell title="Quản trị phòng tập" nav={adminNav}>
            <AssignmentsScreen trainerId={trainerId} />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
}
const dialog = () => within(screen.getByRole("dialog"));
const radio = (name: RegExp) => dialog().getByRole("radio", { name }) as HTMLInputElement;

test("phân công người đang chờ: PT đã đủ không chọn được, xong thì hết người chờ", async () => {
  backend.replies[ASSIGN] = () => {
    pending = [];
    return {
      status: 201,
      body: { id: 1, memberId: 7, trainerId: 5, trainerName: "Minh", status: "ACTIVE", startDate: "2026-12-28", endDate: "2027-01-26" },
    };
  };
  open();
  const list = within(await screen.findByRole("list", { name: "Hội viên chưa có PT" }));
  list.getByText("Hội viên chưa khai ngày rảnh");
  screen.getByRole("button", { name: "Chưa có PT (1)" });
  fireEvent.click(list.getByRole("button", { name: "Chọn PT cho Vũ Thu Hà, HV-7" }));

  expect(radio(/Lan/).disabled).toBe(true);
  expect(dialog().queryByText(/Trùng/)).toBeNull();
  expect((dialog().getByRole("button", { name: "Hãy chọn PT" }) as HTMLButtonElement).disabled).toBe(true);
  fireEvent.click(radio(/Minh/));
  fireEvent.click(dialog().getByRole("button", { name: "Phân công Minh" }));

  await screen.findByText("Minh phụ trách Vũ Thu Hà đến hết 26/01/2027.");
  await screen.findByText("Không còn ai chờ phân công");
  expect(backend.calls.find(({ path, method }) => method === "POST" && path === "/admin/assignments")?.body).toEqual({
    memberId: 7,
    trainerId: 5,
  });
});

test("ngày rảnh, số ngày trùng và PT mong muốn được chọn sẵn", async () => {
  pending = [
    waiting({ goalName: "Tăng cơ", availableDays: [1, 3], preferredTrainerId: 5, suggestions: [suggestion(5, "Minh", 18, 2)] }),
  ];
  open();
  await screen.findByText("Tăng cơ · Rảnh Thứ 2, Thứ 4");
  fireEvent.click(screen.getByRole("button", { name: /^Chọn PT cho/ }));
  expect(radio(/Minh/).checked).toBe(true);
  dialog().getByText("18/20 học viên · Trùng 2 ngày rảnh");
  dialog().getByText("Hội viên muốn tập với Minh.");
});

test("PT mong muốn đã đủ hoặc bị khóa: vẫn hiện nguyện vọng, không chọn sẵn", async () => {
  pending = [waiting({ preferredTrainerId: 6 }), waiting({ membershipId: 4, preferredTrainerId: 9 })];
  open();
  await screen.findByText("Hội viên muốn tập với Lan, nhưng PT này đã đủ học viên.");
  await screen.findByText("Hội viên muốn tập với Khoa, nhưng tài khoản của PT này đang bị khóa.");
  fireEvent.click(screen.getAllByRole("button", { name: /^Chọn PT cho/ })[0]);
  expect(dialog().getAllByRole("radio").some((item) => (item as HTMLInputElement).checked)).toBe(false);
});

test("PT vừa hết chỗ: báo lỗi, số liệu mới và bỏ lựa chọn cũ", async () => {
  backend.replies[ASSIGN] = () => {
    pending = [waiting({ suggestions: [suggestion(5, "Minh", 20)] })];
    return problem(409, "TRAINER_FULL");
  };
  open();
  fireEvent.click(await screen.findByRole("button", { name: /^Chọn PT cho/ }));
  fireEvent.click(radio(/Minh/));
  fireEvent.click(dialog().getByRole("button", { name: "Phân công Minh" }));
  await dialog().findByText(/đã đủ số học viên tối đa/);
  await waitFor(() => expect(radio(/Minh/).disabled).toBe(true));
  dialog().getByRole("button", { name: "Hãy chọn PT" });
});

test("không tải được danh sách chờ", async () => {
  backend.replies[PENDING] = () => problem(500, "INTERNAL_ERROR");
  open();
  expect((await screen.findByRole("alert")).textContent).toContain("Chưa tải được danh sách chờ");
});

test("thẻ Đã phân công: không tự tải mọi hội viên, tìm theo tên thì gửi lên backend", async () => {
  backend.replies[members("q=ha&page=0&size=20")] = () =>
    pageOf([assigned(), assigned({ member: { ...ha, memberId: 8, memberCode: "HV-8" }, trainerId: null, trainerName: null })]);
  open();
  await screen.findByRole("list", { name: "Hội viên chưa có PT" });
  fireEvent.click(screen.getByRole("button", { name: "Đã phân công" }));
  screen.getByText("Chọn PT hoặc tìm hội viên");
  expect(backend.calls.some(({ path }) => path.startsWith("/admin/members"))).toBe(false);

  fireEvent.change(screen.getByLabelText("Hội viên"), { target: { value: " ha " } });
  const list = within(await screen.findByRole("list", { name: "Hội viên" }));
  list.getByText("PT phụ trách: Minh");
  list.getByText("Chưa có PT");
  expect(list.getAllByRole("button")).toHaveLength(1);
});

test("mở từ PT đang khóa dở: chuyển hết học viên sang người khác", async () => {
  let rows = [assigned()];
  backend.replies[members("trainerId=5&page=0&size=20")] = () => pageOf(rows);
  backend.replies[ASSIGN] = () => {
    rows = [];
    return {
      status: 201,
      body: { id: 2, memberId: 7, trainerId: 8, trainerName: "Tùng", status: "ACTIVE", startDate: "2026-12-28", endDate: "2027-01-26" },
    };
  };
  open(5);
  fireEvent.click(await screen.findByRole("button", { name: "Đổi PT cho Vũ Thu Hà, HV-7" }));
  dialog().getByText("Minh thôi phụ trách từ hôm nay, PT mới bắt đầu ngay.");
  // Không có người đang phụ trách và người bị khóa.
  expect(dialog().getAllByRole("radio")).toHaveLength(2);
  fireEvent.click(radio(/Tùng/));
  fireEvent.click(dialog().getByRole("button", { name: "Phân công Tùng" }));
  await screen.findByText("PT này không còn học viên");
});

test("nhiều trang: sang trang, và lùi lại khi trang cuối không còn ai", async () => {
  let totalPages = 2;
  backend.replies[members("trainerId=5&page=0&size=20")] = () => pageOf([assigned()], 0, totalPages);
  backend.replies[members("trainerId=5&page=1&size=20")] = () =>
    pageOf(totalPages === 2 ? [assigned({ member: { ...ha, fullName: "Người cuối" } })] : [], 1, totalPages);
  backend.replies[ASSIGN] = () => {
    totalPages = 1;
    return {
      status: 201,
      body: { id: 2, memberId: 7, trainerId: 8, trainerName: "Tùng", status: "ACTIVE", startDate: "2026-12-28", endDate: "2027-01-26" },
    };
  };
  open(5);
  fireEvent.click(await screen.findByRole("button", { name: "Trang sau" }));
  fireEvent.click(await screen.findByRole("button", { name: "Đổi PT cho Người cuối, HV-7" }));
  fireEvent.click(radio(/Tùng/));
  fireEvent.click(dialog().getByRole("button", { name: "Phân công Tùng" }));
  await screen.findByRole("button", { name: "Đổi PT cho Vũ Thu Hà, HV-7" });
  expect(screen.queryByRole("navigation", { name: "Phân trang" })).toBeNull();
});
