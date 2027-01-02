"use client";

import { type FormEvent, useId, useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { TextField } from "@/components/ui/text-field";
import {
  type EditedExercise,
  type Target,
  TARGET_FIELDS,
  type TargetField,
  targetInputs,
  toTarget,
} from "@/lib/plan-reviews";

export function TargetDialog({
  item,
  onSave,
  onClose,
}: {
  item: EditedExercise;
  onSave: (target: Target) => void;
  onClose: () => void;
}) {
  const { measurementType, name } = item.exercise;
  const text = (field: TargetField) => String(item.target[field] ?? "");
  const [form, setForm] = useState<Record<TargetField, string>>({
    sets: text("sets"),
    repMin: text("repMin"),
    repMax: text("repMax"),
    durationSeconds: text("durationSeconds"),
    restSeconds: text("restSeconds"),
  });
  const [errors, setErrors] = useState<Partial<Record<TargetField, string>>>({});
  const formId = useId();
  const fields = TARGET_FIELDS[measurementType];

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const result = toTarget(measurementType, form);
    if ("target" in result) {
      onSave(result.target);
      return;
    }
    setErrors(result.errors);
    const invalid = event.currentTarget.elements.namedItem(fields.find((field) => result.errors[field]) ?? "");
    if (invalid instanceof HTMLElement) {
      invalid.focus();
    }
  }

  return (
    <Dialog
      open
      onOpenChange={(open) => !open && onClose()}
      title={`Sửa ${name}`}
      actions={
        <>
          <Button variant="secondary" onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" form={formId}>
            Xong
          </Button>
        </>
      }
    >
      <form id={formId} noValidate onSubmit={submit} className="grid gap-4 sm:grid-cols-2">
        {fields.map((field) => (
          <TextField
            key={field}
            name={field}
            label={targetInputs[field].label}
            error={errors[field]}
            inputMode="numeric"
            autoComplete="off"
            maxLength={4}
            value={form[field]}
            onChange={(event) => setForm({ ...form, [field]: event.target.value })}
          />
        ))}
      </form>
    </Dialog>
  );
}
