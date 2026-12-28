package com.gym.identity;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Do module {@code profile} cài đặt: tài khoản và hồ sơ hội viên được tạo cùng lúc, nhưng {@code identity} không được phụ
 * thuộc {@code profile}.
 */
public interface MemberProfiles {

    /**
     * Hồ sơ của người tự đăng ký trên ứng dụng. Chạy trong transaction của nơi gọi.
     *
     * @throws com.gym.config.BusinessException {@code UNDER_AGE_APP} khi chưa đủ 18 tuổi tính đến hôm nay (BR-50)
     */
    void createForApp(long userId, Gender gender, LocalDate dateOfBirth);

    /** Xóa hồ sơ của các tài khoản chưa xác thực. Chạy trong transaction của nơi gọi. */
    void deleteUnverified(List<Long> userIds);

    Optional<MemberSummary> find(long userId);
}
