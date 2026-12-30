package com.gym.profile.domain;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Bảng {@code face_data}. */
public interface FaceTemplates {

    /** Người giống nhất, bất kể giống tới đâu; trống khi chưa ai đăng ký bằng mô hình này. */
    Optional<Match> nearest(FaceTemplate face);

    /** Như {@link #nearest}, bỏ qua dữ liệu của chính {@code memberId}. */
    Optional<Match> nearestExcept(long memberId, FaceTemplate face);

    /**
     * Mọi lượt đăng ký chạy lần lượt tới hết transaction của nơi gọi: hai người đăng ký cùng một khuôn mặt cùng lúc thì
     * người sau phải thấy dữ liệu của người trước. Gọi sau khi khóa {@code member} (01 mục 9).
     */
    void lockEnrollments();

    /** Xóa cứng dữ liệu cũ rồi ghi dữ liệu mới. */
    void replace(long memberId, List<FaceTemplate> faces, Instant now);

    Stored storedOf(long memberId);

    record Match(long memberId, double similarity) {
    }

    /** @param enrolledAt {@code null} khi chưa đăng ký */
    record Stored(int sampleCount, Instant enrolledAt) {
    }
}
