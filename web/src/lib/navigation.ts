import {
  Banknote,
  BicepsFlexed,
  CalendarClock,
  ClipboardCheck,
  Dumbbell,
  LayoutDashboard,
  type LucideIcon,
  Package,
  ScanFace,
} from "lucide-react";
import type { Schemas } from "@/lib/api";

export interface NavItem {
  href: string;
  label: string;
  icon: LucideIcon;
  /** Chỉ hiện khi người dùng có quyền này. */
  permission?: string;
  /** Chỉ hiện khi backend bật cấu hình `demo`. */
  demoOnly?: boolean;
  /** Các màn khác thuộc mục này. */
  within?: readonly string[];
}

/** Menu theo thứ tự của Figma. Chỉ thêm mục khi màn đã làm xong (06 mục 1). */
export const adminNav: readonly NavItem[] = [
  { href: "/admin", label: "Tổng quan", icon: LayoutDashboard },
  { href: "/admin/check-ins", label: "Check-in trực tiếp", icon: ScanFace, permission: "checkin:read:any" },
  { href: "/admin/counter", label: "Thu tiền tại quầy", icon: Banknote, permission: "payment:counter" },
  { href: "/admin/packages", label: "Gói tập", icon: Package, permission: "package:manage" },
  { href: "/admin/trainers", label: "Huấn luyện viên", icon: Dumbbell, permission: "trainer:manage" },
  { href: "/admin/exercises", label: "Bài tập", icon: BicepsFlexed, permission: "exercise:approve" },
  {
    href: "/admin/demo",
    label: "Bảng điều khiển demo",
    icon: CalendarClock,
    permission: "demo:control",
    demoOnly: true,
  },
];

export const trainerNav: readonly NavItem[] = [
  {
    href: "/trainer/reviews",
    label: "Kế hoạch chờ duyệt",
    icon: ClipboardCheck,
    permission: "plan:approve:assigned",
    within: ["/trainer/plans"],
  },
  { href: "/trainer/exercises", label: "Thư viện bài tập", icon: BicepsFlexed, permission: "exercise:create" },
];

export function visibleNav(items: readonly NavItem[], user: Schemas["Me"], demoEnabled: boolean) {
  return items.filter(
    ({ permission, demoOnly }) =>
      (!permission || user.permissions.includes(permission)) && (!demoOnly || demoEnabled),
  );
}

/** Mục đang mở là mục khớp dài nhất, nên `/admin` không sáng cùng lúc với `/admin/demo`. */
export function activeHref(items: readonly NavItem[], pathname: string) {
  return items
    .flatMap(({ href, within = [] }) => [href, ...within].map((path) => ({ href, path })))
    .filter(({ path }) => pathname === path || pathname.startsWith(`${path}/`))
    .sort((a, b) => b.path.length - a.path.length)[0]?.href;
}
