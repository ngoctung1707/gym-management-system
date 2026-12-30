"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { useRef, useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { FormError } from "@/components/ui/form-error";
import { TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi } from "@/lib/api";
import { exercisesKey, isStale, type ManagedExercise, managedQuery } from "@/lib/exercises";
import { useFormSubmit } from "@/lib/use-form-submit";
import { usePagedSearch } from "@/lib/use-paged-search";
import { ExerciseDialog, ManagedExerciseDialog } from "./exercise-detail";
import { ExerciseFormDialog } from "./exercise-form";
import { ManagedList } from "./exercise-list";
import { SearchField } from "./trainer-exercises-screen";

type Tab = "ALL" | "PENDING";

/** AD-16. */
export function ExercisesScreen({ exerciseId = null }: { exerciseId?: number | null }) {
  const [tab, setTab] = useState<Tab>("PENDING");
  const [form, setForm] = useState<{ editing: ManagedExercise | null } | null>(null);
  const [viewing, setViewing] = useState<ManagedExercise | null>(null);
  const [linkedId, setLinkedId] = useState(exerciseId);
  const waiting = useQuery(managedQuery("PENDING_REVIEW", "", 0)).data?.totalItems;
  const showToast = useToast();
  const queryClient = useQueryClient();
  const reload = () => queryClient.invalidateQueries({ queryKey: exercisesKey });
  const edit = (editing: ManagedExercise) => {
    setViewing(null);
    setForm({ editing });
  };
  return (
    <Page title="Bài tập">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <FilterButtons
          label="Danh sách"
          options={[
            { label: waiting === undefined ? "Chờ duyệt" : `Chờ duyệt (${waiting})`, value: "PENDING" },
            { label: "Tất cả", value: "ALL" },
          ]}
          value={tab}
          onChange={setTab}
        />
        <Button onClick={() => setForm({ editing: null })}>
          <Plus aria-hidden className="size-5" />
          Tạo bài tập
        </Button>
      </div>
      <ManagedTab key={tab} pendingOnly={tab === "PENDING"} onView={setViewing} onEdit={edit} />
      {linkedId !== null && <ExerciseDialog id={linkedId} showTraceId onClose={() => setLinkedId(null)} />}
      {viewing && (
        <ReviewDialog
          exercise={viewing}
          onClose={() => setViewing(null)}
          onEdit={() => edit(viewing)}
          onDone={async (message) => {
            setViewing(null);
            showToast("success", message);
            await reload();
          }}
          onStale={async () => {
            setViewing(null);
            showToast("error", "Bài vừa được sửa hoặc đã có người xử lý. Hãy mở lại để xem bản mới.");
            await reload();
          }}
        />
      )}
      {form && (
        <ExerciseFormDialog
          editing={form.editing}
          reviewer
          onClose={() => setForm(null)}
          onSaved={async (saved) => {
            setForm(null);
            const { name } = saved.detail.summary;
            showToast("success", form.editing ? `Đã lưu ${name}.` : `Đã đăng ${name}.`);
            if (saved.status === "PENDING_REVIEW") {
              // Sửa bài chờ duyệt xong thì xem lại để duyệt luôn.
              setViewing(saved);
            }
            await reload();
          }}
        />
      )}
    </Page>
  );
}

function ManagedTab({
  pendingOnly,
  onView,
  onEdit,
}: {
  pendingOnly: boolean;
  onView: (exercise: ManagedExercise) => void;
  onEdit: (exercise: ManagedExercise) => void;
}) {
  const { text, setText, query, page, setPage } = usePagedSearch();
  const list = useQuery(managedQuery(pendingOnly ? "PENDING_REVIEW" : null, query, page));
  // Duyệt hết bài ở trang cuối thì trang đó không còn: lùi về trang cuối thật.
  const lastPage = Math.max(0, (list.data?.totalPages ?? 1) - 1);
  if (!list.isPlaceholderData && list.data && page > lastPage) {
    setPage(lastPage);
  }
  return (
    <>
      <SearchField value={text} onChange={setText} className="max-w-110" />
      <ManagedList
        showAuthor
        showTraceId
        list={list}
        page={page}
        onPage={setPage}
        empty={
          query
            ? { title: "Không tìm thấy bài tập", description: "Hãy thử tên khác." }
            : pendingOnly
              ? { title: "Không có bài nào chờ duyệt", description: "Bài huấn luyện viên gửi lên sẽ hiện ở đây." }
              : { title: "Chưa có bài tập", description: "Hãy tạo bài đầu tiên cho thư viện." }
        }
        onView={onView}
        onEdit={onEdit}
      />
    </>
  );
}

