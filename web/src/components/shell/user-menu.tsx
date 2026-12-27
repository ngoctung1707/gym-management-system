"use client";

import { LogOut } from "lucide-react";
import { DropdownMenu } from "radix-ui";
import { useLogout } from "@/components/auth/logout-button";
import { useUser } from "@/lib/auth/auth-provider";

/** Chữ cái đầu của hai từ cuối: "Nguyễn Thu Hà" thành "TH". */
export function initialsOf(fullName: string) {
  return fullName
    .trim()
    .split(/\s+/)
    .slice(-2)
    .map((word) => [...word][0]?.toLocaleUpperCase("vi") ?? "")
    .join("");
}

export function UserMenu() {
  const user = useUser();
  const { run: logout } = useLogout();
  return (
    <DropdownMenu.Root>
      <DropdownMenu.Trigger
        aria-label={`Tài khoản: ${user.fullName}`}
        className="flex size-12 shrink-0 cursor-pointer items-center justify-center rounded-full"
      >
        <span
          aria-hidden
          className="flex size-10 items-center justify-center rounded-full bg-brand-subtle type-label-badge text-text-brand"
        >
          {initialsOf(user.fullName)}
        </span>
      </DropdownMenu.Trigger>
      <DropdownMenu.Portal>
        <DropdownMenu.Content
          align="end"
          sideOffset={4}
          className="z-30 w-64 max-w-[calc(100vw-2rem)] rounded-md border border-border-default bg-bg-surface p-1 shadow-elevation-2"
        >
          <DropdownMenu.Label className="flex flex-col px-3 py-2">
            <span className="type-body-m-strong">{user.fullName}</span>
            <span className="truncate type-caption text-text-secondary">{user.email ?? user.phone}</span>
          </DropdownMenu.Label>
          <DropdownMenu.Separator className="my-1 h-px bg-border-default" />
          <DropdownMenu.Item
            onSelect={() => void logout()}
            className="flex min-h-12 cursor-pointer items-center gap-3 rounded-sm px-3 data-highlighted:bg-bg-surface-muted"
          >
            <LogOut aria-hidden className="size-5 text-icon-default" />
            Đăng xuất
          </DropdownMenu.Item>
        </DropdownMenu.Content>
      </DropdownMenu.Portal>
    </DropdownMenu.Root>
  );
}
