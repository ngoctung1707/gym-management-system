import { act, fireEvent, screen, waitFor, within } from "@testing-library/react";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AuthGate } from "@/components/auth/auth-gate";
import { AppShell } from "@/components/shell/app-shell";
import { trainerNav } from "@/lib/navigation";
import type { TrainerPlanDetail } from "@/lib/plan-reviews";
import { type Call, FakeBackend, harness, problem, renderApp, resetHarness, router, user } from "@/test/app-harness";
import { managedExercise, muscleGroups, pageOf } from "@/test/exercises";
import { issue, okCheck, reviewItem, trainerPlan } from "@/test/plan-reviews";
import { PlanReviewScreen } from "./plan-review-screen";
import { PlanReviewsScreen } from "./plan-reviews-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

const LIST = "GET /trainer/plan-reviews";
const DETAIL = "GET /trainer/workout-plans/31";
const SAVE = "PUT /trainer/workout-plans/31";
const CHECK = "POST /trainer/workout-plans/check";
const APPROVE = "POST /trainer/workout-plans/31/approve";
const REJECT = "POST /trainer/workout-plans/31/reject";

let backend: FakeBackend;
let stored: TrainerPlanDetail;
beforeEach(() => {
  backend = resetHarness("/trainer/plans/31").signedInAs(
    user({ role: "TRAINER", permissions: ["plan:approve:assigned", "exercise:read"] }),
  );
  stored = trainerPlan();
  backend.replies[LIST] = () => ({ status: 200, body: [reviewItem()] });
  backend.replies[DETAIL] = () => ({ status: 200, body: stored });
  backend.replies[CHECK] = () => ({ status: 200, body: okCheck });
  backend.replies[SAVE] = () => ({ status: 200, body: stored });
  backend.replies[APPROVE] = () => ({ status: 200, body: stored.plan.summary });
  backend.replies[REJECT] = () => ({ status: 200, body: stored.plan.summary });
  backend.replies["GET /muscle-groups"] = () => ({ status: 200, body: muscleGroups });
});
afterEach(() => vi.restoreAllMocks());

function open() {
  const shell = (screen: React.ReactNode) => (
    <AuthGate area="trainer">
      <AppShell title="Trainer Portal" nav={trainerNav}>
        {screen}
      </AppShell>
    </AuthGate>
  );
  renderApp(
    { "/trainer/reviews": shell(<PlanReviewsScreen />), "/trainer/plans/31": shell(<PlanReviewScreen planId={31} />) },
    AppProviders,
  );
}
const button = (name: string | RegExp) => screen.getByRole("button", { name });
const click = (name: string | RegExp) => fireEvent.click(button(name));
const bodies = (key: string) =>
  backend.calls.filter(({ method, path }) => `${method} ${path}` === key).map(({ body }) => body);
const daysSent = (key: string) =>
  bodies(key).map((body) => (body as { sessions: { dayOfWeek: number }[] }).sessions.map(({ dayOfWeek }) => dayOfWeek));
async function openPlan() {
  open();
  await screen.findByText("Bench Press");
}
const enabled = (name: string) => waitFor(() => expect(button(name)).toHaveProperty("disabled", false), { timeout: 3000 });

// ------------------------------------------------------------- TP-01

test("danh sách: thông tin từng kế hoạch, cảnh báo, tìm không cần gõ dấu", async () => {
  router.url = "/trainer/reviews";
  backend.replies[LIST] = () => ({
    status: 200,
    body: [
      reviewItem({ warnings: ["Chỉ số cơ thể đã quá 90 ngày, nên đo lại"] }),
      reviewItem({ planId: 32, member: { memberId: 8, memberCode: "GYM0008", fullName: "Đỗ Khang" } }),
    ],
  });
  open();
  expect(await screen.findByText("2 kế hoạch đang chờ")).toBeTruthy();
  const row = screen.getByRole("row", { name: /Phạm An/ });
  expect(row).toHaveProperty("textContent", expect.stringContaining("Tăng cơ"));
  expect(row).toHaveProperty("textContent", expect.stringContaining("Trên – Dưới, 2 buổi/tuần"));
  expect(row).toHaveProperty("textContent", expect.stringContaining("08:12, 04/03/2030"));
  expect(row).toHaveProperty("textContent", expect.stringContaining("Chỉ số cơ thể đã quá 90 ngày"));
  expect(screen.getByRole("link", { name: "Xem kế hoạch của Phạm An" }).getAttribute("href")).toBe("/trainer/plans/31");

  fireEvent.change(screen.getByLabelText("Tìm học viên"), { target: { value: "do khang" } });
  expect(screen.queryByText("Phạm An")).toBeNull();
  expect(screen.getByText("Đỗ Khang")).toBeTruthy();
  fireEvent.change(screen.getByLabelText("Tìm học viên"), { target: { value: "xyz" } });
  expect(screen.getByText("Không tìm thấy học viên")).toBeTruthy();
});

