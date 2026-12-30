import type { Metadata } from "next";
import { Suspense } from "react";
import { KioskSetup } from "@/components/kiosk/kiosk-setup";

export const metadata: Metadata = { title: "Cài đặt máy Kiosk" };

export default function KioskSetupPage() {
  return (
    <Suspense>
      <KioskSetup />
    </Suspense>
  );
}
