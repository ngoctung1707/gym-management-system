package com.gym.body;

import java.util.Collection;
import java.util.List;

/** Do module {@code plan} cài đặt: {@code body} gợi ý mục tiêu tập nhưng không được phụ thuộc {@code plan}. */
public interface GoalCatalog {

    /** Chỉ mục tiêu đang dùng, theo thứ tự hiển thị. */
    List<Goal> findActive(Collection<String> codes);

    record Goal(long id, String code, String name) {
    }
}
