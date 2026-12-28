package com.gym.job.application;

import com.gym.job.domain.JobName;
import java.time.LocalDate;

/**
 * Một tác vụ định kỳ. Khai báo thành bean là được chạy theo lịch, chạy bù và chạy tay.
 *
 * <p>Tác vụ theo ngày phải chạy lại được cho cùng một ngày mà kết quả như chạy một lần. Mỗi hội viên một transaction
 * riêng, lỗi ở một người không chặn người khác.
 */
public interface ScheduledJob {

    JobName name();

    /**
     * Không chạy trong transaction. Ném lỗi thì cả lần chạy là {@code FAILED}.
     *
     * @param businessDate ngày nghiệp vụ phải xử lý. Khi chạy bù hoặc chạy tay, ngày này khác hôm nay: không lấy ngày
     *         hiện tại để tính nghiệp vụ, phải truyền ngày này xuống service. Ngoại lệ: tác vụ chạy lặp xét theo mốc giờ
     *         thì so với {@code Clock} và bỏ qua ngày này
     */
    JobResult run(LocalDate businessDate);
}
