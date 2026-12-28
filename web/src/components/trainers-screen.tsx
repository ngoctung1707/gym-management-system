"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Dumbbell, Plus } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { StatusBadge } from "@/components/ui/status-badge";
import { TextArea, TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi } from "@/lib/api";
import { cn } from "@/lib/cn";
import {
  isFull,
  pendingAssignmentsQuery,
  toTrainerForm,
  toTrainerRequest,
  TRAINER_TEXT_FIELDS,
  type TrainerField,
  type TrainerRow,
  trainersQuery,
} from "@/lib/trainers";
import { useFormSubmit } from "@/lib/use-form-submit";

type Filter = "ALL" | "ACTIVE" | "LOCKED";

const filters: readonly { label: string; value: Filter }[] = [
  { label: "Tất cả", value: "ALL" },
  { label: "Đang hoạt động", value: "ACTIVE" },
  { label: "Đã khóa", value: "LOCKED" },
];

/** AD-11. */
export function TrainersScreen() {
  const [filter, setFilter] = useState<Filter>("ALL");
  const [form, setForm] = useState<{ editing: TrainerRow | null } | null>(null);
  const [locking, setLocking] = useState<TrainerRow | null>(null);
  const trainers = useQuery(trainersQuery);
  const pending = useQuery(pendingAssignmentsQuery);
  const showToast = useToast();
  const queryClient = useQueryClient();
  const reload = () =>
    Promise.all(
      [trainersQuery, pendingAssignmentsQuery].map(({ queryKey }) => queryClient.invalidateQueries({ queryKey })),
    );

  const unlock = useMutation({
    mutationFn: ({ id }: TrainerRow) => getApi().request("post", "/admin/trainers/{id}/unlock", { path: { id } }),
    onSuccess: ({ fullName }) => showToast("success", `Đã mở khóa ${fullName}.`),
    onError: (error) => showToast("error", describeError(error)),
    onSettled: reload,
  });

  const shown = trainers.data?.filter(({ status }) => filter === "ALL" || (status === "LOCKED") === (filter === "LOCKED"));
  const waiting = pending.data?.length ?? 0;

  return (
    <Page title="Huấn luyện viên">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <FilterButtons label="Lọc theo trạng thái" options={filters} value={filter} onChange={setFilter} />
        <div className="flex flex-wrap gap-3">
          <Button asChild variant="secondary">
            <Link href="/admin/assignments">{waiting > 0 ? `Phân công PT (${waiting} người chờ)` : "Phân công PT"}</Link>
          </Button>
          <Button onClick={() => setForm({ editing: null })}>
            <Plus aria-hidden className="size-5" />
            Tạo PT
          </Button>
        </div>
      </div>
      {shown ? (
        shown.length > 0 ? (
          <TrainerTable
            trainers={shown}
            busyId={unlock.isPending ? unlock.variables.id : null}
            onEdit={(editing) => setForm({ editing })}
            onLock={setLocking}
            onUnlock={(target) => unlock.mutate(target)}
          />
        ) : filter === "ALL" ? (
          <EmptyState
            icon={Dumbbell}
            title="Chưa có huấn luyện viên"
            description="Hãy tạo tài khoản để phân công cho hội viên có gói kèm PT."
          />
        ) : (
          <EmptyState
            icon={Dumbbell}
            title="Không có huấn luyện viên nào ở trạng thái này"
            description="Hãy chọn trạng thái khác để xem những người còn lại."
          />
        )
      ) : trainers.isError ? (
        <ErrorState
          title="Chưa tải được danh sách huấn luyện viên"
          error={trainers.error}
          onRetry={() => void trainers.refetch()}
          retrying={trainers.isFetching}
          showTraceId
        />
      ) : (
        <BlockSkeleton label="Đang tải danh sách huấn luyện viên" />
      )}
      {form && (
        <TrainerDialog
          editing={form.editing}
          onClose={() => setForm(null)}
          onSaved={async (saved) => {
            setForm(null);
            showToast(
              "success",
              form.editing ? `Đã lưu ${saved.fullName}.` : `Đã tạo ${saved.fullName}, mật khẩu tạm gửi tới ${saved.email}.`,
            );
            await reload();
          }}
        />
      )}
      {locking && (
        <LockDialog
          trainer={locking}
          onClose={() => setLocking(null)}
          onLocked={async () => {
            setLocking(null);
            showToast("success", `Đã khóa ${locking.fullName}.`);
            await reload();
          }}
        />
      )}
    </Page>
  );
}

