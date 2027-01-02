"use client";

import { ArrowDown, ArrowUp, Lock, Plus, Trash2 } from "lucide-react";
import { useId, useState } from "react";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { IconButton } from "@/components/ui/icon-button";
import { TextField } from "@/components/ui/text-field";
import { cn } from "@/lib/cn";
import {
  type EditedExercise,
  editedExerciseOf,
  type EditedSession,
  longDay,
  MAX_EXERCISES,
  MAX_REASON,
  needsReason,
  type PlanIssue,
  shortDay,
  targetText,
} from "@/lib/plan-reviews";
import { ExercisePicker } from "./exercise-picker";
import { TargetDialog } from "./target-dialog";

type Open = { kind: "target" | "replace"; index: number } | { kind: "add" } | null;

/** Một buổi: ngày tập và các bài theo thứ tự. */
export function SessionEditor({
  session,
  sessions,
  lockedDays,
  minutes,
  issues,
  editable,
  onChange,
  onMove,
}: {
  session: EditedSession;
  sessions: readonly EditedSession[];
  lockedDays: readonly number[];
  minutes: number | undefined;
  /** Chỉ của buổi này. */
  issues: readonly PlanIssue[];
  editable: boolean;
  onChange: (session: EditedSession) => void;
  onMove: (day: number) => void;
}) {
  const [open, setOpen] = useState<Open>(null);
  const { exercises } = session;
  const setExercises = (next: EditedExercise[]) => onChange({ ...session, exercises: next });
  const replaceAt = (index: number, next: EditedExercise) =>
    setExercises(exercises.map((item, at) => (at === index ? next : item)));
  const swap = (a: number, b: number) => {
    const next = [...exercises];
    [next[a], next[b]] = [next[b], next[a]];
    setExercises(next);
  };
  return (
    <Card aria-label={`Buổi ${session.order}: ${session.name}`}>
      <DayPicker session={session} sessions={sessions} lockedDays={lockedDays} editable={editable} onMove={onMove} />
      <p className="text-text-secondary">
        {`${exercises.length} bài${minutes === undefined ? "" : `, khoảng ${minutes} phút`}`}
      </p>
      <ol aria-label="Bài tập" className="divide-y divide-border-default">
        {exercises.map((item, index) => {
          const { exercise, target, overrideReason } = item;
          const own = issues.filter(({ exerciseId }) => exerciseId === exercise.id);
          const missing = own.some(({ severity }) => severity === "NEEDS_REASON") && !overrideReason.trim();
          return (
            <li key={exercise.id} className="flex flex-col gap-2 py-3">
              <div className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1">
                <div className="min-w-0 grow basis-60">
                  <p className="type-body-m-strong break-words">{exercise.name}</p>
                  <p className="break-words text-text-secondary">
                    {[exercise.nameVi, exercise.primaryMuscles.map(({ name }) => name).join(", ")]
                      .filter(Boolean)
                      .join(" · ")}
                  </p>
                  <p>{`${targetText(target)}, nghỉ ${target.restSeconds} giây`}</p>
                </div>
                {editable && (
                  <div className="flex flex-wrap items-center">
                    <IconButton
                      icon={ArrowUp}
                      label={`Đưa ${exercise.name} lên`}
                      disabled={index === 0}
                      className="disabled:opacity-40"
                      onClick={() => swap(index, index - 1)}
                    />
                    <IconButton
                      icon={ArrowDown}
                      label={`Đưa ${exercise.name} xuống`}
                      disabled={index === exercises.length - 1}
                      className="disabled:opacity-40"
                      onClick={() => swap(index, index + 1)}
                    />
                    <Button
                      variant="ghost"
                      aria-label={`Sửa ${exercise.name}`}
                      onClick={() => setOpen({ kind: "target", index })}
                    >
                      Sửa
                    </Button>
                    <Button
                      variant="ghost"
                      aria-label={`Đổi ${exercise.name}`}
                      onClick={() => setOpen({ kind: "replace", index })}
                    >
                      Đổi
                    </Button>
                    <IconButton
                      icon={Trash2}
                      label={`Bỏ ${exercise.name}`}
                      disabled={exercises.length === 1}
                      className="disabled:opacity-40"
                      onClick={() => setExercises(exercises.filter((_, at) => at !== index))}
                    />
                  </div>
                )}
              </div>
              {own.map(({ code, message }) => (
                <p key={code} className="rounded-md bg-status-pending-bg px-4 py-2 break-words text-status-pending-fg">
                  {message}
                </p>
              ))}
              {own.some(needsReason) &&
                (editable ? (
                  <TextField
                    label={`Lý do giữ ${exercise.name}`}
                    helper="Ghi ngắn gọn vì sao bài này vẫn phù hợp."
                    error={missing ? "Ghi lý do hoặc đổi bài khác thì mới lưu được" : undefined}
                    autoComplete="off"
                    maxLength={MAX_REASON}
                    value={overrideReason}
                    onChange={(event) => replaceAt(index, { ...item, overrideReason: event.target.value })}
                  />
                ) : (
                  overrideReason && <p className="break-words">{`Lý do giữ: ${overrideReason}`}</p>
                ))}
            </li>
          );
        })}
      </ol>
      {editable && (
        <Button
          variant="secondary"
          className="self-start"
          disabled={exercises.length >= MAX_EXERCISES}
          onClick={() => setOpen({ kind: "add" })}
        >
          <Plus aria-hidden className="size-5" />
          Thêm bài
        </Button>
      )}
      {open?.kind === "target" && (
        <TargetDialog
          item={exercises[open.index]}
          onClose={() => setOpen(null)}
          onSave={(target) => {
            replaceAt(open.index, { ...exercises[open.index], target });
            setOpen(null);
          }}
        />
      )}
      {(open?.kind === "replace" || open?.kind === "add") && (
        <ExercisePicker
          title={open.kind === "add" ? `Thêm bài vào buổi ${session.order}` : `Đổi ${exercises[open.index].exercise.name}`}
          muscleGroup={open.kind === "replace" ? exercises[open.index].exercise.primaryMuscles[0]?.code : undefined}
          usedIds={exercises.map(({ exercise }) => exercise.id)}
          onClose={() => setOpen(null)}
          onPick={(exercise) => {
            if (open.kind === "add") {
              setExercises([...exercises, editedExerciseOf(exercise)]);
            } else {
              replaceAt(open.index, editedExerciseOf(exercise, exercises[open.index]));
            }
            setOpen(null);
          }}
        />
      )}
    </Card>
  );
}

