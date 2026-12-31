package com.gym.exercise;

import java.util.Collection;
import java.util.List;

/** Phần của module {@code exercise} cho module khác gọi. */
public interface ExerciseApi {

    /** Mọi bài đã công khai, kể cả bài có thiết bị vừa bị gỡ ({@code available = false}). */
    List<ExerciseInfo> findPublished();

    /** Bài ở mọi trạng thái, để hiện lại kế hoạch cũ và xét bài nào không còn dùng được. Không theo thứ tự nào. */
    List<ExerciseInfo> find(Collection<Long> ids);

    /** Theo thứ tự của danh mục. */
    List<MuscleGroupInfo> muscleGroups();
}
