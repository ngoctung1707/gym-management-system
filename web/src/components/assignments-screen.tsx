"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Search, UserRoundCheck } from "lucide-react";
import { type ReactNode, useEffect, useId, useRef, useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { type Choice, Choices } from "@/components/ui/choices";
import { Dialog } from "@/components/ui/dialog";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi, type Schemas } from "@/lib/api";
import { formatDay, memberContact, type MemberRow, membersKey, membershipText } from "@/lib/counter";
import {
  assignedMembersQuery,
  availableDaysText,
  isFull,
  type PendingAssignment,
  pendingAssignmentsQuery,
  preferredTrainer,
  trainerDetail,
  trainersQuery,
} from "@/lib/trainers";

type Tab = "PENDING" | "ASSIGNED";

/** AD-10. `trainerId` có giá trị thì mở thẳng danh sách học viên của PT đó. */
export function AssignmentsScreen({ trainerId = null }: { trainerId?: number | null }) {
  const [tab, setTab] = useState<Tab>(trainerId === null ? "PENDING" : "ASSIGNED");
  const pending = useQuery(pendingAssignmentsQuery);
  const waiting = pending.data?.length;
  return (
    <Page title="Phân công PT">
      <FilterButtons
        label="Danh sách"
        options={[
          { label: waiting === undefined ? "Chưa có PT" : `Chưa có PT (${waiting})`, value: "PENDING" },
          { label: "Đã phân công", value: "ASSIGNED" },
        ]}
        value={tab}
        onChange={setTab}
      />
      {tab === "PENDING" ? <PendingTab /> : <AssignedTab initialTrainerId={trainerId} />}
    </Page>
  );
}

function PendingTab() {
  const pending = useQuery(pendingAssignmentsQuery);
  const trainers = useQuery(trainersQuery);
  const [choosing, setChoosing] = useState<PendingAssignment | null>(null);
  if (!pending.data) {
    return pending.isError ? (
      <ErrorState
        title="Chưa tải được danh sách chờ"
        error={pending.error}
        onRetry={() => void pending.refetch()}
        retrying={pending.isFetching}
        showTraceId
      />
    ) : (
      <BlockSkeleton label="Đang tải danh sách chờ" />
    );
  }
  // Lấy dòng mới nhất để số học viên trong hộp thoại đúng sau khi tải lại.
  const current = choosing && (pending.data.find(({ membershipId }) => membershipId === choosing.membershipId) ?? choosing);
  const preferred = current && preferredTrainer(current, trainers.data ?? []);
  return (
    <>
      {pending.data.length > 0 ? (
        <Rows label="Hội viên chưa có PT">
          {pending.data.map((item) => (
            <Row
              key={item.membershipId}
              member={item.member}
              lines={[
                `${item.packageName}, bắt đầu ${formatDay(item.startDate)}`,
                [item.goalName, availableDaysText(item.availableDays)].filter(Boolean).join(" · "),
                preferredTrainer(item, trainers.data ?? []).note,
              ]}
              action="Chọn PT"
              onAction={() => setChoosing(item)}
            />
          ))}
        </Rows>
      ) : (
        <EmptyState
          icon={UserRoundCheck}
          title="Không còn ai chờ phân công"
          description="Hội viên có gói kèm PT đang hiệu lực mà chưa có PT sẽ hiện ở đây."
        />
      )}
      {current && preferred && (
        <AssignDialog
          member={current.member}
          title={`Chọn PT cho ${current.member.fullName}`}
          description={availableDaysText(current.availableDays)}
          note={preferred.note}
          initial={preferred.selectable}
          options={current.suggestions.map((item) => ({
            value: item.trainerId,
            label: item.fullName,
            detail: trainerDetail(item),
            end: isFull(item) ? "Đã đủ" : undefined,
            disabled: isFull(item),
          }))}
          onClose={() => setChoosing(null)}
        />
      )}
    </>
  );
}

