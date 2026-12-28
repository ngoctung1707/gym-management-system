"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Search, UserRound } from "lucide-react";
import { type ReactNode, useEffect, useId, useRef, useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Dialog } from "@/components/ui/dialog";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { TextArea, TextField } from "@/components/ui/text-field";
import { ApiError, getApi, type Schemas, toFormErrors } from "@/lib/api";
import { cn } from "@/lib/cn";
import {
  cannotSellTo,
  type CounterMethod,
  counterMethods,
  formatDay,
  isUnknownOutcome,
  type MemberRow,
  membersKey,
  memberSearchQuery,
  membershipText,
  packagesOnSaleQuery,
  packageSummary,
  salePreview,
} from "@/lib/counter";
import { formatMoney } from "@/lib/format";

type Package = Schemas["MembershipPackage"];
const NOTE_LIMIT = 500;

/** AD-05v2. */
export function CounterScreen() {
  const [receipt, setReceipt] = useState<{ payment: Schemas["PaymentDetail"]; member: MemberRow } | null>(null);
  return (
    <Page title="Thu tiền tại quầy">
      {receipt ? (
        <Receipt {...receipt} onNext={() => setReceipt(null)} />
      ) : (
        <CounterForm onCollected={(payment, member) => setReceipt({ payment, member })} />
      )}
    </Page>
  );
}

function CounterForm({
  onCollected,
}: {
  onCollected: (payment: Schemas["PaymentDetail"], member: MemberRow) => void;
}) {
  const queryClient = useQueryClient();
  const packages = useQuery(packagesOnSaleQuery);
  const [member, setMember] = useState<MemberRow | null>(null);
  const [packageId, setPackageId] = useState<number | null>(null);
  const [method, setMethod] = useState<CounterMethod | null>(null);
  const [note, setNote] = useState("");
  const [confirming, setConfirming] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [failure, setFailure] = useState<{ message: string; traceId: string | null } | null>(null);
  const running = useRef(false);

  const chosen = packages.data?.find(({ id }) => id === packageId) ?? null;
  const missing = !member ? "Hãy chọn hội viên" : !chosen ? "Hãy chọn gói" : !method ? "Hãy chọn hình thức" : null;

  async function collect() {
    if (running.current || !member || !chosen || !method) {
      return;
    }
    running.current = true;
    setSubmitting(true);
    try {
      const payment = await getApi().request("post", "/admin/counter-payments", {
        body: { memberId: member.member.memberId, packageId: chosen.id, method, note: note.trim() || null },
      });
      void queryClient.invalidateQueries({ queryKey: membersKey });
      onCollected(payment, member);
    } catch (error) {
      setConfirming(false);
      if (isUnknownOutcome(error)) {
        // Có thể đã ghi nhận rồi. Gửi lại là thu hai lần, nên bắt đầu lại từ bước tìm hội viên với dữ liệu mới.
        setMember(null);
        setMethod(null);
        setFailure({
          message: `Chưa rõ đã ghi nhận khoản thu của ${member.member.fullName} hay chưa. Đừng thu lại ngay: hãy tìm lại hội viên này và xem gói đã đổi chưa.`,
          traceId: null,
        });
      } else {
        const { fields, message } = toFormErrors(error, ["memberId", "packageId", "note"] as const);
        setFailure({
          message: message ?? fields.memberId ?? fields.packageId ?? fields.note ?? "",
          traceId: error instanceof ApiError ? error.traceId : null,
        });
      }
      void queryClient.invalidateQueries({ queryKey: membersKey });
      void packages.refetch();
    } finally {
      running.current = false;
      setSubmitting(false);
    }
  }

  return (
    <div className="grid items-start gap-6 lg:grid-cols-[3fr_2fr]">
      <div className="flex flex-col gap-6">
        {failure && <FormError {...failure} />}
        {member ? (
          <Card aria-label="Hội viên">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <MemberText row={member} />
              <Button variant="secondary" onClick={() => setMember(null)}>
                Đổi hội viên
              </Button>
            </div>
          </Card>
        ) : (
          <MemberSearch
            onPick={(row) => {
              setMember(row);
              setFailure(null);
            }}
          />
        )}
        {packages.data ? (
          packages.data.length > 0 ? (
            <Choices
              legend="Chọn gói"
              options={packages.data.map((item) => ({
                value: item.id,
                label: item.name,
                detail: packageSummary(item),
                end: formatMoney(item.price),
              }))}
              value={packageId}
              onChange={setPackageId}
            />
          ) : (
            <EmptyState title="Chưa có gói đang bán" description="Hãy tạo gói hoặc bán lại gói đã ẩn ở mục Gói tập." />
          )
        ) : packages.isError ? (
          <ErrorState
            title="Chưa tải được danh sách gói"
            error={packages.error}
            onRetry={() => void packages.refetch()}
            retrying={packages.isFetching}
            showTraceId
          />
        ) : (
          <BlockSkeleton label="Đang tải danh sách gói" />
        )}
      </div>
      <Card aria-label="Tóm tắt" className="gap-4 p-6">
        <h2 className="type-web-h3">Tóm tắt</h2>
        <SummaryLine label={chosen?.name ?? "Chưa chọn gói"}>{chosen ? formatMoney(chosen.price) : "—"}</SummaryLine>
        <Choices legend="Hình thức" options={counterMethods} value={method} onChange={setMethod} />
        <TextArea
          label="Ghi chú"
          helper="Không bắt buộc, chỉ lưu trong nhật ký"
          maxLength={NOTE_LIMIT}
          value={note}
          onChange={(event) => setNote(event.target.value)}
        />
        <Button
          disabled={missing !== null}
          onClick={() => {
            setFailure(null);
            setConfirming(true);
          }}
        >
          Xác nhận đã thu tiền
        </Button>
        {missing && <p className="type-caption text-text-secondary">{missing}</p>}
      </Card>
      {member && chosen && method && (
        <ConfirmDialog
          open={confirming}
          member={member}
          item={chosen}
          method={method}
          submitting={submitting}
          onClose={() => setConfirming(false)}
          onConfirm={() => void collect()}
        />
      )}
    </div>
  );
}

