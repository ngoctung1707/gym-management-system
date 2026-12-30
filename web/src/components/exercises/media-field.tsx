"use client";

import { TriangleAlert, Upload } from "lucide-react";
import { type ReactNode, useEffect, useId, useRef, useState } from "react";
import { Button, buttonVariants } from "@/components/ui/button";
import { describeError } from "@/lib/api";
import { cn } from "@/lib/cn";
import { checkMedia, media, type MediaKind, type StoredFile, uploadMedia } from "@/lib/exercises";

/** Chọn tệp là gửi ngay, để người đăng xem lại được trước khi lưu bài. */
export function MediaField({
  kind,
  name,
  label,
  helper,
  error,
  value,
  onChange,
  onUploading,
  preview,
}: {
  kind: MediaKind;
  name: string;
  label: string;
  helper: string;
  error?: string;
  value: StoredFile | null;
  onChange: (file: StoredFile | null) => void;
  onUploading: (uploading: boolean) => void;
  preview: (file: StoredFile) => ReactNode;
}) {
  const noteId = useId();
  const [failure, setFailure] = useState<string | null>(null);
  const [uploading, setUploading] = useState<string | null>(null);
  const running = useRef<AbortController | null>(null);

  function cancel() {
    running.current?.abort();
    running.current = null;
  }
  useEffect(
    () => () => {
      cancel();
      onUploading(false);
    },
    [onUploading],
  );

  async function upload(file: File) {
    cancel();
    const wrong = checkMedia(kind, file);
    setFailure(wrong);
    if (wrong) {
      setUploading(null);
      onUploading(false);
      return;
    }
    const attempt = new AbortController();
    running.current = attempt;
    setUploading(file.name);
    onUploading(true);
    try {
      const stored = await uploadMedia(file, attempt.signal);
      if (running.current === attempt) {
        onChange(stored);
      }
    } catch (cause) {
      if (running.current === attempt) {
        setFailure(describeError(cause));
      }
    } finally {
      if (running.current === attempt) {
        running.current = null;
        setUploading(null);
        onUploading(false);
      }
    }
  }

  const problem = failure ?? error;
  return (
    <div className="flex flex-col gap-3">
      <div className="flex flex-col gap-1.5">
        <p className="type-body-m-strong">{label}</p>
        {/* Ô chọn tệp của trình duyệt hiện chữ theo ngôn ngữ của máy, nên ẩn đi và dùng nhãn làm nút. */}
        <label
          className={cn(
            buttonVariants({ variant: "secondary" }),
            "self-start has-focus-visible:shadow-focus-ring",
            problem && "border-border-error",
          )}
        >
          <Upload aria-hidden className="size-5" />
          {value ? "Đổi" : "Chọn"} {label.toLowerCase()}
          <input
            type="file"
            name={name}
            className="sr-only"
            accept={media[kind].types.join(",")}
            aria-invalid={problem ? true : undefined}
            aria-describedby={noteId}
            onChange={(event) => {
              const file = event.target.files?.[0];
              // Để chọn lại đúng tệp vừa rồi vẫn được tính là một lần chọn.
              event.target.value = "";
              if (file) {
                void upload(file);
              }
            }}
          />
        </label>
        <p
          id={noteId}
          className={cn(
            "flex items-start gap-1.5 type-caption",
            problem ? "text-status-expired-fg" : "text-text-tertiary",
          )}
        >
          {problem && <TriangleAlert aria-hidden className="size-3.5 shrink-0 translate-y-px" />}
          {problem ?? helper}
        </p>
      </div>
      <p role="status" className="break-words text-text-secondary empty:hidden">
        {uploading && `Đang tải lên ${uploading}…`}
      </p>
      {value && (
        <>
          {preview(value)}
          <Button variant="ghost" className="self-start" onClick={() => onChange(null)}>
            Bỏ {label.toLowerCase()}
          </Button>
        </>
      )}
    </div>
  );
}
