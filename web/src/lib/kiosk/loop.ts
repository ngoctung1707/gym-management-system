import { ApiError, type Schemas } from "@/lib/api";
import type { KioskApi } from "./client";
import { type Box, isStill, type Sight } from "./sight";

export type CheckIn = Schemas["KioskCheckInResult"];
export type KioskStatus = Schemas["KioskStatus"];

export type View =
  | { screen: "starting" }
  /** KS-07. */
  | { screen: "offline" }
  /** KS-01. `leave`: người vừa có kết quả còn đứng đó. `retry`: vừa không nhận ra, còn lượt thử. */
  | { screen: "waiting"; hint: "leave" | "crowd" | "retry" | null }
  /** KS-02. */
  | { screen: "scanning" }
  /** KS-03, KS-09. */
  | { screen: "welcome"; checkIn: CheckIn }
  /** KS-04, KS-08 và các lý do khác. */
  | { screen: "refused"; code: string }
  /** KS-05. */
  | { screen: "unrecognized" };

export interface Eyes {
  look(): Sight;
  /** Ảnh JPEG quanh mặt đang thấy. */
  capture(face: Box): Promise<Blob>;
}

export interface LoopEvents {
  onView(view: View): void;
  onStatus(status: KioskStatus): void;
  /** Khóa sai hoặc thiết bị bị vô hiệu hóa. */
  onKeyRejected(): void;
}

const LOOK_EVERY_MS = 100;
const STILL_MS = 400;
const GONE_MS = 600;
const RETRY_PAUSE_MS = 1_200;
const WELCOME_MS = 3_000;
const REFUSED_MS = 6_000;
const OFFLINE_CHECK_MS = 5_000;
const ONLINE_CHECK_MS = 30_000;

/**
 * Vòng làm việc của Kiosk: chờ, thấy một mặt đứng yên thì gửi ảnh, hiện kết quả rồi về chờ.
 *
 * Sau mỗi kết quả cuối, người đó phải rời khung hình mới bắt đầu lượt mới; nếu không Kiosk quét lại họ liên tục. Vì
 * vậy trong lúc hiện kết quả vẫn nhìn, để người kế tiếp bước vào là quét được ngay.
 */
export class KioskLoop {
  readonly #api: KioskApi;
  readonly #eyes: Eyes;
  readonly #events: LoopEvents;
  #view: View = { screen: "starting" };
  #timer: ReturnType<typeof setTimeout> | undefined;
  #stopped = false;

  #maxAttempts = 3;
  #attempts = 0;
  /** Có kết quả cuối rồi, chờ người đó đi. */
  #served = false;
  #emptySince: number | null = null;
  #still: { box: Box; since: number } | null = null;
  #nextScanAt = 0;
  #resultUntil = 0;
  #nextStatusAt = 0;

  constructor(api: KioskApi, eyes: Eyes, events: LoopEvents) {
    this.#api = api;
    this.#eyes = eyes;
    this.#events = events;
  }

  start() {
    void this.#turn();
  }

  stop() {
    this.#stopped = true;
    clearTimeout(this.#timer);
  }

  /** Người dùng đọc xong trước khi hết giờ. */
  dismiss() {
    this.#resultUntil = 0;
  }

  async #turn() {
    try {
      await this.#step();
    } catch (error) {
      // Lỗi lạ của webcam hay trình duyệt không được làm Kiosk đứng hẳn.
      console.error("Lỗi trong vòng làm việc của Kiosk", error);
      this.#goOffline();
    }
    if (!this.#stopped) {
      this.#timer = setTimeout(() => void this.#turn(), LOOK_EVERY_MS);
    }
  }

  async #step() {
    const now = performance.now();
    const offline = this.#view.screen === "offline" || this.#view.screen === "starting";
    if (now >= this.#nextStatusAt && (offline || this.#view.screen === "waiting")) {
      await this.#checkStatus();
      return;
    }
    if (offline) {
      return;
    }

