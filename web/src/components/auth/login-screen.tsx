"use client";

import { Button } from "@/components/ui/button";
import { FormError } from "@/components/ui/form-error";
import { TextField } from "@/components/ui/text-field";
import { useAuth } from "@/lib/auth/auth-provider";
import { useFormSubmit } from "@/lib/use-form-submit";
import { AuthCard } from "./auth-card";
import { AuthGate } from "./auth-gate";
import { LogoutButton } from "./logout-button";

export function LoginScreen() {
  return (
    <AuthGate area="guest">
      <Content />
    </AuthGate>
  );
}

function Content() {
  const { state } = useAuth();
  return state.status === "signedIn" ? <UseMobileApp /> : <LoginForm />;
}

function UseMobileApp() {
  return (
    <AuthCard
      title="Mời bạn dùng ứng dụng"
      description="Tài khoản hội viên dùng ứng dụng trên điện thoại. Trang web này dành cho chủ phòng tập và huấn luyện viên."
    >
      <LogoutButton />
    </AuthCard>
  );
}

const FIELDS = ["identifier", "password"] as const;

function LoginForm() {
  const { login } = useAuth();
  const { errors, submitting, run } = useFormSubmit(FIELDS);
  return (
    <AuthCard title="Đăng nhập" description="Dành cho chủ phòng tập và huấn luyện viên">
      <form
        noValidate
        className="flex flex-col gap-5"
        onSubmit={(event) => {
          const data = new FormData(event.currentTarget);
          const identifier = String(data.get("identifier")).trim();
          const password = String(data.get("password"));
          return run(event, async () => {
            if (!identifier || !password) {
              return {
                ...(!identifier && { identifier: "Hãy nhập email hoặc số điện thoại" }),
                ...(!password && { password: "Hãy nhập mật khẩu" }),
              };
            }
            await login({ identifier, password });
          });
        }}
      >
        {errors.message && <FormError message={errors.message} />}
        <TextField
          label="Email hoặc số điện thoại"
          name="identifier"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          maxLength={160}
          error={errors.fields.identifier}
        />
        <TextField
          label="Mật khẩu"
          name="password"
          type="password"
          autoComplete="current-password"
          error={errors.fields.password}
        />
        <Button type="submit" loading={submitting}>
          Đăng nhập
        </Button>
      </form>
    </AuthCard>
  );
}
