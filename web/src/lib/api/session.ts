import { ApiError } from "./errors";
import type { components } from "./generated/schema";

type AuthSession = components["schemas"]["AuthSession"];
type Me = components["schemas"]["Me"];

export type SessionState =
  /** Vừa mở trang, chưa hỏi backend xem cookie còn dùng được không. */
  | { readonly status: "unknown" }
  | { readonly status: "signedOut" }
  | { readonly status: "signedIn"; readonly user: Me };

/** Thông tin đăng nhập mà một yêu cầu đã dùng, để biết 401 của nó còn nói về phiên hiện tại không. */
export interface Credential {
  readonly accessToken: string | null;
  /** Tăng mỗi khi token đổi hoặc mất. */
  readonly version: number;
  /** Tăng khi phiên chuyển sang lần đăng nhập khác: yêu cầu cũ không được gửi lại dưới phiên mới. */
  readonly generation: number;
}

/** Phiên đăng nhập của trang. Access token chỉ nằm trong bộ nhớ, refresh token nằm trong cookie HttpOnly. */
export class Session {
  #state: SessionState = { status: "unknown" };
  #accessToken: string | null = null;
  #version = 0;
  #generation = 0;
  #queue: Promise<unknown> = Promise.resolve();
  #refreshing: Promise<void> | null = null;
  readonly #stateListeners = new Set<() => void>();
  readonly #passwordListeners = new Set<() => void>();
  readonly #requestRefresh: () => Promise<AuthSession>;

  constructor(requestRefresh: () => Promise<AuthSession>) {
    this.#requestRefresh = requestRefresh;
  }

  get state() {
    return this.#state;
  }

  get credential(): Credential {
    return { accessToken: this.#accessToken, version: this.#version, generation: this.#generation };
  }

  /** Báo mỗi khi `state` đổi. Trả về hàm hủy đăng ký. */
  subscribe(listener: () => void) {
    this.#stateListeners.add(listener);
    return () => void this.#stateListeners.delete(listener);
  }

  /** Báo khi backend từ chối vì đang dùng mật khẩu tạm. Có thể báo nhiều lần liền nhau, phiên vẫn còn. */
  onPasswordChangeRequired(listener: () => void) {
    this.#passwordListeners.add(listener);
    return () => void this.#passwordListeners.delete(listener);
  }

  notifyPasswordChangeRequired() {
    this.#passwordListeners.forEach((listener) => listener());
  }

  /** Các việc thay phiên (đăng nhập, đổi mật khẩu, đăng xuất, làm mới) chạy lần lượt, không bao giờ chồng nhau. */
  runExclusive<T>(task: () => Promise<T>): Promise<T> {
    const result = this.#queue.then(task);
    this.#queue = result.catch(() => {});
    return result;
  }

  /** Đợi tới khi có token khác token đã bị từ chối. Nhiều yêu cầu cùng gọi thì chung một lần làm mới. */
  async renew(rejected: Credential) {
    while (this.#version === rejected.version) {
      this.#refreshing ??= this.runExclusive(() => this.#refresh(rejected)).finally(() => {
        this.#refreshing = null;
      });
      await this.#refreshing;
    }
  }

  async #refresh(rejected: Credential) {
    // Trong lúc chờ tới lượt, đăng nhập hoặc đổi mật khẩu có thể đã thay phiên.
    if (this.#version !== rejected.version) {
      return;
    }
    try {
      const next = await this.#requestRefresh();
      // Thẻ khác của trình duyệt đã đăng nhập tài khoản khác: cookie giờ là của người đó.
      const sameUser = this.#state.status !== "signedIn" || this.#state.user.userId === next.user.userId;
      this.#set(next, { sameLogin: sameUser });
    } catch (error) {
      if (error instanceof ApiError && error.code === "SESSION_EXPIRED") {
        this.end();
      }
      throw error;
    }
  }

  /** Phiên của một lần đăng nhập mới. */
  start(session: AuthSession) {
    this.#set(session, { sameLogin: false });
  }

  /** Token mới cho đúng người đang đăng nhập, sau khi đổi mật khẩu. */
  replace(session: AuthSession) {
    this.#set(session, { sameLogin: true });
  }

  end() {
    this.#accessToken = null;
    this.#version++;
    this.#generation++;
    this.#change({ status: "signedOut" });
  }

  #set(session: AuthSession, { sameLogin }: { sameLogin: boolean }) {
    this.#accessToken = session.accessToken;
    this.#version++;
    if (!sameLogin) {
      this.#generation++;
    }
    this.#change({ status: "signedIn", user: session.user });
  }

  #change(state: SessionState) {
    this.#state = state;
    this.#stateListeners.forEach((listener) => listener());
  }
}
