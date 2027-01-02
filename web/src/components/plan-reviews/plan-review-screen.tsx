"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { FilterButtons } from "@/components/ui/filter-buttons";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi } from "@/lib/api";
import {
  type EditedSession,
  editedSessionsOf,
  moveSession,
  planCheckQuery,
  type PlanIssue,
  planReviewsQuery,
  shortDay,
  toPlanRequest,
  type TrainerPlanDetail,
  trainerPlanQuery,
} from "@/lib/plan-reviews";
import { useLeaveWarning } from "@/lib/use-leave-warning";
import { MemberCard } from "./member-card";
import { PlanCheckCard } from "./plan-check-card";
import { RejectDialog } from "./reject-dialog";
import { SessionEditor } from "./session-editor";

/** TP-02. */
export function PlanReviewScreen({ planId }: { planId: number }) {
  const detail = useQuery({ ...trainerPlanQuery(planId), refetchOnMount: "always" });
  const gone = detail.error instanceof ApiError && detail.error.status === 404;
  return (
    <Page title={detail.data && !gone ? `Kế hoạch của ${detail.data.member.fullName}` : "Duyệt kế hoạch"}>
      <Link href="/trainer/reviews" className="inline-flex min-h-12 items-center gap-2 self-start text-text-brand">
        <ArrowLeft aria-hidden className="size-5" />
        Kế hoạch chờ duyệt
      </Link>
      {gone ? (
        <EmptyState
          title="Không mở được kế hoạch này"
          description="Kế hoạch không có, chưa gửi duyệt, hoặc học viên không còn do bạn phụ trách."
        />
      ) : detail.data ? (
        <Review detail={detail.data} />
      ) : detail.isError ? (
        <ErrorState
          title="Chưa tải được kế hoạch"
          error={detail.error}
          onRetry={() => void detail.refetch()}
          retrying={detail.isFetching}
        />
      ) : (
        <BlockSkeleton label="Đang tải kế hoạch" />
      )}
    </Page>
  );
}

