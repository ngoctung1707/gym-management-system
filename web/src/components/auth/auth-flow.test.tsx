import { useQuery } from "@tanstack/react-query";
import { act, fireEvent, screen, waitFor } from "@testing-library/react";
import { renderToString } from "react-dom/server";
import { beforeEach, expect, test, vi } from "vitest";
import { AppProviders } from "@/components/app-providers";
import { AppShell } from "@/components/shell/app-shell";
import { Page } from "@/components/shell/page";
import { getApi } from "@/lib/api";
import { adminNav, trainerNav } from "@/lib/navigation";
import { FakeBackend, harness, problem, renderApp, resetHarness, router, session, user } from "@/test/app-harness";
import { AuthGate } from "./auth-gate";
import { ChangePasswordScreen } from "./change-password-screen";
import { LoginScreen } from "./login-screen";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());
vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

let backend: FakeBackend;
beforeEach(() => {
  backend = resetHarness("/admin");
});

function PersonalData() {
  const { data } = useQuery({
    queryKey: ["ho-so"],
    queryFn: () => getApi().request("get", "/me"),
    staleTime: Infinity,
  });
  return <p>Dữ liệu của {data?.fullName ?? "…"}</p>;
}

const admin = (content: React.ReactNode) => (
  <AuthGate area="admin">
    <AppShell title="Quản trị phòng tập" nav={adminNav}>
      <Page title="Nội dung Admin">{content}</Page>
    </AppShell>
  </AuthGate>
);
const screens = {
  "/login": <LoginScreen />,
  "/change-password": <ChangePasswordScreen />,
  "/admin": admin(<PersonalData />),
  "/admin/demo": admin(<p>Màn demo</p>),
  "/trainer": (
    <AuthGate area="trainer">
      <AppShell title="Trainer Portal" nav={trainerNav}>
        <Page title="Nội dung Trainer">x</Page>
      </AppShell>
    </AuthGate>
  ),
};
const open = () => renderApp(screens, AppProviders);

const type = (label: string, value: string) =>
  fireEvent.change(screen.getByLabelText(label), { target: { value } });
const press = (name: string) => fireEvent.click(screen.getByRole("button", { name }));

async function signIn(identifier = "ha@example.com") {
  await screen.findByRole("heading", { name: "Đăng nhập" });
  type("Email hoặc số điện thoại", identifier);
  type("Mật khẩu", "mat-khau-1");
  press("Đăng nhập");
}

async function signOut() {
  fireEvent.keyDown(screen.getByRole("button", { name: /^Tài khoản:/ }), { key: "Enter" });
  fireEvent.click(await screen.findByRole("menuitem", { name: "Đăng xuất" }));
}

test("HTML dựng sẵn ở máy chủ không có nội dung khu vực cần đăng nhập", () => {
  const html = renderToString(<AppProviders>{screens["/admin"]}</AppProviders>);
  expect(html).toContain("Đang tải");
  expect(html).not.toMatch(/Nội dung Admin|Quản trị|Dữ liệu/);
});

test("tên trang chỉ hiện trên thẻ trình duyệt khi được xem, đăng xuất thì mất", async () => {
  document.title = "SBL Fitness";
  let finish = () => {};
  backend.replies["POST /auth/refresh"] = () =>
    new Promise((resolve) => (finish = () => resolve(session(user()))));
  open();
  await waitFor(() => expect(backend.count("POST /auth/refresh")).toBe(1));
  expect(document.title).toBe("SBL Fitness");
  finish();
  await screen.findByRole("heading", { name: "Nội dung Admin" });
  expect(document.title).toBe("Nội dung Admin · SBL Fitness");
  await signOut();
  await waitFor(() => expect(document.title).toBe("SBL Fitness"));
});

test("đang khôi phục phiên thì chỉ có khung giữ chỗ, xong mới hiện nội dung", async () => {
  let finish = () => {};
  backend.replies["POST /auth/refresh"] = () =>
    new Promise((resolve) => (finish = () => resolve(session(user()))));
  open();
  const seen: string[] = [];
  const observer = new MutationObserver(() => seen.push(document.body.textContent ?? ""));
  observer.observe(document.body, { childList: true, subtree: true, characterData: true });
  await waitFor(() => expect(backend.count("POST /auth/refresh")).toBe(1));

  expect(document.body.textContent).toBe("Đang tải");
  finish();

  expect(await screen.findByRole("heading", { name: "Nội dung Admin" })).toBeDefined();
  expect(router.visited).toEqual([]);
  observer.disconnect();
});

