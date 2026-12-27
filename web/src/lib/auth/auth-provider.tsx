"use client";

import {
  createContext,
  type ReactNode,
  use,
  useCallback,
  useEffect,
  useMemo,
  useState,
  useSyncExternalStore,
} from "react";
import { getApi, type Schemas, type SessionState } from "@/lib/api";

const UNKNOWN: SessionState = { status: "unknown" };

interface Auth {
  state: SessionState;
  /** Tăng khi sang lần đăng nhập khác hoặc đăng xuất: mọi dữ liệu đã tải trước đó là của người khác. */
  generation: number;
  mustChangePassword: boolean;
  /** Vừa bấm đăng xuất: người đăng nhập kế tiếp không được đưa về trang của người trước. */
  loggedOutByUser: boolean;
  restoreError: unknown;
  restoring: boolean;
  restore: () => Promise<void>;
  login: (body: Schemas["LoginRequest"]) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<Auth | null>(null);

const subscribe = (listener: () => void) => getApi().session.subscribe(listener);
const readState = () => getApi().session.state;
const readGeneration = () => getApi().session.credential.generation;

export function AuthProvider({ children }: { children: ReactNode }) {
  const state = useSyncExternalStore(subscribe, readState, () => UNKNOWN);
  const generation = useSyncExternalStore(subscribe, readGeneration, () => 0);
  const [flagged, setFlagged] = useState<SessionState | null>(null);
  const [loggedOutByUser, setLoggedOutByUser] = useState(false);
  const [restoreError, setRestoreError] = useState<unknown>(null);
  const [restoring, setRestoring] = useState(false);

  // Gắn cờ vào đúng phiên đang có: báo nhiều lần vẫn là một, phiên mới sau khi đổi mật khẩu thì cờ tự hết tác dụng.
  useEffect(
    () => getApi().session.onPasswordChangeRequired(() => setFlagged(getApi().session.state)),
    [],
  );

  const restore = useCallback(async () => {
    setRestoring(true);
    try {
      await getApi().restore();
      setRestoreError(null);
    } catch (error) {
      setRestoreError(error);
    } finally {
      setRestoring(false);
    }
  }, []);

  const login = useCallback(async (body: Schemas["LoginRequest"]) => {
    await getApi().login(body);
    setLoggedOutByUser(false);
  }, []);

  const logout = useCallback(async () => {
    setLoggedOutByUser(true);
    try {
      await getApi().logout();
    } catch (error) {
      setLoggedOutByUser(false);
      throw error;
    }
  }, []);

  const mustChangePassword =
    state.status === "signedIn" && (state.user.mustChangePassword || flagged === state);

  const auth = useMemo<Auth>(
    () => ({
      state,
      generation,
      mustChangePassword,
      loggedOutByUser,
      restoreError,
      restoring,
      restore,
      login,
      logout,
    }),
    [state, generation, mustChangePassword, loggedOutByUser, restoreError, restoring, restore, login, logout],
  );
  return <AuthContext value={auth}>{children}</AuthContext>;
}

export function useAuth() {
  const auth = use(AuthContext);
  if (!auth) {
    throw new Error("useAuth() cần nằm trong AuthProvider");
  }
  return auth;
}

/** Người đang đăng nhập. Chỉ dùng bên trong khu vực đã qua `AuthGate`. */
export function useUser() {
  const { state } = useAuth();
  if (state.status !== "signedIn") {
    throw new Error("useUser() chỉ dùng khi đã đăng nhập");
  }
  return state.user;
}
