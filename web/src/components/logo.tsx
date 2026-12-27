import { Dumbbell } from "lucide-react";
import { BRAND } from "@/lib/brand";

export function Logo() {
  return (
    <span className="inline-flex items-center gap-2">
      <span aria-hidden className="flex size-8 items-center justify-center rounded-sm bg-brand-primary">
        <Dumbbell className="size-5 text-text-on-brand" />
      </span>
      <span className="type-body-l-strong">{BRAND}</span>
    </span>
  );
}
