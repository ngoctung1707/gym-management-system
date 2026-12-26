import { expectTypeOf, test } from "vitest";
import type { ApiClient } from "./client";
import type { Schemas } from "./index";

// Chỉ kiểm tra kiểu, do `npm run typecheck` thực hiện; hàm dưới không được gọi.
async function kieuTheoTaiLieu(api: ApiClient) {
  expectTypeOf(await api.request("get", "/me")).toEqualTypeOf<Schemas["Me"]>();
  expectTypeOf(
    await api.request("get", "/files/{category}/{name}", { path: { category: "a", name: "b" } }),
  ).toEqualTypeOf<Blob>();
  expectTypeOf(
    await api.request("post", "/auth/password/reset", {
      body: { email: "", code: "", newPassword: "" },
    }),
  ).toEqualTypeOf<undefined>();
  // @ts-expect-error thiếu nội dung
  await api.request("post", "/auth/password/reset");
  // @ts-expect-error sai phương thức
  await api.request("delete", "/me");
  // @ts-expect-error thiếu tham số đường dẫn
  await api.request("get", "/files/{category}/{name}");
  // @ts-expect-error trường không có trong tài liệu
  await api.request("patch", "/me", { body: { saiTen: 1 } });
}

test("kiểu của request lấy từ tài liệu", () => {
  expectTypeOf(kieuTheoTaiLieu).returns.toEqualTypeOf<Promise<void>>();
});
