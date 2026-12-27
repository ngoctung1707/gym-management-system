import { TriangleAlert } from "lucide-react";
import { TraceId } from "./state-block";

/** Lỗi của cả biểu mẫu. Lỗi của từng ô nằm dưới ô đó. */
export function FormError({ message, traceId }: { message: string; traceId?: string | null }) {
  return (
    <div role="alert" className="flex items-start gap-3 rounded-md bg-status-expired-bg px-4 py-3.5">
      <TriangleAlert aria-hidden className="size-5 shrink-0 text-status-expired-fg" />
      <div className="flex min-w-0 flex-col gap-1">
        <p>{message}</p>
        {traceId && <TraceId value={traceId} />}
      </div>
    </div>
  );
}
