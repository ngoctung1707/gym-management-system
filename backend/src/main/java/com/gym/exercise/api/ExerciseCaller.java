package com.gym.exercise.api;

import com.gym.exercise.domain.ExerciseSearch.Viewer;
import com.gym.identity.CurrentUser;
import org.springframework.security.core.Authentication;

/** Admin và huấn luyện viên dùng chung nhiều endpoint, phân biệt bằng quyền duyệt bài chứ không theo tên vai trò. */
final class ExerciseCaller {

    static final String READ = "exercise:read";
    static final String CREATE = "exercise:create";
    static final String APPROVE = "exercise:approve";

    private ExerciseCaller() {
    }

    static Viewer of(Authentication caller) {
        return new Viewer(
                ((CurrentUser) caller.getPrincipal()).userId(),
                caller.getAuthorities().stream().anyMatch(granted -> APPROVE.equals(granted.getAuthority())));
    }
}
