"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { SelectField, TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import type { Schemas } from "@/lib/api";
import {
  equipmentQuery,
  exercisesKey,
  levelText,
  libraryQuery,
  type ManagedExercise,
  managedQuery,
  muscleGroupsQuery,
  optionsOf,
} from "@/lib/exercises";
import { usePagedSearch } from "@/lib/use-paged-search";
import { ExerciseDialog, ManagedExerciseDialog } from "./exercise-detail";
import { ExerciseFormDialog } from "./exercise-form";
import { LibraryList, ManagedList } from "./exercise-list";

type Tab = "ALL" | "MINE" | "PENDING";

const tabs: readonly { label: string; value: Tab }[] = [
  { label: "Tất cả", value: "ALL" },
  { label: "Của tôi", value: "MINE" },
  { label: "Chờ duyệt", value: "PENDING" },
];

/** TP-06. */
export function TrainerExercisesScreen({ exerciseId = null }: { exerciseId?: number | null }) {
  const [tab, setTab] = useState<Tab>("ALL");
  const [form, setForm] = useState<{ editing: ManagedExercise | null } | null>(null);
  const [linkedId, setLinkedId] = useState(exerciseId);
  const showToast = useToast();
  const queryClient = useQueryClient();
  const create = () => setForm({ editing: null });
  return (
    <Page title="Thư viện bài tập">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <FilterButtons label="Danh sách" options={tabs} value={tab} onChange={setTab} />
        <Button onClick={create}>
          <Plus aria-hidden className="size-5" />
          Tạo bài tập
        </Button>
      </div>
      {tab === "ALL" ? (
        <LibraryTab />
      ) : (
        <MineTab key={tab} pendingOnly={tab === "PENDING"} onCreate={create} onEdit={(editing) => setForm({ editing })} />
      )}
      {linkedId !== null && <ExerciseDialog id={linkedId} onClose={() => setLinkedId(null)} />}
      {form && (
        <ExerciseFormDialog
          editing={form.editing}
          reviewer={false}
          onClose={() => setForm(null)}
          onSaved={async (saved) => {
            setForm(null);
            const { name } = saved.detail.summary;
            const pending = saved.status === "PENDING_REVIEW";
            showToast("success", pending ? `Đã gửi duyệt ${name}.` : `Đã lưu nháp ${name}.`);
            if (tab === "ALL") {
              // Bài chưa duyệt không có trong thư viện chung.
              setTab("MINE");
            }
            await queryClient.invalidateQueries({ queryKey: exercisesKey });
          }}
        />
      )}
    </Page>
  );
}

function LibraryTab() {
  const { text, setText, query, page, setPage } = usePagedSearch();
  const [muscleGroup, setMuscleGroup] = useState("");
  const [equipmentId, setEquipmentId] = useState("");
  const [difficulty, setDifficulty] = useState<Schemas["Level"] | "">("");
  const [viewing, setViewing] = useState<number | null>(null);
  const muscles = useQuery(muscleGroupsQuery);
  const equipment = useQuery(equipmentQuery);
  const list = useQuery(libraryQuery({ q: query, muscleGroup, equipmentId, difficulty }, page));
  const filter = <Value,>(set: (value: Value) => void) => (value: Value) => {
    set(value);
    setPage(0);
  };
  return (
    <>
      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <SearchField value={text} onChange={setText} />
        <SelectField
          label="Nhóm cơ"
          placeholder="Mọi nhóm cơ"
          options={muscles.data?.map(({ code, name }) => ({ value: code, label: name })) ?? []}
          value={muscleGroup}
          onChange={filter(setMuscleGroup)}
        />
        <SelectField
          label="Thiết bị"
          placeholder="Mọi thiết bị"
          options={equipment.data?.map(({ id, name }) => ({ value: String(id), label: name })) ?? []}
          value={equipmentId}
          onChange={filter(setEquipmentId)}
        />
        <SelectField
          label="Độ khó"
          placeholder="Mọi độ khó"
          options={optionsOf(levelText)}
          value={difficulty}
          onChange={filter(setDifficulty)}
        />
      </div>
      <LibraryList
        list={list}
        page={page}
        onPage={setPage}
        empty={{ title: "Không tìm thấy bài tập", description: "Hãy thử tên khác hoặc bỏ bớt bộ lọc." }}
        onView={({ id }) => setViewing(id)}
      />
      {viewing !== null && <ExerciseDialog id={viewing} onClose={() => setViewing(null)} />}
    </>
  );
}

function MineTab({
  pendingOnly,
  onCreate,
  onEdit,
}: {
  pendingOnly: boolean;
  onCreate: () => void;
  onEdit: (exercise: ManagedExercise) => void;
}) {
  const { text, setText, query, page, setPage } = usePagedSearch();
  const [viewing, setViewing] = useState<ManagedExercise | null>(null);
  const list = useQuery(managedQuery(pendingOnly ? "PENDING_REVIEW" : null, query, page));
  return (
    <>
      <SearchField value={text} onChange={setText} className="max-w-110" />
      <ManagedList
        list={list}
        page={page}
        onPage={setPage}
        empty={
          query
            ? { title: "Không tìm thấy bài tập", description: "Hãy thử tên khác." }
            : pendingOnly
              ? { title: "Không có bài nào chờ duyệt", description: "Bài bạn gửi duyệt sẽ nằm ở đây cho tới khi Admin xem." }
              : {
                  title: "Bạn chưa đăng bài nào",
                  description: "Tạo bài rồi gửi duyệt để hội viên dùng được.",
                  action: <Button onClick={onCreate}>Tạo bài tập</Button>,
                }
        }
        onView={setViewing}
        onEdit={onEdit}
      />
      {viewing && (
        <ManagedExerciseDialog
          exercise={viewing}
          onClose={() => setViewing(null)}
          actions={
            viewing.canEdit && (
              <Button
                onClick={() => {
                  setViewing(null);
                  onEdit(viewing);
                }}
              >
                Sửa bài
              </Button>
            )
          }
        />
      )}
    </>
  );
}

export function SearchField({
  value,
  onChange,
  className,
}: {
  value: string;
  onChange: (value: string) => void;
  className?: string;
}) {
  return (
    <TextField
      label="Tìm bài tập"
      type="search"
      autoComplete="off"
      maxLength={160}
      placeholder="Tên tiếng Anh hoặc tiếng Việt"
      className={className}
      value={value}
      onChange={(event) => onChange(event.target.value)}
    />
  );
}
