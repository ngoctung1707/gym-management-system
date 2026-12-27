import Link from "next/link";
import { Logo } from "@/components/logo";
import { Button } from "@/components/ui/button";

/** Trang tạm, trang giới thiệu làm ở T2-11. */
export default function HomePage() {
  return (
    <main className="flex flex-1 flex-col items-center justify-center gap-6 p-8 text-center">
      <Logo />
      <h1 className="type-web-h1">Hệ thống quản lý phòng gym</h1>
      <Button asChild>
        <Link href="/login">Đăng nhập</Link>
      </Button>
    </main>
  );
}
