package com.gym.plan;

import java.time.LocalDate;
import java.util.Set;

/**
 * Hồ sơ tập và kế hoạch cần tạo sẵn cho một hội viên.
 *
 * @param goal mã mục tiêu
 * @param level mã trình độ
 * @param split mã kiểu lịch, phải hợp với phần còn lại
 * @param availableDays 1 = thứ Hai … 7 = Chủ nhật
 * @param injuredRegions mã vùng cơ thể đang chấn thương
 * @param startDate ngày bắt đầu, có thể đã qua; chỉ sinh buổi từ hôm nay. Hội viên có PT thì coi như PT đã duyệt.
 *     {@code null} thì để chờ PT duyệt
 */
public record PlanSetup(
        String goal,
        String level,
        String split,
        Set<Integer> availableDays,
        int maxSessionMinutes,
        Set<String> injuredRegions,
        LocalDate startDate) {
}
