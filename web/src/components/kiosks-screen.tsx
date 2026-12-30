"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { MonitorSmartphone, Plus } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { Page } from "@/components/shell/page";
import { Button } from "@/components/ui/button";
import { Dialog } from "@/components/ui/dialog";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { EmptyState, ErrorState } from "@/components/ui/state-block";
import { StatusBadge } from "@/components/ui/status-badge";
import { TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, describeError, getApi, type Schemas } from "@/lib/api";
import { cn } from "@/lib/cn";
import { type KioskDevice, kioskDevicesQuery, lastSeenText } from "@/lib/kiosk-devices";
import { useFormSubmit } from "@/lib/use-form-submit";

/** Vào từ AD-04. Figma không có màn này. */
export function KiosksScreen() {
  const [naming, setNaming] = useState<{ editing: KioskDevice | null } | null>(null);
  // Khóa chỉ nằm trong trạng thái của màn, không vào bộ nhớ đệm: đóng hộp thoại là mất.
  const [created, setCreated] = useState<Schemas["KioskDeviceCreated"] | null>(null);
  const [disabling, setDisabling] = useState<KioskDevice | null>(null);
  const devices = useQuery(kioskDevicesQuery);
  const queryClient = useQueryClient();
  const showToast = useToast();
  const reload = () => queryClient.invalidateQueries({ queryKey: kioskDevicesQuery.queryKey });

  const setActive = useMutation({
    mutationFn: ({ id, isActive }: { id: number; isActive: boolean }) =>
      getApi().request("patch", "/admin/kiosk-devices/{id}", { path: { id }, body: { isActive } }),
    onSuccess: ({ name, isActive }) => {
      setDisabling(null);
      showToast("success", isActive ? `Đã bật lại ${name}.` : `Đã vô hiệu hóa ${name}.`);
    },
    onError: (error) => showToast("error", describeError(error)),
    onSettled: reload,
  });

  return (
    <Page title="Thiết bị Kiosk">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <Button asChild variant="ghost">
          <Link href="/admin/check-ins">Về Check-in trực tiếp</Link>
        </Button>
        <div className="flex flex-wrap gap-3">
          <Button asChild variant="secondary">
            {/* Không dùng Link: quy tắc chặn kết nối ra ngoài của Kiosk chỉ có hiệu lực khi tải lại cả trang. */}
            <a href="/kiosk/setup" target="_blank" rel="noreferrer">
              Cài đặt máy này làm Kiosk
            </a>
          </Button>
          <Button onClick={() => setNaming({ editing: null })}>
            <Plus aria-hidden className="size-5" />
            Tạo thiết bị
          </Button>
        </div>
      </div>
      {devices.data ? (
        devices.data.length > 0 ? (
          <DeviceTable
            devices={devices.data}
            busyId={setActive.isPending ? setActive.variables.id : null}
            onRename={(editing) => setNaming({ editing })}
            onDisable={setDisabling}
            onEnable={({ id }) => setActive.mutate({ id, isActive: true })}
          />
        ) : (
          <EmptyState
            icon={MonitorSmartphone}
            title="Chưa có thiết bị nào"
            description="Tạo thiết bị để lấy khóa, rồi dán khóa vào máy đặt ở quầy."
          />
        )
      ) : devices.isError ? (
        <ErrorState
          title="Chưa tải được danh sách thiết bị"
          error={devices.error}
          onRetry={() => void devices.refetch()}
          retrying={devices.isFetching}
          showTraceId
        />
      ) : (
        <BlockSkeleton label="Đang tải danh sách thiết bị" />
      )}
      {naming && (
        <NameDialog
          editing={naming.editing}
          onClose={() => setNaming(null)}
          onRenamed={async (name) => {
            setNaming(null);
            showToast("success", `Đã đổi tên thành ${name}.`);
            await reload();
          }}
          onCreated={async (device) => {
            setNaming(null);
            setCreated(device);
            await reload();
          }}
        />
      )}
      {created && <KeyDialog device={created} onClose={() => setCreated(null)} />}
      {disabling && (
        <Dialog
          open
          onOpenChange={(open) => !open && !setActive.isPending && setDisabling(null)}
          title={`Vô hiệu hóa ${disabling.name}?`}
          description="Máy này không check-in được nữa cho tới khi bật lại. Nhật ký cũ vẫn giữ nguyên."
          actions={
            <>
              <Button variant="secondary" disabled={setActive.isPending} onClick={() => setDisabling(null)}>
                Đóng
              </Button>
              <Button
                variant="danger"
                loading={setActive.isPending}
                onClick={() => setActive.mutate({ id: disabling.id, isActive: false })}
              >
                Vô hiệu hóa
              </Button>
            </>
          }
        />
      )}
    </Page>
  );
}

