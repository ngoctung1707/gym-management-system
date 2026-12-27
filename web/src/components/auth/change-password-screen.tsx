"use client";

import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/form-error";
import { TextField } from "@/components/ui/text-field";
import { useToast } from "@/components/ui/toast";
import { ApiError, getApi } from "@/lib/api";
import { useUser } from "@/lib/auth/auth-provider";
import { newPasswordError, PASSWORD_HINT } from "@/lib/auth/password-rules";
import { useFormSubmit } from "@/lib/use-form-submit";
import { AuthCard } from "./auth-card";
import { AuthGate } from "./auth-gate";
import { LogoutButton } from "./logout-button";

export function ChangePasswordScreen() {
  return (
    <AuthGate area="password">
      <ChangePasswordForm />
    </AuthGate>
  );
}

const FIELDS = ["currentPassword", "newPassword", "confirmPassword"] as const;

function ChangePasswordForm() {
  const user = useUser();
  const showToast = useToast();
  const { errors, submitting, run } = useFormSubmit(FIELDS);
  const isTrainer = user.role === "TRAINER";
  return (
    <AuthCard
      title="Đặt mật khẩu của bạn"
      description={`${isTrainer ? "Tài khoản do chủ phòng tập tạo. " : ""}Bạn đang dùng mật khẩu tạm, hãy đổi sang mật khẩu của riêng bạn để tiếp tục.`}
    >
      <form
        noValidate
        className="flex flex-col gap-5"
        onSubmit={(event) => {
          const data = new FormData(event.currentTarget);
          const [currentPassword, newPassword, confirmPassword] = FIELDS.map((name) => String(data.get(name)));
          return run(event, async () => {
            const invalid = {
              currentPassword: currentPassword ? undefined : "Hãy nhập mật khẩu tạm",
              newPassword: newPasswordError(newPassword, currentPassword),
              confirmPassword: confirmPassword === newPassword ? undefined : "Hai lần nhập chưa giống nhau",
            };
            if (Object.values(invalid).some(Boolean)) {
              return invalid;
            }
            try {
              await getApi().changePassword({ currentPassword, newPassword });
            } catch (error) {
              if (error instanceof ApiError && error.code === "CURRENT_PASSWORD_WRONG") {
                return { currentPassword: "Mật khẩu tạm không đúng" };
              }
              throw error;
            }
            showToast("success", "Đã đổi mật khẩu. Các thiết bị khác cần đăng nhập lại.");
          });
        }}
      >
        {errors.message && <FormError message={errors.message} />}
        <TextField
          label="Mật khẩu tạm"
          name="currentPassword"
          type="password"
          autoComplete="current-password"
          error={errors.fields.currentPassword}
        />
        <TextField
          label="Mật khẩu mới"
          name="newPassword"
          type="password"
          autoComplete="new-password"
          helper={PASSWORD_HINT}
          error={errors.fields.newPassword}
        />
        <TextField
          label="Nhập lại mật khẩu mới"
          name="confirmPassword"
          type="password"
          autoComplete="new-password"
          error={errors.fields.confirmPassword}
        />
        <Button type="submit" loading={submitting}>
          {isTrainer ? "Lưu và vào Trainer Portal" : "Lưu và vào trang quản trị"}
        </Button>
      </form>
      <LogoutButton variant="ghost" />
    </AuthCard>
  );
}
