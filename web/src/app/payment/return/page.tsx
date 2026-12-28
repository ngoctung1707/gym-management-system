import type { Metadata } from "next";
import { PaymentReturn } from "@/components/payment-return";
import { appLink } from "@/lib/payment-return";

export const metadata: Metadata = { title: "Quay lại ứng dụng", robots: { index: false }, referrer: "no-referrer" };

export default async function Page({ searchParams }: PageProps<"/payment/return">) {
  return <PaymentReturn link={appLink((await searchParams).ref)} />;
}
