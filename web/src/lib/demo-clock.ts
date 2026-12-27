import { queryOptions } from "@tanstack/react-query";
import { ApiError, getApi } from "@/lib/api";

/** Đồng hồ của hệ thống, `null` khi backend không bật cấu hình `demo` (endpoint trả 404). */
export const demoClockQuery = queryOptions({
  queryKey: ["demo-clock"],
  queryFn: async ({ signal }) => {
    try {
      return await getApi().request("get", "/demo/clock", { signal });
    } catch (error) {
      if (error instanceof ApiError && error.status === 404) {
        return null;
      }
      throw error;
    }
  },
});

/** Giá trị của ô `datetime-local` là giờ Việt Nam, không phụ thuộc múi giờ của máy. Sai mẫu thì trả `null`. */
export function toVietnamDateTime(local: string): string | null {
  const match = /^(\d{4})-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?/.exec(local);
  if (!match || Number(match[1]) < 2000 || Number(match[1]) > 2100) {
    return null;
  }
  const text = `${match[0]}${match[2] ? "" : ":00"}+07:00`;
  return Number.isNaN(Date.parse(text)) ? null : text;
}