test.each([
  ["chưa đăng nhập", null, "/login?next=%2Fadmin"],
  ["Trainer", user({ role: "TRAINER" }), "/trainer"],
  ["Member", user({ role: "MEMBER" }), "/login"],
  ["Admin mật khẩu tạm", user({ mustChangePassword: true }), "/change-password?next=%2Fadmin"],
])("%s mở /admin: chuyển trang mà không hiện nội dung Admin dù thoáng qua", async (_, me, target) => {
  if (me) backend.signedInAs(me);
  const seen: string[] = [];
  const observer = new MutationObserver(() => seen.push(document.body.textContent ?? ""));
  observer.observe(document.body, { childList: true, subtree: true, characterData: true });
  open();
  await waitFor(() => expect(router.url).toBe(target));
  await waitFor(() => expect(document.body.textContent).not.toBe("Đang tải"));
  observer.disconnect();
  expect(seen.join("\n")).not.toMatch(/Nội dung Admin|Quản trị phòng tập|Dữ liệu của/);
  expect(backend.count("GET /me")).toBe(0);
});

test("mất mạng lúc khôi phục thì cho thử lại, không coi là đăng xuất", async () => {
  backend.replies["POST /auth/refresh"] = () => "offline";
  open();
  expect(await screen.findByText(/Không kết nối được tới máy chủ/)).toBeDefined();
  expect(router.visited).toEqual([]);

  backend.signedInAs(user());
  press("Thử lại");
  expect(await screen.findByRole("heading", { name: "Nội dung Admin" })).toBeDefined();
});

test("đăng nhập xong quay lại trang đang mở", async () => {
  router.url = "/admin/demo";
  backend.replies["POST /auth/login"] = () => session(user());
  open();
  await signIn("  0912345678 ");
  expect(await screen.findByText("Màn demo")).toBeDefined();
  expect(backend.calls.find(({ path }) => path === "/auth/login")?.body).toEqual({
    identifier: "0912345678",
    password: "mat-khau-1",
  });
});

test.each(["//evil.com", "/\\evil.com", "https://evil.com/admin", "/trainer"])(
  "next=%s: về trang đầu của vai trò",
  async (next) => {
    router.url = `/login?${new URLSearchParams({ next })}`;
    backend.replies["POST /auth/login"] = () => session(user());
    open();
    await signIn();
    await screen.findByRole("heading", { name: "Nội dung Admin" });
    expect(router.visited).toEqual(["/admin"]);
  },
);

test("Member đăng nhập web được mời dùng ứng dụng và đăng xuất được", async () => {
  router.url = "/login";
  backend.replies["POST /auth/login"] = () => session(user({ role: "MEMBER" }));
  open();
  await signIn();
  expect(await screen.findByText(/dùng ứng dụng trên điện thoại/)).toBeDefined();
  press("Đăng xuất");
  expect(await screen.findByLabelText("Mật khẩu")).toBeDefined();
});

test("để trống thì báo ở từng ô, chuyển tiêu điểm và không gọi API", async () => {
  router.url = "/login";
  open();
  await screen.findByRole("heading", { name: "Đăng nhập" });
  press("Đăng nhập");
  const identifier = await screen.findByLabelText("Email hoặc số điện thoại");
  await waitFor(() => expect(identifier.getAttribute("aria-invalid")).toBe("true"));
  expect(document.activeElement).toBe(identifier);
  expect(screen.getByText("Hãy nhập mật khẩu")).toBeDefined();
  expect(backend.count("POST /auth/login")).toBe(0);
});

test.each([
  ["INVALID_CREDENTIALS", 401, "Tài khoản hoặc mật khẩu không đúng"],
  ["RATE_LIMITED", 429, "Bạn thao tác quá nhanh, thử lại sau ít phút"],
  ["ACCOUNT_LOCKED", 403, "Tài khoản đang bị khóa. Vui lòng liên hệ quầy"],
  ["VALIDATION_FAILED", 400, "Dữ liệu chưa hợp lệ, hãy kiểm tra lại"],
])("lỗi %s hiện câu dễ hiểu, không lộ mã và traceId", async (code, status, message) => {
  router.url = "/login";
  backend.replies["POST /auth/login"] = () => problem(status, code);
  open();
  await signIn();
  expect((await screen.findByRole("alert")).textContent).toBe(message);
  expect(document.body.textContent).not.toMatch(/trace-123|fieldErrors|[A-Z]+_[A-Z]+/);
});

test("bấm nhiều lần chỉ gửi một yêu cầu", async () => {
  router.url = "/login";
  let finish = () => {};
  backend.replies["POST /auth/login"] = () =>
    new Promise((resolve) => (finish = () => resolve(problem(401, "INVALID_CREDENTIALS"))));
  open();
  await signIn();
  const button = await screen.findByRole("button", { name: "Đang xử lý…" });
  fireEvent.click(button);
  fireEvent.submit(button.closest("form")!);
  await act(async () => finish());
  await screen.findByRole("alert");
  expect(backend.count("POST /auth/login")).toBe(1);
});

