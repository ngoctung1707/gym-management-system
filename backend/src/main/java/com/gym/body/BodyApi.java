package com.gym.body;

import java.util.Optional;

/** Phần của module {@code body} cho module khác gọi. */
public interface BodyApi {

    boolean hasMetrics(long memberId);

    /** Đánh giá đang có giá trị, là đánh giá lưu sau cùng. Trống khi chưa nhập chỉ số. */
    Optional<AssessmentInfo> currentAssessment(long memberId);

    /** Đánh giá đang có giá trị kèm số liệu sức khỏe. Nơi gọi phải kiểm tra người xem có quyền. */
    Optional<BodyAssessmentDetails> assessmentDetails(long memberId);

    /** Đánh giá mà một kế hoạch đã dùng. */
    Optional<AssessmentInfo> findAssessment(long assessmentId);

    /** Lưu một lần đo và đánh giá thể trạng, đúng như khi hội viên tự nhập. */
    void recordMetric(long memberId, BodyMeasurement measurement);
}
