import { cleanup, render } from "@testing-library/react";
import { type ReactNode, useSyncExternalStore } from "react";
import { vi } from "vitest";
import { ApiClient } from "@/lib/api/client";
import type { Schemas } from "@/lib/api";

/** Router giả: giữ địa chỉ hiện tại và ghi lại mọi lần chuyển trang. */
export const router = {
  url: "/",
  visited: [] as string[],
  listeners: new Set<() => void>(),
  go(url: string) {
    router.url = url;
    router.visited.push(url);
    router.listeners.forEach((listener) => listener());
  },
};

export function navigationMock() {
  const useUrl = () =>
    useSyncExternalStore(
      (listener) => {
        router.listeners.add(listener);
        return () => router.listeners.delete(listener);
      },
      () => router.url,
    );
  const stable = { replace: router.go, push: router.go };
  return {
    useRouter: () => stable,
    usePathname: () => useUrl().split("?")[0],
    useSearchParams: () => new URLSearchParams(useUrl().split("?")[1] ?? ""),
  };
}

type Reply = { status: number; body?: unknown } | "offline";
export type Call = { method: string; path: string; body: unknown };

export const user = (over: Partial<Schemas["Me"]> = {}): Schemas["Me"] => ({
  userId: 1,
  role: "ADMIN",
  permissions: ["demo:control"],
  fullName: "Nguyễn Thu Hà",
  email: "ha@example.com",
  mustChangePassword: false,
  ...over,
});

export const session = (me: Schemas["Me"]): Reply => ({
  status: 200,
  body: { accessToken: `token-${me.userId}`, accessTokenExpiresAt: "2026-12-27T08:00:00+07:00", user: me },
});

export const problem = (status: number, code: string, extra: object = {}): Reply => ({
  status,
  body: { type: "about:blank", title: code, status, code, traceId: "trace-123", ...extra },
});

/** Backend giả. Mặc định chưa đăng nhập, không bật `demo`. */
export class FakeBackend {
  calls: Call[] = [];
  replies: Record<string, (call: Call) => Reply | Promise<Reply>> = {
    "POST /auth/refresh": () => problem(401, "SESSION_EXPIRED"),
    "POST /auth/logout": () => ({ status: 204 }),
    "GET /demo/clock": () => problem(404, "NOT_FOUND"),
  };
  readonly api = new ApiClient(async (input, init) => {
    const path = String(input).replace(/^\/api/, "");
    const call = {
      method: init?.method ?? "GET",
      path,
      body: typeof init?.body === "string" ? JSON.parse(init.body) : undefined,
    };
    this.calls.push(call);
    const reply = await (this.replies[`${call.method} ${path}`]?.(call) ?? problem(404, "NOT_FOUND"));
    if (reply === "offline") {
      throw new TypeError("Failed to fetch");
    }
    return new Response(reply.body === undefined ? null : JSON.stringify(reply.body), {
      status: reply.status,
      headers: { "Content-Type": "application/json" },
    });
  });

  signedInAs(me: Schemas["Me"]) {
    this.replies["POST /auth/refresh"] = () => session(me);
    return this;
  }

  count(key: string) {
    return this.calls.filter(({ method, path }) => `${method} ${path}` === key).length;
  }
}

export const harness = { backend: new FakeBackend() };

export function resetHarness(url: string) {
  cleanup();
  vi.useRealTimers();
  router.url = url;
  router.visited = [];
  router.listeners.clear();
  harness.backend = new FakeBackend();
  return harness.backend;
}

/** Ứng dụng thu nhỏ: chọn màn theo địa chỉ của router giả như Next.js. */
export function renderApp(screens: Record<string, ReactNode>, Providers: (props: { children: ReactNode }) => ReactNode) {
  const { usePathname } = navigationMock();
  function Screens() {
    return screens[usePathname()] ?? <p>Không có màn này</p>;
  }
  return render(
    <Providers>
      <Screens />
    </Providers>,
  );
}
