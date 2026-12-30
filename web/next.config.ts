import type { NextConfig } from "next";

// Next.js ghi giá trị này vào bản build, đổi thì phải build lại.
const backendUrl = process.env.BACKEND_URL || "http://localhost:8080";

const nextConfig: NextConfig = {
  output: "standalone",
  // Quy tắc cho trợ lý AI nằm ở CLAUDE.md gốc, không để Next.js tự sinh AGENTS.md.
  agentRules: false,
  experimental: { agentUpgrade: false },
  // Trình duyệt chỉ gọi một tên miền nên backend không phải mở CORS, cookie phiên không đi qua tên miền khác.
  rewrites: async () => [
    { source: "/api/:path*", destination: `${backendUrl}/api/:path*` },
    { source: "/ws", destination: `${backendUrl}/ws` },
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
