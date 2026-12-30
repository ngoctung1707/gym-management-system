import type { FaceDetector, ImageSource } from "@mediapipe/tasks-vision";
import type { Eyes } from "./loop";
import { type Box, closeUp, cropAround, outputSize, readSight, refine } from "./sight";

const ASSETS = "/kiosk";
/** Cạnh ảnh đưa vào lần nhìn gần. Mô hình tự thu về 128. */
const CLOSE_UP_SIZE = 256;

export async function openCamera(cameraId: string | null): Promise<MediaStream> {
  return navigator.mediaDevices.getUserMedia({
    audio: false,
    video: {
      ...(cameraId ? { deviceId: { exact: cameraId } } : { facingMode: "user" }),
      width: { ideal: 1280 },
      height: { ideal: 720 },
    },
  });
}

export function closeCamera(stream: MediaStream) {
  stream.getTracks().forEach((track) => track.stop());
}

/** Phát hiện mặt chạy trong trình duyệt. Thư viện, wasm và mô hình đều tải từ chính web này. */
export async function loadDetector(): Promise<FaceDetector> {
  const { FaceDetector, FilesetResolver } = await import("@mediapipe/tasks-vision");
  return FaceDetector.createFromOptions(await FilesetResolver.forVisionTasks(`${ASSETS}/wasm`), {
    baseOptions: { modelAssetPath: `${ASSETS}/blaze_face_short_range.tflite`, delegate: "CPU" },
    runningMode: "IMAGE",
    minDetectionConfidence: 0.5,
  });
}

/** Ảnh chỉ nằm trong bộ nhớ của trang tới lúc gửi xong. */
export function createEyes(video: HTMLVideoElement, detector: FaceDetector): Eyes {
  const canvas = document.createElement("canvas");
  const near = document.createElement("canvas");
  near.width = CLOSE_UP_SIZE;
  near.height = CLOSE_UP_SIZE;
  const nearContext = near.getContext("2d", { willReadFrequently: true });
  const detect = (image: ImageSource): Box[] =>
    detector.detect(image).detections.flatMap(({ boundingBox: box }) =>
      box ? [{ x: box.originX, y: box.originY, width: box.width, height: box.height }] : [],
    );
  const lookCloser = (rough: Box) => {
    const area = closeUp(rough);
    nearContext?.clearRect(0, 0, CLOSE_UP_SIZE, CLOSE_UP_SIZE);
    nearContext?.drawImage(video, area.x, area.y, area.width, area.height, 0, 0, CLOSE_UP_SIZE, CLOSE_UP_SIZE);
    return refine(rough, area, CLOSE_UP_SIZE, detect(near)) ?? [];
  };
  const frame = () => ({ width: video.videoWidth, height: video.videoHeight });
  return {
    look() {
      if (video.readyState < HTMLMediaElement.HAVE_CURRENT_DATA) {
        return { kind: "empty" };
      }
      return readSight(detect(video).flatMap(lookCloser), frame());
    },
    async capture(face) {
      const crop = cropAround(face, frame());
      const size = outputSize(crop);
      canvas.width = size.width;
      canvas.height = size.height;
      const context = canvas.getContext("2d");
      if (!context) {
        throw new Error("Trình duyệt không cho vẽ khung hình");
      }
      context.drawImage(video, crop.x, crop.y, crop.width, crop.height, 0, 0, size.width, size.height);
      const image = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, "image/jpeg", 0.92));
      context.clearRect(0, 0, size.width, size.height);
      if (!image) {
        throw new Error("Không tạo được ảnh JPEG");
      }
      return image;
    },
  };
}
