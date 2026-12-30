"use client";

import { useRouter, useSearchParams } from "next/navigation";
import { useEffect, useId, useRef, useState, useSyncExternalStore } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { FormError } from "@/components/ui/form-error";
import { TextField } from "@/components/ui/text-field";
import { ApiError, describeError } from "@/lib/api";
import { closeCamera, openCamera } from "@/lib/kiosk/camera";
import { createKioskApi } from "@/lib/kiosk/client";
import { clearTimings, loadSettings, loadTimings, saveSettings } from "@/lib/kiosk/settings";
import { useFormSubmit } from "@/lib/use-form-submit";

const FIELDS = ["key"] as const;
const noSubscription = () => () => {};

/** Cài một máy thành Kiosk. Không cần đăng nhập: chỉ người có khóa mới dùng được. */
export function KioskSetup() {
  // `localStorage` chỉ có ở trình duyệt; bản dựng ở server chưa hiện gì.
  const ready = useSyncExternalStore(noSubscription, () => true, () => false);
  return (
    <main className="mx-auto flex w-full max-w-160 flex-1 flex-col gap-6 p-4 lg:p-8">
      <h1 className="type-web-h1">Cài đặt máy Kiosk</h1>
      {ready && <Setup />}
    </main>
  );
}

function Setup() {
  const [saved] = useState(loadSettings);
  const [key, setKey] = useState("");
  const [cameraId, setCameraId] = useState(saved?.cameraId ?? null);
  const { errors, submitting, run } = useFormSubmit(FIELDS);
  const router = useRouter();
  const rejected = useSearchParams().has("khoa-sai");

  return (
    <>
      {rejected && (
        <FormError message="Khóa của máy này không còn dùng được. Hãy nhờ Admin tạo thiết bị mới hoặc bật lại thiết bị." />
      )}
      <form
        noValidate
        className="flex flex-col gap-6"
        onSubmit={(event) =>
          run(event, async () => {
            const chosen = key.trim() || saved?.key;
            if (!chosen) {
              return { key: "Hãy dán khóa thiết bị" };
            }
            try {
              await createKioskApi(chosen).status();
            } catch (error) {
              if (error instanceof ApiError && error.code === "KIOSK_KEY_INVALID") {
                return { key: describeError(error) };
              }
              throw error;
            }
            saveSettings({ key: chosen, cameraId });
            router.push("/kiosk");
          })
        }
      >
        {errors.message && <FormError message={errors.message} />}
        <TextField
          label="Khóa thiết bị"
          name="key"
          type="password"
          autoComplete="off"
          helper={
            saved ? "Máy này đã có khóa. Để trống nếu không đổi." : "Admin lấy khóa ở Check-in trực tiếp, Thiết bị Kiosk."
          }
          value={key}
          onChange={(event) => setKey(event.target.value)}
          error={errors.fields.key}
        />
        <CameraPicker cameraId={cameraId} onChange={setCameraId} />
        <Button type="submit" loading={submitting}>
          Lưu và mở Kiosk
        </Button>
      </form>
      <Timings />
    </>
  );
}

function CameraPicker({ cameraId, onChange }: { cameraId: string | null; onChange: (id: string | null) => void }) {
  const video = useRef<HTMLVideoElement>(null);
  const [cameras, setCameras] = useState<MediaDeviceInfo[]>([]);
  const [failed, setFailed] = useState(false);
  const selectId = useId();

  useEffect(() => {
    let stream: MediaStream | null = null;
    let closed = false;
    async function preview() {
      try {
        stream = await openCamera(cameraId);
        if (closed) {
          closeCamera(stream);
          return;
        }
        setFailed(false);
        // Tên webcam chỉ đọc được sau khi người dùng cho phép.
        const devices = await navigator.mediaDevices.enumerateDevices();
        if (closed) {
          return;
        }
        setCameras(devices.filter(({ kind }) => kind === "videoinput"));
        if (video.current) {
          video.current.srcObject = stream;
          await video.current.play();
        }
      } catch {
        if (!closed) {
          setFailed(true);
        }
      }
    }
    void preview();
    return () => {
      closed = true;
      if (stream) {
        closeCamera(stream);
      }
    };
  }, [cameraId]);

  return (
    <div className="flex flex-col gap-1.5">
      <label htmlFor={selectId} className="type-body-m-strong">
        Webcam
      </label>
      <select
        id={selectId}
        value={cameraId ?? ""}
        onChange={(event) => onChange(event.target.value || null)}
        className="h-12 w-full rounded-md border border-border-input bg-bg-surface px-4 type-body-l focus:border-border-focus focus:shadow-focus-ring"
      >
        <option value="">Để trình duyệt tự chọn</option>
        {cameras.map(({ deviceId, label }, index) => (
          <option key={deviceId} value={deviceId}>
            {label || `Webcam ${index + 1}`}
          </option>
        ))}
        {cameraId && !cameras.some(({ deviceId }) => deviceId === cameraId) && (
          <option value={cameraId}>Webcam đã lưu</option>
        )}
      </select>
      {failed ? (
        <FormError message="Chưa mở được webcam. Hãy cho phép trình duyệt dùng camera, cắm lại webcam hoặc chọn webcam khác. Trang phải mở ở localhost hoặc địa chỉ https." />
      ) : (
        <video
          ref={video}
          muted
          playsInline
          aria-label="Hình thử từ webcam"
          className="aspect-video w-full -scale-x-100 rounded-lg bg-bg-surface-muted object-cover"
        />
      )}
    </div>
  );
}

/** Số đo cho tiêu chí thời gian của UC-CHK-01. */
function Timings() {
  const [timings, setTimings] = useState(loadTimings);
  const seconds = (value: number) => (value / 1000).toLocaleString("vi-VN", { maximumFractionDigits: 2 });
  return (
    <Card aria-label="Thời gian phản hồi">
      <h2 className="type-web-h3">Thời gian phản hồi</h2>
      {timings.length === 0 ? (
        <p className="text-text-secondary">Chưa có lượt nào. Số đo được ghi khi Kiosk nhận diện.</p>
      ) : (
        <>
          <p>
            {timings.length} lượt gần nhất, từ lúc gửi ảnh tới lúc hiện kết quả: trung bình{" "}
            {seconds(timings.reduce((sum, value) => sum + value, 0) / timings.length)} giây, lâu nhất{" "}
            {seconds(Math.max(...timings))} giây.
          </p>
          <p className="break-words text-text-secondary">{timings.map((value) => `${seconds(value)}s`).join(" · ")}</p>
          <Button
            variant="secondary"
            className="self-start"
            onClick={() => {
              clearTimings();
              setTimings([]);
            }}
          >
            Xóa số đo
          </Button>
        </>
      )}
    </Card>
  );
}
