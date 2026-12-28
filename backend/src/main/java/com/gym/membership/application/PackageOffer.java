package com.gym.membership.application;

import java.time.LocalDate;

/**
 * Gói đang bán, theo góc nhìn của người đang xem.
 *
 * @param expectedStartDate ngày bắt đầu nếu mua hôm nay; {@code null} khi chưa đăng nhập, không phải hội viên, hoặc đã có
 *         gói nối tiếp nên chưa mua được
 */
public record PackageOffer(PackageView membershipPackage, LocalDate expectedStartDate, LocalDate expectedEndDate) {
}
