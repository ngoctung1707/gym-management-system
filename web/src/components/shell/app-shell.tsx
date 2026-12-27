"use client";

import { useQuery } from "@tanstack/react-query";
import { X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { Dialog } from "radix-ui";
import { createContext, type ReactNode, use, useState } from "react";
import { Logo } from "@/components/logo";
import { IconButton } from "@/components/ui/icon-button";
import { useUser } from "@/lib/auth/auth-provider";
import { cn } from "@/lib/cn";
import { demoClockQuery } from "@/lib/demo-clock";
import { activeHref, type NavItem, visibleNav } from "@/lib/navigation";

/** Mở menu trên màn hẹp, `null` khi không có mục nào để mở. */
const MenuContext = createContext<(() => void) | null>(null);
export const useOpenMenu = () => use(MenuContext);

/** Khung của Web Admin và Trainer Portal: menu cố định bên trái, dưới 1024 px thì thành ngăn kéo. */
export function AppShell({
  title,
  nav,
  children,
}: {
  title: string;
  nav: readonly NavItem[];
  children: ReactNode;
}) {
  const user = useUser();
  const mayHaveDemo = nav.some((item) => item.demoOnly) && user.permissions.includes("demo:control");
  const { data: demoClock } = useQuery({ ...demoClockQuery, enabled: mayHaveDemo });
  const items = visibleNav(nav, user, Boolean(demoClock));
  const [open, setOpen] = useState(false);

  return (
    <MenuContext value={items.length > 0 ? () => setOpen(true) : null}>
      <a
        href="#noi-dung"
        className="sr-only z-50 rounded-md bg-bg-surface px-5 py-3.5 type-label-button focus:not-sr-only focus:fixed focus:top-3 focus:left-3"
      >
        Tới nội dung chính
      </a>
      <div className="flex flex-1">
        <aside className="sticky top-0 hidden h-dvh w-62 shrink-0 flex-col gap-1 overflow-y-auto border-r border-border-default bg-bg-surface px-4 py-6 lg:flex">
          <Logo />
          <p className="mt-6 type-overline text-text-tertiary">{title}</p>
          <NavList title={title} items={items} />
        </aside>
        <div className="flex min-w-0 flex-1 flex-col">{children}</div>
      </div>
      <Dialog.Root open={open} onOpenChange={setOpen}>
        <Dialog.Portal>
          <Dialog.Overlay className="fixed inset-0 z-40 bg-text-primary/50 lg:hidden" />
          <Dialog.Content
            aria-describedby={undefined}
            className="fixed inset-y-0 left-0 z-50 flex w-62 flex-col gap-1 overflow-y-auto bg-bg-surface px-4 py-3 shadow-elevation-3 lg:hidden"
          >
            <div className="flex items-center justify-between">
              <Logo />
              <Dialog.Close asChild>
                <IconButton icon={X} label="Đóng menu" className="-mr-3" />
              </Dialog.Close>
            </div>
            <Dialog.Title className="mt-3 type-overline text-text-tertiary">{title}</Dialog.Title>
            <NavList title={title} items={items} onNavigate={() => setOpen(false)} />
          </Dialog.Content>
        </Dialog.Portal>
      </Dialog.Root>
    </MenuContext>
  );
}

function NavList({
  title,
  items,
  onNavigate,
}: {
  title: string;
  items: readonly NavItem[];
  onNavigate?: () => void;
}) {
  const active = activeHref(items, usePathname());
  if (items.length === 0) {
    return null;
  }
  return (
    <nav aria-label={title}>
      <ul className="flex flex-col gap-1">
        {items.map(({ href, label, icon: Icon }) => {
          const current = href === active;
          return (
            <li key={href}>
              <Link
                href={href}
                onClick={onNavigate}
                aria-current={current ? "page" : undefined}
                className={cn(
                  "relative flex min-h-12 items-center gap-3 rounded-md px-3",
                  current
                    ? "bg-brand-subtle type-body-m-strong text-text-primary before:absolute before:left-0 before:h-6 before:w-0.75 before:rounded-full before:bg-brand-primary"
                    : "text-text-secondary hover:bg-bg-surface-muted",
                )}
              >
                <Icon aria-hidden className={cn("size-5", current ? "text-icon-brand" : "text-icon-default")} />
                {label}
              </Link>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
