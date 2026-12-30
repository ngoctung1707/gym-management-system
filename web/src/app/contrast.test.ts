import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { describe, expect, test } from "vitest";

const src = join(import.meta.dirname, "..");
const css = readFileSync(join(src, "app/tokens.css"), "utf8");

function hex(name: string): string {
  const value = new RegExp(`^  --${name}: ([^;]+);`, "m").exec(css)?.[1];
  if (!value) throw new Error(`Không có --${name} trong tokens.css`);
  const alias = /^var\(--([\w-]+)\)$/.exec(value)?.[1];
  return alias ? hex(alias) : value;
}

/** Độ sáng tương đối theo WCAG 2.1. */
function luminance(color: string) {
  const [r, g, b] = [1, 3, 5]
    .map((start) => parseInt(color.slice(start, start + 2), 16) / 255)
    .map((c) => (c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}

function contrast(a: string, b: string) {
  const [dark, light] = [luminance(a), luminance(b)].sort((x, y) => x - y);
  return (light + 0.05) / (dark + 0.05);
}

const toastBackgrounds = ["status-active-bg", "status-pending-bg", "status-expired-bg", "status-upcoming-bg"];
const plainBackgrounds = ["bg-surface", "bg-canvas", "bg-surface-muted", "brand-subtle"];

/** Chữ, cần 4,5:1. Không dựa vào ngoại lệ chữ lớn. */
const text: Record<string, string[]> = {
  "text-primary": [...plainBackgrounds, ...toastBackgrounds],
  "text-secondary": ["bg-surface", "bg-canvas", "bg-surface-muted"],
  "text-tertiary": plainBackgrounds,
  "text-brand": ["bg-surface", "bg-canvas", "brand-subtle"],
  "text-on-brand": ["brand-primary", "brand-primary-hover", "brand-primary-pressed"],
  "text-on-danger": ["danger-solid"],
  "status-active-fg": ["status-active-bg"],
  "status-upcoming-fg": ["status-upcoming-bg"],
  "status-pending-fg": ["status-pending-bg"],
  "status-expired-fg": ["status-expired-bg", "bg-surface", "bg-canvas"],
  "status-paused-fg": ["status-paused-bg"],
  "status-neutral-fg": ["status-neutral-bg"],
  "kiosk-text-primary": ["kiosk-bg", "kiosk-surface", "kiosk-surface-raised"],
  "kiosk-text-secondary": ["kiosk-bg", "kiosk-surface"],
};

/** Viền ô nhập, viền focus, biểu tượng và hình có ý nghĩa, cần 3:1. */
const graphics: Record<string, string[]> = {
  "icon-default": ["bg-surface", "bg-canvas", "bg-surface-muted", ...toastBackgrounds],
  "icon-brand": ["brand-subtle"],
  "border-input": ["bg-surface", "bg-canvas"],
  "border-focus": [...plainBackgrounds, ...toastBackgrounds],
  "border-error": ["bg-surface", "bg-canvas"],
  "brand-indicator": plainBackgrounds,
  "chart-weight": ["bg-surface"],
  "chart-fat": ["bg-surface"],
  "chart-muscle": ["bg-surface"],
  "kiosk-success": ["kiosk-bg"],
  "kiosk-warning": ["kiosk-bg"],
  "kiosk-error": ["kiosk-bg"],
};

/** WCAG không đòi tương phản: đường trang trí và thành phần bị khóa. */
const exempt = ["border-default", "border-strong", "text-disabled", "bg-disabled", "kiosk-border"];

const pairs = (table: Record<string, string[]>, min: number) =>
  Object.entries(table).flatMap(([fg, backgrounds]) => backgrounds.map((bg) => [fg, bg, min] as const));

describe("tương phản theo WCAG 2.1 AA", () => {
  test("công thức đúng với hai mốc của WCAG", () => {
    expect(contrast("#000000", "#FFFFFF")).toBeCloseTo(21, 10);
    expect(contrast("#777777", "#FFFFFF")).toBeCloseTo(4.478, 3);
  });

  // So giá trị chưa làm tròn: 4,499 là không đạt.
  test.each([...pairs(text, 4.5), ...pairs(graphics, 3)])("%s trên %s ≥ %s", (fg, bg, min) => {
    expect(contrast(hex(`color-${fg}`), hex(`color-${bg}`))).toBeGreaterThanOrEqual(min);
  });

  test("màu nào giao diện đang dùng cũng có trong các bảng trên", () => {
    const names = [...css.matchAll(/^ {2}--color-([\w-]+): /gm)].map(([, name]) => name);
    const known = new Set([
      ...exempt,
      ...[text, graphics].flatMap((table) => [...Object.keys(table), ...Object.values(table).flat()]),
    ]);
    const used = new Set<string>();
    for (const file of readdirSync(src, { recursive: true, encoding: "utf8" })) {
      if (!/\.(tsx|css)$/.test(file) || /\.test\.|tokens\.css$/.test(file)) continue;
      for (const [, name] of readFileSync(join(src, file), "utf8").matchAll(
        /(?<![\w-])(?:bg|text|border(?:-[trblxyse])?|outline|ring|fill|stroke|divide|caret|accent|decoration)-([a-z-]+)/g,
      )) {
        if (names.includes(name)) used.add(name);
      }
    }
    expect(used.size).toBeGreaterThan(25);
    expect([...used].filter((name) => !known.has(name))).toEqual([]);
  });
});