test("mật khẩu tạm: kiểm tra trên màn, đổi xong vào trang đang mở", async () => {
  backend.signedInAs(user({ mustChangePassword: true }));
  backend.replies["POST /auth/password/change"] = () => session(user());
  open();
  await screen.findByRole("heading", { name: "Đặt mật khẩu của bạn" });
  const save = "Lưu và vào trang quản trị";

  type("Mật khẩu tạm", "mat-khau-tam");
  type("Mật khẩu mới", "ngan");
  type("Nhập lại mật khẩu mới", "khac");
  press(save);
  expect(await screen.findByText("Mật khẩu mới cần từ 8 ký tự")).toBeDefined();
  expect(screen.getByText("Hai lần nhập chưa giống nhau")).toBeDefined();
  expect(backend.count("POST /auth/password/change")).toBe(0);

  type("Mật khẩu mới", "mat-khau-moi");
  type("Nhập lại mật khẩu mới", "mat-khau-moi");
  press(save);
  expect(await screen.findByRole("heading", { name: "Nội dung Admin" })).toBeDefined();
  expect(screen.getAllByText(/Đã đổi mật khẩu/).length).toBeGreaterThan(0);
});

test("mật khẩu tạm sai báo ngay ở ô đó", async () => {
  backend.signedInAs(user({ mustChangePassword: true, role: "TRAINER" }));
  backend.replies["POST /auth/password/change"] = () => problem(422, "CURRENT_PASSWORD_WRONG");
  router.url = "/trainer";
  open();
  await screen.findByText(/Tài khoản do chủ phòng tập tạo/);
  type("Mật khẩu tạm", "sai-mat-khau");
  type("Mật khẩu mới", "mat-khau-moi");
  type("Nhập lại mật khẩu mới", "mat-khau-moi");
  press("Lưu và vào Trainer Portal");
  await screen.findByText("Mật khẩu tạm không đúng");
  expect(document.activeElement).toBe(screen.getByLabelText("Mật khẩu tạm"));
});

test("backend báo phải đổi mật khẩu nhiều lần liền nhau: chỉ chuyển trang một lần", async () => {
  backend.signedInAs(user());
  open();
  await screen.findByRole("heading", { name: "Nội dung Admin" });
  await act(async () => {
    for (let i = 0; i < 3; i++) backend.api.session.notifyPasswordChangeRequired();
  });
  await screen.findByRole("heading", { name: "Đặt mật khẩu của bạn" });
  expect(router.visited).toEqual(["/change-password?next=%2Fadmin"]);
});

test("đăng xuất rồi người khác đăng nhập: không còn dữ liệu và trang của người trước", async () => {
  router.url = "/admin/demo";
  backend.signedInAs(user());
  open();
  await screen.findByText("Màn demo");
  backend.replies["GET /me"] = () => ({ status: 200, body: user({ fullName: "Người Thứ Nhất" }) });
  act(() => router.go("/admin"));
  await screen.findByText("Dữ liệu của Người Thứ Nhất");
  act(() => router.go("/admin/demo"));
  await signOut();
  await waitFor(() => expect(router.url).toBe("/login"));
  expect(document.body.textContent).not.toContain("Người Thứ Nhất");

  let release = () => {};
  backend.replies["GET /me"] = () =>
    new Promise((resolve) => {
      release = () => resolve({ status: 200, body: user({ userId: 2, fullName: "Người Thứ Hai" }) });
    });
  backend.replies["POST /auth/login"] = () => session(user({ userId: 2, fullName: "Người Thứ Hai" }));
  await signIn();
  expect(await screen.findByText("Dữ liệu của …")).toBeDefined();
  await act(async () => release());
  expect(await screen.findByText("Dữ liệu của Người Thứ Hai")).toBeDefined();
});

test("thẻ khác đăng nhập tài khoản khác: dữ liệu của người trước mất ngay", async () => {
  backend.signedInAs(user());
  backend.replies["GET /me"] = () => ({ status: 200, body: user({ fullName: "Người Thứ Nhất" }) });
  open();
  await screen.findByText("Dữ liệu của Người Thứ Nhất");
  backend.signedInAs(user({ userId: 2, fullName: "Người Thứ Hai" }));
  backend.replies["GET /me"] = () => new Promise(() => {});
  await act(() => backend.api.session.renew(backend.api.session.credential));
  expect(await screen.findByText("Dữ liệu của …")).toBeDefined();
  expect(document.body.textContent).not.toContain("Người Thứ Nhất");
});

test("mất mạng khi đăng xuất thì báo lỗi và vẫn còn phiên", async () => {
  backend.signedInAs(user());
  backend.replies["POST /auth/logout"] = () => "offline";
  open();
  await screen.findByRole("heading", { name: "Nội dung Admin" });
  await signOut();
  expect((await screen.findAllByText(/Chưa đăng xuất được/)).length).toBeGreaterThan(0);
  expect(router.visited).toEqual([]);
});
