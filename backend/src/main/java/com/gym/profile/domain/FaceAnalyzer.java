package com.gym.profile.domain;

import java.util.List;

/** Face Service. Không gọi khi đang mở transaction. Ảnh chỉ được chuyển đi, không lưu và không ghi log. */
public interface FaceAnalyzer {

    /** Số ảnh của một lần đăng ký. */
    int ENROLLMENT_IMAGES = 3;

    /** @throws FaceServiceUnavailableException không gọi được hoặc trả lời sai */
    FaceAnalysis analyze(byte[] image);

    /**
     * @param images đúng {@link #ENROLLMENT_IMAGES} ảnh
     * @throws FaceServiceUnavailableException không gọi được hoặc trả lời sai
     */
    Enrollment analyzeEnrollment(List<byte[]> images);

    boolean isUp();

    /**
     * @param images theo thứ tự ảnh đã gửi
     * @param minSimilarity của cặp ảnh kém giống nhau nhất; {@code null} khi có ảnh không {@code OK}
     */
    record Enrollment(List<FaceAnalysis> images, Double minSimilarity) {
    }
}
