import type { Metadata } from "next";
import { ChangePasswordScreen } from "@/components/auth/change-password-screen";

export const metadata: Metadata = { title: "Đổi mật khẩu" };

export default function Page() {
  return <ChangePasswordScreen />;
}
