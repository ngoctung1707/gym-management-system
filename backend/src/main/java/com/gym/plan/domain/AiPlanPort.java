package com.gym.plan.domain;

import java.util.List;
import java.util.Map;

/** Nhờ AI chọn bài cho các buổi đã xếp lịch (05 mục 7.3). */
public interface AiPlanPort {

    /**
     * Gọi dịch vụ ngoài nên không gọi khi đang mở transaction. Kết quả chưa được kiểm tra, có thể chứa bài không có thật:
     * nơi gọi phải đưa qua {@link PlanValidator}.
     *
     * @param previousViolations lỗi của lần gọi trước, rỗng ở lần đầu
     * @return mỗi buổi một danh sách bài, theo thứ tự buổi; rỗng khi các buổi trả về không khớp yêu cầu
     * @throws AiUnavailableException khi không có câu trả lời dùng được
     */
    List<List<SelectedExercise>> selectExercises(
            ExerciseSelectionRequest request, Names names, List<PlanViolation> previousViolations);

    /** Nhà cung cấp và mô hình đang dùng, để ghi vào yêu cầu. */
    Engine engine();

    record Engine(String provider, String model) {
    }

    /**
     * Tên để AI hiểu đang chọn gì; thuật toán không cần tới nên không nằm trong {@link ExerciseSelectionRequest}.
     *
     * @param sessions theo mã buổi mẫu
     * @param exercises theo mã bài
     */
    record Names(Map<String, String> sessions, Map<Long, String> exercises) {

        public Names {
            sessions = Map.copyOf(sessions);
            exercises = Map.copyOf(exercises);
        }
    }
}
