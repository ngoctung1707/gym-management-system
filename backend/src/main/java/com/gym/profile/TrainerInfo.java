package com.gym.profile;

/**
 * @param isPublic hiện trên trang giới thiệu, hội viên chọn được làm người mong muốn
 * @param active tài khoản không bị khóa
 */
public record TrainerInfo(
        long trainerId,
        long userId,
        String fullName,
        String specialties,
        int maxMembers,
        boolean isPublic,
        boolean active) {
}
