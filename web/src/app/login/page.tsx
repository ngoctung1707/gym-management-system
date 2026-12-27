import type { Metadata } from "next";
import { LoginScreen } from "@/components/auth/login-screen";

export const metadata: Metadata = { title: "Đăng nhập" };

export default function Page() {
  return <LoginScreen />;
}
