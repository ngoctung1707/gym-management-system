package com.gym.exercise.domain;

import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.Level;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Tìm bài theo tên không phân biệt hoa thường và dấu. */
public interface ExerciseSearch {

    /** Id của một trang. */
    List<Long> find(Filter filter, Order order, int limit, long offset);

    long count(Filter filter);

    /** Bài trùng tên tiếng Anh hoặc tiếng Việt, trong số bài mà người xem được biết. */
    List<Namesake> namesakes(String name, String nameVi, Viewer viewer);

    /** Như trên cho nhiều bài đã lưu, theo id bài; bài không trùng ai thì không có dòng. */
    Map<Long, List<Namesake>> namesakesOf(Collection<Long> exerciseIds, Viewer viewer);

    enum Order {
        /** Theo tên. */
        NAME,
        /** Bài chờ duyệt lâu nhất trước, sau đó tới bài mới sửa. */
        REVIEW_QUEUE
    }

    /** Trường nào {@code null} thì không lọc. */
    record Filter(
            String text,
            ExerciseStatus status,
            Long createdById,
            String primaryMuscle,
            ExerciseCategory category,
            Level difficulty,
            Long equipmentId) {
    }

    record Namesake(long id, String name) {
    }

    /** @param reviewer Admin biết cả bài chờ duyệt của mọi người */
    record Viewer(long userId, boolean reviewer) {
    }
}
