import type { NextConfig } from "next";

// Next.js ghi giá trị này vào bản build, đổi thì phải build lại.
const backendUrl = process.env.BACKEND_URL || "http://localhost:8080";

/**
 * Kiosk chỉ được nói chuyện với chính web này. Thư viện phát hiện khuôn mặt (MediaPipe) có gửi số liệu sử dụng về Google:
 * `connect-src` chặn việc đó, `img-src` chặn đường gửi dữ liệu qua địa chỉ ảnh.
 *
 * Quy tắc gắn với tài liệu được tải, nên mọi lối vào `/kiosk` từ khu vực khác phải tải lại cả trang (`<a>`), không dùng
 * `Link`.
 */
const kioskPolicy = [
  "default-src 'self'",
  // Next.js chèn script vào trang; wasm cần được phép biên dịch. `next dev` còn cần eval.
  `script-src 'self' 'unsafe-inline' 'wasm-unsafe-eval'${process.env.NODE_ENV === "development" ? " 'unsafe-eval'" : ""}`,
  "style-src 'self' 'unsafe-inline'",
  "img-src 'self' blob: data:",
  "media-src 'self' blob:",
  "worker-src 'self' blob:",
  "connect-src 'self'",
  "object-src 'none'",
  "base-uri 'self'",
  "form-action 'self'",
  "frame-ancestors 'none'",
].join("; ");

const nextConfig: NextConfig = {
  output: "standalone",
  // Quy tắc cho trợ lý AI nằm ở CLAUDE.md gốc, không để Next.js tự sinh AGENTS.md.
  agentRules: false,
  experimental: {
    agentUpgrade: false,
    // Mặc định 10 MB: yêu cầu dài hơn bị cắt mà không báo lỗi. Video bài tập tối đa 100 MB cộng phần đầu multipart.
    proxyClientMaxBodySize: "105mb",
  },
  // Trình duyệt chỉ gọi một tên miền nên backend không phải mở CORS, cookie phiên không đi qua tên miền khác.
  rewrites: async () => [
    { source: "/api/:path*", destination: `${backendUrl}/api/:path*` },
    { source: "/ws", destination: `${backendUrl}/ws` },
  ],
  headers: async () => [
    { source: "/kiosk/:path*", headers: [{ key: "Content-Security-Policy", value: kioskPolicy }] },
  ],
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
