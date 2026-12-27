// Màu và chữ chỉ được khai báo trong src/app/tokens.css, mã giao diện chỉ dùng tên.

const COLOR_CODE = String.raw`#([0-9a-fA-F]{3,4}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})\b|\b(rgba?|hsla?|hwb|lab|lch|oklab|oklch|color)\(`;

const COLOR_UTILITIES =
  "bg|text|border(-[trblxyse])?|outline|ring|ring-offset|shadow|inset-shadow|fill|stroke|accent|caret|decoration|divide|placeholder|from|via|to";
const PALETTE =
  "black|white|slate|gray|zinc|neutral|stone|mauve|olive|mist|taupe|red|orange|amber|yellow|lime|green|emerald|teal|cyan|sky|blue|indigo|violet|purple|fuchsia|pink|rose";
const PALETTE_CLASS = String.raw`(^|[\s:!])(${COLOR_UTILITIES})-(${PALETTE})(-\d+)?(\/\S+)?!?(\s|$)`;

// text-[13px], text-sm, font-bold, leading-6, tracking-wide: chữ phải dùng type-*.
const TYPE_CLASS = String.raw`(^|[\s:!])(text-(\[|\(|xs|sm|base|lg|\d?xl)|font-|leading-|tracking-)`;

const STYLE_PROPERTY =
  "/^(color|background|backgroundColor|border|border\\w*Color|outline|outlineColor|boxShadow|fill|stroke|font|fontSize|fontFamily|fontWeight|lineHeight|letterSpacing)$/";

const inText = (pattern, message) =>
  [`Literal[value=/${pattern}/]`, `TemplateElement[value.raw=/${pattern}/]`].map((selector) => ({
    selector,
    message,
  }));

export const designTokenRules = [
  ...inText(COLOR_CODE, "Không ghi mã màu trực tiếp, dùng tên màu trong src/app/tokens.css."),
  ...inText(PALETTE_CLASS, "Không dùng bảng màu của Tailwind, dùng tên màu trong src/app/tokens.css."),
  ...inText(TYPE_CLASS, "Không tự đặt cỡ, độ đậm chữ, dùng kiểu chữ type-* trong src/app/tokens.css."),
  {
    selector: `JSXAttribute[name.name="style"] Property[key.name=${STYLE_PROPERTY}]`,
    message: "Không đặt màu, chữ bằng style, dùng class theo src/app/tokens.css.",
  },
  {
    selector: `JSXAttribute[name.name=/^(color|fill|stroke)$/] > Literal[value!=/^(none|currentColor)$/]`,
    message: "Không ghi màu trực tiếp, dùng class theo src/app/tokens.css.",
  },
];
