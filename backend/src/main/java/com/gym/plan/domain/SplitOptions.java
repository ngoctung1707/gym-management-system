package com.gym.plan.domain;

import java.util.List;

/**
 * @param requiresTrainer mục tiêu do PT soạn: không có lựa chọn nào
 * @param sessionCount số buổi mỗi tuần, {@code null} khi {@code requiresTrainer}
 */
public record SplitOptions(boolean requiresTrainer, Integer sessionCount, List<SplitOption> options) {

    public SplitOptions {
        options = List.copyOf(options);
    }
}
