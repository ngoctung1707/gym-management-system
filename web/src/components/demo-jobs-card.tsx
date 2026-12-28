"use client";

import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { FormError } from "@/components/ui/form-error";
import { type BadgeStatus, StatusBadge } from "@/components/ui/status-badge";
import { TextField } from "@/components/ui/text-field";
import { ApiError, type FormErrors, getApi, type Schemas, toFormErrors } from "@/lib/api";
import { cn } from "@/lib/cn";
import { refreshAfterDemoChange, vietnamDate } from "@/lib/demo-clock";
import { businessDateError, type DemoJob, demoJobs, jobStatusText } from "@/lib/demo-jobs";
import { formatDate, formatTime } from "@/lib/format";

const FIELDS = ["businessDate"] as const;
const NO_ERRORS: FormErrors<(typeof FIELDS)[number]> = { fields: {}, message: null };

/** Chạy tay một tác vụ định kỳ. `now` là giờ hệ thống, dùng để điền sẵn ngày hôm nay. */
export function DemoJobsCard({ now }: { now: string }) {
  const queryClient = useQueryClient();
  // Chưa sửa ô ngày thì ngày đi theo đồng hồ.
  const [chosenDate, setChosenDate] = useState<string | null>(null);
  const date = chosenDate ?? vietnamDate(new Date(now));
  const [errors, setErrors] = useState(NO_ERRORS);
  const dateField = useRef<HTMLDivElement>(null);

  const run = useMutation({
    mutationFn: ({ job, businessDate }: { job: DemoJob; businessDate: string }) =>
      getApi().request("post", "/demo/jobs/{jobName}/run", {
        path: { jobName: job.name },
        body: { businessDate },
      }),
    onSuccess: () => refreshAfterDemoChange(queryClient),
    onError: (error) => showErrors(toFormErrors(error, FIELDS)),
  });

  function showErrors(next: typeof NO_ERRORS) {
    setErrors(next);
    if (next.fields.businessDate) {
      dateField.current?.querySelector("input")?.focus();
    }
  }

  function start(job: DemoJob) {
    if (run.isPending) {
      return;
    }
    run.reset();
    const invalid = businessDateError(job, date);
    if (invalid) {
      showErrors({ fields: { businessDate: invalid }, message: null });
      return;
    }
    setErrors(NO_ERRORS);
    run.mutate({ job, businessDate: date });
  }

  return (
    <Card aria-labelledby="chay-tac-vu" className="gap-4 lg:p-6">
      <h2 id="chay-tac-vu" className="type-web-h3">
        Chạy tác vụ định kỳ
      </h2>
      <p className="text-text-secondary">
        Ở chế độ demo, tác vụ theo ngày chỉ chạy khi bạn bấm. Chạy lại cùng một ngày không tạo dữ liệu trùng.
      </p>
      {errors.message && (
        <FormError
          message={errors.message}
          traceId={run.error instanceof ApiError ? run.error.traceId : null}
        />
      )}
      <div ref={dateField} className="max-w-sm">
        <TextField
          label="Ngày nghiệp vụ"
          name="businessDate"
          type="date"
          min="2000-01-01"
          max="2100-12-31"
          value={date}
          onChange={(event) => setChosenDate(event.target.value)}
          helper="Ngày mà tác vụ sẽ xử lý, không cần trùng với hôm nay"
          error={errors.fields.businessDate}
        />
      </div>
      <ul className="flex flex-col divide-y divide-border-default">
        {demoJobs.map((job) => (
          <JobRow
            key={job.name}
            job={job}
            running={run.isPending && run.variables.job.name === job.name}
            onRun={() => start(job)}
          />
        ))}
      </ul>
      <div role="status">{run.data && <JobResult result={run.data} />}</div>
    </Card>
  );
}

function JobRow({ job, running, onRun }: { job: DemoJob; running: boolean; onRun: () => void }) {
  return (
    <li className="flex items-center justify-between gap-4 py-3">
      <div className={cn("min-w-0", !job.available && "text-text-disabled")}>
        <p className="type-body-m-strong">{job.label}</p>
        <p className={cn("type-caption", job.available && "text-text-tertiary")}>{job.schedule}</p>
      </div>
      <Button
        variant="secondary"
        className="shrink-0"
        disabled={!job.available}
        loading={running}
        aria-label={job.available ? `Chạy: ${job.label}` : `Chưa có: ${job.label}`}
        onClick={onRun}
      >
        {job.available ? "Chạy" : "Chưa có"}
      </Button>
    </li>
  );
}

const badges: Record<Schemas["JobStatus"], BadgeStatus> = {
  RUNNING: "upcoming",
  SUCCEEDED: "active",
  PARTIAL: "pending",
  FAILED: "expired",
};

function JobResult({ result }: { result: Schemas["JobRun"] }) {
  const label = demoJobs.find(({ name }) => name === result.jobName)?.label ?? result.jobName;
  const failed = result.status === "FAILED" || result.status === "PARTIAL";
  return (
    <div className="flex flex-col gap-2 rounded-md bg-bg-surface-muted p-4">
      <div className="flex flex-wrap items-center gap-2">
        <span className="type-body-m-strong">
          {label}, ngày {formatDate(new Date(`${result.businessDate}T00:00:00+07:00`))}
        </span>
        <StatusBadge status={badges[result.status]}>{jobStatusText[result.status]}</StatusBadge>
      </div>
      <p>
        {result.status === "RUNNING"
          ? "Tác vụ của ngày này đang chạy từ trước nên không chạy thêm."
          : `Đã xử lý ${result.processedCount}, lỗi ${result.failedCount}.`}
        {result.finishedAt && ` Xong lúc ${formatTime(new Date(result.finishedAt))}.`}
        {failed && " Chi tiết nằm trong log của backend."}
      </p>
    </div>
  );
}
