package com.gym.appointment;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * Do module {@code plan} cài đặt (T1-09): gợi ý huấn luyện viên cần ngày rảnh trong hồ sơ tập, nhưng {@code appointment}
 * không được phụ thuộc {@code plan}. Chưa có bean nào thì coi như chưa ai khai hồ sơ.
 */
public interface TrainingAvailability {

    /** Theo {@code memberId}; người chưa có hồ sơ tập thì không có dòng. */
    Map<Long, Preference> find(Collection<Long> memberIds);

    /** @param availableDays 1 là thứ Hai, 7 là Chủ nhật */
    record Preference(String goalName, Set<Integer> availableDays) {
    }
}
