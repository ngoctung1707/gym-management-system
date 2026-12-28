package com.gym.membership.api;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Null;

/** @param preferredTrainerId chưa nhận: danh sách PT có từ T1-04 */
record RegisterMembershipRequest(
        @NotNull(message = "Bắt buộc") Long packageId,
        @Null(message = "Chưa chọn được huấn luyện viên") Long preferredTrainerId) {
}
