import { queryOptions } from "@tanstack/react-query";
import { getApi, type Schemas } from "@/lib/api";
import { formatDate, formatTime } from "@/lib/format";

export type KioskDevice = Schemas["KioskDevice"];

export const kioskDevicesQuery = queryOptions({
  queryKey: ["kiosk-devices"],
  queryFn: ({ signal }) => getApi().request("get", "/admin/kiosk-devices", { signal }),
  refetchInterval: 60_000,
});

export function lastSeenText({ lastSeenAt }: KioskDevice) {
  if (!lastSeenAt) {
    return "Chưa kết nối lần nào";
  }
  const at = new Date(lastSeenAt);
  return `${formatTime(at)} ngày ${formatDate(at)}`;
}
