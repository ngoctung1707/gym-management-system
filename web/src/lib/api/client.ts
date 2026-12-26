import { ApiError } from "./errors";
import { exchange } from "./exchange";
import type { components, paths } from "./generated/schema";
import { type Credential, Session, type SessionState } from "./session";

type Schemas = components["schemas"];
type Method = "get" | "post" | "put" | "patch" | "delete";
type PathOf<M extends Method> = {
  [P in keyof paths]: paths[P] extends Record<M, object> ? P : never;
}[keyof paths];
type Operation<M extends Method, P extends keyof paths> = P extends keyof paths ? paths[P][M] : never;

type BodyOf<Op> = Op extends { requestBody?: infer R }
  ? NonNullable<R> extends { content: infer C }
    ? C extends { "application/json": infer Json }
      ? Json
      : C extends { "multipart/form-data": unknown }
        ? FormData
        : never
    : never
  : never;
type BodyOption<Op> = [BodyOf<Op>] extends [never]
  ? { body?: undefined }
  : Op extends { requestBody: object }
    ? { body: BodyOf<Op> }
    : { body?: BodyOf<Op> };
type PathOption<Op> = Op extends { parameters: { path: infer X } } ? { path: X } : { path?: undefined };
type QueryOption<Op> = Op extends { parameters: { query: infer X } }
  ? { query: X }
  : Op extends { parameters: { query?: infer X } }
    ? { query?: X }
    : { query?: undefined };

// `Op extends unknown` để xét từng thao tác một. Thiếu nó TypeScript nhân chéo ba phần của mọi thao tác và báo quá tải.
type Options<Op> = Op extends unknown
  ? BodyOption<Op> &
      PathOption<Op> &
      QueryOption<Op> & { headers?: Record<string, string>; signal?: AbortSignal }
  : never;
type OptionsArg<Op> = object extends Options<Op> ? [options?: Options<Op>] : [options: Options<Op>];

type Success = 200 | 201 | 202 | 204;
/** Kiểu của nội dung trả về: JSON theo tài liệu, `Blob` với tệp, `undefined` với 204. */
export type ResponseOf<Op> = Op extends { responses: infer R }
  ? {
      [S in keyof R & Success]: R[S] extends { content: infer C }
        ? C extends { "application/json": infer Json }
          ? Json
          : Blob
        : undefined;
    }[keyof R & Success]
  : never;

interface RawOptions {
  path?: object;
  query?: object;
  body?: unknown;
  headers?: Record<string, string>;
  signal?: AbortSignal;
}

/** Yêu cầu thay phiên treo mãi sẽ chặn mọi yêu cầu khác đang chờ token. */
const AUTH_TIMEOUT_MS = 30_000;

/** Gọi API từ trình duyệt qua cùng tên miền, tự làm mới phiên khi access token hết hạn. */
export class ApiClient {
  readonly session: Session;
  readonly #fetch: typeof fetch;

