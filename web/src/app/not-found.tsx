import type { Metadata } from "next";
import Link from "next/link";
import { Button } from "@/components/ui/button";

export const metadata: Metadata = { title: "Không tìm thấy trang" };

export default function NotFound() {
  return (
    <main className="flex flex-1 flex-col items-center justify-center gap-4 p-8 text-center">
      <h1 className="type-web-h1">Không tìm thấy trang</h1>
      <p className="text-text-secondary">Địa chỉ này không có hoặc đã đổi.</p>
      <Button asChild variant="secondary">
        <Link href="/login">Về trang của tôi</Link>
      </Button>
    </main>
  );
}
