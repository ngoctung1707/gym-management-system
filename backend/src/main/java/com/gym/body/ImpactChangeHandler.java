package com.gym.body;

import com.gym.exercise.ImpactLevel;

/**
 * Do module {@code plan} cài đặt (T2-08): mức va đập tối đa đổi thì đề xuất kế hoạch mới (BR-31). Chưa có bean nào thì
 * coi như không tạo đề xuất.
 */
public interface ImpactChangeHandler {

    /**
     * Chạy trong transaction lưu chỉ số, sau khi đánh giá đã ghi.
     *
     * @return có tạo đề xuất mới không
     */
    boolean onAssessed(long memberId, long assessmentId, ImpactLevel maxImpactLevel);
}
