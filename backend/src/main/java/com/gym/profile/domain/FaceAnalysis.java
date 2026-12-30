package com.gym.profile.domain;

/**
 * Kết quả phân tích một ảnh.
 *
 * @param template chỉ có khi {@link Status#OK}
 * @param lowQuality ảnh mờ, tối hoặc mặt quá nhỏ, không đủ để đăng ký
 * @param spoofScore càng cao càng nghi giả mạo; {@code null} khi mô hình không chấm
 */
public record FaceAnalysis(Status status, int faceCount, FaceTemplate template, boolean lowQuality, Double spoofScore) {

    public enum Status {
        OK,
        NO_FACE,
        MULTIPLE_FACES,
        IMAGE_INVALID
    }
}
