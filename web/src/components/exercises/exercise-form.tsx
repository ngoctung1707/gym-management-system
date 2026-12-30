"use client";

import { useQuery } from "@tanstack/react-query";
import { type SyntheticEvent, useCallback, useEffect, useRef, useState } from "react";
import { Button } from "@/components/ui/button";
import { CheckboxGroup } from "@/components/ui/checkbox-group";
import { Choices } from "@/components/ui/choices";
import { Dialog } from "@/components/ui/dialog";
import { FormError } from "@/components/ui/form-error";
import { BlockSkeleton } from "@/components/ui/skeleton";
import { ErrorState } from "@/components/ui/state-block";
import { SelectField, TextArea, TextField } from "@/components/ui/text-field";
import { ApiError, describeError, getApi, type Schemas } from "@/lib/api";
import {
  categoryText,
  duplicatesIn,
  equipmentQuery,
  EXERCISE_FIELDS,
  type ExerciseField,
  type ExerciseForm,
  type ExerciseRef,
  impactText,
  isStale,
  levelText,
  type ManagedExercise,
  measurementText,
  mechanicText,
  muscleGroupsQuery,
  optionsOf,
  regionText,
  toExerciseContent,
  toExerciseForm,
} from "@/lib/exercises";
import { useFormSubmit } from "@/lib/use-form-submit";
import { DuplicateLinks } from "./duplicate-links";
import { ExerciseImage, UploadedVideo } from "./exercise-media";
import { MediaField } from "./media-field";

interface DialogProps {
  /** `null` là đăng bài mới. */
  editing: ManagedExercise | null;
  /** Admin: đăng là công khai ngay, không có bản nháp. */
  reviewer: boolean;
  onClose: () => void;
  onSaved: (saved: ManagedExercise) => Promise<void> | void;
}

const titleOf = (editing: ManagedExercise | null) => (editing ? "Sửa bài tập" : "Tạo bài tập");

/** Biểu mẫu dùng chung của AD-16 và TP-06. */
export function ExerciseFormDialog(props: DialogProps) {
  const muscles = useQuery(muscleGroupsQuery);
  const equipment = useQuery(equipmentQuery);
  if (muscles.data && equipment.data) {
    return <FormDialog {...props} muscles={muscles.data} equipment={equipment.data} />;
  }
  const failed = [muscles, equipment].find(({ isError }) => isError);
  return (
    <Dialog
      open
      wide
      onOpenChange={(open) => !open && props.onClose()}
      title={titleOf(props.editing)}
      actions={
        <Button variant="secondary" onClick={props.onClose}>
          Đóng
        </Button>
      }
    >
      {failed ? (
        <ErrorState
          title="Chưa tải được danh mục"
          error={failed.error}
          onRetry={() => void Promise.all([muscles.refetch(), equipment.refetch()])}
          retrying={muscles.isFetching || equipment.isFetching}
          showTraceId={props.reviewer}
        />
      ) : (
        <BlockSkeleton label="Đang tải danh mục" />
      )}
    </Dialog>
  );
}

const FORM_ID = "bai-tap";
const toOptions = (items: readonly { id: number; name: string }[]) =>
  items.map(({ id, name }) => ({ value: id, label: name }));

