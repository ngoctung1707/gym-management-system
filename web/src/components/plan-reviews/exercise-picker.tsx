"use client";

import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { Pager } from "@/components/ui/pager";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/state-block";
import { SelectField, TextField } from "@/components/ui/text-field";
import { type ExerciseSummary, impactText, levelText, libraryQuery, muscleGroupsQuery } from "@/lib/exercises";
import { usePagedSearch } from "@/lib/use-paged-search";

/** Chọn một bài trong thư viện chung. */
export function ExercisePicker({
  title,
  muscleGroup: initialMuscle = "",
  usedIds,
  onPick,
  onClose,
}: {
  title: string;
  muscleGroup?: string;
  /** Bài đã có trong buổi, không chọn lại được. */
  usedIds: readonly number[];
  onPick: (exercise: ExerciseSummary) => void;
  onClose: () => void;
}) {
  const { text, setText, query, page, setPage } = usePagedSearch();
  const [muscleGroup, setMuscleGroup] = useState(initialMuscle);
  const muscles = useQuery(muscleGroupsQuery);
  const list = useQuery(libraryQuery({ q: query, muscleGroup, equipmentId: "", difficulty: "" }, page));
  return (
    <Dialog
      open
      wide
      onOpenChange={(open) => !open && onClose()}
      title={title}
      actions={
        <Button variant="secondary" onClick={onClose}>
          Đóng
        </Button>
      }
    >
      <div className="grid gap-4 sm:grid-cols-2">
        <TextField
          label="Tên bài tập"
          type="search"
          autoComplete="off"
          maxLength={120}
          value={text}
          onChange={(event) => setText(event.target.value)}
        />
        <SelectField
          label="Nhóm cơ chính"
          placeholder="Mọi nhóm cơ"
          value={muscleGroup}
          options={(muscles.data ?? []).map(({ code, name }) => ({ value: code, label: name }))}
          onChange={(value) => {
            setMuscleGroup(value);
            setPage(0);
          }}
        />
      </div>
      {list.isError ? (
        <ErrorState
          title="Chưa tải được thư viện bài tập"
          error={list.error}
          onRetry={() => void list.refetch()}
          retrying={list.isFetching}
        />
      ) : !list.data ? (
        <BlockSkeleton label="Đang tải thư viện bài tập" />
      ) : list.data.items.length === 0 ? (
        <p role="status">Không có bài nào khớp. Hãy thử tên khác hoặc chọn nhóm cơ khác.</p>
      ) : (
        <>
          <ul aria-label="Kết quả" aria-busy={list.isPlaceholderData} className="divide-y divide-border-default">
            {list.data.items.map((exercise) => {
              const used = usedIds.includes(exercise.id);
              return (
                <li key={exercise.id} className="flex flex-wrap items-center justify-between gap-3 py-2">
                  <div className="min-w-0 grow basis-60">
                    <p className="type-body-m-strong break-words">{exercise.name}</p>
                    <p className="break-words text-text-secondary">
                      {`${exercise.nameVi} · ${levelText[exercise.difficulty]} · Va đập ${impactText[exercise.impactLevel].toLowerCase()}`}
                    </p>
                  </div>
                  <Button
                    variant="secondary"
                    disabled={used || list.isPlaceholderData}
                    aria-label={used ? `${exercise.name} đã có trong buổi` : `Chọn ${exercise.name}`}
                    onClick={() => onPick(exercise)}
                  >
                    {used ? "Đã có" : "Chọn"}
                  </Button>
                </li>
              );
            })}
          </ul>
          <Pager page={page} result={list.data} busy={list.isPlaceholderData} onChange={setPage} />
        </>
      )}
    </Dialog>
  );
}