function AssignedTab({ initialTrainerId }: { initialTrainerId: number | null }) {
  const trainers = useQuery(trainersQuery);
  const [trainerId, setTrainerId] = useState(initialTrainerId);
  const [text, setText] = useState("");
  const [query, setQuery] = useState("");
  const [page, setPage] = useState(0);
  const [changing, setChanging] = useState<MemberRow | null>(null);
  const members = useQuery(assignedMembersQuery(trainerId, query, page));
  const selectId = useId();
  useEffect(() => {
    const timer = setTimeout(() => {
      setQuery(text.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [text]);

  const idle = trainerId === null && query === "";
  // Chuyển hết người ở trang cuối thì trang đó không còn: lùi về trang cuối thật.
  const lastPage = Math.max(0, (members.data?.totalPages ?? 1) - 1);
  if (!members.isPlaceholderData && members.data && page > lastPage) {
    setPage(lastPage);
  }

  return (
    <>
      <div className="grid gap-4 sm:grid-cols-2">
        <div className="flex flex-col gap-1.5">
          <label htmlFor={selectId} className="type-body-m-strong">
            Huấn luyện viên
          </label>
          <select
            id={selectId}
            value={trainerId ?? ""}
            onChange={(event) => {
              setTrainerId(event.target.value ? Number(event.target.value) : null);
              setPage(0);
            }}
            className="h-12 w-full rounded-md border border-border-input bg-bg-surface px-4 type-body-l focus:border-border-focus focus:shadow-focus-ring"
          >
            <option value="">Mọi huấn luyện viên</option>
            {trainers.data?.map((trainer) => (
              <option key={trainer.id} value={trainer.id}>
                {`${trainer.fullName} (${trainer.memberCount} học viên)`}
              </option>
            ))}
          </select>
        </div>
        <TextField
          label="Hội viên"
          type="search"
          autoComplete="off"
          maxLength={120}
          placeholder="Tên, SĐT hoặc mã hội viên"
          value={text}
          onChange={(event) => setText(event.target.value)}
        />
      </div>
      {trainers.isError && <FormError message={`Chưa tải được danh sách PT. ${describeError(trainers.error)}`} />}
      {idle ? (
        <EmptyState
          icon={Search}
          title="Chọn PT hoặc tìm hội viên"
          description="Chọn một PT để xem học viên của người đó, hoặc nhập tên hội viên cần đổi PT."
        />
      ) : members.isError ? (
        <ErrorState
          title="Chưa tải được danh sách hội viên"
          error={members.error}
          onRetry={() => void members.refetch()}
          retrying={members.isFetching}
          showTraceId
        />
      ) : !members.data ? (
        <BlockSkeleton label="Đang tải danh sách hội viên" />
      ) : members.data.items.length === 0 ? (
        <EmptyState
          icon={Search}
          title={query ? "Không tìm thấy hội viên" : "PT này không còn học viên"}
          description={query ? "Hãy thử tên khác hoặc bỏ chọn PT." : "Có thể khóa tài khoản của PT này nếu cần."}
        />
      ) : (
        <>
          <Rows label="Hội viên" busy={members.isFetching}>
            {members.data.items.map((row) => (
              <Row
                key={row.member.memberId}
                member={row.member}
                lines={[membershipText(row), row.trainerName ? `PT phụ trách: ${row.trainerName}` : "Chưa có PT"]}
                action={row.trainerId ? "Đổi PT" : null}
                // Danh sách cũ còn hiện trong lúc tải lại: không cho chọn nhầm.
                disabled={members.isPlaceholderData || query !== text.trim()}
                onAction={() => setChanging(row)}
              />
            ))}
          </Rows>
          {members.data.totalPages > 1 && (
            <nav aria-label="Phân trang" className="flex flex-wrap items-center gap-3">
              <Button
                variant="secondary"
                disabled={page === 0 || members.isPlaceholderData}
                onClick={() => setPage(page - 1)}
              >
                Trang trước
              </Button>
              <p aria-live="polite">
                Trang {members.data.page + 1}/{members.data.totalPages}
              </p>
              <Button
                variant="secondary"
                disabled={page >= lastPage || members.isPlaceholderData}
                onClick={() => setPage(page + 1)}
              >
                Trang sau
              </Button>
            </nav>
          )}
        </>
      )}
      {changing && (
        <AssignDialog
          member={changing.member}
          title={`Đổi PT cho ${changing.member.fullName}`}
          description={`${changing.trainerName} thôi phụ trách từ hôm nay, PT mới bắt đầu ngay.`}
          note={null}
          initial={null}
          options={(trainers.data ?? [])
            .filter(({ id, status }) => status === "ACTIVE" && id !== changing.trainerId)
            .map((trainer) => ({
              value: trainer.id,
              label: trainer.fullName,
              detail: trainerDetail(trainer),
              end: isFull(trainer) ? "Đã đủ" : undefined,
              disabled: isFull(trainer),
            }))}
          onClose={() => setChanging(null)}
        />
      )}
    </>
  );
}

function Rows({ label, busy, children }: { label: string; busy?: boolean; children: ReactNode }) {
  return (
    <ul
      aria-label={label}
      aria-busy={busy}
      className="divide-y divide-border-default rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
    >
      {children}
    </ul>
  );
}

function Row({
  member,
  lines,
  action,
  disabled,
  onAction,
}: {
  member: Schemas["MemberRef"];
  lines: (string | null)[];
  action: string | null;
  disabled?: boolean;
  onAction: () => void;
}) {
  return (
    <li className="flex flex-wrap items-center justify-between gap-3 px-4 py-3">
      <div className="min-w-0">
        <p className="type-body-m-strong break-words">{member.fullName}</p>
        {[memberContact(member), ...lines].map(
          (line) =>
            line && (
              <p key={line} className="break-words text-text-secondary">
                {line}
              </p>
            ),
        )}
      </div>
      {action && (
        <Button
          variant="secondary"
          disabled={disabled}
          aria-label={`${action} cho ${member.fullName}, ${member.memberCode}`}
          onClick={onAction}
        >
          {action}
        </Button>
      )}
    </li>
  );
}

function AssignDialog({
  member,
  title,
  description,
  note,
  initial,
  options,
  onClose,
}: {
  member: Schemas["MemberRef"];
  title: string;
  description: string;
  note: string | null;
  initial: number | null;
  options: Choice<number>[];
  onClose: () => void;
}) {
  const queryClient = useQueryClient();
  const showToast = useToast();
  const [picked, setPicked] = useState(initial);
  const [failure, setFailure] = useState<unknown>(null);
  const [submitting, setSubmitting] = useState(false);
  const running = useRef(false);
  // PT vừa đủ học viên hoặc vừa bị khóa thì lựa chọn cũ không còn dùng được.
  const chosen = options.find(({ value, disabled }) => value === picked && !disabled) ?? null;

  async function assign() {
    if (running.current || !chosen) {
      return;
    }
    running.current = true;
    setSubmitting(true);
    setFailure(null);
    try {
      const saved = await getApi().request("post", "/admin/assignments", {
        body: { memberId: member.memberId, trainerId: chosen.value },
      });
      showToast(
        "success",
        `${saved.trainerName} phụ trách ${member.fullName} đến hết ${formatDay(saved.endDate)}.`,
      );
      onClose();
    } catch (error) {
      setFailure(error);
    } finally {
      running.current = false;
      setSubmitting(false);
      // Lỗi cũng tải lại: danh sách trên màn có thể đã cũ.
      for (const queryKey of [pendingAssignmentsQuery.queryKey, trainersQuery.queryKey, membersKey]) {
        void queryClient.invalidateQueries({ queryKey });
      }
    }
  }

  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={title}
      description={description}
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Đóng
          </Button>
          <Button disabled={!chosen} loading={submitting} onClick={() => void assign()}>
            {chosen ? `Phân công ${chosen.label}` : "Hãy chọn PT"}
          </Button>
        </>
      }
    >
      {failure !== null && (
        <FormError
          message={describeError(failure)}
          traceId={failure instanceof ApiError ? failure.traceId : null}
        />
      )}
      {note && <p className="rounded-md bg-status-upcoming-bg px-4 py-3 text-status-upcoming-fg">{note}</p>}
      {options.length > 0 ? (
        <Choices legend="Huấn luyện viên" options={options} value={chosen?.value ?? null} onChange={setPicked} />
      ) : (
        <p>Chưa có PT nào khác đang hoạt động. Hãy tạo PT ở mục Huấn luyện viên.</p>
      )}
    </Dialog>
  );
}
