"use client";

import { useEffect } from "react";
import { AuthCard } from "@/components/auth/auth-card";
import { Button } from "@/components/ui/button";

const openApp = (url: string) => window.location.assign(url);

/**
 * VNPay đưa trình duyệt của điện thoại về đây. Không nói thành công hay thất bại: ai cũng sửa được URL, kết quả thật do
 * ứng dụng hỏi backend.
 */
export function PaymentReturn({
  link,
  open = openApp,
}: {
  link: string | null;
  open?: (url: string) => void;
}) {
  // Trình duyệt có thể chặn việc tự mở ứng dụng, khi đó còn nút bên dưới.
  useEffect(() => {
    if (link) {
      open(link);
    }
  }, [link, open]);

  return (
    <AuthCard
      title="Quay lại ứng dụng để xem kết quả"
      description="Phòng tập đang xác nhận giao dịch với VNPay. Kết quả hiện trong ứng dụng, thường sau vài giây."
    >
      {link ? (
        <Button asChild>
          <a href={link}>Mở ứng dụng</a>
        </Button>
      ) : (
        <p>Hãy mở ứng dụng trên điện thoại, gói đang chờ nằm ở Trang chủ.</p>
      )}
      <p className="text-text-secondary">Đừng thanh toán lại khi chưa thấy kết quả.</p>
    </AuthCard>
  );
}
