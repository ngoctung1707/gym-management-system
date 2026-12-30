package com.gym.plan.infrastructure;

import com.gym.body.GoalCatalog;
import java.util.Collection;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Chỉ đọc danh mục mục tiêu. T1-09 có entity thì thay phần đọc này. */
@Repository
class JdbcGoalCatalog implements GoalCatalog {

    private final JdbcClient jdbc;

    JdbcGoalCatalog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Goal> findActive(Collection<String> codes) {
        if (codes.isEmpty()) {
            return List.of();
        }
        return jdbc.sql("SELECT id, code, name FROM training_goal WHERE is_active AND code IN (:codes) "
                        + "ORDER BY sort_order, id")
                .param("codes", codes)
                .query((row, i) -> new Goal(row.getLong("id"), row.getString("code"), row.getString("name")))
                .list();
    }
}