function MemberSearch({ onPick }: { onPick: (row: MemberRow) => void }) {
  const [text, setText] = useState("");
  const [query, setQuery] = useState("");
  const result = useQuery(memberSearchQuery(query));
  useEffect(() => {
    const timer = setTimeout(() => setQuery(text.trim()), 300);
    return () => clearTimeout(timer);
  }, [text]);

  return (
    <section aria-label="Tìm hội viên" className="flex flex-col gap-3">
      <TextField
        label="Hội viên"
        type="search"
        autoComplete="off"
        maxLength={120}
        placeholder="Tên, SĐT hoặc mã hội viên"
        value={text}
        onChange={(event) => setText(event.target.value)}
      />
      {query === "" ? null : result.isError ? (
        <ErrorState
          title="Chưa tìm được hội viên"
          error={result.error}
          onRetry={() => void result.refetch()}
          retrying={result.isFetching}
          showTraceId
        />
      ) : !result.data ? (
        <BlockSkeleton label="Đang tìm hội viên" />
      ) : result.data.items.length === 0 ? (
        <EmptyState icon={Search} title="Không tìm thấy hội viên" description="Hãy thử tìm bằng số điện thoại." />
      ) : (
        <>
          <ul
            aria-label="Kết quả tìm"
            aria-busy={result.isFetching}
            className="divide-y divide-border-default rounded-lg border border-border-default bg-bg-surface"
          >
            {result.data.items.map((row) => {
              const reason = cannotSellTo(row);
              return (
                <li key={row.member.memberId} className="flex flex-wrap items-center justify-between gap-3 px-4 py-3">
                  <MemberText row={row} />
                  {reason ? (
                    <p className="text-text-secondary">{reason}</p>
                  ) : (
                    <Button
                      variant="secondary"
                      aria-label={`Chọn ${row.member.fullName}, ${row.member.memberCode}`}
                      // Danh sách cũ còn hiện trong lúc tìm lại: không cho chọn nhầm.
                      disabled={result.isPlaceholderData || query !== text.trim()}
                      onClick={() => onPick(row)}
                    >
                      Chọn
                    </Button>
                  )}
                </li>
              );
            })}
          </ul>
          {result.data.totalItems > result.data.items.length && (
            <p className="type-caption text-text-secondary">
              Còn {result.data.totalItems - result.data.items.length} người nữa, hãy nhập rõ hơn.
            </p>
          )}
        </>
      )}
    </section>
  );
}

function MemberText({ row }: { row: MemberRow }) {
  return (
    <div className="flex min-w-0 items-center gap-3">
      <UserRound aria-hidden className="size-6 shrink-0 text-icon-brand" />
      <div className="min-w-0">
        <p className="type-body-m-strong break-words">{row.member.fullName}</p>
        <p className="text-text-secondary">{contact(row)}</p>
        <p className="text-text-secondary">{membershipText(row)}</p>
      </div>
    </div>
  );
}

const contact = ({ member }: MemberRow) => [member.memberCode, member.phone].filter(Boolean).join(" · ");

