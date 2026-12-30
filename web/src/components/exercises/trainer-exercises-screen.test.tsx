import { fireEvent, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import type { ManagedExercise } from "@/lib/exercises";
import { trainerNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, user } from "@/test/app-harness";
import { equipment, managedExercise, muscleGroups, pageOf } from "@/test/exercises";
import { TrainerExercisesScreen } from "./trainer-exercises-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const LIBRARY = "GET /exercises?page=0&size=20";
const MINE = "GET /managed-exercises?page=0&size=20";
const CREATE = "POST /exercises";
const UPLOAD = "POST /exercise-media";

let backend: FakeBackend;
let stored: ManagedExercise[];
beforeEach(() => {
  backend = resetHarness("/trainer/exercises").signedInAs(
    user({ role: "TRAINER", permissions: ["exercise:read", "exercise:create"] }),
  );
  stored = [];
  backend.replies[LIBRARY] = () => pageOf([managedExercise({ summary: { id: 1, name: "Back Squat" } }).detail.summary]);
  backend.replies[MINE] = () => pageOf(stored);
  backend.replies["GET /muscle-groups"] = () => ({ status: 200, body: muscleGroups });
  backend.replies["GET /me"] = () => ({ status: 200, body: user({ role: "TRAINER" }) });
  backend.replies["GET /equipment"] = () => ({ status: 200, body: equipment });
});

async function open() {
  renderApp(
    {
      "/trainer/exercises": (
        <AuthGate area="trainer">
          <AppShell title="Trainer Portal" nav={trainerNav}>
            <TrainerExercisesScreen />
          </AppShell>
        </AuthGate>
      ),
    },
    AppProviders,
  );
  await screen.findByRole("button", { name: "Tạo bài tập" });
}
const click = async (name: string) => fireEvent.click(await screen.findByRole("button", { name }));
/** Biểu mẫu và bộ lọc phía sau có ô cùng tên, đang mở biểu mẫu thì chỉ tìm trong đó. */
const field = (label: string) => {
  const form = document.querySelector("form");
  return (form ? within(form) : screen).getByLabelText(label);
};
const type = (label: string, value: string) => fireEvent.change(field(label), { target: { value } });
const check = (group: string, name: string) =>
  fireEvent.click(within(screen.getByRole("group", { name: group })).getByRole("checkbox", { name }));
const sent = (key: string) => backend.calls.filter(({ method, path }) => `${method} ${path}` === key).map(({ body }) => body);
const choose = (label: string, type: string, size = 10) => {
  const file = new File(["x"], "bai-tap.bin", { type });
  Object.defineProperty(file, "size", { value: size });
  fireEvent.change(screen.getByLabelText(`Chọn ${label.toLowerCase()}`), { target: { files: [file] } });
};

async function openForm() {
  await open();
  await click("Tạo bài tập");
  await screen.findByLabelText("Tên tiếng Anh");
}
function fill() {
  type("Tên tiếng Anh", "Zottman Curl");
  type("Tên tiếng Việt", "Cuốn tạ xoay cổ tay");
  type("Loại bài", "STRENGTH");
  type("Loại động tác", "ISOLATION");
  type("Độ khó", "INTERMEDIATE");
  type("Mức va đập", "LOW");
  type("Cách ghi", "REPS");
  type("Hướng dẫn", "Đứng thẳng, cầm tạ đơn.");
  check("Cơ chính", "Tay trước");
}

test("thư viện chung: lọc theo nhóm cơ, thiết bị, độ khó; chỉ xem, không có nút sửa", async () => {
  const filtered = "GET /exercises?muscleGroup=BICEPS&equipmentId=3&difficulty=ADVANCED&page=0&size=20";
  backend.replies["GET /exercises?muscleGroup=BICEPS&page=0&size=20"] = () => pageOf([]);
  backend.replies["GET /exercises?muscleGroup=BICEPS&equipmentId=3&page=0&size=20"] = () => pageOf([]);
  backend.replies[filtered] = () => pageOf([]);
  await open();
  expect(await screen.findByRole("rowheader", { name: /Back Squat/ })).toBeDefined();
  expect(screen.queryByRole("button", { name: /^Sửa/ })).toBeNull();
  await screen.findByRole("option", { name: "Tay trước" });
  type("Nhóm cơ", "BICEPS");
  await screen.findByRole("option", { name: "Tạ đơn" });
  type("Thiết bị", "3");
  type("Độ khó", "ADVANCED");
  expect(await screen.findByText("Không tìm thấy bài tập")).toBeDefined();
  await waitFor(() => expect(backend.count(filtered)).toBe(1));
});

test("tìm kiếm đợi ngừng gõ rồi mới gửi", async () => {
  backend.replies["GET /exercises?q=ganh+ta&page=0&size=20"] = () => pageOf([]);
  await open();
  for (const text of ["g", "ganh", " ganh ta "]) {
    type("Tìm bài tập", text);
  }
  await screen.findByText("Không tìm thấy bài tập");
  expect(backend.calls.filter(({ path }) => path.startsWith("/exercises?q="))).toHaveLength(1);
});

test("bài bị trả lại hiện lý do; bài đã công khai của mình không sửa được", async () => {
  stored = [
    managedExercise({ status: "DRAFT", reviewNote: "Thiếu nhịp thở", reviewedByName: "Admin" }),
    managedExercise({ summary: { id: 102, name: "Face Pull" }, status: "PUBLISHED", canEdit: false }),
  ];
  await open();
  await click("Của tôi");
  const row = (await screen.findByRole("rowheader", { name: /Zottman/ })).closest("tr")!;
  expect(row.textContent).toContain("Bị trả lại");
  expect(row.textContent).toContain("Thiếu nhịp thở");
  expect(screen.getByRole("button", { name: "Sửa Zottman Curl" })).toBeDefined();
  expect(screen.queryByRole("button", { name: "Sửa Face Pull" })).toBeNull();
});

test("thiếu dữ liệu thì báo ở từng ô, không gửi; tiêu điểm tới ô sai đầu tiên kể cả nhóm ô đánh dấu", async () => {
  await openForm();
  await click("Gửi duyệt");
  expect(await screen.findByText("Hãy nhập tên tiếng Anh")).toBeDefined();
  expect(screen.getByText("Chọn ít nhất một nhóm cơ chính")).toBeDefined();
  expect(document.activeElement).toBe(screen.getByLabelText("Tên tiếng Anh"));
  fill();
  check("Cơ chính", "Tay trước");
  await click("Gửi duyệt");
  await waitFor(() =>
    expect(document.activeElement).toBe(
      within(screen.getByRole("group", { name: "Cơ chính" })).getByRole("checkbox", { name: "Ngực" }),
    ),
  );
  expect(backend.count(CREATE)).toBe(0);
});

test("gửi duyệt đúng dữ liệu một lần rồi chuyển sang Của tôi", async () => {
  backend.replies[CREATE] = () => {
    stored = [managedExercise()];
    return { status: 201, body: stored[0] };
  };
  await openForm();
  fill();
  check("Thiết bị", "Tạ đơn");
  check("Chống chỉ định khi đau hoặc chấn thương", "Cổ tay");
  const send = screen.getByRole("button", { name: "Gửi duyệt" });
  fireEvent.click(send);
  fireEvent.click(send);
  expect(await screen.findByText("Đã gửi duyệt Zottman Curl.")).toBeDefined();
  expect(await screen.findByRole("rowheader", { name: /Zottman Curl/ })).toBeDefined();
  expect(sent(CREATE)).toEqual([
    {
      name: "Zottman Curl",
      nameVi: "Cuốn tạ xoay cổ tay",
      instructions: "Đứng thẳng, cầm tạ đơn.",
      category: "STRENGTH",
      mechanic: "ISOLATION",
      difficulty: "INTERMEDIATE",
      impactLevel: "LOW",
      measurementType: "REPS",
      perSide: false,
      primaryMuscleIds: [4],
      secondaryMuscleIds: [],
      contraindications: ["WRIST"],
      equipmentIds: [3],
      imagePath: null,
      videoSource: null,
      videoUrl: null,
      submit: true,
      confirmDuplicateName: false,
      submittedAt: null,
    },
  ]);
});

test("lưu nháp gửi submit là false", async () => {
  backend.replies[CREATE] = () => ({ status: 201, body: managedExercise({ status: "DRAFT" }) });
  await openForm();
  fill();
  await click("Lưu nháp");
  expect(await screen.findByText("Đã lưu nháp Zottman Curl.")).toBeDefined();
  expect(sent(CREATE)).toEqual([expect.objectContaining({ submit: false })]);
});

test("trùng tên: có liên kết tới bài trùng, xác nhận rồi mới đăng; đổi tên thì xác nhận hết hiệu lực", async () => {
  backend.replies[CREATE] = ({ body }) =>
    (body as { confirmDuplicateName: boolean }).confirmDuplicateName
      ? { status: 201, body: managedExercise() }
      : problem(409, "DUPLICATE_NAME_UNCONFIRMED", { meta: { duplicateOf: [{ id: 7, name: "Zottman Curl" }] } });
  await openForm();
  fill();
  await click("Gửi duyệt");
  const warning = await screen.findByRole("alert");
  expect(within(warning).getByRole("link").getAttribute("href")).toBe("/trainer/exercises?exercise=7");
  const confirm = () => screen.getByRole<HTMLInputElement>("checkbox", { name: /vẫn dùng tên này/ });
  expect(document.activeElement).toBe(confirm());
  fireEvent.click(confirm());

  type("Tên tiếng Anh", "Zottman Curls");
  expect(screen.queryByRole("alert")).toBeNull();
  await click("Gửi duyệt");
  await screen.findByRole("alert");
  expect(confirm().checked).toBe(false);
  fireEvent.click(confirm());
  await click("Gửi duyệt");
  await screen.findByText("Đã gửi duyệt Zottman Curl.");
  expect(sent(CREATE).map((body) => (body as { confirmDuplicateName: boolean }).confirmDuplicateName)).toEqual([
    false,
    false,
    true,
  ]);
});

test("tải video xong phát thử được và gửi đúng đường dẫn; tệp quá lớn không gửi đi", async () => {
  let finish = () => {};
  backend.replies[UPLOAD] = () =>
    new Promise((resolve) => {
      finish = () => resolve({ status: 201, body: { path: "exercises/v.mp4", url: "/api/files/exercises/v.mp4" } });
    });
  backend.replies[CREATE] = () => ({ status: 201, body: managedExercise() });
  await openForm();
  fill();
  fireEvent.click(screen.getByRole("radio", { name: /Tải tệp lên/ }));
  choose("Tệp video", "video/mp4", 101 * 1024 * 1024);
  expect(await screen.findByText("Tệp nặng 101 MB, tối đa 100 MB")).toBeDefined();
  expect(backend.count(UPLOAD)).toBe(0);

  choose("Tệp video", "video/mp4");
  expect(await screen.findByText(/Đang tải lên bai-tap.bin/)).toBeDefined();
  await click("Gửi duyệt");
  expect(await screen.findByText("Hãy chọn video")).toBeDefined();
  finish();
  await waitFor(() => expect(document.querySelector("video")?.getAttribute("src")).toBe("/api/files/exercises/v.mp4"));
  fireEvent.error(document.querySelector("video")!);
  expect(screen.getByText(/không phát được video/)).toBeDefined();
  await click("Gửi duyệt");
  await screen.findByText("Đã gửi duyệt Zottman Curl.");
  expect(sent(CREATE)).toEqual([expect.objectContaining({ videoSource: "UPLOAD", videoUrl: "exercises/v.mp4" })]);
});

test("phiên hết hạn lúc điền biểu mẫu: làm mới xong mới gửi tệp, tệp chỉ gửi một lần", async () => {
  let expired = true;
  backend.replies["GET /me"] = () => (expired ? problem(401, "UNAUTHENTICATED") : { status: 200, body: user() });
  backend.replies[UPLOAD] = () =>
    expired ? "offline" : { status: 201, body: { path: "exercises/a.png", url: "/api/files/exercises/a.png" } };
  await openForm();
  const signIn = backend.replies["POST /auth/refresh"]!;
  backend.replies["POST /auth/refresh"] = (call) => {
    expired = false;
    return signIn(call);
  };
  choose("Ảnh minh họa", "image/png");
  expect(await screen.findByRole("button", { name: "Bỏ ảnh minh họa" })).toBeDefined();
  expect(backend.count(UPLOAD)).toBe(1);
});

test("ảnh đang tải thì chưa lưu được, tải hỏng thì báo ở ô ảnh", async () => {
  let fail = () => {};
  backend.replies[UPLOAD] = () =>
    new Promise((resolve) => {
      fail = () => resolve(problem(422, "FILE_INVALID"));
    });
  await openForm();
  fill();
  choose("Ảnh minh họa", "image/png");
  await click("Lưu nháp");
  expect(await screen.findByText("Hãy đợi tệp tải lên xong rồi lưu")).toBeDefined();
  expect(backend.count(CREATE)).toBe(0);
  fail();
  expect(await screen.findByText("Tệp sai định dạng hoặc quá dung lượng")).toBeDefined();
});

test("liên kết YouTube sai báo ngay tại ô", async () => {
  backend.replies[CREATE] = () => problem(422, "VIDEO_INVALID");
  await openForm();
  fill();
  fireEvent.click(screen.getByRole("radio", { name: "Liên kết YouTube" }));
  fireEvent.change(screen.getByRole("textbox", { name: "Liên kết YouTube" }), { target: { value: "https://example.com/x" } });
  await click("Gửi duyệt");
  expect(await screen.findByText("Video hoặc liên kết YouTube không hợp lệ")).toBeDefined();
});

test("đóng khi đang nhập dở thì hỏi lại, chưa nhập gì thì đóng luôn", async () => {
  await openForm();
  await click("Đóng");
  expect(screen.queryByRole("dialog")).toBeNull();
  await click("Tạo bài tập");
  type("Tên tiếng Anh", "Z");
  await click("Đóng");
  await click("Nhập tiếp");
  expect(screen.getByLabelText<HTMLInputElement>("Tên tiếng Anh").value).toBe("Z");
  await click("Đóng");
  await click("Bỏ thay đổi");
  await waitFor(() => expect(screen.queryByRole("dialog")).toBeNull());
});

test("sửa bài chờ duyệt chỉ có một nút lưu", async () => {
  stored = [managedExercise()];
  backend.replies["GET /managed-exercises?status=PENDING_REVIEW&page=0&size=20"] = () => pageOf(stored);
  await open();
  await click("Chờ duyệt");
  await click("Sửa Zottman Curl");
  expect(await screen.findByRole("button", { name: "Lưu thay đổi" })).toBeDefined();
  expect(screen.queryByRole("button", { name: "Gửi duyệt" })).toBeNull();
  expect(screen.getByText(/bài xuống cuối hàng chờ/)).toBeDefined();
});
