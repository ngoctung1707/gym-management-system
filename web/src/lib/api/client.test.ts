import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { ApiClient } from "./client";
import { ApiError } from "./errors";

const PASSWORD = "mat-khau-bi-mat";

interface Call {
  path: string;
  token: string | null;
  body: unknown;
  headers: Headers;
}
type Handler = (call: Call) => Response | Promise<Response>;

function json(status: number, body: unknown) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": status < 400 ? "application/json" : "application/problem+json" },
  });
}
const problem = (status: number, code: string) =>
  json(status, { type: "about:blank", title: code, status, code, traceId: "t1" });

function sessionOf(token: string, userId = 1) {
  return {
    accessToken: token,
    accessTokenExpiresAt: "2026-12-27T08:00:00+07:00",
    user: {
      userId,
      role: "ADMIN",
      permissions: [],
      fullName: "Người dùng",
      mustChangePassword: false,
    },
  };
}

/** Đợi mọi việc bất đồng bộ đang có thể chạy tiếp chạy xong. */
const settle = () => new Promise((done) => setTimeout(done, 5));

/** Backend giả: chỉ `valid` là access token còn dùng được, mỗi lần làm mới cấp token kế tiếp. */
class FakeBackend {
  valid = "none";
  calls: Call[] = [];
  /** Các yêu cầu tới /auth/** đang được xử lý, để phát hiện chạy chồng nhau. */
  authRunning = 0;
  overlapped = false;
  handlers: Record<string, Handler> = {};
  #issued = 0;

  issue(userId = 1) {
    this.valid = `token-${++this.#issued}`;
    return json(200, sessionOf(this.valid, userId));
  }

  count(path: string) {
    return this.calls.filter((call) => call.path === path).length;
  }

  fetch: typeof fetch = async (input, init) => {
    const headers = new Headers(init?.headers);
    const call: Call = {
      path: String(input).replace(/^\/api/, ""),
      token: headers.get("Authorization")?.replace("Bearer ", "") ?? null,
      body: init?.body ?? null,
      headers,
    };
    this.calls.push(call);
    const auth = call.path.startsWith("/auth/");
    if (auth) {
      this.overlapped ||= this.authRunning > 0;
      this.authRunning++;
    }
    try {
      return await this.#respond(call);
    } finally {
      if (auth) this.authRunning--;
    }
  };

  #respond(call: Call) {
    const handler = this.handlers[call.path];
    if (handler) return handler(call);
    if (call.path === "/auth/login" || call.path === "/auth/refresh") return this.issue();
    if (call.token !== this.valid) return problem(401, "UNAUTHENTICATED");
    if (call.path === "/auth/password/change") return this.issue();
    if (call.path === "/auth/logout") {
      this.valid = "none";
      return new Response(null, { status: 204 });
    }
    return json(200, { ok: call.path });
  }
}

let backend: FakeBackend;
let api: ApiClient;

beforeEach(() => {
  backend = new FakeBackend();
  api = new ApiClient(backend.fetch);
});
afterEach(() => vi.restoreAllMocks());

const login = () => api.login({ identifier: "a@example.com", password: PASSWORD });
const codeOf = (promise: Promise<unknown>) =>
  promise.then(
    () => "OK",
    (error: unknown) => (error instanceof ApiError ? (error.code ?? "NO_CODE") : String(error)),
  );
/** Access token hết hạn: backend không nhận nữa nhưng phiên vẫn còn. */
const expire = () => (backend.valid = "expired-elsewhere");

function gate() {
  let open!: () => void;
  const opened = new Promise<void>((resolve) => (open = resolve));
  return { open, opened };
}

test("hai yêu cầu cùng lúc khi token hết hạn chỉ làm mới một lần", async () => {
  await login();
  expire();

  const results = await Promise.all([api.request("get", "/me"), api.request("get", "/packages")]);

  expect(results).toEqual([{ ok: "/me" }, { ok: "/packages" }]);
  expect(backend.count("/auth/refresh")).toBe(1);
  expect(backend.count("/me")).toBe(2);
  expect(backend.count("/packages")).toBe(2);
});

