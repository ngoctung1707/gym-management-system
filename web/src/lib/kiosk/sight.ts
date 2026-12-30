/** Khung chữ nhật tính bằng điểm ảnh của khung hình gốc. */
export interface Box {
  x: number;
  y: number;
  width: number;
  height: number;
}

export type Sight =
  | { kind: "empty" }
  /** Hai người đứng gần như nhau: không biết ai muốn check-in. */
  | { kind: "crowd" }
  | { kind: "face"; box: Box };

/** Mặt thấp hơn chừng này của khung hình là người ở xa, chưa tới lượt (webcam thường: xa hơn khoảng 1,2 m). */
const MIN_FACE_SHARE = 0.17;
/** Mặt lớn nhất phải cao gấp chừng này mặt thứ hai mới chắc là người đứng trước. */
const CLEAR_LEAD = 1.5;
/** Lề quanh mặt, tính theo chiều cao mặt: Face Service cần thấy cả đầu mới tìm được mặt. */
const MARGIN = 0.75;
/** Cạnh dài của ảnh gửi đi (04, `checkInByFace`). */
const LONG_SIDE = 640;

/**
 * Vùng vuông quanh một mặt để phát hiện lại lần nữa. Mô hình thu cả khung hình về 128 điểm ảnh nên báo khung của mặt nhỏ
 * to hơn thật nhiều (mặt cao 130 báo 210), so hai mặt với nhau sẽ sai. Nhìn lại trong vùng này thì chiều cao mới đúng tỉ lệ.
 */
export function closeUp(rough: Box): Box {
  const side = rough.height * 2;
  return {
    x: rough.x + rough.width / 2 - side / 2,
    y: rough.y + rough.height / 2 - side / 2,
    width: side,
    height: side,
  };
}

/**
 * Khung chính xác của mặt `rough`, từ các mặt thấy trong ảnh vuông cạnh `size` chụp `area`. `null` khi nhìn gần không
 * thấy mặt ở chỗ đó nữa.
 */
export function refine(rough: Box, area: Box, size: number, found: readonly Box[]): Box | null {
  const scale = area.width / size;
  const [nearest] = found
    .map((face) => ({
      x: area.x + face.x * scale,
      y: area.y + face.y * scale,
      width: face.width * scale,
      height: face.height * scale,
    }))
    .sort((a, b) => distance(a, rough) - distance(b, rough));
  // Xa hơn nữa là mặt của người bên cạnh lọt vào vùng này.
  return nearest && distance(nearest, rough) < rough.height / 2 ? nearest : null;
}

function distance(a: Box, b: Box) {
  return Math.hypot(a.x + a.width / 2 - b.x - b.width / 2, a.y + a.height / 2 - b.y - b.height / 2);
}

export function readSight(faces: readonly Box[], frame: { width: number; height: number }): Sight {
  const [first, second] = [...faces].sort((a, b) => b.height - a.height);
  if (!first || first.height < frame.height * MIN_FACE_SHARE) {
    return { kind: "empty" };
  }
  return second && first.height < second.height * CLEAR_LEAD ? { kind: "crowd" } : { kind: "face", box: first };
}

/** Phần khung hình quanh một mặt, không vượt ra ngoài. */
export function cropAround(face: Box, frame: { width: number; height: number }): Box {
  const margin = face.height * MARGIN;
  const x = Math.max(0, face.x - margin);
  const y = Math.max(0, face.y - margin);
  return {
    x,
    y,
    width: Math.min(frame.width, face.x + face.width + margin) - x,
    height: Math.min(frame.height, face.y + face.height + margin) - y,
  };
}

/** Cỡ ảnh gửi đi. Không phóng to: ảnh không rõ hơn mà chỉ nặng hơn. */
export function outputSize({ width, height }: Box) {
  const scale = Math.min(1, LONG_SIDE / Math.max(width, height));
  return { width: Math.round(width * scale), height: Math.round(height * scale) };
}

/** Hai lần nhìn liền nhau thấy cùng một mặt gần như đứng yên. */
export function isStill(before: Box, after: Box) {
  const resized = Math.abs(after.height - before.height);
  return distance(before, after) < after.height * 0.12 && resized < after.height * 0.12;
}
