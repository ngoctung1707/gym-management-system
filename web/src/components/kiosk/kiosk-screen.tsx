"use client";

import { CameraOff, Check, Clock, type LucideIcon, ScanFace, TriangleAlert, WifiOff } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { type ReactNode, type RefObject, useEffect, useEffectEvent, useRef, useState } from "react";
import { cn } from "@/lib/cn";
import { formatTime } from "@/lib/format";
import { errorMessages } from "@/lib/api/generated/error-messages";
import { closeCamera, createEyes, loadDetector, openCamera } from "@/lib/kiosk/camera";
import { createKioskApi } from "@/lib/kiosk/client";
import { type CheckIn, KioskLoop, type KioskStatus, type View } from "@/lib/kiosk/loop";
import { addTiming, loadSettings } from "@/lib/kiosk/settings";

const CAMERA_RETRY_MS = 5_000;

/** KS-01 đến KS-09, trừ phần mã QR (đợt 3). */
export function KioskScreen() {
  const video = useRef<HTMLVideoElement>(null);
  const loop = useRef<KioskLoop | null>(null);
  const [view, setView] = useState<View>({ screen: "starting" });
  const [status, setStatus] = useState<KioskStatus | null>(null);
  const [cameraFailed, setCameraFailed] = useState(false);
  const [run, setRun] = useState(0);
  const router = useRouter();
  const toSetup = useEffectEvent((reason: string) => router.replace(`/kiosk/setup?${reason}`));

  useEffect(() => {
    const settings = loadSettings();
    if (!settings) {
      toSetup("chua-cai-dat");
      return;
    }
    let stopped = false;
    let release = () => {};
    const shutDown = () => {
      const current = release;
      release = () => {};
      current();
    };
    let retry: ReturnType<typeof setTimeout> | undefined;
    const fail = (error: unknown) => {
      if (!stopped) {
        console.error("Không chuẩn bị được camera", error);
        shutDown();
        setCameraFailed(true);
        retry = setTimeout(() => setRun((current) => current + 1), CAMERA_RETRY_MS);
      }
    };

    async function begin(key: string, cameraId: string | null) {
      const stream = await openCamera(cameraId);
      release = () => closeCamera(stream);
      const element = video.current;
      if (stopped || !element) {
        shutDown();
        return;
      }
      stream.getVideoTracks()[0]?.addEventListener("ended", () => fail(new Error("Webcam bị rút")));
      element.srcObject = stream;
      await element.play();
      const detector = await loadDetector();
      release = () => {
        loop.current?.stop();
        detector.close();
        closeCamera(stream);
      };
      if (stopped) {
        shutDown();
        return;
      }
      setCameraFailed(false);
      const api = createKioskApi(key);
      let sentAt: number | null = null;
      loop.current = new KioskLoop(
        {
          status: api.status,
          checkIn: (image) => {
            sentAt = performance.now();
            return api.checkIn(image);
          },
        },
        createEyes(element, detector),
        {
          onView: (next) => {
            setView(next);
            if (sentAt !== null && next.screen !== "scanning") {
              const started = sentAt;
              sentAt = null;
              // Hai khung hình: lần đầu React vừa ghi màn mới, lần sau thì màn đó đã được vẽ.
              requestAnimationFrame(() => requestAnimationFrame(() => addTiming(performance.now() - started)));
            }
          },
          onStatus: setStatus,
          onKeyRejected: () => toSetup("khoa-sai"),
        },
      );
      loop.current.start();
    }

    begin(settings.key, settings.cameraId).catch(fail);
    return () => {
      stopped = true;
      clearTimeout(retry);
      shutDown();
    };
  }, [run]);

  const showCamera = !cameraFailed && (view.screen === "waiting" || view.screen === "scanning");
  return (
    <main className="flex min-h-dvh flex-col items-center justify-center gap-8 bg-kiosk-bg p-6 text-center text-kiosk-text-primary">
      <CameraView video={video} view={view} status={status} visible={showCamera} />
      {!showCamera && (
        <div role="status" className="flex w-full max-w-180 flex-col items-center gap-6">
          {cameraFailed ? (
            <Result icon={CameraOff} tone="bg-kiosk-error" title="Chưa mở được camera">
              <p className="type-kiosk-body text-kiosk-text-secondary">
                Vui lòng check-in tại quầy lễ tân. Đang tự thử lại…
              </p>
              <Link href="/kiosk/setup" className="type-body-l text-kiosk-text-secondary underline">
                Cài đặt máy Kiosk
              </Link>
            </Result>
          ) : (
            <Outcome view={view} onDone={() => loop.current?.dismiss()} />
          )}
        </div>
      )}
    </main>
  );
}

const hints = {
  leave: "Bạn lùi ra giúp để tới lượt người tiếp theo",
  crowd: "Mời từng người một",
  retry: "Chưa nhận ra. Hãy nhìn thẳng vào camera, bỏ khẩu trang và kính râm",
};

