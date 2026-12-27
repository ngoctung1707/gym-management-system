"use client";

import { type ComponentProps, useState } from "react";
import { Button } from "@/components/ui/button";
import { useToast } from "@/components/ui/toast";
import { describeError } from "@/lib/api";
import { useAuth } from "@/lib/auth/auth-provider";

/** Đăng xuất, báo lỗi khi backend chưa nhận được yêu cầu vì lúc đó phiên vẫn còn. */
export function useLogout() {
  const { logout } = useAuth();
  const showToast = useToast();
  const [pending, setPending] = useState(false);
  const run = async () => {
    setPending(true);
    try {
      await logout();
    } catch (error) {
      showToast("error", `Chưa đăng xuất được. ${describeError(error)}`);
    } finally {
      setPending(false);
    }
  };
  return { run, pending };
}

export function LogoutButton({ variant = "secondary" }: Pick<ComponentProps<typeof Button>, "variant">) {
  const { run, pending } = useLogout();
  return (
    <Button variant={variant} loading={pending} onClick={run}>
      Đăng xuất
    </Button>
  );
}
