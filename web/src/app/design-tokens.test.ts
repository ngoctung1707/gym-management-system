import { readdirSync, readFileSync } from "node:fs";
import { join } from "node:path";
import { Linter } from "eslint";
import { describe, expect, test } from "vitest";
import { designTokenRules } from "../../eslint/design-tokens.mjs";

const root = join(import.meta.dirname, "../..");
const figma = readFileSync(join(root, "../docs/figma/gym-design-system.js"), "utf8");
const css = readFileSync(join(root, "src/app/tokens.css"), "utf8");

const cssName = (name: string) => name.replaceAll("/", "-");
const cssVar = (name: string) => new RegExp(`^  --${name}: ([^;]+);`, "m").exec(css)?.[1];

// Chỉ đọc tệp Figma như văn bản, không chạy.
const primitives = [...figma.matchAll(/^ {2}(\w+): \{ ((?:\d+: "#\w{6}"(?:, )?)+) \}/gm)].flatMap(
  ([, family, body]) => [...body.matchAll(/(\d+): "(#\w{6})"/g)].map(([, step, hex]) => [`${family}/${step}`, hex]),
);
const colors = [...figma.matchAll(/^ {2}\["([\w/-]+)", "(\w+\/\d+)"/gm)].map(([, name, alias]) => [name, alias]);
// Khác Figma để đạt WCAG 2.1 AA, xem docs/06-anh-xa-giao-dien.md mục 3.
const changed: Record<string, string> = {
  "text/tertiary": "#657081",
  "chart/weight": "var(--orange-600)",
  "chart/muscle": "var(--green-700)",
};
const added: Record<string, string> = {
  "border/input": "#89929F",
  "brand/indicator": "var(--orange-600)",
};
const textStyles = [
  ...figma.matchAll(/^ {2}\["([\w/-]+)", (BV|BC), "(\w+)", (\d+), (\d+), (-?[\d.]+), "(\w+)"/gm),
].map((match) => match.slice(1));

describe("token khớp với tệp Figma", () => {
  test("đọc được đủ token", () => {
    expect([primitives.length, colors.length, textStyles.length]).toEqual([42, 51, 22]);
  });

  test.each(primitives)("màu gốc %s", (name, hex) => {
    expect(cssVar(cssName(name))).toBe(hex);
  });

  test.each(colors)("màu %s", (name, alias) => {
    expect(cssVar(`color-${cssName(name)}`)).toBe(changed[name] ?? `var(--${cssName(alias)})`);
  });

  test.each(Object.entries(added))("màu thêm %s", (name, value) => {
    expect(cssVar(`color-${cssName(name)}`)).toBe(value);
  });

  test.each(textStyles)("chữ %s", (name, font, style, size, line, spacing, textCase) => {
    const body = new RegExp(`^@utility type-${cssName(name).toLowerCase()} \\{([^}]+)\\}`, "m").exec(css)?.[1];
    const weight = { Regular: 400, Medium: 500, SemiBold: 600, Bold: 700 }[style];
    const family = font === "BV" ? "be-vietnam-pro" : "barlow-condensed";
    expect(body?.trim().split(/\s*;\s*/).filter(Boolean)).toEqual([
      `font-family: var(--font-${family}), sans-serif`,
      `font-size: ${Number(size) / 16}rem`,
      `line-height: ${Number(line) / 16}rem`,
      `font-weight: ${weight}`,
      ...(Number(spacing) ? [`letter-spacing: ${Number(spacing) / 100}em`] : []),
      ...(textCase === "UPPER" ? ["text-transform: uppercase"] : []),
    ]);
  });

  test("không có màu nào ngoài tệp Figma và các màu ghi ở trên", () => {
    const names = [...css.matchAll(/^ {2}--color-([\w-]+): /gm)].map(([, name]) => name);
    expect(names.sort()).toEqual([...colors.map(([name]) => name), ...Object.keys(added)].map(cssName).sort());
  });
});

test("chỉ tokens.css được ghi mã màu, kể cả trong CSS", () => {
  const files = readdirSync(join(root, "src"), { recursive: true, encoding: "utf8" }).filter(
    (file) => file.endsWith(".css") && !file.endsWith("tokens.css"),
  );
  expect(files).toHaveLength(1);
  for (const file of files) {
    expect(readFileSync(join(root, "src", file), "utf8")).not.toMatch(/#[0-9a-f]{3,8}\b|\b(rgb|hsl|oklch|lab|lch)a?\(/i);
  }
});

describe("luật lint chặn màu và chữ ghi trực tiếp", () => {
  const linter = new Linter();
  const lint = (code: string) =>
    linter.verify(code, [
      {
        languageOptions: { parserOptions: { ecmaFeatures: { jsx: true } } },
        rules: { "no-restricted-syntax": ["error", ...designTokenRules] },
      },
    ]);

  test.each([
    `<p className="text-[#ff6b2c]" />`,
    `<p className="bg-[rgb(1,2,3)]" />`,
    `<p className={cn("p-2", on && "hover:bg-orange-500")} />`,
    `<p className="border-t-red-500/50" />`,
    `<p className="bg-white" />`,
    "<p className={`text-gray-500 ${x}`} />",
    `<p className="p-2 text-sm" />`,
    `<p className="lg:text-[13px]" />`,
    `<p className="font-bold" />`,
    `<p className="leading-6" />`,
    `<p style={{ color: "red" }} />`,
    `<p style={{ fontSize: 13 }} />`,
    `<svg fill="red" />`,
    `const brand = "#FF6B2C";`,
    `const brand = "oklch(0.7 0.2 40)";`,
  ])("chặn %s", (code) => {
    expect(lint(code).map(({ ruleId }) => ruleId)).toContain("no-restricted-syntax");
  });

  test.each([
    `<p className="bg-bg-surface text-text-primary type-web-h1 border-border-default" />`,
    `<p className="text-center text-status-active-fg bg-text-primary/50" />`,
    `<p style={{ width: "50%" }} />`,
    `<svg fill="none" stroke="currentColor" />`,
    `<a href="#noi-dung" />`,
  ])("cho qua %s", (code) => {
    expect(lint(code)).toEqual([]);
  });
});
