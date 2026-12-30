import { expect, test } from "vitest";
import { createKioskApi } from "./client";

function recorder(reply: () => Response) {
  const calls: { url: string; init: RequestInit }[] = [];
  const send = (async (url: string, init: RequestInit) => {
    calls.push({ url, init });
    return reply();
  }) as typeof fetch;
  return { calls, api: createKioskApi("khoa-thu", send) };
}
const json = (status: number, body: object) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

test("chỉ gửi khóa thiết bị, không gửi access token hay cookie của người đăng nhập trên máy", async () => {
  const { calls, api } = recorder(() => json(200, {}));
  await api.status();
  await api.checkIn(new Blob(["anh"], { type: "image/jpeg" }));
  expect(calls.map(({ url, init }) => `${init.method} ${url}`)).toEqual([
    "GET /api/kiosk/status",
    "POST /api/kiosk/check-ins/face",
  ]);
  for (const { init } of calls) {
    expect(init.credentials).toBe("omit");
    expect(init.headers).toEqual({ Accept: "application/json", "X-Kiosk-Key": "khoa-thu" });
  }
  const body = calls[1].init.body as FormData;
  expect([...body.keys()]).toEqual(["image"]);
});

test("đưa mã lỗi của backend về bên gọi, mất mạng thì không có mã", async () => {
  const refused = recorder(() => json(401, { code: "KIOSK_KEY_INVALID" }));
  await expect(refused.api.status()).rejects.toMatchObject({ status: 401, code: "KIOSK_KEY_INVALID" });
  const offline = recorder(() => {
    throw new TypeError("Failed to fetch");
  });
  await expect(offline.api.status()).rejects.toMatchObject({ status: null, code: null });
});