function DeviceTable({
  devices,
  busyId,
  onRename,
  onDisable,
  onEnable,
}: {
  devices: KioskDevice[];
  busyId: number | null;
  onRename: (device: KioskDevice) => void;
  onDisable: (device: KioskDevice) => void;
  onEnable: (device: KioskDevice) => void;
}) {
  const cell = "px-4 py-3";
  return (
    <div
      role="region"
      aria-label="Danh sách thiết bị"
      tabIndex={0}
      className="overflow-x-auto rounded-lg border border-border-default bg-bg-surface shadow-elevation-1"
    >
      <table className="w-full min-w-180 text-left">
        <thead className="bg-bg-surface-muted type-body-m-strong text-text-secondary">
          <tr>
            {["Thiết bị", "Hoạt động lần cuối", "Trạng thái"].map((heading) => (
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
          {devices.map((device) => (
            <tr key={device.id}>
              <td className={cn(cell, "max-w-80 min-w-48 break-words type-body-m-strong")}>{device.name}</td>
              <td className={cn(cell, "whitespace-nowrap")}>{lastSeenText(device)}</td>
              <td className={cn(cell, "whitespace-nowrap")}>
                {device.isActive ? (
                  <StatusBadge status="active">Đang dùng</StatusBadge>
                ) : (
                  <StatusBadge status="neutral">Đã vô hiệu hóa</StatusBadge>
                )}
              </td>
              <td className={cn(cell, "text-right whitespace-nowrap")}>
                <Button variant="ghost" aria-label={`Đổi tên ${device.name}`} onClick={() => onRename(device)}>
                  Đổi tên
                </Button>
                {device.isActive ? (
                  <Button variant="ghost" aria-label={`Vô hiệu hóa ${device.name}`} onClick={() => onDisable(device)}>
                    Vô hiệu hóa
                  </Button>
                ) : (
                  <Button
                    variant="ghost"
                    aria-label={`Bật lại ${device.name}`}
                    loading={busyId === device.id}
                    onClick={() => onEnable(device)}
                  >
                    Bật lại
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

const FORM_ID = "thiet-bi-kiosk";
const FIELDS = ["name"] as const;

function NameDialog({
  editing,
  onClose,
  onRenamed,
  onCreated,
}: {
  editing: KioskDevice | null;
  onClose: () => void;
  onRenamed: (name: string) => Promise<void>;
  onCreated: (device: Schemas["KioskDeviceCreated"]) => Promise<void>;
}) {
  const [name, setName] = useState(editing?.name ?? "");
  const { errors, failure, submitting, run } = useFormSubmit(FIELDS);
  return (
    <Dialog
      open
      onOpenChange={(open) => !open && !submitting && onClose()}
      title={editing ? "Đổi tên thiết bị" : "Tạo thiết bị Kiosk"}
      description="Tên này hiện trong nhật ký check-in."
      actions={
        <>
          <Button variant="secondary" disabled={submitting} onClick={onClose}>
            Đóng
          </Button>
          <Button type="submit" form={FORM_ID} loading={submitting}>
            {editing ? "Lưu tên" : "Tạo và lấy khóa"}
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
            if (!name.trim()) {
              return { name: "Hãy nhập tên thiết bị" };
            }
            if (editing) {
              const saved = await getApi().request("patch", "/admin/kiosk-devices/{id}", {
                path: { id: editing.id },
                body: { name: name.trim() },
              });
              await onRenamed(saved.name);
            } else {
              await onCreated(await getApi().request("post", "/admin/kiosk-devices", { body: { name: name.trim() } }));
            }
          })
        }
      >
        {errors.message && (
          <FormError message={errors.message} traceId={failure instanceof ApiError ? failure.traceId : null} />
        )}
        <TextField
          label="Tên thiết bị"
          name="name"
          autoComplete="off"
          maxLength={80}
          placeholder="Ví dụ Quầy tầng 1"
          value={name}
          onChange={(event) => setName(event.target.value)}
          error={errors.fields.name}
        />
      </form>
    </Dialog>
  );
}

/** Khóa chỉ hiện ở đây, một lần. Bấm ra ngoài không đóng, để không mất khóa vì lỡ tay. */
function KeyDialog({ device, onClose }: { device: Schemas["KioskDeviceCreated"]; onClose: () => void }) {
  const [copied, setCopied] = useState<boolean | null>(null);
  async function copy() {
    try {
      await navigator.clipboard.writeText(device.apiKey);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  }
  return (
    <Dialog
      open
      onOpenChange={() => {}}
      title={`Khóa của ${device.name}`}
      description="Khóa chỉ hiện một lần. Sao chép rồi dán vào trang cài đặt trên máy ở quầy. Mất khóa thì tạo thiết bị mới."
      actions={
        <>
          <Button variant="secondary" onClick={() => void copy()}>
            Sao chép khóa
          </Button>
          <Button onClick={onClose}>Tôi đã lưu khóa</Button>
        </>
      }
    >
      <TextField
        label="Khóa thiết bị"
        readOnly
        value={device.apiKey}
        onFocus={(event) => event.target.select()}
        autoComplete="off"
      />
      <p role="status" className="text-text-secondary">
        {copied === true && "Đã sao chép."}
        {copied === false && "Trình duyệt không cho sao chép tự động. Hãy bấm vào ô khóa rồi nhấn Ctrl+C."}
      </p>
    </Dialog>
  );
}
