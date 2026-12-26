package com.gym.identity.application;

import com.gym.config.RealTime;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Sai mật khẩu 5 lần trong 15 phút thì tạm chặn, tính chung đăng nhập và đổi mật khẩu. Đếm theo tài khoản, không
 * theo IP: mọi yêu cầu từ web đều đi qua Next.js.
 *
 * <p>Nằm trong bộ nhớ, khởi động lại thì đếm lại từ đầu.
 */
@Component
class LoginLimiter {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(15);

    /** Định danh không tồn tại thì ai cũng bịa ra được: bỏ bớt mục cũ nhất để không đầy bộ nhớ. */
    private static final int MAX_UNKNOWN = 10_000;

    private final RealTime realTime;
    private final Map<Long, Deque<Instant>> users = new HashMap<>();
    private final Map<String, Deque<Instant>> unknown = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Deque<Instant>> eldest) {
            return size() > MAX_UNKNOWN;
        }
    };

    LoginLimiter(RealTime realTime) {
        this.realTime = realTime;
    }

    /**
     * Ghi trước một lần sai rồi mới kiểm tra mật khẩu, để nhiều yêu cầu cùng lúc không vượt được giới hạn. Mật khẩu đúng
     * thì gọi {@link #reset} hoặc {@link #release}.
     *
     * @param userId {@code null} nếu định danh không tồn tại
     * @param identifier chỉ dùng khi {@code userId} là {@code null}
     * @return {@code false} nếu đang bị chặn
     */
    synchronized boolean tryAcquire(Long userId, String identifier) {
        Instant now = realTime.now();
        Deque<Instant> failures = userId == null
                ? unknown.computeIfAbsent(identifier, key -> new ArrayDeque<>())
                : users.computeIfAbsent(userId, key -> new ArrayDeque<>());
        while (!failures.isEmpty() && !failures.peekFirst().plus(WINDOW).isAfter(now)) {
            failures.removeFirst();
        }
        if (failures.size() >= MAX_FAILURES) {
            return false;
        }
        failures.addLast(now);
        return true;
    }

    /** Đăng nhập hoặc đổi mật khẩu thành công. */
    synchronized void reset(Long userId) {
        users.remove(userId);
    }

    /** Mật khẩu đúng nhưng tài khoản không được đăng nhập: không tính là một lần sai. */
    synchronized void release(Long userId) {
        Deque<Instant> failures = users.get(userId);
        if (failures != null) {
            failures.pollLast();
        }
    }
}
