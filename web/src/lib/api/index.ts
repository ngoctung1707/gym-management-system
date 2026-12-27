import { ApiClient } from "./client";
import type { components } from "./generated/schema";

export { ApiError, describeError } from "./errors";
export { type FormErrors, toFormErrors } from "./form-errors";
export type { SessionState } from "./session";
/** Kiểu dữ liệu theo `04-api.yaml`, ví dụ `Schemas["Me"]`. */
export type Schemas = components["schemas"];

let client: ApiClient | undefined;

/** Một phiên cho cả trang. Không dùng được phía server: ở đó mọi người dùng sẽ chung một phiên. */
export function getApi(): ApiClient {
  if (typeof window === "undefined") {
    throw new Error("getApi() chỉ dùng trong trình duyệt");
  }
  return (client ??= new ApiClient((input, init) => fetch(input, init)));
}
