import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { ApiError } from "@/lib/api";
import { type CheckIn, KioskLoop, type KioskStatus, type View } from "./loop";
import type { Sight } from "./sight";

const person = (x = 500): Sight => ({ kind: "face", box: { x, y: 200, width: 300, height: 300 } });
const EMPTY: Sight = { kind: "empty" };
const status = (over: Partial<KioskStatus> = {}) =>
  ({ gymName: "Gym Thử", isOpenToday: true, faceServiceUp: true, maxFaceAttempts: 3, ...over }) as KioskStatus;
const checkedIn = { memberName: "Vũ Thu Hà", alreadyCheckedIn: false } as CheckIn;
const refuse = (code: string, meta: object = {}, http = 422) => ApiError.fromBody(http, { code, meta });

let sight: Sight;
let views: View[];
let scans: number;
let keyRejected: number;
let answer: () => Promise<CheckIn>;
let health: () => Promise<KioskStatus>;
let loop: KioskLoop;

beforeEach(async () => {
  vi.useFakeTimers();
  sight = EMPTY;
  views = [];
  scans = 0;
  keyRejected = 0;
  answer = async () => checkedIn;
  health = async () => status();
  loop = new KioskLoop(
    { status: () => health(), checkIn: () => (scans++, answer()) },
    { look: () => sight, capture: async () => new Blob(["anh"]) },
    { onView: (view) => views.push(view), onStatus: () => {}, onKeyRejected: () => keyRejected++ },
  );
  loop.start();
  await pass(100);
});
afterEach(() => {
  loop.stop();
  vi.useRealTimers();
});
const pass = (milliseconds: number) => vi.advanceTimersByTimeAsync(milliseconds);
const last = () => views.at(-1);

test("thấy một mặt đứng yên thì gửi ảnh rồi chào", async () => {
  expect(last()).toEqual({ screen: "waiting", hint: null });
  sight = person();
  await pass(300);
  expect(scans).toBe(0);
  await pass(400);
  expect(scans).toBe(1);
  expect(views.slice(-2)).toEqual([{ screen: "scanning" }, { screen: "welcome", checkIn: checkedIn }]);
});

test("người đang đi qua không bị chụp", async () => {
  for (let x = 0; x < 1000; x += 100) {
    sight = person(x);
    await pass(100);
  }
  expect(scans).toBe(0);
});

test.each([
  ["check-in xong", async () => checkedIn],
  ["đã check-in từ trước", async () => ({ ...checkedIn, alreadyCheckedIn: true })],
  ["gói hết hạn", () => Promise.reject(refuse("MEMBERSHIP_EXPIRED"))],
])("%s: còn đứng trước camera thì không quét lại, rời đi rồi mới tới lượt mới", async (_, reply) => {
  answer = reply as () => Promise<CheckIn>;
  sight = person();
  await pass(20_000);
  expect(scans).toBe(1);
  expect(last()).toEqual({ screen: "waiting", hint: "leave" });

  // Mất dấu một thoáng chưa phải là đã rời.
  sight = EMPTY;
  await pass(300);
  sight = person();
  await pass(3_000);
  expect(scans).toBe(1);

  sight = EMPTY;
  await pass(800);
  expect(last()).toEqual({ screen: "waiting", hint: null });
  sight = person();
  await pass(800);
  expect(scans).toBe(2);
});

test("người trước rời đi ngay lúc đang hiện kết quả thì người kế tiếp được quét khi kết quả vừa tắt", async () => {
  sight = person();
  await pass(700);
  expect(last()?.screen).toBe("welcome");
  sight = EMPTY;
  await pass(800);
  sight = person(300);
  await pass(1_000);
  expect(scans).toBe(1);
  await pass(2_000);
  expect(scans).toBe(2);
});

test("bấm Xong thì đóng kết quả ngay nhưng vẫn phải rời khung hình", async () => {
  answer = () => Promise.reject(refuse("NO_MEMBERSHIP"));
  sight = person();
  await pass(700);
  expect(last()).toEqual({ screen: "refused", code: "NO_MEMBERSHIP" });
  loop.dismiss();
  await pass(200);
  expect(last()).toEqual({ screen: "waiting", hint: "leave" });
  await pass(5_000);
  expect(scans).toBe(1);
});

test("không nhận ra thì tự thử lại tới hết số lần cho phép, rồi chờ người đó rời đi", async () => {
  answer = () => Promise.reject(refuse("NOT_RECOGNIZED"));
  sight = person();
  await pass(700);
  expect(last()).toEqual({ screen: "waiting", hint: "retry" });
  await pass(10_000);
  expect(scans).toBe(3);
  expect(views.filter(({ screen }) => screen === "unrecognized")).toHaveLength(1);
  await pass(20_000);
  expect(scans).toBe(3);

  sight = EMPTY;
  await pass(800);
  sight = person();
  await pass(10_000);
  expect(scans).toBe(6);
});

test("người mới không gánh số lần thử của người trước", async () => {
  answer = () => Promise.reject(refuse("NOT_RECOGNIZED"));
  sight = person();
  await pass(2_300);
  expect(scans).toBe(2);
  sight = EMPTY;
  await pass(800);
  sight = person();
  await pass(2_300);
  expect(scans).toBe(4);
  expect(views.some(({ screen }) => screen === "unrecognized")).toBe(false);
});

test("Face Service thấy nhiều mặt thì mời từng người một, không tính vào số lần thử", async () => {
  answer = () => Promise.reject(refuse("FACE_NOT_DETECTED", { faceCount: 2 }));
  sight = person();
  await pass(700);
  expect(last()).toEqual({ screen: "waiting", hint: "crowd" });
  await pass(10_000);
  expect(scans).toBeGreaterThan(3);
  expect(views.some(({ screen }) => screen === "unrecognized")).toBe(false);
});

test("hai người đứng ngang nhau thì không gửi ảnh", async () => {
  sight = { kind: "crowd" };
  await pass(3_000);
  expect(last()).toEqual({ screen: "waiting", hint: "crowd" });
  expect(scans).toBe(0);
});

test.each([
  ["mất mạng", () => ApiError.network()],
  ["Face Service tắt", () => refuse("FACE_SERVICE_UNAVAILABLE", {}, 503)],
  ["backend trả trang lỗi", () => ApiError.fromBody(502, undefined)],
])("%s lúc đang quét thì báo gián đoạn và tự quay lại", async (_, error) => {
  answer = () => Promise.reject(error());
  health = () => Promise.reject(ApiError.network());
  sight = person();
  await pass(700);
  expect(last()).toEqual({ screen: "offline" });
  await pass(12_000);
  expect(last()).toEqual({ screen: "offline" });
  health = async () => status({ faceServiceUp: false });
  await pass(5_200);
  expect(last()).toEqual({ screen: "offline" });
  expect(scans).toBe(1);
  health = async () => status();
  answer = async () => checkedIn;
  await pass(6_500);
  expect(scans).toBe(2);
  expect(views.some(({ screen }) => screen === "welcome")).toBe(true);
});

test("lúc rảnh vẫn hỏi trạng thái nên biết gián đoạn trước khi có người tới", async () => {
  health = async () => status({ faceServiceUp: false });
  await pass(31_000);
  expect(last()).toEqual({ screen: "offline" });
});

test("khóa bị vô hiệu hóa giữa chừng thì dừng hẳn và báo một lần", async () => {
  answer = () => Promise.reject(refuse("KIOSK_KEY_INVALID", {}, 401));
  sight = person();
  await pass(60_000);
  expect(keyRejected).toBe(1);
  expect(scans).toBe(1);
});
