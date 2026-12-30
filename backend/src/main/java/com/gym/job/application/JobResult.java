package com.gym.job.application;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongPredicate;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Kết quả một lần chạy.
 *
 * @param processedCount số mục đã xử lý xong, không gồm mục lỗi
 * @param failedMemberIds {@code member.id} của từng mục bị lỗi, để ghi log; không đưa tên, SĐT vào đây
 */
public record JobResult(int processedCount, List<Long> failedMemberIds) {

    private static final Logger log = LoggerFactory.getLogger(JobResult.class);

    public JobResult {
        failedMemberIds = List.copyOf(failedMemberIds);
    }

    public static JobResult succeeded(int processedCount) {
        return new JobResult(processedCount, List.of());
    }

    /** Gộp với kết quả của bước sau; người lỗi ở cả hai bước chỉ tính một lần. */
    JobResult and(JobResult next) {
        return new JobResult(
                processedCount + next.processedCount,
                Stream.concat(failedMemberIds.stream(), next.failedMemberIds.stream()).distinct().toList());
    }

    /**
     * Xử lý lần lượt từng hội viên, lỗi ở một người không chặn người khác.
     *
     * @param work mở transaction riêng cho mỗi lần gọi; trả {@code false} khi không còn gì phải làm với người này
     */
    static JobResult forEachMember(List<Long> memberIds, LongPredicate work) {
        int processed = 0;
        List<Long> failed = new ArrayList<>();
        for (long memberId : memberIds) {
            try {
                if (work.test(memberId)) {
                    processed++;
                }
            } catch (RuntimeException e) {
                log.error("Lỗi khi xử lý member.id {}", memberId, e);
                failed.add(memberId);
            }
        }
        return new JobResult(processed, failed);
    }
}