  constructor(send: typeof fetch) {
    this.#fetch = send;
    this.session = new Session(async () => asSession(await this.#sendAuth("/auth/refresh")));
  }

  request<M extends Method, P extends PathOf<M>>(
    method: M,
    path: P,
    ...[options]: OptionsArg<Operation<M, P>>
  ): Promise<ResponseOf<Operation<M, P>>> {
    const raw: RawOptions = options ?? {};
    return this.#authorized((credential) => this.#send(method, path, raw, credential)) as Promise<
      ResponseOf<Operation<M, P>>
    >;
  }

  /** Gọi khi mở trang cần đăng nhập. Mất mạng thì ném lỗi và trạng thái vẫn là `unknown`, gọi lại được. */
  async restore(): Promise<SessionState> {
    if (this.session.state.status === "unknown") {
      try {
        await this.session.renew(this.session.credential);
      } catch (error) {
        if (!this.#signedOut()) {
          throw error;
        }
      }
    }
    return this.session.state;
  }

  login(body: Schemas["LoginRequest"]): Promise<Schemas["Me"]> {
    return this.session.runExclusive(async () => {
      const session = asSession(await this.#sendAuth("/auth/login", body));
      this.session.start(session);
      return session.user;
    });
  }

  changePassword(body: Schemas["PasswordChangeRequest"]): Promise<Schemas["Me"]> {
    return this.#authorized(
      async (credential) => {
        const session = asSession(await this.#sendAuth("/auth/password/change", body, credential));
        this.session.replace(session);
        return session.user;
      },
      { exclusive: true },
    );
  }

  /** Lỗi mạng thì ném lỗi và giữ phiên: trang không tự xóa được cookie, bỏ qua lỗi sẽ thành đăng xuất giả. */
  async logout(): Promise<void> {
    if (this.#signedOut()) {
      return;
    }
    try {
      await this.#authorized(
        async (credential) => {
          await this.#sendAuth("/auth/logout", undefined, credential);
          this.session.end();
        },
        { exclusive: true },
      );
    } catch (error) {
      if (!this.#signedOut()) {
        throw error;
      }
    }
  }

  #signedOut() {
    return this.session.state.status === "signedOut";
  }

  /**
   * Gửi bằng access token hiện tại; bị từ chối vì token hết hạn thì đợi token mới rồi gửi lại đúng một lần. `exclusive`
   * dành cho yêu cầu thay phiên: mỗi lần gửi là một lượt riêng, nhờ vậy lần làm mới ở giữa không chồng lên nó.
   */
  async #authorized<T>(
    send: (credential: Credential) => Promise<T>,
    { exclusive = false } = {},
  ): Promise<T> {
    let used = this.session.credential;
    let rejection: ApiError | undefined;
    const attempt = async () => {
      // Lấy khi đã tới lượt: trong lúc chờ, phiên có thể đã sang lần đăng nhập khác.
      const credential = this.session.credential;
      if (rejection && credential.generation !== used.generation) {
        throw rejection;
      }
      used = credential;
      return send(credential);
    };
    const run = () => (exclusive ? this.session.runExclusive(attempt) : attempt());
    try {
      return await run();
    } catch (error) {
      if (!(error instanceof ApiError) || error.code !== "UNAUTHENTICATED" || this.#signedOut()) {
        throw error;
      }
      rejection = error;
      await this.session.renew(used);
      return run();
    }
  }

  #sendAuth(path: string, body?: unknown, credential?: Credential) {
    return this.#send("post", path, { body, signal: AbortSignal.timeout(AUTH_TIMEOUT_MS) }, credential);
  }

  async #send(method: Method, path: string, options: RawOptions, credential?: Credential) {
    const headers: Record<string, string> = { Accept: "application/json", ...options.headers };
    if (credential?.accessToken) {
      headers.Authorization = `Bearer ${credential.accessToken}`;
    }
    let body: BodyInit | undefined;
    if (options.body instanceof FormData) {
      body = options.body;
    } else if (options.body !== undefined) {
      headers["Content-Type"] = "application/json";
      body = JSON.stringify(options.body);
    }
    try {
      return await exchange(this.#fetch, urlOf(path, options), {
        method: method.toUpperCase(),
        headers,
        body,
        signal: options.signal,
      });
    } catch (error) {
      if (error instanceof ApiError && error.code === "PASSWORD_CHANGE_REQUIRED") {
        this.session.notifyPasswordChangeRequired();
      }
      throw error;
    }
  }
}

function urlOf(template: string, { path = {}, query = {} }: RawOptions) {
  const values = new Map<string, unknown>(Object.entries(path));
  const url = template.replace(/\{(\w+)\}/g, (_, name: string) => {
    const value = values.get(name);
    if (value === undefined || value === null || value === "") {
      throw new Error(`Thiếu tham số ${name} của ${template}`);
    }
    return encodeURIComponent(String(value));
  });
  const search = new URLSearchParams();
  for (const [name, value] of Object.entries(query)) {
    if (value !== undefined && value !== null) {
      search.append(name, String(value));
    }
  }
  const text = search.toString();
  return `/api${url}${text && `?${text}`}`;
}

/** 200 nhưng không phải phiên đăng nhập thì là lỗi, không được thay phiên đang có. */
function asSession(body: unknown): Schemas["AuthSession"] {
  const session = body as Partial<Schemas["AuthSession"]> | undefined;
  if (typeof session?.accessToken !== "string" || typeof session.user?.userId !== "number") {
    throw ApiError.fromBody(200, undefined);
  }
  return session as Schemas["AuthSession"];
}
