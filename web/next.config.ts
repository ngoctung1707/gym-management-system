import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone",
  // Quy tắc cho trợ lý AI nằm ở CLAUDE.md gốc, không để Next.js tự sinh AGENTS.md.
  agentRules: false,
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
