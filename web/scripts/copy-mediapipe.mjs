// Chép phần wasm của MediaPipe vào public/ để Kiosk tải từ chính web, không tải từ máy chủ ngoài.
import { cp, rm } from "node:fs/promises";
import { fileURLToPath } from "node:url";

const at = (path) => fileURLToPath(new URL(path, import.meta.url));
const target = at("../public/kiosk/wasm");

await rm(target, { recursive: true, force: true });
await cp(at("../node_modules/@mediapipe/tasks-vision/wasm"), target, {
  recursive: true,
  // Bản "module" chỉ dùng khi chạy trong Web Worker dạng module.
  filter: (source) => !source.includes("vision_wasm_module_"),
});
