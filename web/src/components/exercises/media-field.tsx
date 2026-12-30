"use client";

import { type ReactNode, useEffect, useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { TextField } from "@/components/ui/text-field";
import { describeError } from "@/lib/api";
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

  return (
    <div className="flex flex-col gap-3">
      <TextField
        type="file"
        name={name}
        label={value ? `Đổi ${label.toLowerCase()}` : label}
        accept={media[kind].types.join(",")}
        helper={helper}
        error={failure ?? error}
        onChange={(event) => {
          const file = event.target.files?.[0];
          if (file) {
            void upload(file);
          }
        }}
      />
      <p role="status" className="text-text-secondary empty:hidden">
        {uploading && `Đang tải lên ${uploading}…`}
      </p>
      {value && (
        <>
          {preview(value)}
          <Button variant="secondary" className="self-start" onClick={() => onChange(null)}>
            Bỏ {label.toLowerCase()}
          </Button>
        </>
      )}
    </div>
  );
}
