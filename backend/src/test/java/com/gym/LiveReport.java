package com.gym;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.text.Normalizer;
import java.time.Duration;
import java.util.concurrent.Callable;

/** Dùng cho nhóm {@code live}. Chỉ in chữ không dấu vì Windows PowerShell hiện sai tiếng Việt. */
public final class LiveReport {

    private LiveReport() {
    }

    /** Thiếu biến thì bỏ qua kiểm thử, không báo đạt. */
    public static String env(String name) {
        String value = System.getenv(name);
        assumeTrue(value != null && !value.isBlank(), "Thiếu " + name);
        return value;
    }

    public static <T> T measure(String name, Callable<T> action) throws Exception {
        long started = System.nanoTime();
        try {
            T result = action.call();
            print(name + ": DAT sau " + Duration.ofNanos(System.nanoTime() - started).toMillis() + " ms");
            return result;
        } catch (Exception | AssertionError e) {
            print(name + ": CHUA DAT sau " + Duration.ofNanos(System.nanoTime() - started).toMillis() + " ms. "
                    + e.getMessage());
            throw e;
        }
    }

    /** Script lọc theo {@code [live]}, phần còn lại của Maven không hiện ra. */
    public static void print(String line) {
        String plain = Normalizer.normalize(line, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('đ', 'd').replace('Đ', 'D').replaceAll("\\s+", " ");
        System.out.println("[live] " + plain);
    }
}
