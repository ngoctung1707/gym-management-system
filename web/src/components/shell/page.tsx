"use client";

import { Menu } from "lucide-react";
import { type ReactNode, useEffect } from "react";
import { IconButton } from "@/components/ui/icon-button";
import { BRAND } from "@/lib/brand";
import { useOpenMenu } from "./app-shell";
import { UserMenu } from "./user-menu";

/** Một trang trong khung menu: thanh trên có tiêu đề, bên dưới là nội dung. */
export function Page({ title, children }: { title: string; children: ReactNode }) {
  const openMenu = useOpenMenu();
  // Không đặt bằng `metadata`: tên trang sẽ hiện trên thẻ trình duyệt trước khi biết người mở có quyền xem.
  useEffect(() => {
    document.title = `${title} · ${BRAND}`;
    return () => {
      document.title = BRAND;
    };
  }, [title]);
  return (
    <>
      <header className="sticky top-0 z-10 flex h-18 shrink-0 items-center gap-2 border-b border-border-default bg-bg-surface px-4 lg:px-8">
        {openMenu && <IconButton icon={Menu} label="Mở menu" onClick={openMenu} className="-ml-3 lg:hidden" />}
        <h1 className="min-w-0 grow truncate type-web-h2">{title}</h1>
        <UserMenu />
      </header>
      <main id="noi-dung" tabIndex={-1} className="flex flex-col gap-6 p-4 focus:outline-none lg:p-8">
        {children}
      </main>
    </>
  );
}
