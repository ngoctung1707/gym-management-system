import { expect, test } from "vitest";
import { closeUp, cropAround, isStill, outputSize, readSight, refine } from "./sight";

const frame = { width: 1280, height: 720 };
const face = (height: number, x = 500, y = 200) => ({ x, y, width: height, height });

test("mặt quá nhỏ so với khung hình là người ở xa, chưa tới lượt", () => {
  expect(readSight([], frame)).toEqual({ kind: "empty" });
  expect(readSight([face(122)], frame)).toEqual({ kind: "empty" });
  expect(readSight([face(123)], frame)).toEqual({ kind: "face", box: face(123) });
});

test("người đứng trước có mặt cao gấp 1,5 lần thì chọn người đó, gần bằng nhau thì không đoán", () => {
  expect(readSight([face(200, 100), face(300)], frame)).toEqual({ kind: "face", box: face(300) });
  expect(readSight([face(201, 100), face(300)], frame)).toEqual({ kind: "crowd" });
});

test("nhìn gần: đổi về tọa độ khung hình, bỏ mặt người bên cạnh lọt vào", () => {
  const rough = { x: 900, y: 200, width: 200, height: 200 };
  const area = closeUp(rough);
  expect(area).toEqual({ x: 800, y: 100, width: 400, height: 400 });
  const inside = { x: 100, y: 100, width: 50, height: 50 };
  const neighbour = { x: 0, y: 60, width: 140, height: 140 };
  expect(refine(rough, area, 200, [neighbour, inside])).toEqual({ x: 1000, y: 300, width: 100, height: 100 });
  expect(refine(rough, area, 200, [{ x: 0, y: 0, width: 60, height: 60 }])).toBeNull();
  expect(refine(rough, area, 200, [])).toBeNull();
});

test("cắt ảnh chừa lề quanh mặt và không vượt khung hình", () => {
  expect(cropAround(face(200), frame)).toEqual({ x: 350, y: 50, width: 500, height: 500 });
  expect(cropAround(face(200, 0, 600), frame)).toEqual({ x: 0, y: 450, width: 350, height: 270 });
});

test("ảnh gửi đi có cạnh dài tối đa 640, không phóng to ảnh nhỏ", () => {
  expect(outputSize({ x: 0, y: 0, width: 1280, height: 720 })).toEqual({ width: 640, height: 360 });
  expect(outputSize({ x: 0, y: 0, width: 300, height: 400 })).toEqual({ width: 300, height: 400 });
});

test("rung nhẹ vẫn là đứng yên, bước ngang hoặc tiến lại gần thì không", () => {
  expect(isStill(face(200), face(204, 505))).toBe(true);
  expect(isStill(face(200), face(200, 540))).toBe(false);
  expect(isStill(face(200), { x: 470, y: 170, width: 260, height: 260 })).toBe(false);
});
