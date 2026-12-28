import type { Schemas } from "@/lib/api";
import type { paths } from "@/lib/api/generated/schema";

export type DemoJobName = paths["/demo/jobs/{jobName}/run"]["post"]["parameters"]["path"]["jobName"];

export interface DemoJob {
  name: DemoJobName;
  label: string;
  schedule: string;
  /**
   * Backend đã hiện thực tác vụ này chưa. API không có danh sách tác vụ, nên việc nào làm tác vụ thì đổi thành `true` ở
   * đây.
   */
  available: boolean;
  /** Chỉ chạy cho ngày thứ Hai. */
  mondayOnly?: boolean;
}

/** Theo thứ tự chạy trong ngày, rồi tới các tác vụ chạy lặp. */
export const demoJobs: readonly DemoJob[] = [
  {
    name: "membershipRollover",
    label: "Chuyển trạng thái gói tập",
    schedule: "00:05 hằng ngày",
    available: false,
  },
  {
    name: "weeklyCycle",
    label: "Chốt tuần và sinh lịch tuần",
    schedule: "00:15 thứ Hai",
    available: false,
    mondayOnly: true,
  },
  { name: "closeDay", label: "Chốt chuyên cần cuối ngày", schedule: "23:00 hằng ngày", available: false },
  {
    name: "expirePendingPayments",
    label: "Hủy gói quá hạn thanh toán",
    schedule: "Mỗi phút",
    available: false,
  },
  { name: "reconcilePayments", label: "Đối soát VNPay", schedule: "Mỗi phút", available: false },
  { name: "appointmentTick", label: "Xử lý lịch hẹn PT", schedule: "Mỗi 15 phút", available: false },
];

/** Lỗi thấy được ngay trên trình duyệt, `null` nếu ngày dùng được. `date` là giá trị của ô `date`. */
export function businessDateError(job: DemoJob, date: string): string | null {
  const year = Number(/^(\d{4})-\d{2}-\d{2}$/.exec(date)?.[1]);
  if (!(year >= 2000 && year <= 2100)) {
    return "Hãy chọn ngày, năm từ 2000 đến 2100";
  }
  if (job.mondayOnly && new Date(`${date}T00:00:00Z`).getUTCDay() !== 1) {
    return "Tác vụ này chỉ chạy cho ngày thứ Hai";
  }
  return null;
}

/** Câu tóm tắt kết quả. Trạng thái luôn có chữ, không chỉ phân biệt bằng màu. */
export const jobStatusText: Record<Schemas["JobStatus"], string> = {
  RUNNING: "Đang chạy",
  SUCCEEDED: "Thành công",
  PARTIAL: "Có mục bị lỗi",
  FAILED: "Thất bại",
};