test("401 đến muộn, khi đã có token mới: chỉ gửi lại, không làm mới nữa", async () => {
  await login();
  expire();
  const slow = gate();
  let first = true;
  backend.handlers["/packages"] = async (call) => {
    if (first) {
      first = false;
      await slow.opened;
    }
    return call.token === backend.valid ? json(200, []) : problem(401, "UNAUTHENTICATED");
  };

  const late = api.request("get", "/packages");
  await api.request("get", "/me");
  slow.open();

  expect(await late).toEqual([]);
  expect(backend.count("/auth/refresh")).toBe(1);
});

test("token cấp lại trong cùng một giây giống hệt token cũ: vẫn chỉ làm mới một lần", async () => {
  await login();
  let rejected = false;
  backend.handlers["/me"] = () => {
    if (rejected) return json(200, { ok: "/me" });
    rejected = true;
    return problem(401, "UNAUTHENTICATED");
  };
  backend.handlers["/auth/refresh"] = () => json(200, sessionOf(backend.valid));

  expect(await api.request("get", "/me")).toEqual({ ok: "/me" });
  expect(backend.count("/auth/refresh")).toBe(1);
});

test("gửi lại đúng một lần, vẫn 401 thì báo lỗi", async () => {
  await login();
  backend.handlers["/me"] = () => problem(401, "UNAUTHENTICATED");

  expect(await codeOf(api.request("get", "/me"))).toBe("UNAUTHENTICATED");
  expect(backend.count("/me")).toBe(2);
  expect(backend.count("/auth/refresh")).toBe(1);
});

test.each(["INVALID_CREDENTIALS", "KIOSK_KEY_INVALID"])("401 %s không gây làm mới", async (code) => {
  await login();
  backend.handlers["/me"] = () => problem(401, code);

  expect(await codeOf(api.request("get", "/me"))).toBe(code);
  expect(backend.count("/auth/refresh")).toBe(0);
});

test("SESSION_EXPIRED: xóa phiên, mọi yêu cầu đang chờ nhận lỗi, sau đó không thử làm mới nữa", async () => {
  await login();
  expire();
  backend.handlers["/auth/refresh"] = () => problem(401, "SESSION_EXPIRED");

  const codes = await Promise.all([
    codeOf(api.request("get", "/me")),
    codeOf(api.request("get", "/packages")),
  ]);

  expect(codes).toEqual(["SESSION_EXPIRED", "SESSION_EXPIRED"]);
  expect(api.session.state).toEqual({ status: "signedOut" });
  expect(await codeOf(api.request("get", "/me"))).toBe("UNAUTHENTICATED");
  expect(backend.count("/auth/refresh")).toBe(1);
});

test.each<[string, Handler]>([
  ["mất mạng", () => Promise.reject(new TypeError("Failed to fetch"))],
  ["lỗi 500", () => problem(500, "INTERNAL_ERROR")],
  ["401 không phải JSON", () => new Response("<html>", { status: 401 })],
  ["200 sai nội dung", () => json(200, { la: 1 })],
])("làm mới gặp %s: giữ phiên, lần sau làm mới lại được", async (_name, handler) => {
  await login();
  expire();
  backend.handlers["/auth/refresh"] = handler;
  expect(await codeOf(api.request("get", "/me"))).not.toBe("OK");
  expect(api.session.state.status).toBe("signedIn");

  delete backend.handlers["/auth/refresh"];
  expect(await api.request("get", "/me")).toEqual({ ok: "/me" });
});

test("tải lại trang: khôi phục phiên bằng cookie, không gửi nội dung", async () => {
  expect(await api.restore()).toMatchObject({ status: "signedIn", user: { userId: 1 } });

  const [refresh] = backend.calls;
  expect(refresh).toMatchObject({ path: "/auth/refresh", body: null, token: null });
  expect(refresh.headers.has("Content-Type")).toBe(false);
});

