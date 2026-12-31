package com.gym.exercise.api;

import com.gym.config.EndpointPermission;
import com.gym.config.PageResponse;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ExerciseSummary;
import com.gym.exercise.Level;
import com.gym.exercise.MuscleGroupInfo;
import com.gym.exercise.application.ExerciseService;
import com.gym.exercise.application.ExerciseView;
import com.gym.exercise.domain.ExerciseSearch.Filter;
import com.gym.exercise.domain.ExerciseSearch.Viewer;
import com.gym.exercise.domain.ExerciseStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.text.Normalizer;
import java.util.List;
import org.hibernate.validator.constraints.Range;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
class ExerciseController {

    private final ExerciseService exercises;

    ExerciseController(ExerciseService exercises) {
        this.exercises = exercises;
    }

    @GetMapping("/muscle-groups")
    @EndpointPermission(EndpointPermission.AUTH)
    List<MuscleGroupInfo> listMuscleGroups() {
        return exercises.muscleGroups();
    }

    @GetMapping("/exercises")
    @EndpointPermission(ExerciseCaller.READ)
    PageResponse<ExerciseSummary> searchExercises(
            @RequestParam(required = false)
            @Size(max = 160, message = "Tối đa 160 ký tự")
            @Pattern(regexp = "\\P{Cntrl}*", message = "Có ký tự không hợp lệ")
            String q,
            @RequestParam(required = false) @Pattern(regexp = "[A-Z_]{1,20}", message = "Mã nhóm cơ không đúng")
            String muscleGroup,
            @RequestParam(required = false) ExerciseCategory category,
            @RequestParam(required = false) Level difficulty,
            @RequestParam(required = false) Long equipmentId,
            @RequestParam(defaultValue = "false") boolean favorite,
            @RequestParam(defaultValue = "0") @Range(min = 0, max = 1_000_000, message = "Từ 0") int page,
            @RequestParam(defaultValue = "20") @Range(min = 1, max = 100, message = "Từ 1 đến 100") int size) {
        if (favorite) {
            // Chưa lưu được bài yêu thích (T3-04) nên chưa ai có bài nào.
            return new PageResponse<>(List.of(), page, size, 0);
        }
        Filter filter = new Filter(
                normalized(q), ExerciseStatus.PUBLISHED, null, muscleGroup, category, difficulty, equipmentId);
        return exercises.searchPublished(filter, page, size).map(ExerciseView::summary);
    }

    @GetMapping("/exercises/{id}")
    @EndpointPermission(ExerciseCaller.READ)
    ExerciseDetailResponse getExercise(Authentication caller, @PathVariable long id) {
        return ExerciseDetailResponse.of(exercises.get(id, ExerciseCaller.of(caller)));
    }

    @PostMapping("/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(ExerciseCaller.CREATE)
    ManagedExerciseResponse createExercise(Authentication caller, @Valid @RequestBody ExerciseRequest request) {
        return ManagedExerciseResponse.of(exercises.create(
                ExerciseCaller.of(caller), request.toContent(), request.submit(), request.confirmDuplicateName()));
    }

    @PutMapping("/exercises/{id}")
    @EndpointPermission(ExerciseCaller.CREATE)
    ManagedExerciseResponse updateExercise(
            Authentication caller, @PathVariable long id, @Valid @RequestBody ExerciseRequest request) {
        return ManagedExerciseResponse.of(exercises.update(
                ExerciseCaller.of(caller),
                id,
                request.toContent(),
                request.submit(),
                request.confirmDuplicateName(),
                request.submittedAt()));
    }

    /** @param mine chỉ bài của mình; huấn luyện viên thì luôn như vậy */
    @GetMapping("/managed-exercises")
    @EndpointPermission(ExerciseCaller.CREATE)
    PageResponse<ManagedExerciseResponse> listManagedExercises(
            Authentication caller,
            @RequestParam(required = false) ExerciseStatus status,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(required = false)
            @Size(max = 160, message = "Tối đa 160 ký tự")
            @Pattern(regexp = "\\P{Cntrl}*", message = "Có ký tự không hợp lệ")
            String q,
            @RequestParam(defaultValue = "0") @Range(min = 0, max = 1_000_000, message = "Từ 0") int page,
            @RequestParam(defaultValue = "20") @Range(min = 1, max = 100, message = "Từ 1 đến 100") int size) {
        Viewer viewer = ExerciseCaller.of(caller);
        Long author = mine || !viewer.reviewer() ? viewer.userId() : null;
        Filter filter = new Filter(normalized(q), status, author, null, null, null, null);
        return exercises.listManaged(filter, viewer, page, size).map(ManagedExerciseResponse::of);
    }

    @PostMapping("/exercises/{id}/approve")
    @EndpointPermission(ExerciseCaller.APPROVE)
    ManagedExerciseResponse approveExercise(
            Authentication caller, @PathVariable long id, @Valid @RequestBody ExerciseApproveRequest request) {
        return ManagedExerciseResponse.of(
                exercises.approve(ExerciseCaller.of(caller), id, request.submittedAt()));
    }

    @PostMapping("/exercises/{id}/reject")
    @EndpointPermission(ExerciseCaller.APPROVE)
    ManagedExerciseResponse rejectExercise(
            Authentication caller, @PathVariable long id, @Valid @RequestBody RejectRequest request) {
        return ManagedExerciseResponse.of(exercises.reject(ExerciseCaller.of(caller), id, request.reason()));
    }

    /** Bàn phím có thể gửi dấu tách rời chữ, unaccent chỉ bỏ được dấu dính liền. */
    private static String normalized(String text) {
        return text == null || text.isBlank()
                ? null
                : Normalizer.normalize(text, Normalizer.Form.NFC).strip().replaceAll("\\s+", " ");
    }
}
