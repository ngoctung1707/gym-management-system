"use client";

import { EmptyState } from "@/components/ui/state-block";
import { useUser } from "@/lib/auth/auth-provider";
import { Page } from "./page";

/** Trang đầu tạm thời của một khu vực, tới khi màn thật được làm. */
export function Welcome({ title, description }: { title: string; description: string }) {
  const user = useUser();
  return (
    <Page title={title}>
      <EmptyState title={`Xin chào, ${user.fullName}`} description={description} />
    </Page>
  );
}
