package com.gym.body;

/** Phần của module {@code body} cho module khác gọi. */
public interface BodyApi {

    boolean hasMetrics(long memberId);

    /** Lưu một lần đo và đánh giá thể trạng, đúng như khi hội viên tự nhập. */
    void recordMetric(long memberId, BodyMeasurement measurement);
}
