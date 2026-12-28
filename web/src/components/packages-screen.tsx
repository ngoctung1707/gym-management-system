"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Package, Plus } from "lucide-react";
import { useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { StatusBadge } from "@/components/ui/status-badge";
import { TextArea, TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi, type Schemas } from "@/lib/api";
import { cn } from "@/lib/cn";
import { formatMoney, formatNumber } from "@/lib/format";
import {
  adminPackagesKey,
  adminPackagesQuery,
  PACKAGE_FIELDS,
  type PackageField,
  parseWhole,
  toPackageForm,
  toPackageRequest,
} from "@/lib/packages";
import { useFormSubmit } from "@/lib/use-form-submit";

type AdminPackage = Schemas["AdminPackage"];
type Status = Schemas["PackageStatus"];

const filters: readonly { label: string; status: Status | null }[] = [
  { label: "Tất cả", status: null },
  { label: "Đang bán", status: "ACTIVE" },
  { label: "Đã ẩn", status: "HIDDEN" },
];

/** AD-06. */
export function PackagesScreen() {
  const [status, setStatus] = useState<Status | null>(null);
  const [form, setForm] = useState<{ editing: AdminPackage | null } | null>(null);
  const [hiding, setHiding] = useState<AdminPackage | null>(null);
  const packages = useQuery(adminPackagesQuery(status));
  const showToast = useToast();
  const queryClient = useQueryClient();
  const reload = () => queryClient.invalidateQueries({ queryKey: adminPackagesKey });

  const change = useMutation({
    mutationFn: ({ target, next }: { target: AdminPackage; next: Status }) =>
      getApi().request("patch", "/admin/packages/{id}/status", {
        path: { id: target.id },
        body: { status: next },
      }),
    onSuccess: (saved) => {
      showToast("success", saved.status === "HIDDEN" ? `Đã ẩn ${saved.name}.` : `${saved.name} đã bán trở lại.`);
    },
    onError: (error) => showToast("error", describeError(error)),
    // Lỗi cũng tải lại: gói có thể đã bị người khác đổi.
    onSettled: async () => {
      setHiding(null);
      await reload();
    },
  });

  const create = (
    <Button onClick={() => setForm({ editing: null })}>
      <Plus aria-hidden className="size-5" />
      Tạo gói
    </Button>
  );

  return (
    <Page title="Gói tập">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div role="group" aria-label="Lọc theo trạng thái" className="flex flex-wrap gap-2">
          {filters.map((filter) => (
            <button
              key={filter.label}
              type="button"
              aria-pressed={filter.status === status}
              onClick={() => setStatus(filter.status)}
              className={cn(
                "min-h-12 cursor-pointer rounded-full border px-4 type-body-m-strong",
                filter.status === status
                  ? "border-brand-indicator bg-brand-subtle text-text-brand"
                  : "border-border-strong bg-bg-surface",
              )}
            >
              {filter.label}
            </button>
          ))}
        </div>
        {create}
      </div>
      {packages.data ? (
        packages.data.length > 0 ? (
          <PackageTable
            packages={packages.data}
            busyId={change.isPending ? change.variables.target.id : null}
            onEdit={(editing) => setForm({ editing })}
            onHide={setHiding}
            onShow={(target) => change.mutate({ target, next: "ACTIVE" })}
          />
        ) : (
          <EmptyState
            icon={Package}
            title={status ? "Không có gói nào ở trạng thái này" : "Chưa có gói tập"}
            description={
              status ? "Hãy chọn trạng thái khác để xem các gói còn lại." : "Hãy tạo gói đầu tiên để hội viên đăng ký."
            }
          />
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
      {form && (
        <PackageDialog
          editing={form.editing}
          onClose={() => setForm(null)}
          onSaved={async (saved) => {
            setForm(null);
            showToast("success", form.editing ? `Đã lưu ${saved.name}.` : `Đã tạo ${saved.name}.`);
            await reload();
          }}
        />
      )}
      <Dialog
        open={hiding !== null}
        onOpenChange={(open) => !open && !change.isPending && setHiding(null)}
        title={`Ẩn ${hiding?.name ?? "gói"}?`}
        description="Hội viên sẽ không thấy và không đăng ký được gói này nữa. Người đang dùng không bị ảnh hưởng."
        actions={
          <>
            <Button variant="secondary" disabled={change.isPending} onClick={() => setHiding(null)}>
              Giữ lại
            </Button>
            <Button
              variant="danger"
              loading={change.isPending}
              onClick={() => hiding && change.mutate({ target: hiding, next: "HIDDEN" })}
            >
              Ẩn gói
            </Button>
          </>
        }
      />
    </Page>
  );
}

function PackageTable({
  packages,
  busyId,
  onEdit,
  onHide,
  onShow,
}: {
  packages: AdminPackage[];
  busyId: number | null;
  onEdit: (target: AdminPackage) => void;
  onHide: (target: AdminPackage) => void;
  onShow: (target: AdminPackage) => void;
}) {
  const cell = "px-4 py-3 whitespace-nowrap";
  return (
    // Màn hẹp thì cuộn ngang trong khung; nhận tiêu điểm để cuộn được bằng bàn phím.
    <div
      role="region"
      aria-label="Danh sách gói tập"
      tabIndex={0}
      className="overflow-x-auto rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
    >
      <table className="w-full min-w-220 text-left">
        <thead className="bg-bg-surface-muted type-body-m-strong text-text-secondary">
          <tr>
            {["Tên gói", "Thời hạn", "Giá", "Kèm PT", "Đang bán", "Hội viên đang dùng"].map((heading) => (
              <th key={heading} scope="col" className={cell}>
                {heading}
              </th>
            ))}
            <th scope="col" className={cell}>
              <span className="sr-only">Thao tác</span>
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-border-default">
          {packages.map((item) => (
            <tr key={item.id}>
              <th scope="row" className={cn(cell, "max-w-80 min-w-40 type-body-m-strong break-words whitespace-normal")}>
                {item.name}
              </th>
              <td className={cell}>{formatNumber(item.durationDays)} ngày</td>
              <td className={cell}>{formatMoney(item.price)}</td>
              <td className={cell}>{item.ptSessionCount > 0 ? `${item.ptSessionCount} buổi` : "Không"}</td>
              <td className={cell}>
                {item.status === "ACTIVE" ? (
                  <StatusBadge status="active">Đang bán</StatusBadge>
                ) : (
                  <StatusBadge status="neutral">Đã ẩn</StatusBadge>
                )}
              </td>
              <td className={cell}>{formatNumber(item.activeMemberCount)}</td>
              <td className={cn(cell, "text-right")}>
                <Button variant="ghost" aria-label={`Sửa ${item.name}`} onClick={() => onEdit(item)}>
                  Sửa
                </Button>
                {item.status === "ACTIVE" ? (
                  <Button variant="ghost" aria-label={`Ẩn ${item.name}`} onClick={() => onHide(item)}>
                    Ẩn
                  </Button>
                ) : (
                  <Button
                    variant="ghost"
                    aria-label={`Bán lại ${item.name}`}
                    loading={busyId === item.id}
                    onClick={() => onShow(item)}
                  >
                    Bán lại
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

const FORM_ID = "goi-tap";

function PackageDialog({
  editing,
  onClose,
  onSaved,
}: {
  editing: AdminPackage | null;
  onClose: () => void;
  onSaved: (saved: AdminPackage) => Promise<void>;
}) {
  const [values, setValues] = useState(() => toPackageForm(editing));
  const { errors, failure, submitting, run } = useFormSubmit(PACKAGE_FIELDS);
  const price = parseWhole(values.price);

  const bind = (name: PackageField) => ({
    name,
    value: values[name],
    onChange: (event: { target: { value: string } }) =>
      setValues((current) => ({ ...current, [name]: event.target.value })),
    error: errors.fields[name],
  });

  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={editing ? "Sửa gói tập" : "Tạo gói tập"}
      description={
        editing
          ? "Không đổi giá của gói đã bán: hội viên đã đăng ký giữ nguyên giá, thời hạn và số buổi PT."
          : "Gói mới được bán ngay sau khi tạo."
      }
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" form={FORM_ID} loading={submitting}>
            {editing ? "Lưu gói" : "Tạo gói"}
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
            const parsed = toPackageRequest(values);
            if ("errors" in parsed) {
              return parsed.errors;
            }
            const saved = editing
              ? await getApi().request("put", "/admin/packages/{id}", {
                  path: { id: editing.id },
                  body: parsed.request,
                })
              : await getApi().request("post", "/admin/packages", { body: parsed.request });
            await onSaved(saved);
          })
        }
      >
        {errors.message && (
          <FormError message={errors.message} traceId={failure instanceof ApiError ? failure.traceId : null} />
        )}
        <TextField label="Tên gói" autoComplete="off" {...bind("name")} />
        <TextArea label="Mô tả" helper="Không bắt buộc, hội viên đọc trước khi đăng ký" {...bind("description")} />
        <div className="grid gap-4 sm:grid-cols-2">
          <TextField label="Thời hạn (ngày)" inputMode="numeric" autoComplete="off" {...bind("durationDays")} />
          <TextField
            label="Giá (đồng)"
            inputMode="numeric"
            autoComplete="off"
            helper={price ? formatMoney(price) : "Ví dụ 1.500.000"}
            {...bind("price")}
          />
          <TextField
            label="Số buổi PT"
            inputMode="numeric"
            autoComplete="off"
            helper="Nhập 0 nếu gói không kèm PT"
            {...bind("ptSessionCount")}
          />
          <TextField
            label="Số ngày bảo lưu tối đa"
            inputMode="numeric"
            autoComplete="off"
            helper="Nhập 0 nếu không cho bảo lưu"
            {...bind("maxFreezeDays")}
          />
        </div>
      </form>
    </Dialog>
  );
}
