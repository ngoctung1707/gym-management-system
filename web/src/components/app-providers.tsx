"use client";

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { type ReactNode, useEffect, useState } from "react";
import { ToastProvider } from "@/components/ui/toast";
import { ApiError } from "@/lib/api";
import { AuthProvider, useAuth } from "@/lib/auth/auth-provider";

function createQueryClient() {
  return new QueryClient({
    defaultOptions: {
      queries: {
        staleTime: 30_000,
        // Chỉ thử lại khi mất mạng: backend đã trả lời thì hỏi lại cũng vậy.
        retry: (count, error) => count < 1 && error instanceof ApiError && error.status === null,
      },
    },
  });
}

/**
 * Mọi thứ thuộc về một lần đăng nhập. Đăng xuất hoặc đổi tài khoản thì cả cây bị thay mới: bộ nhớ đệm, trạng thái màn và
 * thông báo của người trước đều mất, yêu cầu đang chạy của người trước không ghi được vào đây.
 */
function SessionScope({ children }: { children: ReactNode }) {
  const [queryClient] = useState(createQueryClient);
  useEffect(() => () => queryClient.clear(), [queryClient]);
  return (
    <QueryClientProvider client={queryClient}>
      <ToastProvider>{children}</ToastProvider>
    </QueryClientProvider>
  );
}

function ScopedBySession({ children }: { children: ReactNode }) {
  const { generation } = useAuth();
  return <SessionScope key={generation}>{children}</SessionScope>;
}

export function AppProviders({ children }: { children: ReactNode }) {
  return (
    <AuthProvider>
      <ScopedBySession>{children}</ScopedBySession>
    </AuthProvider>
  );
}