function Choices<Value extends string | number>({
  legend,
  options,
  value,
  onChange,
}: {
  legend: string;
  options: readonly { value: Value; label: string; detail?: string; end?: string }[];
  value: Value | null;
  onChange: (value: Value) => void;
}) {
  const name = useId();
  return (
    <fieldset className="flex flex-col gap-2">
      <legend className="mb-2 type-body-m-strong">{legend}</legend>
      {options.map((option) => (
        <label
          key={option.value}
          className={cn(
            "flex min-h-12 cursor-pointer items-center gap-3 rounded-md border bg-bg-surface px-4 py-3 has-focus-visible:shadow-focus-ring",
            option.value === value ? "border-brand-indicator bg-brand-subtle" : "border-border-strong",
          )}
        >
          <input
            type="radio"
            name={name}
            checked={option.value === value}
            onChange={() => onChange(option.value)}
            className="size-5 accent-brand-primary"
          />
          <span className="min-w-0 grow">
            <span className="type-body-m-strong break-words">{option.label}</span>
            {option.detail && <span className="block text-text-secondary">{option.detail}</span>}
          </span>
          {option.end && <span className="type-body-m-strong whitespace-nowrap">{option.end}</span>}
        </label>
      ))}
    </fieldset>
  );
}

function ConfirmDialog({
  open,
  member,
  item,
  method,
  submitting,
  onClose,
  onConfirm,
}: {
  open: boolean;
  member: MemberRow;
  item: Package;
  method: CounterMethod;
  submitting: boolean;
  onClose: () => void;
  onConfirm: () => void;
}) {
  const { kind, start, warning } = salePreview(member);
  return (
    <Dialog
      open={open}
      onOpenChange={(next) => !next && !submitting && onClose()}
      title={`Xác nhận đã thu ${formatMoney(item.price)}?`}
      description="Gói có hiệu lực ngay khi xác nhận và không hủy được. Thao tác này được ghi nhật ký."
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Kiểm tra lại
          </Button>
          <Button loading={submitting} onClick={onConfirm}>
            Đã thu tiền
          </Button>
        </>
      }
    >
      <Summary
        lines={[
          ["Hội viên", `${member.member.fullName} · ${contact(member)}`],
          ["Loại", kind],
          ["Gói", `${item.name} · ${packageSummary(item)}`],
          ["Bắt đầu", start],
          ["Hình thức", methodLabel(method)],
        ]}
      />
      {warning && <p className="rounded-md bg-status-pending-bg px-4 py-3 text-status-pending-fg">{warning}</p>}
    </Dialog>
  );
}

const methodLabel = (method: Schemas["PaymentMethod"]) =>
  counterMethods.find(({ value }) => value === method)?.label ?? "VNPay";

function Receipt({
  payment,
  member,
  onNext,
}: {
  payment: Schemas["PaymentDetail"];
  member: MemberRow;
  onNext: () => void;
}) {
  const { membership } = payment;
  const heading = useRef<HTMLHeadingElement>(null);
  useEffect(() => heading.current?.focus(), []);
  return (
    <Card className="max-w-160 gap-4 p-6">
      <h2 ref={heading} tabIndex={-1} className="type-web-h3 focus:outline-none">
        Đã thu {formatMoney(payment.amount)}
      </h2>
      <Summary
        lines={[
          ["Hội viên", `${member.member.fullName} · ${contact(member)}`],
          ["Gói", membership.package.name],
          ["Hiệu lực", `${formatDay(membership.startDate)} – ${formatDay(membership.endDate)}`],
          ["Trạng thái", membership.status === "UPCOMING" ? "Nối tiếp gói đang dùng" : "Đang hoạt động"],
          ["Hình thức", methodLabel(payment.method)],
          ["Mã giao dịch", payment.transactionRef],
        ]}
      />
      <Button className="self-start" onClick={onNext}>
        Thu khoản khác
      </Button>
    </Card>
  );
}

function Summary({ lines }: { lines: [label: string, value: string][] }) {
  return (
    <dl className="flex flex-col gap-2">
      {lines.map(([label, value]) => (
        <div key={label} className="flex justify-between gap-4">
          <dt className="shrink-0 text-text-secondary">{label}</dt>
          <dd className="min-w-0 text-right type-body-m-strong break-words">{value}</dd>
        </div>
      ))}
    </dl>
  );
}

function SummaryLine({ label, children }: { label: string; children: ReactNode }) {
  return (
    <p className="flex justify-between gap-4">
      <span className="min-w-0 break-words">{label}</span>
      <span className="type-body-m-strong whitespace-nowrap">{children}</span>
    </p>
  );
}
