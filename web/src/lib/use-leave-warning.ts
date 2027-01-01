"use client";

import { useEffect } from "react";

const QUESTION = "Bạn có thay đổi chưa lưu. Rời trang thì sẽ mất các thay đổi này.";

/**
 * Hỏi lại khi đang có thay đổi chưa lưu mà bấm một liên kết trong trang, đóng thẻ hoặc tải lại. Nút Quay lại của trình
 * duyệt không chặn được.
 */
export function useLeaveWarning(active: boolean) {
  useEffect(() => {
    if (!active) {
      return;
    }
    const onUnload = (event: BeforeUnloadEvent) => event.preventDefault();
    const onClick = (event: MouseEvent) => {
      const link = event.target instanceof Element ? event.target.closest("a[href]") : null;
      const opensElsewhere = event.ctrlKey || event.metaKey || event.shiftKey || link?.getAttribute("target") === "_blank";
      if (!link || opensElsewhere || link.getAttribute("href")?.startsWith("#") || window.confirm(QUESTION)) {
        return;
      }
      event.preventDefault();
      event.stopPropagation();
    };
    window.addEventListener("beforeunload", onUnload);
    // Pha bắt: chạy trước khi `Link` của Next.js nhận cú bấm.
    document.addEventListener("click", onClick, true);
    return () => {
      window.removeEventListener("beforeunload", onUnload);
      document.removeEventListener("click", onClick, true);
    };
  }, [active]);
}
