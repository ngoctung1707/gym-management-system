package com.gym.plan.domain;

/**
 * @param planOrder {@code sessionOrder} của buổi mẫu trong kế hoạch
 * @param session {@code id} chỉ dùng để nối các buổi trong cùng kết quả, không phải mã trong CSDL
 */
public record GeneratedSession(int planOrder, WeekSession session) {
}