    const sight = this.#eyes.look();
    this.#trackAbsence(sight, now);
    if (now < this.#resultUntil) {
      return;
    }
    if (this.#served) {
      this.#show({ screen: "waiting", hint: "leave" });
      return;
    }
    if (sight.kind !== "face") {
      this.#still = null;
      this.#show({ screen: "waiting", hint: sight.kind === "crowd" ? "crowd" : null });
      return;
    }
    if (!this.#still || !isStill(this.#still.box, sight.box)) {
      this.#still = { box: sight.box, since: now };
    } else {
      this.#still = { box: sight.box, since: this.#still.since };
    }
    if (now < this.#nextScanAt) {
      return;
    }
    if (now - this.#still.since >= STILL_MS) {
      await this.#scan(sight.box);
    } else {
      this.#show({ screen: "waiting", hint: this.#attempts > 0 ? "retry" : null });
    }
  }

  #trackAbsence(sight: Sight, now: number) {
    if (sight.kind !== "empty") {
      this.#emptySince = null;
      return;
    }
    this.#emptySince ??= now;
    if (now - this.#emptySince >= GONE_MS) {
      this.#served = false;
      this.#attempts = 0;
      this.#nextScanAt = 0;
    }
  }

  async #scan(face: Box) {
    this.#show({ screen: "scanning" });
    this.#still = null;
    try {
      const checkIn = await this.#api.checkIn(await this.#eyes.capture(face));
      this.#finish({ screen: "welcome", checkIn }, WELCOME_MS);
    } catch (error) {
      this.#onScanError(error);
    }
  }

  #onScanError(error: unknown) {
    const code = error instanceof ApiError ? error.code : null;
    if (code === "KIOSK_KEY_INVALID") {
      this.#rejectKey();
    } else if (code === null || Number((error as ApiError).status) >= 500) {
      this.#goOffline();
    } else if (code === "FACE_NOT_DETECTED" && Number((error as ApiError).meta.faceCount) > 1) {
      // Còn người khác trong ảnh đã cắt: không phải lỗi của người đang đứng, không tính vào số lần thử.
      this.#nextScanAt = performance.now() + RETRY_PAUSE_MS;
      this.#show({ screen: "waiting", hint: "crowd" });
    } else if (code === "NOT_RECOGNIZED" || code === "FACE_NOT_DETECTED" || code === "FILE_INVALID") {
      this.#attempts++;
      if (this.#attempts >= this.#maxAttempts) {
        this.#finish({ screen: "unrecognized" }, REFUSED_MS);
      } else {
        this.#nextScanAt = performance.now() + RETRY_PAUSE_MS;
        this.#show({ screen: "waiting", hint: "retry" });
      }
    } else {
      this.#finish({ screen: "refused", code }, REFUSED_MS);
    }
  }

  #finish(view: View, duration: number) {
    this.#served = true;
    this.#emptySince = null;
    this.#resultUntil = performance.now() + duration;
    this.#show(view);
  }

  async #checkStatus() {
    let status: KioskStatus;
    try {
      status = await this.#api.status();
    } catch (error) {
      if (error instanceof ApiError && error.code === "KIOSK_KEY_INVALID") {
        this.#rejectKey();
      } else {
        this.#goOffline();
      }
      return;
    }
    if (this.#stopped) {
      return;
    }
    this.#events.onStatus(status);
    this.#maxAttempts = status.maxFaceAttempts;
    if (!status.faceServiceUp) {
      this.#goOffline();
      return;
    }
    this.#nextStatusAt = performance.now() + ONLINE_CHECK_MS;
    if (this.#view.screen !== "waiting") {
      this.#still = null;
      this.#show({ screen: "waiting", hint: null });
    }
  }

  #goOffline() {
    this.#nextStatusAt = performance.now() + OFFLINE_CHECK_MS;
    this.#show({ screen: "offline" });
  }

  #rejectKey() {
    if (!this.#stopped) {
      this.stop();
      this.#events.onKeyRejected();
    }
  }

  #show(view: View) {
    if (this.#stopped) {
      return;
    }
    const same =
      view.screen === this.#view.screen &&
      (view.screen !== "waiting" || view.hint === (this.#view as { hint: unknown }).hint);
    this.#view = view;
    if (!same) {
      this.#events.onView(view);
    }
  }
}