function FormDialog({
  editing,
  reviewer,
  muscles,
  equipment,
  onClose,
  onSaved,
}: DialogProps & { muscles: Schemas["MuscleGroup"][]; equipment: Schemas["Equipment"][] }) {
  const [initial] = useState(() => toExerciseForm(editing, equipment));
  const [values, setValues] = useState(initial);
  const [uploading, setUploading] = useState<ReadonlySet<string>>(new Set());
  const [duplicates, setDuplicates] = useState<ExerciseRef[] | null>(null);
  const [confirmed, setConfirmed] = useState(false);
  const [sendForReview, setSendForReview] = useState(false);
  const [discarding, setDiscarding] = useState(false);
  const { errors, failure, submitting, run } = useFormSubmit(EXERCISE_FIELDS);

  const set = <Key extends keyof ExerciseForm>(key: Key, value: ExerciseForm[Key]) =>
    setValues((current) => ({ ...current, [key]: value }));
  const setName = (key: "name" | "nameVi", value: string) => {
    set(key, value);
    // Xác nhận chỉ đúng với tên đã cảnh báo.
    setDuplicates(null);
    setConfirmed(false);
  };
  const uploadingChange = useCallback(
    (kind: string, active: boolean) =>
      setUploading((current) => {
        if (current.has(kind) === active) {
          return current;
        }
        const next = new Set(current);
        if (active) next.add(kind);
        else next.delete(kind);
        return next;
      }),
    [],
  );
  const imageUploading = useCallback((active: boolean) => uploadingChange("image", active), [uploadingChange]);
  const videoUploading = useCallback((active: boolean) => uploadingChange("video", active), [uploadingChange]);

  const changed = uploading.size > 0 || JSON.stringify(values) !== JSON.stringify(initial);
  const close = () => {
    if (submitting) return;
    if (changed) setDiscarding(true);
    else onClose();
  };

  // Bài đang chờ duyệt chỉ có một cách lưu: sửa xong vẫn chờ duyệt.
  const mayDraft = !reviewer && (editing === null || editing.status === "DRAFT");
  const removed = editing?.detail.summary.equipmentNames.filter((name) => !equipment.some((item) => item.name === name));

  async function save(submit: boolean): Promise<Partial<Record<ExerciseField, string>> | void> {
    const parsed = toExerciseContent(values);
    if ("errors" in parsed) {
      return parsed.errors;
    }
    if (uploading.size > 0) {
      return { [uploading.has("image") ? "imagePath" : "videoUrl"]: "Hãy đợi tệp tải lên xong rồi lưu" };
    }
    const body: Schemas["ExerciseRequest"] = {
      ...parsed.content,
      submit,
      confirmDuplicateName: confirmed,
      // Phải gửi nguyên chữ đã nhận: `Date` chỉ giữ tới mili giây.
      submittedAt: editing?.status === "PENDING_REVIEW" ? editing.submittedAt : null,
    };
    try {
      await onSaved(
        editing
          ? await getApi().request("put", "/exercises/{id}", { path: { id: editing.detail.summary.id }, body })
          : await getApi().request("post", "/exercises", { body }),
      );
    } catch (error) {
      const found = duplicatesIn(error);
      if (found) {
        setDuplicates(found);
        return;
      }
      if (error instanceof ApiError && error.code === "VIDEO_INVALID") {
        return { videoUrl: describeError(error) };
      }
      throw error;
    }
  }

  function submit(event: SyntheticEvent<HTMLFormElement>) {
    const { submitter } = event.nativeEvent as SubmitEvent;
    const send = submitter instanceof HTMLButtonElement && submitter.value === "review";
    setSendForReview(send);
    void run(event, () => save(send));
  }

  const select = <Key extends "category" | "mechanic" | "difficulty" | "impactLevel" | "measurementType">(key: Key) => ({
    name: key,
    value: values[key],
    error: errors.fields[key],
    onChange: (value: ExerciseForm[Key]) => set(key, value),
  });

  return (
    <>
      <Dialog
        open
        wide
        onOpenChange={(open) => !open && close()}
        title={titleOf(editing)}
        description={
          reviewer
            ? editing
              ? "Sửa xong bài giữ nguyên trạng thái."
              : "Bài của Admin hiện ngay trong thư viện của hội viên."
            : editing?.status === "PENDING_REVIEW"
              ? "Bài đang chờ duyệt. Lưu thay đổi thì bài xuống cuối hàng chờ."
              : "Admin duyệt xong thì bài mới hiện trong thư viện của hội viên."
        }
        actions={
          <>
            <Button variant="secondary" disabled={submitting} onClick={close}>
              Đóng
            </Button>
            {mayDraft ? (
              <>
                <Button
                  type="submit"
                  form={FORM_ID}
                  variant="secondary"
                  disabled={submitting && sendForReview}
                  loading={submitting && !sendForReview}
                >
                  Lưu nháp
                </Button>
                <Button
                  type="submit"
                  form={FORM_ID}
                  value="review"
                  disabled={submitting && !sendForReview}
                  loading={submitting && sendForReview}
                >
                  Gửi duyệt
                </Button>
              </>
            ) : (
              <Button type="submit" form={FORM_ID} loading={submitting}>
                {editing ? "Lưu thay đổi" : "Đăng bài"}
              </Button>
            )}
          </>
        }
      >
        <form id={FORM_ID} noValidate className="flex flex-col gap-5" onSubmit={submit}>
          {errors.message && (
            <FormError
              message={
                isStale(failure)
                  ? "Bài vừa được người khác sửa hoặc đổi trạng thái. Hãy chép lại phần đang nhập, đóng rồi mở lại bài."
                  : errors.message
              }
              traceId={reviewer && failure instanceof ApiError ? failure.traceId : null}
            />
          )}
          {editing && editing.status === "DRAFT" && editing.reviewNote && (
            <p className="rounded-md bg-status-pending-bg px-4 py-3 break-words">
              <span className="type-body-m-strong">Lý do trả lại:</span> {editing.reviewNote}
            </p>
          )}
          <div className="grid gap-4 sm:grid-cols-2">
            <TextField
              label="Tên tiếng Anh"
              name="name"
              autoComplete="off"
              value={values.name}
              onChange={(event) => setName("name", event.target.value)}
              error={errors.fields.name}
            />
            <TextField
              label="Tên tiếng Việt"
              name="nameVi"
              autoComplete="off"
              value={values.nameVi}
              onChange={(event) => setName("nameVi", event.target.value)}
              error={errors.fields.nameVi}
            />
          </div>
          {duplicates && <DuplicateWarning items={duplicates} confirmed={confirmed} onConfirm={setConfirmed} />}
          <div className="grid gap-4 sm:grid-cols-2">
            <SelectField label="Loại bài" placeholder="Chọn loại bài" options={optionsOf(categoryText)} {...select("category")} />
            <SelectField
              label="Loại động tác"
              placeholder={values.category === "STRENGTH" ? "Chọn loại động tác" : "Không áp dụng"}
              helper={values.category === "STRENGTH" ? undefined : "Chỉ bắt buộc với bài sức mạnh"}
              options={optionsOf(mechanicText)}
              {...select("mechanic")}
            />
            <SelectField label="Độ khó" placeholder="Chọn độ khó" options={optionsOf(levelText)} {...select("difficulty")} />
            <SelectField label="Mức va đập" placeholder="Chọn mức va đập" options={optionsOf(impactText)} {...select("impactLevel")} />
            <SelectField label="Cách ghi" placeholder="Chọn cách ghi" options={optionsOf(measurementText)} {...select("measurementType")} />
            <label className="flex min-h-12 cursor-pointer items-center gap-3 self-end">
              <input
                type="checkbox"
                checked={values.perSide}
                onChange={(event) => set("perSide", event.target.checked)}
                className="size-5 accent-brand-primary"
              />
              Số lần hoặc thời gian tính cho mỗi bên
            </label>
          </div>
          <CheckboxGroup
            legend="Cơ chính"
            name="primaryMuscleIds"
            options={toOptions(muscles)}
            values={values.primaryMuscleIds}
            error={errors.fields.primaryMuscleIds}
            onChange={(primaryMuscleIds) =>
              setValues((current) => ({
                ...current,
                primaryMuscleIds,
                secondaryMuscleIds: current.secondaryMuscleIds.filter((id) => !primaryMuscleIds.includes(id)),
              }))
            }
          />
          <CheckboxGroup
            legend="Cơ phụ"
            name="secondaryMuscleIds"
            helper="Không bắt buộc. Nhóm đã là cơ chính thì không chọn được ở đây"
            options={toOptions(muscles)}
            values={values.secondaryMuscleIds}
            disabledValues={values.primaryMuscleIds}
            error={errors.fields.secondaryMuscleIds}
            onChange={(ids) => set("secondaryMuscleIds", ids)}
          />
          <CheckboxGroup
            legend="Thiết bị"
            name="equipmentIds"
            helper={
              removed?.length
                ? `${removed.join(", ")} không còn trong danh mục, lưu lại thì bài không còn gắn thiết bị này`
                : "Để trống nếu bài không cần thiết bị"
            }
            options={toOptions(equipment)}
            values={values.equipmentIds}
            error={errors.fields.equipmentIds}
            onChange={(ids) => set("equipmentIds", ids)}
          />
          <CheckboxGroup
            legend="Chống chỉ định khi đau hoặc chấn thương"
            name="contraindications"
            helper="Hệ thống không tự xếp bài này cho hội viên khai đau ở vùng đã chọn"
            options={optionsOf(regionText)}
            values={values.contraindications}
            error={errors.fields.contraindications}
            onChange={(regions) => set("contraindications", regions)}
          />
          <TextArea
            label="Hướng dẫn"
            name="instructions"
            rows={6}
            helper="Tư thế chuẩn bị, các bước thực hiện, lỗi hay gặp"
            value={values.instructions}
            onChange={(event) => set("instructions", event.target.value)}
            error={errors.fields.instructions}
          />
          <MediaField
            kind="image"
            name="imagePath"
            label="Ảnh minh họa"
            helper="Không bắt buộc. JPEG hoặc PNG, tối đa 5 MB. Ảnh chụp bằng điện thoại có thể kèm vị trí chụp"
            error={errors.fields.imagePath}
            value={values.image}
            onChange={(file) => set("image", file)}
            onUploading={imageUploading}
            preview={({ url }) => <ExerciseImage url={url} name={values.name} />}
          />
          <Choices
            legend="Video hướng dẫn"
            options={[
              { value: "NONE", label: "Chưa có video" },
              { value: "YOUTUBE", label: "Liên kết YouTube" },
              { value: "UPLOAD", label: "Tải tệp lên", detail: "Hội viên phải mở trình duyệt để xem" },
            ]}
            value={values.videoSource ?? "NONE"}
            onChange={(source) => set("videoSource", source === "NONE" ? null : source)}
          />
          {values.videoSource === "YOUTUBE" && (
            <TextField
              label="Liên kết YouTube"
              name="videoUrl"
              type="url"
              autoComplete="off"
              placeholder="https://www.youtube.com/watch?v=…"
              value={values.youtubeUrl}
              onChange={(event) => set("youtubeUrl", event.target.value)}
              error={errors.fields.videoUrl}
            />
          )}
          {values.videoSource === "UPLOAD" && (
            <MediaField
              kind="video"
              name="videoUrl"
              label="Tệp video"
              helper="MP4, tối đa 100 MB. Tải xong hãy phát thử trước khi lưu"
              error={errors.fields.videoUrl}
              value={values.videoFile}
              onChange={(file) => set("videoFile", file)}
              onUploading={videoUploading}
              preview={({ url }) => <UploadedVideo url={url} name={values.name} />}
            />
          )}
        </form>
      </Dialog>
      {discarding && (
        <Dialog
          open
          onOpenChange={(open) => !open && setDiscarding(false)}
          title="Bỏ phần đang nhập?"
          description="Những gì chưa lưu sẽ mất."
          actions={
            <>
              <Button variant="secondary" onClick={() => setDiscarding(false)}>
                Nhập tiếp
              </Button>
              <Button variant="danger" onClick={onClose}>
                Bỏ thay đổi
              </Button>
            </>
          }
        />
      )}
    </>
  );
}

function DuplicateWarning({
  items,
  confirmed,
  onConfirm,
}: {
  items: ExerciseRef[];
  confirmed: boolean;
  onConfirm: (confirmed: boolean) => void;
}) {
  const checkbox = useRef<HTMLInputElement>(null);
  // Cảnh báo có thể nằm ngoài phần đang nhìn thấy.
  useEffect(() => checkbox.current?.focus(), []);
  return (
    <div role="alert" className="rounded-md bg-status-pending-bg px-4 py-3">
      <p className="type-body-m-strong">Đã có bài trùng tên. Hãy xem lại trước khi đăng thêm.</p>
      <DuplicateLinks items={items} />
      <label className="flex min-h-12 cursor-pointer items-center gap-3">
        <input
          ref={checkbox}
          type="checkbox"
          checked={confirmed}
          onChange={(event) => onConfirm(event.target.checked)}
          className="size-5 accent-brand-primary"
        />
        Đây là bài khác, vẫn dùng tên này
      </label>
    </div>
  );
}
