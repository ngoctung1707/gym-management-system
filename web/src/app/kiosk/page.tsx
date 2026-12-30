import type { Metadata } from "next";
import { KioskScreen } from "@/components/kiosk/kiosk-screen";

export const metadata: Metadata = { title: "Kiosk check-in" };

export default function KioskPage() {
  return <KioskScreen />;
}
