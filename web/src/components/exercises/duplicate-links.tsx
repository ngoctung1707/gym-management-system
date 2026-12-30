"use client";

import Link from "next/link";
import { usePathname } from "next/navigation";
import type { ExerciseRef } from "@/lib/exercises";

/** Liên kết tới các bài trùng tên. Mở thẻ mới để không mất phần đang nhập hoặc đang xem. */
export function DuplicateLinks({ items }: { items: readonly ExerciseRef[] }) {
  const pathname = usePathname();
  return (
    <ul className="flex flex-col">
      {items.map(({ id, name }) => (
        <li key={id}>
          <Link
            href={`${pathname}?exercise=${id}`}
            target="_blank"
            className="inline-flex min-h-12 items-center break-words underline"
          >
            {name}
            <span className="sr-only"> (mở thẻ mới)</span>
          </Link>
        </li>
      ))}
    </ul>
  );
}
