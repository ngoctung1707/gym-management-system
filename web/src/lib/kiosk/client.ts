import type { Schemas } from "@/lib/api";
import { exchange } from "@/lib/api/exchange";

/** Dài hơn hạn của backend khi hỏi Face Service, để nhận được mã lỗi thay vì tự bỏ cuộc trước. */
const STATUS_TIMEOUT_MS = 5_000;
const CHECK_IN_TIMEOUT_MS = 10_000;

export interface KioskApi {
  status(): Promise<Schemas["KioskStatus"]>;
  checkIn(image: Blob): Promise<Schemas["KioskCheckInResult"]>;
}

/** Gọi API bằng khóa thiết bị. Tách khỏi `ApiClient`: Kiosk không có phiên đăng nhập, không gửi token hay cookie. */
export function createKioskApi(key: string, send: typeof fetch = (input, init) => fetch(input, init)): KioskApi {
  const call = (path: string, timeout: number, init: RequestInit) =>
    exchange(send, `/api/kiosk${path}`, {
      ...init,
      credentials: "omit",
      headers: { Accept: "application/json", "X-Kiosk-Key": key },
      signal: AbortSignal.timeout(timeout),
    });
  return {
    status: () => call("/status", STATUS_TIMEOUT_MS, { method: "GET" }) as Promise<Schemas["KioskStatus"]>,
    checkIn: (image) => {
      const body = new FormData();
      body.append("image", image, "khung-hinh.jpg");
      return call("/check-ins/face", CHECK_IN_TIMEOUT_MS, { method: "POST", body }) as Promise<
        Schemas["KioskCheckInResult"]
      >;
    },
  };
}
