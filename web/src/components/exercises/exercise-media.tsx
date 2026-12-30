"use client";

import { ExternalLink } from "lucide-react";
import Image from "next/image";
import { useState } from "react";
import { Button } from "@/components/ui/button";

/** Ảnh nằm ở backend và đã giới hạn 5 MB nên không qua bộ nén ảnh của Next.js. */
export function ExerciseImage({ url, name }: { url: string; name: string }) {
  return (
    <Image
      unoptimized
      src={url}
      alt={`Ảnh minh họa ${name}`}
      width={640}
      height={360}
      className="h-auto max-h-80 w-full rounded-md bg-bg-surface-muted object-contain"
    />
  );
}

export function UploadedVideo({ url, name }: { url: string; name: string }) {
  const [failedUrl, setFailedUrl] = useState<string | null>(null);
  return (
    <div className="flex flex-col gap-2">
      <video
        key={url}
        controls
        preload="metadata"
        src={url}
        aria-label={`Video ${name}`}
        onError={() => setFailedUrl(url)}
        className="max-h-80 w-full rounded-md bg-bg-surface-muted"
      />
      {failedUrl === url && (
        <p role="alert" className="text-status-expired-fg">
          Trình duyệt này không phát được video. Hãy dùng tệp MP4 mã hóa H.264 để hội viên xem được trên điện thoại.
        </p>
      )}
    </div>
  );
}

export function YoutubeButton({ url }: { url: string }) {
  return (
    <Button asChild variant="secondary" className="self-start">
      <a href={url} target="_blank" rel="noreferrer">
        <ExternalLink aria-hidden className="size-5" />
        Xem video trên YouTube
        <span className="sr-only"> (mở thẻ mới)</span>
      </a>
    </Button>
  );
}