/** Duyệt đúng bản đang hiện: bài vừa bị sửa thì backend từ chối. */
function ReviewDialog({
  exercise,
  onClose,
  onEdit,
  onDone,
  onStale,
}: {
  exercise: ManagedExercise;
  onClose: () => void;
  onEdit: () => void;
  onDone: (message: string) => Promise<void>;
  onStale: () => Promise<void>;
}) {
  const [failure, setFailure] = useState<unknown>(null);
  const [approving, setApproving] = useState(false);
  const [rejecting, setRejecting] = useState(false);
  const running = useRef(false);
  const { id, name } = exercise.detail.summary;
  const { submittedAt } = exercise;

  async function approve() {
    if (running.current || !submittedAt) {
      return;
    }
    running.current = true;
    setApproving(true);
    setFailure(null);
    try {
      await getApi().request("post", "/exercises/{id}/approve", { path: { id }, body: { submittedAt } });
      await onDone(`Đã duyệt ${name}.`);
    } catch (error) {
      if (isStale(error)) {
        await onStale();
      } else {
        setFailure(error);
      }
    } finally {
      running.current = false;
      setApproving(false);
    }
  }

  return (
    <>
      <ManagedExerciseDialog
        exercise={exercise}
        busy={approving}
        onClose={onClose}
        actions={
          <>
            <Button variant="secondary" disabled={approving} onClick={onEdit}>
              Sửa bài
            </Button>
            {exercise.status === "PENDING_REVIEW" && (
              <>
                <Button variant="secondary" disabled={approving} onClick={() => setRejecting(true)}>
                  Trả lại
                </Button>
                <Button loading={approving} onClick={() => void approve()}>
                  Duyệt bài
                </Button>
              </>
            )}
          </>
        }
      >
        {failure !== null && (
          <FormError
            message={describeError(failure)}
            traceId={failure instanceof ApiError ? failure.traceId : null}
          />
        )}
      </ManagedExerciseDialog>
      {rejecting && (
        <RejectDialog
          exercise={exercise}
          onClose={() => setRejecting(false)}
          onRejected={() => onDone(`Đã trả lại ${name}.`)}
          onStale={onStale}
        />
      )}
    </>
  );
}

const REJECT_FORM_ID = "tra-lai-bai";
const REJECT_FIELDS = ["reason"] as const;

function RejectDialog({
  exercise,
  onClose,
  onRejected,
  onStale,
}: {
  exercise: ManagedExercise;
  onClose: () => void;
  onRejected: () => Promise<void>;
  onStale: () => Promise<void>;
}) {
  const [reason, setReason] = useState("");
  const { errors, failure, submitting, run } = useFormSubmit(REJECT_FIELDS);
  const { id, name } = exercise.detail.summary;
  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={`Trả lại ${name}?`}
      description={`Bài về bản nháp để ${exercise.createdByName} sửa rồi gửi lại.`}
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Xem tiếp
          </Button>
          <Button type="submit" form={REJECT_FORM_ID} variant="danger" loading={submitting}>
            Trả lại bài
          </Button>
        </>
      }
    >
      <form
        id={REJECT_FORM_ID}
        noValidate
        className="flex flex-col gap-4"
        onSubmit={(event) =>
          run(event, async () => {
            const text = reason.trim();
            if (text.length < 3) {
              return { reason: "Hãy nhập lý do, ít nhất 3 ký tự" };
            }
            try {
              await getApi().request("post", "/exercises/{id}/reject", { path: { id }, body: { reason: text } });
            } catch (error) {
              if (!isStale(error)) {
                throw error;
              }
              return onStale();
            }
            await onRejected();
          })
        }
      >
        {errors.message && (
          <FormError message={errors.message} traceId={failure instanceof ApiError ? failure.traceId : null} />
        )}
        <TextField
          name="reason"
          label="Lý do"
          helper="Người đăng đọc được lý do này"
          autoComplete="off"
          maxLength={255}
          value={reason}
          onChange={(event) => setReason(event.target.value)}
          error={errors.fields.reason}
        />
      </form>
    </Dialog>
  );
}
