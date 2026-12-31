package com.gym.plan.application;

import com.gym.exercise.Level;
import com.gym.plan.domain.AiPlanPort;
import com.gym.plan.domain.CandidateFilter;
import com.gym.plan.domain.ExerciseFacts;
import com.gym.plan.domain.ExerciseSelectionRequest;
import com.gym.plan.domain.SplitCatalog;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.SplitOptions;
import com.gym.plan.domain.SplitSchedulingService;
import com.gym.plan.domain.TrainingPreferences;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Mọi thứ cần để soạn kế hoạch theo một hồ sơ tập, đọc sẵn từ CSDL. Không giữ entity nên dùng được sau khi đóng
 * transaction, lúc đang gọi AI.
 *
 * @param goalCode {@code null} khi mục tiêu trong hồ sơ không còn trong danh mục
 * @param focusMuscles mã nhóm cơ cần cải thiện
 * @param splits theo mã kiểu lịch
 */
record Planning(
        TrainingPreferences preferences,
        String goalCode,
        List<String> focusMuscles,
        SplitCatalog catalog,
        Map<Level, Integer> maxSessions,
        Map<String, SplitText> splits,
        CandidateFilter filter,
        Map<Long, ExerciseFacts> exercises,
        Map<Long, String> exerciseNames) {

    /** @param sessionNames tên buổi theo mã buổi mẫu */
    record SplitText(long id, String name, String description, Map<String, String> sessionNames) {
    }

    /** Kiểu lịch đạt số buổi lớn nhất và đủ bài (BR-23, 24, 56). Mục tiêu do PT soạn thì không có lựa chọn nào. */
    SplitOptions options() {
        if (goalCode == null) {
            return new SplitOptions(false, null, List.of());
        }
        SplitOptions options = new SplitSchedulingService(catalog, maxSessions).determineSplitOptions(
                goalCode, preferences.level(), preferences.availableDays(), null);
        return filter.keepUsable(options, preferences.level(), exercises.values());
    }

    Optional<SplitOption> option(long splitId) {
        return options().options().stream()
                .filter(option -> splits.get(option.split().code()).id() == splitId)
                .findFirst();
    }

    ExerciseSelectionRequest requestFor(SplitOption option) {
        return new ExerciseSelectionRequest(
                goalCode,
                preferences.level(),
                option.sessions().stream()
                        .map(session -> new ExerciseSelectionRequest.Session(session.template(),
                                filter.forSession(session.template(), preferences.level(), exercises.values())))
                        .toList(),
                focusMuscles,
                // Bài yêu thích làm ở T3-04.
                Set.of(),
                preferences.maxSessionMinutes());
    }

    AiPlanPort.Names namesFor(SplitOption option) {
        return new AiPlanPort.Names(splits.get(option.split().code()).sessionNames(), exerciseNames);
    }
}