test("danh sách trống và lỗi tải", async () => {
  router.url = "/trainer/reviews";
  backend.replies[LIST] = () => problem(500, "INTERNAL_ERROR");
  open();
  expect(await screen.findByText("Chưa tải được danh sách chờ duyệt")).toBeTruthy();
  backend.replies[LIST] = () => ({ status: 200, body: [] });
  click("Thử lại");
  expect(await screen.findByText("Không còn kế hoạch nào chờ duyệt")).toBeTruthy();
});

// ------------------------------------------------------------- TP-02

test("phát hiện thể trạng có chỉ số gốc, ngưỡng, ngày đo; số ước lượng có nhãn", async () => {
  stored = trainerPlan();
  stored.assessment!.findings = [
    { type: "HIGH_BMI", measuredValue: 31.2, thresholdValue: 30, basis: "MEASURED", measuredAt: "2030-03-01T01:00:00Z", effect: "Tránh bài va đập cao." },
    { type: "HIGH_BODY_FAT", measuredValue: 27.5, thresholdValue: 25, basis: "ESTIMATED", measuredAt: "2030-02-20T18:00:00Z", effect: "Nên giảm mỡ." },
  ];
  await openPlan();
  const item = (title: string) => screen.getByText(title).closest("li")!.textContent;
  expect(item("BMI từ ngưỡng 30")).toContain("31,2, đo ngày 01/03/2030");
  expect(item("BMI từ ngưỡng 30")).not.toContain("ước lượng");
  // 18 giờ UTC đã sang ngày hôm sau ở Việt Nam
  expect(item("% mỡ từ ngưỡng 25")).toContain("27,5 %, đo ngày 21/02/2030ước lượng");
});

test("chi tiết có hồ sơ, tuyên bố miễn trừ; ngày nghỉ cố định bị khóa; chưa có ô nhận xét", async () => {
  await openPlan();
  expect(screen.getByRole("heading", { level: 1 })).toHaveProperty("textContent", expect.stringContaining("Kế hoạch của Phạm An"));
  expect(screen.getByText("Nam · 27 tuổi · GYM0007")).toBeTruthy();
  expect(screen.getByText("Đau vai phải nhẹ", { exact: false })).toBeTruthy();
  expect(screen.getByText("Kế hoạch chỉ để tham khảo.")).toBeTruthy();
  expect(screen.getByText("Đánh giá không thay cho tư vấn y tế.")).toBeTruthy();
  expect(screen.getByText("Duyệt được")).toBeTruthy();
  expect(button("Thứ Tư, ngày nghỉ cố định")).toHaveProperty("disabled", true);
  expect(button("Thứ Ba")).toHaveProperty("disabled", false);
  expect(button("Thứ Hai").getAttribute("aria-pressed")).toBe("true");
  expect(screen.queryByLabelText(/nhận xét/i)).toBeNull();
  expect(screen.getByRole("link", { name: "Kế hoạch chờ duyệt", current: "page" })).toBeTruthy();
  expect(backend.count(CHECK)).toBe(0);
});

test("duyệt khi chưa sửa thì không lưu trước", async () => {
  await openPlan();
  click("Duyệt và gửi");
  expect(await screen.findByText("Đã duyệt kế hoạch của Phạm An. Lịch mới chạy từ ngày mai.")).toBeTruthy();
  expect(router.url).toBe("/trainer/reviews");
  expect(backend.count(SAVE)).toBe(0);
  expect(backend.count(APPROVE)).toBe(1);
});

test("đổi ngày trùng buổi khác thì hoán đổi; duyệt thì lưu trước", async () => {
  await openPlan();
  click("Thứ Năm, đang là buổi 2");
  expect(button("Thứ Năm").getAttribute("aria-pressed")).toBe("true");
  expect(button("Duyệt và gửi")).toHaveProperty("disabled", true);
  await enabled("Duyệt và gửi");
  expect(daysSent(CHECK)).toEqual([[4, 1]]);
  expect(bodies(CHECK)[0]).toMatchObject({ memberId: 7, splitId: 5 });
  click("Duyệt và gửi");
  await waitFor(() => expect(router.url).toBe("/trainer/reviews"));
  expect(daysSent(SAVE)).toEqual([[4, 1]]);
  const order = backend.calls.map(({ method, path }) => `${method} ${path}`);
  expect(order.indexOf(SAVE)).toBeLessThan(order.indexOf(APPROVE));
});

