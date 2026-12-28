package com.gym.job.application;

import java.util.List;

/**
 * Kết quả một lần chạy.
 *
 * @param processedCount số mục đã xử lý xong, không gồm mục lỗi
 * @param failedMemberIds {@code member.id} của từng mục bị lỗi, để ghi log; không đưa tên, SĐT vào đây
 */
public record JobResult(int processedCount, List<Long> failedMemberIds) {

    public JobResult {
        failedMemberIds = List.copyOf(failedMemberIds);
    }

    public static JobResult succeeded(int processedCount) {
        return new JobResult(processedCount, List.of());
    }
}
