package com.gym.plan.application;

import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseInfo;
import com.gym.plan.domain.EditedSession;
import com.gym.plan.domain.IssueSeverity;
import com.gym.plan.domain.PlanIssue;
import com.gym.plan.domain.TrainerPlanChecker.Limits;
import com.gym.plan.domain.TrainerPlanChecker.Result;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Schema {@code PlanCheck}. */
public record PlanCheckView(boolean canSave, List<Issue> issues, List<Integer> estimatedMinutes) {

    /**
     * @param sessions bản đã kiểm tra
     * @param exercises mọi bài trong {@code sessions}, theo mã
     * @param metricValidDays chỉ số cơ thể dùng được trong bao nhiêu ngày
     */
    static PlanCheckView of(Result result, List<EditedSession> sessions, Limits limits,
            Map<Long, ExerciseInfo> exercises, int metricValidDays) {
        Text text = new Text(result, sessions, limits, exercises, metricValidDays);
        return new PlanCheckView(
                result.canSave(),
                result.issues().stream()
                        .map(issue -> new Issue(issue.severity(), issue.code(), issue.session(), issue.exerciseId(),
                                text.of(issue)))
                        .toList(),
                result.estimatedMinutes());
    }

    /** Schema {@code PlanIssue}. */
    public record Issue(
            IssueSeverity severity, PlanIssue.Code code, Integer sessionOrder, Long exerciseId, String message) {

        /** Không in câu báo: có thể nhắc tới chấn thương. */
        @Override
        public String toString() {
            return "Issue[code=" + code + "]";
        }
    }

    /** Câu báo cho PT. */
    private record Text(Result result, List<EditedSession> sessions, Limits limits,
            Map<Long, ExerciseInfo> exercises, int metricValidDays) {

        String of(PlanIssue issue) {
            Integer session = issue.session();
            return switch (issue.code()) {
                case REST_DAY_LOCKED -> "Buổi " + session + " rơi vào "
                        + dayName(sessions.get(session - 1).dayOfWeek()) + ", ngày nghỉ cố định của học viên";
                case RECOVERY_CONFLICT -> "Buổi " + session + " và buổi " + issue.nextSession()
                        + " chung nhóm cơ nhưng ở hai ngày liền kề";
                case EXERCISE_UNAVAILABLE -> exercise(issue) + " không còn dùng được, hãy chọn bài khác";
                case CONTRAINDICATED -> exercise(issue) + " chống chỉ định với vùng đang đau: " + regions(issue);
                case IMPACT_TOO_HIGH -> exercise(issue) + " vượt mức va đập phù hợp với thể trạng học viên";
                case DURATION_EXCEEDED -> "Buổi " + session + " dài khoảng "
                        + result.estimatedMinutes().get(session - 1) + " phút, học viên chỉ có "
                        + limits.maxSessionMinutes() + " phút";
                case EXERCISE_COUNT -> "Buổi " + session + " có " + sessions.get(session - 1).exercises().size()
                        + " bài, nên từ 3 đến 10 bài";
                case MUSCLE_OVERLAP -> "Buổi " + session + " và buổi " + issue.nextSession()
                        + " ở hai ngày liền kề có bài trùng nhóm cơ chính";
                case PROFILE_CHANGED -> "Học viên đã đổi mục tiêu hoặc trình độ sau khi gửi kế hoạch";
                case MEASUREMENT_STALE -> "Chỉ số cơ thể đã quá " + metricValidDays + " ngày, nên đo lại";
            };
        }

        private String exercise(PlanIssue issue) {
            return "Buổi " + issue.session() + ": " + exercises.get(issue.exerciseId()).summary().name();
        }

        private String regions(PlanIssue issue) {
            return exercises.get(issue.exerciseId()).contraindications().stream()
                    .filter(limits.injuredRegions()::contains)
                    .sorted()
                    .map(Text::regionName)
                    .collect(Collectors.joining(", "));
        }

        private static String dayName(int dayOfWeek) {
            return dayOfWeek == 7 ? "Chủ nhật" : "thứ " + List.of("Hai", "Ba", "Tư", "Năm", "Sáu", "Bảy").get(dayOfWeek - 1);
        }

        private static String regionName(BodyRegion region) {
            return switch (region) {
                case NECK -> "cổ";
                case SHOULDER -> "vai";
                case ELBOW -> "khuỷu tay";
                case WRIST -> "cổ tay";
                case LOWER_BACK -> "lưng dưới";
                case HIP -> "hông";
                case KNEE -> "gối";
                case ANKLE -> "cổ chân";
            };
        }
    }
}
