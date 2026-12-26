import { readFileSync } from "node:fs";
import { resolve } from "node:path";
import { expect, test } from "vitest";
import { parse } from "yaml";
import { ApiError, describeError } from "./errors";

const spec = parse(readFileSync(resolve(process.cwd(), "../docs/04-api.yaml"), "utf8"));
const codes: Record<string, { status: number; message: string }> = spec["x-error-codes"];

function problem(code: string, traceId = "abc123") {
  return ApiError.fromBody(422, { type: "about:blank", title: "x", status: 422, code, traceId });
}

test("mọi mã trong x-error-codes đều có câu báo lỗi đúng như tài liệu", () => {
  expect(Object.keys(codes).length).toBeGreaterThan(0);
  for (const [code, { message }] of Object.entries(codes)) {
    expect(describeError(problem(code)).message, code).toBe(message);
  }
});

test.each(["MA_CHUA_CO", "toString", "__proto__"])("mã lạ %s: câu chung kèm traceId", (code) => {
  expect(describeError(problem(code))).toEqual({
    message: "Có lỗi xảy ra, vui lòng thử lại",
    traceId: "abc123",
  });
});

test("phản hồi lỗi không theo mẫu Problem: câu chung, không có traceId", () => {
  expect(describeError(ApiError.fromBody(400, "<html>Bad Request</html>"))).toEqual({
    message: "Có lỗi xảy ra, vui lòng thử lại",
    traceId: null,
  });
});

test("mất mạng và lỗi không phải của API", () => {
  expect(describeError(ApiError.network()).message).toContain("Không kết nối được");
  expect(describeError(new TypeError("x")).message).toBe("Có lỗi xảy ra, vui lòng thử lại");
});
