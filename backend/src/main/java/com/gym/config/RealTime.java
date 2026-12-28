package com.gym.config;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.stereotype.Component;

/**
 * Giờ thật, không đổi khi đang giả lập giờ. Nơi duy nhất đọc đồng hồ của máy.
 *
 * <p>Mã nghiệp vụ dùng {@link Clock}. Chỉ phần phải khớp với bên ngoài hoặc không được hỏng khi tua giờ mới dùng lớp
 * này: phiên đăng nhập, giới hạn đăng nhập, mã xác thực, VNPay và các mốc đối soát. Danh sách lớp được phép nằm trong
 * {@code ModuleBoundaryTests}.
 */
@Component
public class RealTime {

    private final Clock system = Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));

    public Instant now() {
        return system.instant();
    }

    /** Đồng hồ theo giờ Việt Nam bất kể múi giờ của máy. */
    public Clock clock() {
        return system;
    }
}
