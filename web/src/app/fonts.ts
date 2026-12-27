import localFont from "next/font/local";

// Phông nằm trong repo, giấy phép OFL ở cùng thư mục. Độ đậm khai báo ở đây phải đủ cho các kiểu chữ trong tokens.css.
export const beVietnamPro = localFont({
  src: [
    { path: "./fonts/BeVietnamPro-Regular.woff2", weight: "400" },
    { path: "./fonts/BeVietnamPro-Medium.woff2", weight: "500" },
    { path: "./fonts/BeVietnamPro-SemiBold.woff2", weight: "600" },
    { path: "./fonts/BeVietnamPro-Bold.woff2", weight: "700" },
  ],
  variable: "--font-be-vietnam-pro",
  display: "swap",
});

export const barlowCondensed = localFont({
  src: [
    { path: "./fonts/BarlowCondensed-SemiBold.woff2", weight: "600" },
    { path: "./fonts/BarlowCondensed-Bold.woff2", weight: "700" },
  ],
  variable: "--font-barlow-condensed",
  display: "swap",
  preload: false,
});