/** Ngày nghỉ cố định của học viên bị khóa. Chọn ngày của buổi khác thì hai buổi đổi chỗ. */
function DayPicker({
  session,
  sessions,
  lockedDays,
  editable,
  onMove,
}: {
  session: EditedSession;
  sessions: readonly EditedSession[];
  lockedDays: readonly number[];
  editable: boolean;
  onMove: (day: number) => void;
}) {
  const noteId = useId();
  return (
    <div className="flex flex-col gap-2">
      <div role="group" aria-label="Ngày tập" aria-describedby={noteId} className="flex flex-wrap gap-2">
        {[1, 2, 3, 4, 5, 6, 7].map((day) => {
          const locked = lockedDays.includes(day);
          const selected = session.dayOfWeek === day;
          const other = sessions.find(({ dayOfWeek, order }) => dayOfWeek === day && order !== session.order);
          const state = locked ? ", ngày nghỉ cố định" : other ? `, đang là buổi ${other.order}` : "";
          return (
            <button
              key={day}
              type="button"
              aria-label={longDay(day) + state}
              aria-pressed={selected}
              disabled={locked || !editable}
              onClick={() => !selected && onMove(day)}
              className={cn(
                "flex min-h-14 min-w-14 flex-col items-center justify-center rounded-md border px-2 type-body-m-strong enabled:cursor-pointer",
                selected
                  ? "border-brand-indicator bg-brand-subtle text-text-brand"
                  : locked
                    ? "border-border-default bg-bg-surface-muted text-text-secondary"
                    : "border-border-strong bg-bg-surface",
              )}
            >
              {shortDay(day)}
              {locked ? (
                <Lock aria-hidden className="size-3.5" />
              ) : (
                other && <span className="type-caption">{`Buổi ${other.order}`}</span>
              )}
            </button>
          );
        })}
      </div>
      <p id={noteId} className="type-caption text-text-secondary">
        Ngày có khóa là ngày nghỉ cố định của học viên. Chọn ngày của buổi khác thì hai buổi đổi ngày cho nhau.
      </p>
    </div>
  );
}
