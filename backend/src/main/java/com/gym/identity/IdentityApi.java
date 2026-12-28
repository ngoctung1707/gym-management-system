package com.gym.identity;

/** Phần của module {@code identity} cho module khác gọi. */
public interface IdentityApi {

    /**
     * Tài khoản đang được phục vụ: đã xác thực và không bị khóa. Gồm cả hội viên 16–17 tuổi không có quyền đăng nhập
     * (BR-49).
     */
    boolean isInService(long userId);
}
