import { act, fireEvent, screen, waitFor } from "@testing-library/react";
import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { loadTimings, saveSettings } from "@/lib/kiosk/settings";
import type { Sight } from "@/lib/kiosk/sight";
import { renderApp, resetHarness, router } from "@/test/app-harness";
import { KioskScreen } from "./kiosk-screen";
import { KioskSetup } from "./kiosk-setup";

vi.mock("next/navigation", async () => (await import("@/test/app-harness")).navigationMock());

/** jsdom không có webcam và không chạy được MediaPipe. */
const camera = vi.hoisted(() => ({
  sight: { kind: "empty" } as unknown,
  broken: false,
  opened: [] as (string | null)[],
  ended: () => {},
}));
vi.mock("@/lib/kiosk/camera", () => ({
  openCamera: async (id: string | null) => {
    camera.opened.push(id);
    if (camera.broken) {
      throw new DOMException("Không có webcam", "NotFoundError");
    }
    const track = { addEventListener: (_: string, listener: () => void) => (camera.ended = listener), stop: () => {} };
    return { getVideoTracks: () => [track], getTracks: () => [track] };
  },
  closeCamera: () => {},
  loadDetector: async () => ({ close: () => {} }),
  createEyes: () => ({ look: () => camera.sight, capture: async () => new Blob(["anh"]) }),
}));

const person: Sight = { kind: "face", box: { x: 500, y: 200, width: 300, height: 300 } };
const status = {
  gymName: "Gym Thử",
  isOpenToday: true,
  openTime: "05:30",
  closeTime: "22:00",
  faceServiceUp: true,
  maxFaceAttempts: 1,
};
const accepted = {
  alreadyCheckedIn: false,
  checkedInAt: "2026-12-30T11:02:00Z",
  memberName: "Vũ Thị Thu Hà",
  avatarUrl: null,
  packageName: "Gói 3 tháng",
  daysLeft: 45,
  todaySession: null,
};

type Reply = { status: number; body: object };
let statusReply: Reply;
let checkInReply: Reply;
let sent: { url: string; key: string | null }[];

