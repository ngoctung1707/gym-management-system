package com.gym.profile.domain;

/**
 * Phần hồ sơ Admin sửa được, đã kiểm tra giới hạn ở tầng api.
 *
 * @param maxMembers số học viên phụ trách tối đa. Giảm xuống dưới số hiện có thì chỉ không nhận thêm
 * @param isPublic hiện trên trang giới thiệu
 */
public record TrainerDetails(
        String bio,
        String specialties,
        String certificates,
        Integer experienceYears,
        int maxMembers,
        boolean isPublic) {
}
