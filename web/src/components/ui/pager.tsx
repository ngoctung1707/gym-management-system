import { Button } from "./button";

/** Chuyển trang, tự ẩn khi chỉ có một trang. `page` đếm từ 0 như API. */
export function Pager({
  page,
  result,
  busy,
  onChange,
}: {
  page: number;
  result: { page: number; totalPages: number };
  busy: boolean;
  onChange: (page: number) => void;
}) {
  if (result.totalPages <= 1) {
    return null;
  }
  return (
    <nav aria-label="Phân trang" className="flex flex-wrap items-center gap-3">
      <Button variant="secondary" disabled={page === 0 || busy} onClick={() => onChange(page - 1)}>
        Trang trước
      </Button>
      <p aria-live="polite">
        Trang {result.page + 1}/{result.totalPages}
      </p>
      <Button variant="secondary" disabled={page >= result.totalPages - 1 || busy} onClick={() => onChange(page + 1)}>
        Trang sau
      </Button>
    </nav>
  );
}
