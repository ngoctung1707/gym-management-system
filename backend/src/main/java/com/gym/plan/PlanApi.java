package com.gym.plan;

import java.util.List;

/** Phần của module {@code plan} cho module khác gọi. */
public interface PlanApi {

    boolean hasTrainingProfile(long memberId);

    /**
     * Lưu hồ sơ tập rồi soạn kế hoạch bằng bộ quy tắc, không gọi AI. Để tạo dữ liệu trình diễn: bỏ qua gói tập và giới
     * hạn số lần trong ngày. Hội viên phải có chỉ số cơ thể và chưa có hồ sơ tập.
     */
    void prepare(long memberId, PlanSetup setup);

    /** Hội viên có bản nháp để quá hạn {@code plan.draft_ttl_hours}. */
    List<Long> membersWithExpiredDraft();

    /**
     * Lưu trữ bản nháp quá hạn của một hội viên, trong một transaction riêng. Chạy lại không đổi gì.
     *
     * @return {@code false} khi không còn bản nháp quá hạn
     */
    boolean archiveExpiredDraft(long memberId);
}
