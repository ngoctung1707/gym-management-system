// Sinh bảng mã lỗi -> câu tiếng Việt từ x-error-codes, phần mà hai bộ sinh kiểu dữ liệu không xuất ra.
import { readFileSync, writeFileSync } from "node:fs";
import { parse } from "yaml";

const [specPath, tsPath, dartPath] = process.argv.slice(2);
const codes = Object.entries(parse(readFileSync(specPath, "utf8"))["x-error-codes"] ?? {});
if (codes.length === 0) {
  throw new Error("Không đọc được x-error-codes");
}
for (const [code, { message }] of codes) {
  if (!/^[A-Z][A-Z0-9_]*$/.test(code) || typeof message !== "string" || message.trim() === "") {
    throw new Error(`Mã lỗi ${code} sai tên hoặc thiếu câu báo lỗi`);
  }
}

const quote = (text) => JSON.stringify(text);
const quoteDart = (text) => quote(text).replaceAll("$", "\\$");

writeFileSync(
  tsPath,
  `export const errorMessages = {
${codes.map(([code, { message }]) => `  ${code}: ${quote(message)},`).join("\n")}
} as const;

export type ErrorCode = keyof typeof errorMessages;
`,
);
writeFileSync(
  dartPath,
  `const Map<String, String> errorMessages = {
${codes.map(([code, { message }]) => `  ${quoteDart(code)}: ${quoteDart(message)},`).join("\n")}
};
`,
);