test("khôi phục khi không có phiên thì là chưa đăng nhập; mất mạng thì báo lỗi và vẫn chưa rõ", async () => {
  backend.handlers["/auth/refresh"] = () => Promise.reject(new TypeError("Failed to fetch"));
  expect(await codeOf(api.restore())).toBe("NO_CODE");
  expect(api.session.state.status).toBe("unknown");

  backend.handlers["/auth/refresh"] = () => problem(401, "SESSION_EXPIRED");
  expect(await api.restore()).toEqual({ status: "signedOut" });
});

const exclusiveCalls: [string, string, () => Promise<unknown>][] = [
  ["login", "/auth/login", () => login()],
  [
    "changePassword",
    "/auth/password/change",
    () => api.changePassword({ currentPassword: PASSWORD, newPassword: "moi-hoan-toan" }),
  ],
  ["logout", "/auth/logout", () => api.logout()],
];

test.each(exclusiveCalls)("%s đợi lần làm mới đang chạy xong rồi mới gửi", async (_name, path, call) => {
  await login();
  backend.calls = [];
  expire();
  const slow = gate();
  backend.handlers["/auth/refresh"] = async () => {
    await slow.opened;
    return backend.issue();
  };

  const waiting = codeOf(api.request("get", "/me"));
  await settle();
  const running = call();
  await settle();
  expect(backend.count("/auth/refresh")).toBe(1);
  expect(backend.count(path)).toBe(0);

  slow.open();
  await running;
  await waiting;
  expect(backend.count(path)).toBe(1);
  expect(backend.overlapped).toBe(false);
});

test.each(exclusiveCalls)("trong lúc %s chạy thì không bắt đầu làm mới", async (_name, path, call) => {
  await login();
  const slow = gate();
  backend.handlers[path] = async () => {
    await slow.opened;
    if (path === "/auth/logout") {
      expire();
      return new Response(null, { status: 204 });
    }
    return backend.issue();
  };

  const running = call();
  await settle();
  expire();
  const other = codeOf(api.request("get", "/me"));
  await settle();
  expect(backend.count("/me")).toBe(1);
  expect(backend.count("/auth/refresh")).toBe(0);

  slow.open();
  await running;
  // Đổi mật khẩu: cùng người dùng nên gửi lại bằng token mới. Đăng nhập, đăng xuất: không gửi lại dưới phiên khác.
  expect(await other).toBe(path === "/auth/password/change" ? "OK" : "UNAUTHENTICATED");
  expect(backend.count("/auth/refresh")).toBe(0);
  expect(backend.overlapped).toBe(false);
});

test("đổi mật khẩu khi token đã hết hạn: làm mới trước rồi gửi lại, không chồng nhau", async () => {
  await login();
  expire();

  await api.changePassword({ currentPassword: PASSWORD, newPassword: "moi-hoan-toan" });

  expect(backend.calls.map((call) => call.path)).toEqual([
    "/auth/login",
    "/auth/password/change",
    "/auth/refresh",
    "/auth/password/change",
  ]);
  expect(backend.overlapped).toBe(false);
  expect(await api.request("get", "/me")).toEqual({ ok: "/me" });
});

test("yêu cầu của người cũ không được gửi lại khi cookie đã thuộc người khác", async () => {
  await login();
  expire();
  backend.handlers["/auth/refresh"] = () => backend.issue(2);

  expect(await codeOf(api.request("get", "/me"))).toBe("UNAUTHENTICATED");
  expect(backend.count("/me")).toBe(1);
  expect(api.session.state).toMatchObject({ user: { userId: 2 } });
});

test("đổi mật khẩu đang chờ gửi lại thì người khác đăng nhập: không gửi dưới phiên của người đó", async () => {
  await login();
  expire();
  const slow = gate();
  backend.handlers["/auth/refresh"] = async () => {
    await slow.opened;
    return backend.issue();
  };
  backend.handlers["/auth/login"] = () => backend.issue(2);

  const change = codeOf(
    api.changePassword({ currentPassword: PASSWORD, newPassword: "moi-hoan-toan" }),
  );
  await settle();
  const other = login();
  slow.open();
  await other;

  expect(await change).toBe("UNAUTHENTICATED");
  expect(backend.count("/auth/password/change")).toBe(1);
  expect(api.session.state).toMatchObject({ user: { userId: 2 } });
});