test("nhiều lần sửa liền nhau chỉ kiểm tra một lần", async () => {
  await openPlan();
  click("Thứ Ba");
  click("Thứ Bảy");
  await enabled("Lưu thay đổi");
  expect(daysSent(CHECK)).toEqual([[6, 4]]);
});

test("kết quả kiểm tra về muộn của bản cũ bị bỏ qua", async () => {
  const late: ((value: { status: number; body: unknown }) => void)[] = [];
  backend.replies[CHECK] = (call: Call) =>
    (call.body as { sessions: { dayOfWeek: number }[] }).sessions[0].dayOfWeek === 2
      ? new Promise((resolve) => late.push(resolve))
      : { status: 200, body: okCheck };
  await openPlan();
  click("Thứ Ba");
  await waitFor(() => expect(late).toHaveLength(1), { timeout: 3000 });
  click("Thứ Bảy");
  await enabled("Duyệt và gửi");
  await act(async () =>
    late[0]({
      status: 200,
      body: { ...okCheck, canSave: false, issues: [issue({ severity: "BLOCKING", code: "RECOVERY_CONFLICT", message: "Kết quả cũ" })] },
    }),
  );
  expect(screen.queryByText("Kết quả cũ")).toBeNull();
  expect(button("Duyệt và gửi")).toHaveProperty("disabled", false);
});

test("bài chống chỉ định: phải ghi lý do mới lưu được", async () => {
  const warned = (severity: "NEEDS_REASON" | "WARNING") => ({
    ...okCheck,
    canSave: severity === "WARNING",
    issues: [
      issue({ severity, code: "CONTRAINDICATED", sessionOrder: 1, exerciseId: 101, message: "Buổi 1: Bench Press chống chỉ định với vùng đang đau: vai" }),
    ],
  });
  stored = trainerPlan({ check: warned("NEEDS_REASON") });
  backend.replies[CHECK] = ({ body }) => ({
    status: 200,
    body: warned(
      (body as { sessions: { exercises: { overrideReason: string | null }[] }[] }).sessions[0].exercises[0].overrideReason
        ? "WARNING"
        : "NEEDS_REASON",
    ),
  });
  await openPlan();
  expect(screen.getByText("Chưa duyệt được")).toBeTruthy();
  expect(button("Duyệt và gửi")).toHaveProperty("disabled", true);
  expect(button(/^Buổi 1 .*Cần sửa$/)).toBeTruthy();
  const reason = screen.getByLabelText("Lý do giữ Bench Press");
  expect(reason.getAttribute("aria-invalid")).toBe("true");

  fireEvent.change(reason, { target: { value: "Tạ nhẹ, có kèm" } });
  await enabled("Lưu thay đổi");
  // Ô vẫn còn để sửa tiếp
  expect(screen.getByLabelText("Lý do giữ Bench Press")).toHaveProperty("value", "Tạ nhẹ, có kèm");
  click("Lưu thay đổi");
  expect(await screen.findByText("Đã lưu thay đổi.")).toBeTruthy();
  expect(bodies(SAVE)[0]).toMatchObject({ sessions: [{ exercises: [{ overrideReason: "Tạ nhẹ, có kèm" }, {}] }, {}] });
  expect(router.url).toBe("/trainer/plans/31");
});

test("sửa số hiệp, đổi bài, thêm bài, bỏ bài, đổi thứ tự", async () => {
  const replacement = managedExercise({ summary: { id: 109, name: "Cable Row", nameVi: "Kéo cáp" } }).detail.summary;
  const used = managedExercise({ summary: { id: 102, name: "Face Pull" } }).detail.summary;
  backend.replies["GET /exercises?muscleGroup=BICEPS&page=0&size=20"] = () => pageOf([replacement, used]);
  const added = managedExercise({ summary: { id: 110, name: "Plank", measurementType: "DURATION" } }).detail.summary;
  backend.replies["GET /exercises?page=0&size=20"] = () => pageOf([added]);
  await openPlan();

  click("Sửa Bench Press");
  const dialog = await screen.findByRole("dialog");
  fireEvent.change(within(dialog).getByLabelText("Số hiệp"), { target: { value: "0" } });
  fireEvent.click(within(dialog).getByRole("button", { name: "Xong" }));
  expect(within(dialog).getByText("Nhập số nguyên từ 1 đến 10")).toBeTruthy();
  fireEvent.change(within(dialog).getByLabelText("Số hiệp"), { target: { value: "5" } });
  fireEvent.click(within(dialog).getByRole("button", { name: "Xong" }));
  expect(await screen.findByText("5 hiệp × 8–10 lần, nghỉ 90 giây")).toBeTruthy();

  click("Đổi Bench Press");
  expect(await screen.findByRole("button", { name: "Face Pull đã có trong buổi" })).toHaveProperty("disabled", true);
  click("Chọn Cable Row");
  expect(await screen.findByText("5 hiệp × 8–10 lần, nghỉ 90 giây")).toBeTruthy();
  click("Thêm bài");
  fireEvent.click(await screen.findByRole("button", { name: "Chọn Plank" }));
  expect(await screen.findByText("3 hiệp × 30 giây, nghỉ 45 giây")).toBeTruthy();
  click("Bỏ Face Pull");
  click("Đưa Plank lên");
  expect(button("Đưa Plank lên")).toHaveProperty("disabled", true);

  await enabled("Lưu thay đổi");
  click("Lưu thay đổi");
  await waitFor(() => expect(backend.count(SAVE)).toBe(1));
  const sent = bodies(SAVE)[0] as { sessions: { exercises: { exerciseId: number }[] }[] };
  expect(sent.sessions[0].exercises.map(({ exerciseId }) => exerciseId)).toEqual([110, 109]);
});