function Review({ detail }: { detail: TrainerPlanDetail }) {
  const { plan, splitId, member, lockedDays } = detail;
  const { id: planId, status } = plan.summary;
  const queryClient = useQueryClient();
  const showToast = useToast();
  const router = useRouter();
  /** `null` khi chưa sửa gì: luôn theo bản đang lưu. */
  const [draft, setDraft] = useState<EditedSession[] | null>(null);
  const [current, setCurrent] = useState("1");
  const [rejecting, setRejecting] = useState(false);
  const [working, setWorking] = useState<"save" | "approve" | null>(null);
  const running = useRef(false);
  const [failure, setFailure] = useState<unknown>(null);
  /** Có giá trị khi lần bấm duyệt vừa rồi dừng lại vì kế hoạch hoặc cảnh báo khác bản PT đang xem. */
  const [changed, setChanged] = useState<{ saved: boolean; issues: PlanIssue[] } | null>(null);

  const saved = editedSessionsOf(detail);
  const sessions = draft ?? saved;
  const request = toPlanRequest(splitId, sessions);
  const dirty = JSON.stringify(request) !== JSON.stringify(toPlanRequest(splitId, saved));
  const editable = status === "PENDING_REVIEW";
  const { check, checking, error: checkError, retry } = usePlanCheck(detail, request, dirty && editable);
  useLeaveWarning(dirty && editable);

  const session = sessions.find(({ order }) => String(order) === current) ?? sessions[0];
  const edit = (next: EditedSession[] | null) => {
    setFailure(null);
    setChanged(null);
    setDraft(next);
  };
  const change = (next: EditedSession) => {
    edit(sessions.map((item) => (item.order === next.order ? next : item)));
  };
  const reload = () => {
    void queryClient.invalidateQueries({ queryKey: trainerPlanQuery(planId).queryKey });
    void queryClient.invalidateQueries({ queryKey: planReviewsQuery.queryKey });
    void queryClient.invalidateQueries({ queryKey: ["plan-check"] });
  };

  async function run(action: "save" | "approve") {
    if (running.current) {
      return;
    }
    running.current = true;
    setWorking(action);
    setFailure(null);
    setChanged(null);
    try {
      let latest: TrainerPlanDetail | null = null;
      if (dirty) {
        latest = await getApi().request("put", "/trainer/workout-plans/{id}", {
          path: { id: planId },
          body: request,
        });
        queryClient.setQueryData(trainerPlanQuery(planId).queryKey, latest);
        setDraft(null);
      }
      if (action === "approve") {
        // Bài đã ghi lý do thì backend không chặn nữa, nên PT phải thấy cảnh báo mới nhất trước khi duyệt.
        latest ??= await queryClient.fetchQuery({ ...trainerPlanQuery(planId), staleTime: 0 });
        if (latest.plan.summary.status !== "PENDING_REVIEW") {
          return;
        }
        const samePlan = dirty || isSame(request, toPlanRequest(latest.splitId, editedSessionsOf(latest)));
        if (!samePlan || !isSame(check.issues, latest.check.issues)) {
          setChanged({
            saved: dirty,
            issues: latest.check.issues.filter((issue) => !check.issues.some((known) => isSame(known, issue))),
          });
          return;
        }
        await getApi().request("post", "/trainer/workout-plans/{id}/approve", { path: { id: planId }, body: {} });
        leave(`Đã duyệt kế hoạch của ${member.fullName}. Lịch mới chạy từ ngày mai.`);
      } else {
        showToast("success", "Đã lưu thay đổi.");
        void queryClient.invalidateQueries({ queryKey: planReviewsQuery.queryKey });
      }
    } catch (error) {
      setFailure(error);
      // Hồ sơ, phân công hoặc trạng thái kế hoạch có thể vừa đổi: lấy lại để cảnh báo trên màn đúng với lỗi.
      reload();
    } finally {
      running.current = false;
      setWorking(null);
    }
  }

  function leave(message: string) {
    showToast("success", message);
    // Màn này còn đang mở: chỉ đánh dấu cũ, lần mở sau mới tải.
    void queryClient.invalidateQueries({ queryKey: trainerPlanQuery(planId).queryKey, refetchType: "none" });
    void queryClient.invalidateQueries({ queryKey: planReviewsQuery.queryKey });
    router.push("/trainer/reviews");
  }

  const blocked = checking || checkError !== null || !check.canSave;
  return (
    <div className="grid items-start gap-6 xl:grid-cols-[minmax(0,1fr)_minmax(0,2fr)]">
      <div className="flex flex-col gap-4">
        <MemberCard detail={detail} />
        <PlanCheckCard check={check} checking={checking} error={checkError} onRetry={retry} />
      </div>
      <div className="flex min-w-0 flex-col gap-4">
        <div className="flex flex-col gap-1">
          <p className="type-body-m-strong">{`${plan.summary.splitName}, ${sessions.length} buổi/tuần`}</p>
          {editable ? (
            <p className="text-text-secondary">
              Kiểu lịch và số buổi giữ nguyên. Muốn đổi thì trả lại kèm lý do để học viên tạo lại.
            </p>
          ) : (
            <p role="status">Kế hoạch này không còn chờ duyệt nên chỉ xem được.</p>
          )}
        </div>
        <FilterButtons
          label="Buổi tập"
          options={sessions.map(({ order, name, dayOfWeek }) => ({
            value: String(order),
            label: `Buổi ${order} · ${shortDay(dayOfWeek)} · ${name}${
              check.issues.some((issue) => issue.sessionOrder === order && issue.severity !== "WARNING") ? " · Cần sửa" : ""
            }`,
          }))}
          value={String(session.order)}
          onChange={setCurrent}
        />
        <SessionEditor
          key={session.order}
          session={session}
          sessions={sessions}
          lockedDays={lockedDays}
          minutes={check.estimatedMinutes[sessions.indexOf(session)]}
          issues={check.issues.filter(({ sessionOrder }) => sessionOrder === session.order)}
          editable={editable && working === null}
          onChange={change}
          onMove={(day) => edit(moveSession(sessions, session.order, day))}
        />
        <p className="rounded-md bg-status-upcoming-bg px-4 py-3 text-status-upcoming-fg">{plan.disclaimer}</p>
        {failure !== null && <FormError message={describeError(failure)} />}
        {changed && editable && (
          <div role="alert" className="flex flex-col gap-1 rounded-md bg-status-pending-bg px-4 py-3">
            <p className="type-body-m-strong">
              {`${changed.saved ? "Đã lưu thay đổi nhưng chưa duyệt" : "Chưa duyệt"}: kế hoạch hoặc hồ sơ của học viên vừa thay đổi.`}
            </p>
            {changed.issues.length > 0 && (
              <ul className="list-disc pl-5">
                {changed.issues.map((issue) => (
                  <li key={JSON.stringify(issue)} className="break-words">
                    {issue.message}
                  </li>
                ))}
              </ul>
            )}
            <p>Hãy xem lại rồi bấm Duyệt và gửi lần nữa.</p>
          </div>
        )}
        {editable && (
          <div className="flex flex-col-reverse gap-3 sm:flex-row sm:flex-wrap sm:justify-end">
            <Button variant="secondary" disabled={working !== null} onClick={() => setRejecting(true)}>
              Trả lại để chỉnh
            </Button>
            {dirty && (
              <>
                <Button
                  variant="ghost"
                  disabled={working !== null}
                  onClick={() => edit(null)}
                >
                  Bỏ thay đổi
                </Button>
                <Button
                  variant="secondary"
                  disabled={blocked || working === "approve"}
                  loading={working === "save"}
                  onClick={() => void run("save")}
                >
                  Lưu thay đổi
                </Button>
              </>
            )}
            <Button
              disabled={blocked || working === "save"}
              loading={working === "approve"}
              onClick={() => void run("approve")}
            >
              Duyệt và gửi
            </Button>
          </div>
        )}
      </div>
      {rejecting && (
        <RejectDialog
          planId={planId}
          memberName={member.fullName}
          onClose={() => setRejecting(false)}
          onFailed={reload}
          onDone={() => leave(`Đã trả lại kế hoạch cho ${member.fullName} kèm lý do.`)}
        />
      )}
    </div>
  );
}