function TrainerTable({
  trainers,
  busyId,
  onEdit,
  onLock,
  onUnlock,
}: {
  trainers: TrainerRow[];
  busyId: number | null;
  onEdit: (target: TrainerRow) => void;
  onLock: (target: TrainerRow) => void;
  onUnlock: (target: TrainerRow) => void;
}) {
  const cell = "px-4 py-3";
  return (
    <div
      role="region"
      aria-label="Danh sách huấn luyện viên"
      tabIndex={0}
      className="overflow-x-auto rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
    >
      <table className="w-full min-w-220 text-left">
        <thead className="bg-bg-surface-muted type-body-m-strong text-text-secondary">
          <tr>
            {["Huấn luyện viên", "Chuyên môn", "Học viên", "Trang giới thiệu", "Trạng thái"].map((heading) => (
              <th key={heading} scope="col" className={cn(cell, "whitespace-nowrap")}>
                {heading}
              </th>
            ))}
            <th scope="col" className={cell}>
              <span className="sr-only">Thao tác</span>
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-border-default">
          {trainers.map((trainer) => (
            <tr key={trainer.id}>
              <td className={cn(cell, "max-w-80 min-w-48 break-words")}>
                <p className="type-body-m-strong">{trainer.fullName}</p>
                <p className="text-text-secondary">{trainer.email}</p>
                {trainer.phone && <p className="text-text-secondary">{trainer.phone}</p>}
              </td>
              <td className={cn(cell, "max-w-80 break-words")}>{trainer.specialties ?? "Chưa ghi"}</td>
              <td className={cn(cell, "whitespace-nowrap")}>
                {trainer.memberCount}/{trainer.maxMembers}
                {isFull(trainer) && <span className="block text-text-secondary">Đã đủ</span>}
              </td>
              <td className={cn(cell, "whitespace-nowrap")}>{trainer.isPublic ? "Hiện" : "Không hiện"}</td>
              <td className={cn(cell, "whitespace-nowrap")}>
                {trainer.status === "LOCKED" ? (
                  <StatusBadge status="expired">Đã khóa</StatusBadge>
                ) : (
                  <StatusBadge status="active">Đang hoạt động</StatusBadge>
                )}
              </td>
              <td className={cn(cell, "text-right whitespace-nowrap")}>
                <Button variant="ghost" aria-label={`Sửa ${trainer.fullName}`} onClick={() => onEdit(trainer)}>
                  Sửa
                </Button>
                {trainer.status === "LOCKED" ? (
                  <Button
                    variant="ghost"
                    aria-label={`Mở khóa ${trainer.fullName}`}
                    loading={busyId === trainer.id}
                    onClick={() => onUnlock(trainer)}
                  >
                    Mở khóa
                  </Button>
                ) : (
                  <Button variant="ghost" aria-label={`Khóa ${trainer.fullName}`} onClick={() => onLock(trainer)}>
                    Khóa
                  </Button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

const FORM_ID = "huan-luyen-vien";

function TrainerDialog({
  editing,
  onClose,
  onSaved,
}: {
  editing: TrainerRow | null;
  onClose: () => void;
  onSaved: (saved: TrainerRow) => Promise<void>;
}) {
  const [values, setValues] = useState(() => toTrainerForm(editing));
  const { errors, failure, submitting, run } = useFormSubmit(TRAINER_TEXT_FIELDS);

  const bind = (name: TrainerField) => ({
    name,
    value: values[name],
    onChange: (event: { target: { value: string } }) =>
      setValues((current) => ({ ...current, [name]: event.target.value })),
    error: errors.fields[name],
    autoComplete: "off",
  });

  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={editing ? "Sửa huấn luyện viên" : "Tạo huấn luyện viên"}
      description={
        editing
          ? "Đổi email khi PT chưa đổi mật khẩu tạm thì mật khẩu tạm mới được gửi tới email mới."
          : "Mật khẩu tạm được gửi qua email. PT phải đổi mật khẩu ở lần đăng nhập đầu tiên."
      }
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" form={FORM_ID} loading={submitting}>
            {editing ? "Lưu hồ sơ" : "Tạo và gửi email"}
          </Button>
        </>
      }
    >
      <form
        id={FORM_ID}
        noValidate
        className="flex flex-col gap-4"
        onSubmit={(event) =>
          run(event, async () => {
            const parsed = toTrainerRequest(values);
            if ("errors" in parsed) {
              return parsed.errors;
            }
            await onSaved(
              editing
                ? await getApi().request("put", "/admin/trainers/{id}", {
                    path: { id: editing.id },
                    body: parsed.request,
                  })
                : await getApi().request("post", "/admin/trainers", { body: parsed.request }),
            );
          })
        }
      >
        {errors.message && (
          <FormError message={errors.message} traceId={failure instanceof ApiError ? failure.traceId : null} />
        )}
        <TextField label="Họ tên" {...bind("fullName")} />
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField label="Email" type="email" {...bind("email")} />
          <TextField label="Số điện thoại" type="tel" {...bind("phone")} />
          <TextField
            label="Số học viên tối đa"
            inputMode="numeric"
            helper={editing ? `Đang phụ trách ${editing.memberCount} học viên` : undefined}
            {...bind("maxMembers")}
          />
          <TextField
            label="Số năm kinh nghiệm"
            inputMode="numeric"
            helper="Không bắt buộc"
            {...bind("experienceYears")}
          />
        </div>
        <TextField label="Chuyên môn" helper="Không bắt buộc, ví dụ Giảm mỡ, tăng cơ" {...bind("specialties")} />
        <TextArea label="Chứng chỉ" helper="Không bắt buộc" {...bind("certificates")} />
        <TextArea label="Giới thiệu" helper="Không bắt buộc" {...bind("bio")} />
        <label className="flex min-h-12 cursor-pointer items-center gap-3">
          <input
            type="checkbox"
            checked={values.isPublic}
            onChange={(event) => {
              const isPublic = event.target.checked;
              setValues((current) => ({ ...current, isPublic }));
            }}
            className="size-5 accent-brand-primary"
          />
          Hiện trên trang giới thiệu và cho hội viên chọn
        </label>
      </form>
    </Dialog>
  );
}

const LOCK_FORM_ID = "khoa-pt";
const LOCK_FIELDS = ["reason"] as const;

function LockDialog({
  trainer,
  onClose,
  onLocked,
}: {
  trainer: TrainerRow;
  onClose: () => void;
  onLocked: () => Promise<void>;
}) {
  const [reason, setReason] = useState("");
  const { errors, failure, submitting, run } = useFormSubmit(LOCK_FIELDS);
  const hasMembers = failure instanceof ApiError && failure.code === "TRAINER_HAS_MEMBERS";
  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={`Khóa ${trainer.fullName}?`}
      description="PT bị đăng xuất ngay và không đăng nhập được cho tới khi mở khóa."
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Giữ lại
          </Button>
          <Button type="submit" form={LOCK_FORM_ID} variant="danger" loading={submitting}>
            Khóa tài khoản
          </Button>
        </>
      }
    >
      <form
        id={LOCK_FORM_ID}
        noValidate
        className="flex flex-col gap-4"
        onSubmit={(event) =>
          run(event, async () => {
            const text = reason.trim();
            if (text.length < 3) {
              return { reason: "Hãy nhập lý do, ít nhất 3 ký tự" };
            }
            await getApi().request("post", "/admin/trainers/{id}/lock", {
              path: { id: trainer.id },
              body: { reason: text },
            });
            await onLocked();
          })
        }
      >
        {errors.message && (
          <FormError message={errors.message} traceId={failure instanceof ApiError ? failure.traceId : null} />
        )}
        {hasMembers && (
          <Button asChild variant="secondary" className="self-start">
            <Link href={`/admin/assignments?trainer=${trainer.id}`}>Xem học viên của {trainer.fullName}</Link>
          </Button>
        )}
        <TextField
          name="reason"
          label="Lý do"
          helper="Chỉ lưu trong nhật ký"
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