/** Thẻ `video` luôn có mặt trên trang: gỡ ra thì webcam phải mở lại. */
function CameraView({
  video,
  view,
  status,
  visible,
}: {
  video: RefObject<HTMLVideoElement | null>;
  view: View;
  status: KioskStatus | null;
  visible: boolean;
}) {
  const scanning = view.screen === "scanning";
  const hint = view.screen === "waiting" ? view.hint : null;
  return (
    <div
      aria-hidden={!visible}
      className={cn("flex w-full max-w-240 flex-col items-center gap-6", !visible && "pointer-events-none fixed opacity-0")}
    >
      <h1 className="type-kiosk-title">
        {scanning ? "Giữ yên một chút…" : `Chào mừng đến ${status?.gymName ?? "phòng tập"}`}
      </h1>
      <p role="status" className="type-kiosk-body text-kiosk-text-secondary">
        {scanning ? "Đang nhận diện" : hint ? hints[hint] : "Đứng trước camera để check-in"}
      </p>
      {/* Lật ngang như soi gương. Ảnh gửi đi không lật. */}
      <video
        ref={video}
        muted
        playsInline
        aria-label="Hình từ camera"
        className={cn(
          "max-h-[55dvh] w-full -scale-x-100 rounded-xl border-4 bg-kiosk-surface object-cover",
          scanning ? "border-kiosk-success" : "border-kiosk-border",
        )}
      />
      <p className="type-body-l text-kiosk-text-secondary">
        {status &&
          (status.isOpenToday
            ? `Mở cửa ${status.openTime}–${status.closeTime}. `
            : "Hôm nay phòng tập nghỉ theo lịch. ")}
        Cần hỗ trợ? Gặp lễ tân tại quầy.
      </p>
    </div>
  );
}

function Outcome({ view, onDone }: { view: View; onDone: () => void }) {
  switch (view.screen) {
    case "welcome":
      return <Welcome checkIn={view.checkIn} />;
    case "refused":
      return (
        <Result
          icon={view.code === "MEMBERSHIP_PAUSED" ? Clock : TriangleAlert}
          tone="bg-kiosk-warning"
          title={messageOf(view.code)}
        >
          <p className="type-kiosk-body text-kiosk-text-secondary">Lễ tân sẽ hỗ trợ bạn ngay tại quầy.</p>
          <DoneButton onClick={onDone} />
        </Result>
      );
    case "unrecognized":
      return (
        <Result icon={ScanFace} tone="bg-kiosk-error" title="Chưa nhận diện được">
          <p className="type-kiosk-body text-kiosk-text-secondary">
            Hãy gặp lễ tân để được hỗ trợ. Muốn thử lại thì lùi ra, bỏ khẩu trang và kính râm rồi đứng vào.
          </p>
          <DoneButton onClick={onDone} />
        </Result>
      );
    case "offline":
      return (
        <Result icon={WifiOff} tone="bg-kiosk-warning" title="Kiosk tạm thời gián đoạn">
          <p className="type-kiosk-body text-kiosk-text-secondary">
            Vui lòng check-in tại quầy lễ tân. Xin lỗi vì sự bất tiện.
          </p>
          <p className="type-body-l text-kiosk-text-secondary">Đang tự kết nối lại…</p>
        </Result>
      );
    default:
      return <p className="type-kiosk-body text-kiosk-text-secondary">Đang chuẩn bị camera…</p>;
  }
}

function Welcome({ checkIn }: { checkIn: CheckIn }) {
  const at = formatTime(new Date(checkIn.checkedInAt));
  return (
    <>
      {checkIn.alreadyCheckedIn ? (
        <Result icon={Check} tone="bg-kiosk-success" title={`Bạn đã check-in lúc ${at}`}>
          <p className="type-kiosk-body text-kiosk-text-secondary">Chúc buổi tập vui!</p>
        </Result>
      ) : (
        <Result icon={Check} tone="bg-kiosk-success" title={`Chào mừng, ${shortName(checkIn.memberName)}!`}>
          <p className="type-kiosk-body text-kiosk-text-secondary">Check-in lúc {at}</p>
          <dl className="flex w-full flex-col gap-3 rounded-xl bg-kiosk-surface p-6">
            <Line term={checkIn.packageName} detail={daysLeftText(checkIn.daysLeft)} />
            {checkIn.todaySession && (
              <Line
                term={`Hôm nay: ${checkIn.todaySession.name}`}
                detail={`~${checkIn.todaySession.estimatedMinutes} phút`}
              />
            )}
          </dl>
        </Result>
      )}
      <p className="type-body-l text-kiosk-text-secondary">Tự quay lại màn hình chờ sau 3 giây</p>
    </>
  );
}

function Line({ term, detail }: { term: string; detail: string }) {
  return (
    <div className="flex flex-wrap justify-between gap-x-6 gap-y-1 type-kiosk-body">
      <dt className="min-w-0 break-words">{term}</dt>
      <dd>{detail}</dd>
    </div>
  );
}

function Result({
  icon: Icon,
  tone,
  title,
  children,
}: {
  icon: LucideIcon;
  tone: string;
  title: string;
  children: ReactNode;
}) {
  return (
    <>
      <span className={cn("flex size-30 items-center justify-center rounded-full text-kiosk-bg", tone)}>
        <Icon aria-hidden className="size-15" />
      </span>
      <h1 className="type-kiosk-title break-words">{title}</h1>
      {children}
    </>
  );
}

function DoneButton({ onClick }: { onClick: () => void }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className="min-h-18 w-full max-w-100 cursor-pointer rounded-lg border-2 border-kiosk-border bg-kiosk-surface-raised px-8 type-kiosk-button"
    >
      Xong
    </button>
  );
}

/** Hai từ cuối, như "Thu Hà": người phía sau không cần biết đủ họ tên. */
function shortName(fullName: string) {
  return fullName.trim().split(/\s+/).slice(-2).join(" ");
}

function daysLeftText(days: number) {
  return days > 0 ? `Còn ${days} ngày` : "Hôm nay là ngày cuối";
}

function messageOf(code: string) {
  return (errorMessages as Record<string, string>)[code] ?? "Chưa check-in được";
}