test("hồ sơ đổi đúng lúc gọi duyệt, backend từ chối: báo lỗi và hiện cảnh báo mới", async () => {
  await openPlan();
  const blocked = issue({ severity: "BLOCKING", code: "REST_DAY_LOCKED", sessionOrder: 2, message: "Buổi 2 rơi vào thứ Năm, ngày nghỉ cố định của học viên" });
  backend.replies[APPROVE] = () => {
    stored = trainerPlan({ lockedDays: [3, 4, 5, 7], check: { ...okCheck, canSave: false, issues: [blocked] } });
    return problem(422, "REST_DAY_LOCKED", { meta: { issues: [blocked] } });
  };
  click("Duyệt và gửi");
  expect(await screen.findByText(blocked.message)).toBeTruthy();
  expect(screen.getByRole("alert")).toBeTruthy();
  expect(backend.count(APPROVE)).toBe(1);
  expect(button("Duyệt và gửi")).toHaveProperty("disabled", true);
  expect(router.url).toBe("/trainer/plans/31");
});

const contraindicated = (regions: string) =>
  issue({
    code: "CONTRAINDICATED",
    sessionOrder: 1,
    exerciseId: 101,
    message: `Buổi 1: Bench Press chống chỉ định với vùng đang đau: ${regions}`,
  });
const profileChanged = issue({ code: "PROFILE_CHANGED", message: "Học viên đã đổi mục tiêu hoặc trình độ sau khi gửi kế hoạch" });

test.each([
  ["hội viên khai thêm vùng đau của bài đã ghi lý do", contraindicated("vai, gối")],
  ["hội viên đổi mục tiêu hoặc trình độ", profileChanged],
])("duyệt: %s thì dừng, hiện cảnh báo mới, bấm lại mới duyệt", async (_, added) => {
  const known = contraindicated("vai");
  stored = trainerPlan({ check: { ...okCheck, issues: [known] } });
  await openPlan();
  const issues = added.code === "CONTRAINDICATED" ? [added] : [added, known];
  stored = trainerPlan({ check: { ...okCheck, issues } });

  click("Duyệt và gửi");
  const alert = await screen.findByRole("alert");
  expect(alert.textContent).toContain("Chưa duyệt:");
  expect(within(alert).getAllByRole("listitem").map(({ textContent }) => textContent)).toEqual([added.message]);
  expect(backend.count(APPROVE)).toBe(0);
  expect(router.url).toBe("/trainer/plans/31");

  await enabled("Duyệt và gửi");
  click("Duyệt và gửi");
  await waitFor(() => expect(router.url).toBe("/trainer/reviews"));
  expect(backend.count(APPROVE)).toBe(1);
});

test("duyệt bản vừa sửa: cảnh báo sau khi lưu khác bản đang xem thì đã lưu nhưng chưa duyệt", async () => {
  await openPlan();
  click("Thứ Ba");
  await enabled("Duyệt và gửi");
  const after = trainerPlan({ check: { ...okCheck, issues: [profileChanged] } });
  after.plan.sessions[0].dayOfWeek = 2;
  stored = after;
  click("Duyệt và gửi");
  const alert = await screen.findByRole("alert");
  expect(alert.textContent).toContain("Đã lưu thay đổi nhưng chưa duyệt");
  expect(alert.textContent).toContain(profileChanged.message);
  expect(backend.count(SAVE)).toBe(1);
  expect(backend.count(APPROVE)).toBe(0);
  expect(screen.queryByRole("button", { name: "Lưu thay đổi" })).toBeNull();
  // Sửa tiếp thì lời nhắc cũ không còn đúng
  click("Thứ Bảy");
  expect(screen.queryByRole("alert")).toBeNull();
});

