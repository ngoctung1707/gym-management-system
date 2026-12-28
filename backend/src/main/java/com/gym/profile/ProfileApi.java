package com.gym.profile;

import java.util.Optional;

/** Phần của module {@code profile} cho module khác gọi. */
public interface ProfileApi {

    /** Trống khi tài khoản không phải hội viên. */
    Optional<Long> findMemberId(long userId);

    Optional<MemberInfo> findMember(long memberId);

    /**
     * Khóa dòng {@code member} tới hết transaction của nơi gọi, để các thao tác trên cùng một hội viên chạy lần lượt. Thứ
     * tự khóa chung của hệ thống ở 01 mục 9: {@code payment}, {@code member}, {@code membership}.
     */
    void lockMember(long memberId);
}
