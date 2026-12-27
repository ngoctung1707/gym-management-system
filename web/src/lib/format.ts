const TIME_ZONE = "Asia/Ho_Chi_Minh";

const dateFormat = new Intl.DateTimeFormat("vi-VN", {
  timeZone: TIME_ZONE,
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
});
const timeFormat = new Intl.DateTimeFormat("vi-VN", {
  timeZone: TIME_ZONE,
  hour: "2-digit",
  minute: "2-digit",
  hourCycle: "h23",
});

/** `21/12/2026`, theo giờ Việt Nam dù trình duyệt ở múi giờ nào. */
export function formatDate(instant: Date) {
  return dateFormat.format(instant);
}

/** `18:02`, theo giờ Việt Nam. */
export function formatTime(instant: Date) {
  return timeFormat.format(instant);
}