test("duyệt: nội dung kế hoạch đã bị sửa ở thẻ khác thì cũng dừng", async () => {
  await openPlan();
  stored = trainerPlan();
  stored.plan.sessions[0].dayOfWeek = 6;
  click("Duyệt và gửi");
  expect((await screen.findByRole("alert")).textContent).toContain("Chưa duyệt:");
  expect(button("Thứ Bảy").getAttribute("aria-pressed")).toBe("true");
  expect(backend.count(APPROVE)).toBe(0);
});

test("kế hoạch đã được xử lý ở nơi khác: chỉ còn xem", async () => {
  await openPlan();
  stored = trainerPlan({}, "ACTIVE");
  backend.replies[APPROVE] = () => problem(409, "PLAN_NOT_PENDING_REVIEW");
  click("Duyệt và gửi");
  expect(await screen.findByText("Kế hoạch này không còn chờ duyệt nên chỉ xem được.")).toBeTruthy();
  expect(screen.queryByRole("button", { name: "Duyệt và gửi" })).toBeNull();
  expect(screen.queryByRole("button", { name: "Sửa Bench Press" })).toBeNull();
  expect(button("Thứ Ba")).toHaveProperty("disabled", true);
});

test("học viên đổi PT khác: không mở được nữa", async () => {
  await openPlan();
  backend.replies[DETAIL] = () => problem(404, "NOT_FOUND");
  backend.replies[APPROVE] = () => problem(404, "NOT_FOUND");
  click("Duyệt và gửi");
  expect(await screen.findByText("Không mở được kế hoạch này")).toBeTruthy();
  expect(screen.queryByText("Kế hoạch của Phạm An")).toBeNull();
});

test("trả lại: lý do chọn nhanh kèm lời nhắn", async () => {
  await openPlan();
  click("Trả lại để chỉnh");
  const dialog = await screen.findByRole("dialog", { name: "Trả lại kế hoạch của Phạm An?" });
  fireEvent.click(within(dialog).getByRole("button", { name: "Khác" }));
  fireEvent.click(within(dialog).getByRole("button", { name: "Trả lại kế hoạch" }));
  expect(within(dialog).getByText("Hãy viết lý do để học viên biết cần sửa gì")).toBeTruthy();
  expect(backend.count(REJECT)).toBe(0);
  fireEvent.click(within(dialog).getByRole("button", { name: "Quá sức" }));
  fireEvent.change(within(dialog).getByLabelText("Lời nhắn cho học viên"), { target: { value: "Giảm còn 3 buổi" } });
  fireEvent.click(within(dialog).getByRole("button", { name: "Trả lại kế hoạch" }));
  expect(await screen.findByText("Đã trả lại kế hoạch cho Phạm An kèm lý do.")).toBeTruthy();
  expect(bodies(REJECT)).toEqual([{ reason: "Quá sức: Giảm còn 3 buổi" }]);
  expect(router.url).toBe("/trainer/reviews");
});

test("rời trang khi chưa lưu thì hỏi lại; bỏ thay đổi thì không hỏi", async () => {
  const confirm = vi.spyOn(window, "confirm").mockReturnValue(false);
  await openPlan();
  const back = screen.getAllByRole("link", { name: "Kế hoạch chờ duyệt" }).at(-1)!;
  const unload = () => !window.dispatchEvent(new Event("beforeunload", { cancelable: true }));
  expect(unload()).toBe(false);
  click("Thứ Ba");
  expect(unload()).toBe(true);
  expect(fireEvent.click(back)).toBe(false);
  expect(confirm).toHaveBeenCalledTimes(1);
  click("Bỏ thay đổi");
  expect(button("Thứ Hai").getAttribute("aria-pressed")).toBe("true");
  expect(unload()).toBe(false);
});

test("kiểm tra lỗi mạng thì báo và cho kiểm tra lại", async () => {
  backend.replies[CHECK] = () => problem(500, "INTERNAL_ERROR");
  await openPlan();
  click("Thứ Ba");
  expect(await screen.findByText(/Chưa kiểm tra được bản đang sửa/, undefined, { timeout: 3000 })).toBeTruthy();
  expect(button("Duyệt và gửi")).toHaveProperty("disabled", true);
  backend.replies[CHECK] = () => ({ status: 200, body: okCheck });
  click("Kiểm tra lại");
  await enabled("Duyệt và gửi");
});
