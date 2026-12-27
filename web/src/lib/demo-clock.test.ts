import { expect, test } from "vitest";
import { toVietnamDateTime } from "./demo-clock";
import { formatDate, formatTime } from "./format";

test("giờ chọn trên màn là giờ Việt Nam, gửi kèm +07:00", () => {
  expect(toVietnamDateTime("2026-12-21T18:02")).toBe("2026-12-21T18:02:00+07:00");
  expect(toVietnamDateTime("2026-12-21T18:02:30")).toBe("2026-12-21T18:02:30+07:00");
});

test.each(["", "2026-12-21", "1999-12-31T23:59", "2101-01-01T00:00", "2026-13-01T00:00", "abc"])(
  "không nhận %j",
  (value) => {
    expect(toVietnamDateTime(value)).toBeNull();
  },
);

test("hiển thị theo giờ Việt Nam, không theo múi giờ của máy", () => {
  const instant = new Date("2026-12-20T17:05:00Z");
  expect(formatDate(instant)).toBe("21/12/2026");
  expect(formatTime(instant)).toBe("00:05");
});