test("đăng xuất: xóa phiên; phiên đã hết hạn cũng coi là xong; lỗi mạng thì giữ phiên", async () => {
  await login();
  backend.handlers["/auth/logout"] = () => Promise.reject(new TypeError("Failed to fetch"));
  expect(await codeOf(api.logout())).toBe("NO_CODE");
  expect(api.session.state.status).toBe("signedIn");

  delete backend.handlers["/auth/logout"];
  expire();
  backend.handlers["/auth/refresh"] = () => problem(401, "SESSION_EXPIRED");
  await api.logout();
  expect(api.session.state).toEqual({ status: "signedOut" });
});

test("PASSWORD_CHANGE_REQUIRED: phát sự kiện riêng, không xóa phiên, không làm mới", async () => {
  await login();
  backend.handlers["/packages"] = () => problem(403, "PASSWORD_CHANGE_REQUIRED");
  const listener = vi.fn();
  const unsubscribe = api.session.onPasswordChangeRequired(listener);

  expect(await codeOf(api.request("get", "/packages"))).toBe("PASSWORD_CHANGE_REQUIRED");
  expect(listener).toHaveBeenCalledTimes(1);
  expect(api.session.state.status).toBe("signedIn");
  expect(backend.count("/auth/refresh")).toBe(0);

  unsubscribe();
  await codeOf(api.request("get", "/packages"));
  expect(listener).toHaveBeenCalledTimes(1);
});

test("gửi lại yêu cầu có tệp đính kèm nguyên vẹn, không tự đặt Content-Type", async () => {
  await login();
  expire();
  const form = new FormData();
  form.append("file", new Blob(["anh"]), "a.png");

  await api.request("put", "/me/avatar", { body: form });

  const uploads = backend.calls.filter((call) => call.path === "/me/avatar");
  expect(uploads).toHaveLength(2);
  expect(uploads.every((call) => call.body === form && !call.headers.has("Content-Type"))).toBe(true);
});

test("tham số đường dẫn và truy vấn được mã hóa, bỏ qua giá trị trống", async () => {
  await login();
  await api.request("get", "/files/{category}/{name}", { path: { category: "a b", name: "x/../y" } });
  expect(backend.calls.at(-1)?.path).toBe("/files/a%20b/x%2F..%2Fy");

  await api.request("get", "/exercises", { query: { q: "đẩy & kéo", difficulty: undefined } });
  expect(backend.calls.at(-1)?.path).toBe("/exercises?q=%C4%91%E1%BA%A9y+%26+k%C3%A9o");
});

test("phản hồi lỗi dạng HTML thành ApiError, không làm hỏng ứng dụng", async () => {
  await login();
  backend.handlers["/me"] = () =>
    new Response("<!doctype html>", { status: 400, headers: { "Content-Type": "text/html" } });

  const error = await api.request("get", "/me").catch((e: unknown) => e);
  expect(error).toBeInstanceOf(ApiError);
  expect(error).toMatchObject({ status: 400, code: null, traceId: null });
});

test("hủy yêu cầu thì nhận AbortError, không phải lỗi mạng", async () => {
  await login();
  backend.handlers["/me"] = () => Promise.reject(new DOMException("x", "AbortError"));
  expect(await codeOf(api.request("get", "/me"))).toContain("AbortError");
});

test("không ghi token, mật khẩu, Authorization ra console hay vào lỗi", async () => {
  const spies = (["log", "info", "warn", "error", "debug"] as const).map((name) =>
    vi.spyOn(console, name).mockImplementation(() => {}),
  );
  await login();
  expire();
  await api.request("get", "/me");
  backend.handlers["/auth/password/change"] = () => problem(422, "CURRENT_PASSWORD_WRONG");
  const error = await api
    .changePassword({ currentPassword: PASSWORD, newPassword: "moi-hoan-toan" })
    .catch((e: unknown) => e);

  expect(spies.every((spy) => spy.mock.calls.length === 0)).toBe(true);
  const text = `${String(error)} ${JSON.stringify(error)} ${JSON.stringify(api)}`;
  expect(text).not.toMatch(/token-\d|mat-khau|moi-hoan-toan|Bearer/);
});
