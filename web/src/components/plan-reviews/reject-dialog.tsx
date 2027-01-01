"use client";

import { type FormEvent, useId, useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { FormError } from "@/components/ui/form-error";
import { TextArea } from "@/components/ui/text-field";
import { describeError, getApi } from "@/lib/api";
import { REJECT_REASONS, type RejectReason, toRejectReason } from "@/lib/plan-reviews";

/** TP-02r. */
export function RejectDialog({
  planId,
  memberName,
  onDone,
  onFailed,
  onClose,
}: {
  planId: number;
  memberName: string;
  onDone: () => void;
  onFailed: () => void;
  onClose: () => void;
}) {
  const [picked, setPicked] = useState<RejectReason>(REJECT_REASONS[0]);
  const [message, setMessage] = useState("");
  const [error, setError] = useState<string>();
  const [failure, setFailure] = useState<unknown>(null);
  const [submitting, setSubmitting] = useState(false);
  const running = useRef(false);
  const formId = useId();

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const result = toRejectReason(picked, message);
    setError("error" in result ? result.error : undefined);
    if ("error" in result || running.current) {
      return;
    }
    running.current = true;
    setSubmitting(true);
    setFailure(null);
    try {
      await getApi().request("post", "/trainer/workout-plans/{id}/reject", { path: { id: planId }, body: result });
      onDone();
    } catch (cause) {
      setFailure(cause);
      onFailed();
    } finally {
      running.current = false;
      setSubmitting(false);
    }
  }

  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={`Trả lại kế hoạch của ${memberName}?`}
      description={`Kế hoạch này sẽ không được áp dụng. ${memberName} đọc được lý do và có thể tạo lại kế hoạch.`}
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Quay lại
          </Button>
          <Button type="submit" form={formId} loading={submitting}>
            Trả lại kế hoạch
          </Button>
        </>
      }
    >
      {failure !== null && <FormError message={describeError(failure)} />}
      <form id={formId} noValidate onSubmit={(event) => void submit(event)} className="flex flex-col gap-4">
        <FilterButtons
          label="Lý do"
          options={REJECT_REASONS.map((reason) => ({ label: reason, value: reason }))}
          value={picked}
          onChange={setPicked}
        />
        <TextArea
          label="Lời nhắn cho học viên"
          placeholder="VD: Em đo lại chỉ số giúp anh rồi tạo lại kế hoạch nhé."
          error={error}
          maxLength={255}
          value={message}
          onChange={(event) => setMessage(event.target.value)}
        />
      </form>
    </Dialog>
  );
}