beforeEach(() => {
  resetHarness("/kiosk");
  localStorage.clear();
  camera.sight = { kind: "empty" };
  camera.broken = false;
  camera.opened = [];
  statusReply = { status: 200, body: status };
  checkInReply = { status: 200, body: accepted };
  sent = [];
  vi.spyOn(HTMLMediaElement.prototype, "play").mockResolvedValue();
  vi.stubGlobal("fetch", async (url: string, init: RequestInit) => {
    sent.push({ url, key: new Headers(init.headers).get("X-Kiosk-Key") });
    const reply = url.endsWith("/status") ? statusReply : checkInReply;
    return new Response(JSON.stringify(reply.body), {
      status: reply.status,
      headers: { "Content-Type": "application/json" },
    });
  });
  vi.stubGlobal("navigator", {
    ...navigator,
    mediaDevices: {
      enumerateDevices: async () => [
        { kind: "videoinput", deviceId: "cam-1", label: "Webcam rời" },
        { kind: "audioinput", deviceId: "mic", label: "Micro" },
      ],
    },
  });
});
afterEach(() => {
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

const open = () =>
  renderApp({ "/kiosk": <KioskScreen />, "/kiosk/setup": <KioskSetup /> }, ({ children }) => <>{children}</>);

async function standInFront() {
  saveSettings({ key: "khoa-thu", cameraId: "cam-1" });
  open();
  await screen.findByRole("heading", { name: "Chào mừng đến Gym Thử" });
  camera.sight = person;
}
const slow = { timeout: 3_000 };

test("check-in xong: tên gọi, giờ, gói, số ngày còn lại; ghi số đo thời gian", async () => {
  await standInFront();
  await screen.findByRole("heading", { name: "Chào mừng, Thu Hà!" }, slow);
  screen.getByText("Check-in lúc 18:02");
  screen.getByText("Gói 3 tháng");
  screen.getByText("Còn 45 ngày");
  expect(screen.queryByText(/Hôm nay:/)).toBeNull();
  expect(screen.queryByText(/Vũ Thị/)).toBeNull();
  expect(camera.opened).toEqual(["cam-1"]);
  await waitFor(() => expect(loadTimings()).toHaveLength(1));
});

test("có buổi tập hôm nay thì hiện tên buổi và thời lượng", async () => {
  checkInReply.body = { ...accepted, daysLeft: 0, todaySession: { name: "Thân trên A", estimatedMinutes: 60 } };
  await standInFront();
  await screen.findByText("Hôm nay: Thân trên A", {}, slow);
  screen.getByText("~60 phút");
  screen.getByText("Hôm nay là ngày cuối");
});

test("đã check-in thì báo giờ của lần trước", async () => {
  checkInReply.body = { ...accepted, alreadyCheckedIn: true, checkedInAt: "2026-12-30T00:15:00Z" };
  await standInFront();
  await screen.findByRole("heading", { name: "Bạn đã check-in lúc 07:15" }, slow);
});

test("gói hết hạn: câu theo mã lỗi, bấm Xong thì mời rời khung hình", async () => {
  checkInReply = { status: 422, body: { code: "MEMBERSHIP_EXPIRED" } };
  await standInFront();
  await screen.findByRole("heading", { name: "Gói tập đã hết hạn" }, slow);
  fireEvent.click(screen.getByRole("button", { name: "Xong" }));
  await screen.findByText(/để tới lượt người tiếp theo/);
});

test("hết lượt thử thì mời gặp lễ tân, không có nút thử lại", async () => {
  checkInReply = { status: 422, body: { code: "NOT_RECOGNIZED" } };
  await standInFront();
  await screen.findByRole("heading", { name: "Chưa nhận diện được" }, slow);
  expect(screen.queryByRole("button", { name: /Thử lại/ })).toBeNull();
});

test("Face Service tắt thì mời check-in tại quầy", async () => {
  statusReply.body = { ...status, faceServiceUp: false };
  saveSettings({ key: "khoa-thu", cameraId: null });
  open();
  await screen.findByRole("heading", { name: "Kiosk tạm thời gián đoạn" });
});

test("rút webcam giữa chừng thì báo, không đứng hình", async () => {
  vi.spyOn(console, "error").mockImplementation(() => {});
  await standInFront();
  act(() => camera.ended());
  await screen.findByRole("heading", { name: "Chưa mở được camera" });
});

test("chưa có khóa hoặc khóa bị thu hồi thì về trang cài đặt", async () => {
  open();
  await screen.findByRole("heading", { name: "Cài đặt máy Kiosk" });
  expect(sent).toEqual([]);

  resetHarness("/kiosk");
  saveSettings({ key: "khoa-cu", cameraId: null });
  statusReply = { status: 401, body: { code: "KIOSK_KEY_INVALID" } };
  open();
  await screen.findByText(/Khóa của máy này không còn dùng được/);
  expect(router.url).toBe("/kiosk/setup?khoa-sai");
});

test("cài đặt: kiểm khóa với backend rồi mới lưu, không hiện lại khóa đã lưu", async () => {
  router.url = "/kiosk/setup";
  statusReply = { status: 401, body: { code: "KIOSK_KEY_INVALID" } };
  const { unmount } = open();
  fireEvent.change(await screen.findByLabelText("Khóa thiết bị"), { target: { value: " khoa-moi " } });
  await screen.findByRole("option", { name: "Webcam rời" });
  fireEvent.change(screen.getByLabelText("Webcam"), { target: { value: "cam-1" } });
  fireEvent.click(screen.getByRole("button", { name: "Lưu và mở Kiosk" }));
  await screen.findByText("Thiết bị Kiosk chưa được cấp quyền");
  expect(localStorage.getItem("kiosk.key")).toBeNull();

  statusReply = { status: 200, body: status };
  fireEvent.click(screen.getByRole("button", { name: "Lưu và mở Kiosk" }));
  await waitFor(() => expect(router.url).toBe("/kiosk"));
  expect(sent.at(-1)?.key).toBe("khoa-moi");
  expect(localStorage.getItem("kiosk.camera")).toBe("cam-1");

  unmount();
  router.url = "/kiosk/setup";
  open();
  expect((await screen.findByLabelText<HTMLInputElement>("Khóa thiết bị")).value).toBe("");
  screen.getByText(/Máy này đã có khóa/);
});

test("cài đặt: không mở được webcam thì chỉ cách xử lý; bảng số đo xóa được", async () => {
  camera.broken = true;
  localStorage.setItem("kiosk.timings", "[1000,2000]");
  router.url = "/kiosk/setup";
  open();
  await screen.findByText(/Chưa mở được webcam/);
  screen.getByText(/2 lượt gần nhất.*trung bình 1,5 giây, lâu nhất 2 giây/);
  fireEvent.click(screen.getByRole("button", { name: "Xóa số đo" }));
  screen.getByText(/Chưa có lượt nào/);
  expect(loadTimings()).toEqual([]);
});
