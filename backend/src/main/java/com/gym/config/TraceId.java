package com.gym.config;

import java.util.UUID;
import org.slf4j.MDC;

/** {@code traceId} có trong mọi dòng log của một yêu cầu HTTP hoặc một lần chạy nền. */
public final class TraceId {

    private static final String KEY = "traceId";

    private TraceId() {
    }

    public static String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** Gắn vào luồng hiện tại cho tới khi đóng. */
    public static Scope open(String traceId) {
        MDC.put(KEY, traceId);
        return () -> MDC.remove(KEY);
    }

    /** Dùng lại {@code traceId} đang có, chưa có thì sinh mới. */
    public static Scope ensure() {
        return MDC.get(KEY) == null ? open(generate()) : () -> { };
    }

    public interface Scope extends AutoCloseable {

        @Override
        void close();
    }
}
