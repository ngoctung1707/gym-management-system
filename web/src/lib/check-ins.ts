import { keepPreviousData, queryOptions } from "@tanstack/react-query";
import { getApi, type Schemas } from "@/lib/api";

export type CheckInFeedItem = Schemas["CheckInFeedItem"];
export type CheckInResult = Schemas["CheckInResult"];

export const CHECK_IN_TOPIC = "/topic/admin/check-ins";
export const CHECK_IN_PAGE_SIZE = 20;

/** Mất kết nối trực tiếp thì tải lại mỗi 10 giây (06, AD-04). */
const OFFLINE_REFETCH_MS = 10_000;
/** Vẫn tải lại thưa khi có kết nối: "2 giờ qua" tự đổi theo thời gian, và phòng khi sót một tin lúc vừa nối. */
const LIVE_REFETCH_MS = 60_000;

const refetchInterval = (live: boolean) => (live ? LIVE_REFETCH_MS : OFFLINE_REFETCH_MS);

export const checkInsKey = ["check-ins"] as const;

export interface CheckInFilter {
  /** `YYYY-MM-DD`, trống là hôm nay theo giờ của backend. */
  date: string;
  result: CheckInResult | null;
  page: number;
}

export const checkInListQuery = ({ date, result, page }: CheckInFilter, live: boolean) =>
  queryOptions({
    queryKey: [...checkInsKey, "list", date, result, page],
    queryFn: ({ signal }) =>
      getApi().request("get", "/admin/check-ins", {
        query: { ...(date && { date }), ...(result && { result }), page, size: CHECK_IN_PAGE_SIZE },
        signal,
      }),
    placeholderData: keepPreviousData,
    refetchInterval: refetchInterval(live),
  });

export const checkInSummaryQuery = (live: boolean) =>
  queryOptions({
    queryKey: [...checkInsKey, "summary"],
    queryFn: ({ signal }) => getApi().request("get", "/admin/check-ins/summary", { signal }),
    refetchInterval: refetchInterval(live),
  });

/** Câu của `x-error-codes` nói với hội viên ("Bạn chưa có gói…"), nên Admin có câu riêng. */
const reasons: Record<Schemas["RejectionReason"], string> = {
  NOT_RECOGNIZED: "Không nhận ra khuôn mặt",
  SPOOF_SUSPECTED: "Nghi giả mạo",
  INVALID_QR: "Mã QR không hợp lệ",
  NO_MEMBERSHIP: "Chưa có gói tập",
  MEMBERSHIP_EXPIRED: "Gói đã hết hạn",
  MEMBERSHIP_PAUSED: "Gói đang bảo lưu",
  MEMBERSHIP_UPCOMING: "Gói chưa bắt đầu",
  ACCOUNT_LOCKED: "Tài khoản bị khóa",
};

const methods: Record<Schemas["CheckInMethod"], string> = {
  FACE: "Khuôn mặt",
  QR: "Mã QR",
  MANUAL: "Thủ công",
};

export const resultText = ({ reasonCode }: CheckInFeedItem) => (reasonCode ? reasons[reasonCode] : "Đã vào");

/** Cách check-in và nơi check-in. */
export const sourceText = ({ method, kioskName, note }: CheckInFeedItem) =>
  [methods[method], kioskName, note].filter(Boolean).join(" · ");
