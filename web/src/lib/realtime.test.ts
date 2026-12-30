import { beforeEach, expect, test, vi } from "vitest";
import { FakeBackend, harness, resetHarness, session, user } from "@/test/app-harness";
import { type Connection, openTopic } from "./realtime";

vi.mock("@/lib/api", async (original) => ({
  ...(await original<typeof import("@/lib/api")>()),
  getApi: () => harness.backend.api,
}));

/** Đầu máy chủ của một kết nối: đọc khung STOMP mà trang gửi, trả khung cho trang. */
class ServerSocket {
  static all: ServerSocket[] = [];
  readonly frames: string[] = [];
  readyState = 0;
  binaryType = "";
  protocol = "v12.stomp";
  onopen: (() => void) | null = null;
  onmessage: ((event: { data: string }) => void) | null = null;
  onclose: ((event: object) => void) | null = null;
  onerror: (() => void) | null = null;

  constructor() {
    ServerSocket.all.push(this);
    queueMicrotask(() => {
      this.readyState = 1;
      this.onopen?.();
    });
  }

  send(data: string) {
    this.frames.push(data);
  }

  reply(command: string, headers: Record<string, string>, body = "") {
    const lines = Object.entries(headers).map(([name, value]) => `${name}:${value}\n`);
    this.onmessage?.({ data: `${command}\n${lines.join("")}\n${body}\0` });
  }

  close() {
    if (this.readyState !== 3) {
      this.readyState = 3;
      this.onclose?.({ code: 1000 });
    }
  }
}

let backend: FakeBackend;
let tokens: number;
let connection: Connection;
const received: unknown[] = [];
const statuses: boolean[] = [];

beforeEach(async () => {
  connection?.stop();
  backend = resetHarness("/admin/check-ins");
  tokens = 0;
  backend.replies["POST /auth/refresh"] = () => {
    const fresh = session(user()) as { status: number; body: object };
    return { ...fresh, body: { ...fresh.body, accessToken: `token-${++tokens}` } };
  };
  await backend.api.restore();
  ServerSocket.all = [];
  received.length = 0;
  statuses.length = 0;
  vi.useFakeTimers();
  connection = openTopic(
    "/topic/thu",
    { onMessage: (body) => received.push(body), onConnected: (now) => statuses.push(now) },
    () => new ServerSocket() as unknown as WebSocket,
  );
  connection.start();
  await vi.advanceTimersByTimeAsync(0);
});

const socket = (index = 0) => ServerSocket.all[index];
const frame = (command: string, index = 0) => socket(index).frames.find((text) => text.startsWith(command)) ?? "";

test("gửi token ở CONNECT, nghe đúng kênh, đọc tin", async () => {
  expect(frame("CONNECT")).toContain("Authorization:Bearer token-1");
  expect(frame("SUBSCRIBE")).toBe("");
  expect(statuses).toEqual([]);

  socket().reply("CONNECTED", { version: "1.2" });
  expect(frame("SUBSCRIBE")).toContain("destination:/topic/thu");
  expect(statuses).toEqual([true]);

  const id = /^id:(.+)$/m.exec(frame("SUBSCRIBE"))![1];
  socket().reply("MESSAGE", { subscription: id, "message-id": "1", destination: "/topic/thu" }, '{"so":7}');
  expect(received).toEqual([{ so: 7 }]);
});

test("đứt kết nối thì báo và tự nối lại sau 5 giây", async () => {
  socket().reply("CONNECTED", { version: "1.2" });
  socket().close();
  expect(statuses).toEqual([true, false]);

  await vi.advanceTimersByTimeAsync(5_000);
  expect(ServerSocket.all).toHaveLength(2);
  expect(frame("CONNECT", 1)).toContain("Bearer token-1");
  socket(1).reply("CONNECTED", { version: "1.2" });
  expect(statuses).toEqual([true, false, true]);
});

test("token hết hạn thì làm mới phiên rồi mới nối lại", async () => {
  socket().reply("ERROR", { message: "UNAUTHENTICATED" });
  socket().close();

  await vi.advanceTimersByTimeAsync(5_000);
  expect(backend.count("POST /auth/refresh")).toBe(2);
  expect(frame("CONNECT", 1)).toContain("Bearer token-2");
});

test("thiếu quyền thì dừng hẳn, không gọi mãi", async () => {
  socket().reply("CONNECTED", { version: "1.2" });
  socket().reply("ERROR", { message: "FORBIDDEN" });
  socket().close();

  await vi.advanceTimersByTimeAsync(60_000);
  expect(ServerSocket.all).toHaveLength(1);
  expect(statuses.at(-1)).toBe(false);
});

test("rời màn thì đóng kết nối, không báo mất kết nối", async () => {
  socket().reply("CONNECTED", { version: "1.2" });
  connection.stop();
  await vi.advanceTimersByTimeAsync(60_000);

  expect(ServerSocket.all).toHaveLength(1);
  expect(statuses).toEqual([true]);
});