const isSame = (a: unknown, b: unknown) => JSON.stringify(a) === JSON.stringify(b);

/** Kiểm tra bản đang sửa sau khi ngừng sửa nửa giây. Chưa sửa thì dùng kết quả đi kèm kế hoạch. */
function usePlanCheck(detail: TrainerPlanDetail, request: ReturnType<typeof toPlanRequest>, active: boolean) {
  const text = JSON.stringify({ memberId: detail.member.memberId, ...request });
  const [settled, setSettled] = useState(text);
  useEffect(() => {
    const timer = setTimeout(() => setSettled(text), 500);
    return () => clearTimeout(timer);
  }, [text]);
  const result = useQuery({
    ...planCheckQuery(JSON.parse(settled)),
    enabled: active && settled === text,
    // Giữ kết quả cũ trong lúc chờ để ô lý do không biến mất rồi hiện lại khi đang gõ.
    placeholderData: (previous) => previous ?? detail.check,
  });
  if (!active) {
    return { check: detail.check, checking: false, error: null, retry: () => undefined };
  }
  const ready = settled === text && result.isSuccess && !result.isPlaceholderData && !result.isFetching;
  const failed = settled === text && result.isError;
  return {
    check: result.data ?? detail.check,
    checking: !ready && !(failed && !result.isFetching),
    error: failed ? result.error : null,
    retry: () => void result.refetch(),
  };
}
