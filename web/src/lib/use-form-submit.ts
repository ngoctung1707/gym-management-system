"use client";

import { type SyntheticEvent, useRef, useState } from "react";
import { type FormErrors, toFormErrors } from "@/lib/api";

const NO_ERRORS = { fields: {}, message: null };

/**
 * Gửi một biểu mẫu: khóa gửi lặp, đưa lỗi về từng ô, chuyển tiêu điểm tới ô sai đầu tiên. `submit` trả lỗi tìm thấy ngay
 * trên trình duyệt, hoặc gọi API và ném lỗi.
 */
export function useFormSubmit<Field extends string>(names: readonly Field[]) {
  const [errors, setErrors] = useState<FormErrors<Field>>(NO_ERRORS);
  const [failure, setFailure] = useState<unknown>(null);
  const [submitting, setSubmitting] = useState(false);
  const running = useRef(false);

  async function run(
    event: SyntheticEvent<HTMLFormElement>,
    submit: () => Promise<FormErrors<Field>["fields"] | void>,
  ) {
    event.preventDefault();
    const form = event.currentTarget;
    if (running.current) {
      return;
    }
    running.current = true;
    setSubmitting(true);
    let next: FormErrors<Field> = NO_ERRORS;
    let cause: unknown = null;
    try {
      const fields = await submit();
      next = { fields: fields ?? {}, message: null };
    } catch (error) {
      next = toFormErrors(error, names);
      cause = error;
    } finally {
      running.current = false;
    }
    setErrors(next);
    setFailure(cause);
    setSubmitting(false);
    const firstInvalid = names.find((name) => next.fields[name]);
    if (firstInvalid) {
      const found = form.elements.namedItem(firstInvalid);
      // Nhóm ô đánh dấu có nhiều ô cùng tên.
      const input = found instanceof RadioNodeList ? found[0] : found;
      if (input instanceof HTMLElement) {
        input.focus();
      }
    }
  }

  return { errors, failure, submitting, run };
}
