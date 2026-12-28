"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { CalendarOff } from "lucide-react";
import { useEffect, useState } from "react";
import { DemoJobsCard } from "@/components/demo-jobs-card";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { StatusBadge } from "@/components/ui/status-badge";
import { TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi, type Schemas } from "@/lib/api";
import { demoClockQuery, refreshAfterDemoChange, toVietnamDateTime } from "@/lib/demo-clock";
import { formatDate, formatTime } from "@/lib/format";
import { useFormSubmit } from "@/lib/use-form-submit";

export function DemoClockScreen() {
  const clock = useQuery(demoClockQuery);
  return (
    <Page title="Bảng điều khiển demo">
      {clock.data ? (
        <div className="grid items-start gap-6 lg:grid-cols-2">
          <CurrentTime clock={clock.data} receivedAt={clock.dataUpdatedAt} />
          <SetTime />
          <div className="lg:col-span-2">
            <DemoJobsCard now={clock.data.now} />
          </div>
        </div>
      ) : clock.data === null ? (
        <EmptyState
          icon={CalendarOff}
          title="Chế độ demo đang tắt"
          description="Hệ thống đang chạy bằng giờ thật và không cho đổi giờ."
        />
      ) : clock.isError ? (
        <ErrorState
          error={clock.error}
          onRetry={() => void clock.refetch()}
          retrying={clock.isFetching}
          showTraceId
        />
      ) : (
        <BlockSkeleton label="Đang tải đồng hồ" />
      )}
    </Page>
  );
}

function useSetClock() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (now: string | null) => getApi().request("put", "/demo/clock", { body: { now } }),
    onSuccess: (clock) => {
      queryClient.setQueryData(demoClockQuery.queryKey, clock);
      refreshAfterDemoChange(queryClient);
    },
  });
}

function CurrentTime({ clock, receivedAt }: { clock: Schemas["DemoClock"]; receivedAt: number }) {
  const [localNow, setLocalNow] = useState(receivedAt);
  useEffect(() => {
    const timer = setInterval(() => setLocalNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);
  const showToast = useToast();
  const setClock = useSetClock();
  // Giờ giả lập vẫn chạy tiếp từ mốc đã đặt.
  const now = new Date(Date.parse(clock.now) + Math.max(0, localNow - receivedAt));

  return (
    <Card aria-labelledby="gio-hien-tai" className="gap-4 lg:p-6">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h2 id="gio-hien-tai" className="type-web-h3">
          Giờ hệ thống đang dùng
        </h2>
        {clock.overridden ? (
          <StatusBadge status="pending">Giờ giả lập</StatusBadge>
        ) : (
          <StatusBadge status="active">Giờ thật</StatusBadge>
        )}
      </div>
      <p className="flex flex-wrap items-baseline gap-x-4">
        <time dateTime={now.toISOString()} className="type-metric-l">
          {formatTime(now)}
        </time>
        <span className="type-metric-m">{formatDate(now)}</span>
      </p>
      <p className="text-text-secondary">
        {clock.overridden
          ? "Hệ thống đang chạy theo giờ giả lập, tính từ mốc bạn đã đặt. Khởi động lại backend thì về giờ thật."
          : "Hệ thống đang chạy theo giờ thật (giờ Việt Nam)."}
      </p>
      {clock.overridden && (
        <Button
          variant="secondary"
          className="self-start"
          loading={setClock.isPending}
          onClick={() =>
            setClock.mutate(null, {
              onSuccess: () => showToast("success", "Đã về giờ thật."),
              onError: (error) => showToast("error", describeError(error)),
            })
          }
        >
          Về giờ thật
        </Button>
      )}
    </Card>
  );
}

const FIELDS = ["now"] as const;

function SetTime() {
  const [value, setValue] = useState("");
  const showToast = useToast();
  const setClock = useSetClock();
  const { errors, failure, submitting, run } = useFormSubmit(FIELDS);
  const chosen = toVietnamDateTime(value);
  const chosenText = chosen && `${formatDate(new Date(chosen))}, ${formatTime(new Date(chosen))}`;

  return (
    <Card aria-labelledby="dat-gio" className="gap-4 lg:p-6">
      <h2 id="dat-gio" className="type-web-h3">
        Đặt giờ giả lập
      </h2>
      <form
        noValidate
        className="flex flex-col gap-4"
        onSubmit={(event) =>
          run(event, async () => {
            if (!chosen) {
              return { now: "Hãy chọn ngày giờ, năm từ 2000 đến 2100" };
            }
            await setClock.mutateAsync(chosen);
            showToast("success", `Đã đặt giờ hệ thống: ${chosenText}.`);
          })
        }
      >
        {errors.message && (
          <FormError
            message={errors.message}
            traceId={failure instanceof ApiError ? failure.traceId : null}
          />
        )}
        <TextField
          label="Ngày giờ (giờ Việt Nam)"
          name="now"
          type="datetime-local"
          min="2000-01-01T00:00"
          max="2100-12-31T23:59"
          value={value}
          onChange={(event) => setValue(event.target.value)}
          helper={chosenText ? `Sẽ đặt: ${chosenText}` : "Mọi quy tắc theo ngày sẽ tính theo giờ này"}
          error={errors.fields.now}
        />
        <Button type="submit" className="self-start" loading={submitting}>
          Đặt giờ
        </Button>
      </form>
    </Card>
  );
}
