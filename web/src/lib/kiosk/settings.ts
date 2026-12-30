/** Cài đặt của máy này, giữ trong trình duyệt. Khóa thiết bị chỉ mở được phần check-in. */
const KEY = "kiosk.key";
const CAMERA = "kiosk.camera";
const TIMINGS = "kiosk.timings";
const MAX_TIMINGS = 20;

export interface KioskSettings {
  key: string;
  /** `deviceId` của webcam, `null` là để trình duyệt chọn. */
  cameraId: string | null;
}

export function loadSettings(): KioskSettings | null {
  const key = localStorage.getItem(KEY);
  return key ? { key, cameraId: localStorage.getItem(CAMERA) } : null;
}

export function saveSettings({ key, cameraId }: KioskSettings) {
  localStorage.setItem(KEY, key);
  if (cameraId) {
    localStorage.setItem(CAMERA, cameraId);
  } else {
    localStorage.removeItem(CAMERA);
  }
}

/** Mili giây từ lúc gửi ảnh tới lúc hiện kết quả, mới nhất đứng cuối. */
export function loadTimings(): number[] {
  try {
    const stored: unknown = JSON.parse(localStorage.getItem(TIMINGS) ?? "[]");
    return Array.isArray(stored) ? stored.filter((value) => typeof value === "number") : [];
  } catch {
    return [];
  }
}

export function addTiming(milliseconds: number) {
  localStorage.setItem(TIMINGS, JSON.stringify([...loadTimings(), Math.round(milliseconds)].slice(-MAX_TIMINGS)));
}

export function clearTimings() {
  localStorage.removeItem(TIMINGS);
}
