package com.gym.exercise.application;

import com.gym.config.AuditService;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.FileCategory;
import com.gym.config.FileStorage;
import com.gym.config.PageResponse;
import com.gym.exercise.ExerciseApi;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ExerciseInfo;
import com.gym.exercise.ExerciseReviewed;
import com.gym.exercise.ExerciseSubmitted;
import com.gym.exercise.MuscleGroupInfo;
import com.gym.exercise.domain.Equipment;
import com.gym.exercise.domain.EquipmentRepository;
import com.gym.exercise.domain.Exercise;
import com.gym.exercise.domain.ExerciseContent;
import com.gym.exercise.domain.ExerciseRepository;
import com.gym.exercise.domain.ExerciseSearch;
import com.gym.exercise.domain.ExerciseSearch.Filter;
import com.gym.exercise.domain.ExerciseSearch.Namesake;
import com.gym.exercise.domain.ExerciseSearch.Order;
import com.gym.exercise.domain.ExerciseSearch.Viewer;
import com.gym.exercise.domain.ExerciseStatus;
import com.gym.exercise.domain.MediaKind;
import com.gym.exercise.domain.MuscleGroup;
import com.gym.exercise.domain.MuscleGroupRepository;
import com.gym.exercise.domain.VideoSource;
import com.gym.identity.AccountInfo;
import com.gym.identity.IdentityApi;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tra cứu, đăng, sửa và duyệt bài tập (UC-EXE-01, 03, 04). */
@Service
public class ExerciseService implements ExerciseApi {

    private static final String AUDIT_TARGET = "Exercise";

    private final ExerciseRepository exercises;
    private final ExerciseSearch search;
    private final MuscleGroupRepository muscleGroups;
    private final EquipmentRepository equipment;
    private final FileStorage files;
    private final IdentityApi accounts;
    private final AuditService audit;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    ExerciseService(
            ExerciseRepository exercises,
            ExerciseSearch search,
            MuscleGroupRepository muscleGroups,
            EquipmentRepository equipment,
            FileStorage files,
            IdentityApi accounts,
            AuditService audit,
            ApplicationEventPublisher events,
            Clock clock) {
        this.exercises = exercises;
        this.search = search;
        this.muscleGroups = muscleGroups;
        this.equipment = equipment;
        this.files = files;
        this.accounts = accounts;
        this.audit = audit;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MuscleGroupInfo> muscleGroups() {
        return muscleGroups.findAllByOrderBySortOrder().stream().map(ExerciseService::infoOf).toList();
    }

    /** Một trang bài theo {@code filter}, chưa xét quyền xem: nơi gọi phải đặt trạng thái hoặc người đăng. */
    private List<Exercise> page(Filter filter, Order order, int page, int size) {
        List<Long> ids = search.find(filter, order, size, (long) page * size);
        Map<Long, Exercise> found =
                exercises.findByIdIn(ids).stream().collect(Collectors.toMap(Exercise::id, Function.identity()));
        return ids.stream().map(found::get).filter(Objects::nonNull).toList();
    }

    /** Bài đã công khai, theo tên. */
    @Transactional(readOnly = true)
    public PageResponse<ExerciseView> searchPublished(Filter filter, int page, int size) {
        return new PageResponse<>(views(page(filter, Order.NAME, page, size)), page, size, search.count(filter));
    }

    /** Bài chưa công khai chỉ người đăng và Admin xem được. */
    @Transactional(readOnly = true)
    public ExerciseView get(long id, Viewer viewer) {
        Exercise exercise = exercises.findById(id)
                .filter(found -> found.isPublished() || isManagedBy(found, viewer))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return views(List.of(exercise)).getFirst();
    }

    /** Huấn luyện viên chỉ thấy bài của mình, Admin thấy mọi bài. */
    @Transactional(readOnly = true)
    public PageResponse<ManagedExerciseView> listManaged(Filter filter, Viewer viewer, int page, int size) {
        return new PageResponse<>(
                managedViews(page(filter, Order.REVIEW_QUEUE, page, size), viewer), page, size, search.count(filter));
    }

    /**
     * Admin đăng thì công khai ngay (BR-35), huấn luyện viên thì lưu nháp hoặc gửi duyệt.
     *
     * @param confirmDuplicateName người đăng đã thấy cảnh báo trùng tên và vẫn muốn đăng
     */
    @Transactional
    public ManagedExerciseView create(
            Viewer viewer, ExerciseContent content, boolean submit, boolean confirmDuplicateName) {
        checkReferences(content, null);
        if (!confirmDuplicateName) {
            requireNewName(content, viewer, null);
        }
        Instant now = clock.instant();
        Exercise exercise = exercises.save(new Exercise(content, viewer.userId(), now));
        if (viewer.reviewer()) {
            exercise.publish(viewer.userId(), now);
            record(viewer, "EXERCISE_PUBLISHED", exercise, null);
        } else if (submit) {
            submit(exercise, now);
        }
        return saved(exercise, viewer);
    }

    /** @param seen {@code submittedAt} Admin đang thấy khi sửa bài chờ duyệt */
    @Transactional
    public ManagedExerciseView update(
            Viewer viewer,
            long id,
            ExerciseContent content,
            boolean submit,
            boolean confirmDuplicateName,
            Instant seen) {
        Exercise exercise = exercises.lockById(id)
                .filter(found -> isManagedBy(found, viewer))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        ExerciseContent before = exercise.content();
        checkReferences(content, before);
        boolean renamed = !before.name().equals(content.name()) || !before.nameVi().equals(content.nameVi());
        if (renamed && !confirmDuplicateName) {
            requireNewName(content, viewer, id);
        }
        Instant now = clock.instant();
        if (viewer.reviewer()) {
            exercise.reviseByReviewer(content, seen, now);
            record(viewer, "EXERCISE_UPDATED", exercise, null);
        } else {
            exercise.reviseByAuthor(content, now);
            if (submit && exercise.isDraft()) {
                submit(exercise, now);
            }
        }
        return saved(exercise, viewer);
    }

    /** @param seen {@code submittedAt} của bản Admin đã xem */
    @Transactional
    public ManagedExerciseView approve(Viewer reviewer, long id, Instant seen) {
        Exercise exercise = lock(id);
        exercise.approve(reviewer.userId(), seen, clock.instant());
        record(reviewer, "EXERCISE_APPROVED", exercise, null);
        events.publishEvent(new ExerciseReviewed(id, exercise.content().name(), exercise.createdById(), null));
        return saved(exercise, reviewer);
    }

    @Transactional
    public ManagedExerciseView reject(Viewer reviewer, long id, String reason) {
        Exercise exercise = lock(id);
        exercise.reject(reviewer.userId(), reason, clock.instant());
        record(reviewer, "EXERCISE_REJECTED", exercise, Map.of("reason", reason));
        events.publishEvent(new ExerciseReviewed(id, exercise.content().name(), exercise.createdById(), reason));
        return saved(exercise, reviewer);
    }

    private void submit(Exercise exercise, Instant now) {
        exercise.submit(now);
        events.publishEvent(new ExerciseSubmitted(exercise.id(), exercise.content().name(), exercise.createdById()));
    }

    /** Duyệt và từ chối cùng lúc phải chạy lần lượt, người tới sau thấy trạng thái mới. */
    private Exercise lock(long id) {
        return exercises.lockById(id).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private static boolean isManagedBy(Exercise exercise, Viewer viewer) {
        return viewer.reviewer() || exercise.isCreatedBy(viewer.userId());
    }

    private void record(Viewer actor, String action, Exercise exercise, Map<String, Object> detail) {
        audit.record(actor.userId(), action, AUDIT_TARGET, exercise.id(), detail);
    }

    private void requireNewName(ExerciseContent content, Viewer viewer, Long self) {
        List<Map<String, Object>> namesakes = search.namesakes(content.name(), content.nameVi(), viewer).stream()
                .filter(namesake -> !Objects.equals(namesake.id(), self))
                .map(namesake -> Map.<String, Object>of("id", namesake.id(), "name", namesake.name()))
                .toList();
        if (!namesakes.isEmpty()) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_NAME_UNCONFIRMED, null, Map.of("duplicateOf", namesakes));
        }
    }

    /** @param before nội dung đang lưu, phần giữ nguyên thì không xét lại; {@code null} khi đăng mới */
    private void checkReferences(ExerciseContent content, ExerciseContent before) {
        if (content.category() == ExerciseCategory.STRENGTH && content.mechanic() == null) {
            throw BusinessException.invalidField("mechanic", "Bài sức mạnh cần chọn loại động tác");
        }
        Set<Long> known = muscleGroups.findAllByOrderBySortOrder().stream()
                .map(MuscleGroup::id)
                .collect(Collectors.toSet());
        if (!known.containsAll(content.primaryMuscleIds())) {
            throw BusinessException.invalidField("primaryMuscleIds", "Có nhóm cơ không còn trong danh mục");
        }
        if (!known.containsAll(content.secondaryMuscleIds())) {
            throw BusinessException.invalidField("secondaryMuscleIds", "Có nhóm cơ không còn trong danh mục");
        }
        if (content.secondaryMuscleIds().stream().anyMatch(content.primaryMuscleIds()::contains)) {
            throw BusinessException.invalidField("secondaryMuscleIds", "Nhóm cơ đã chọn là cơ chính");
        }
        Set<Long> added = new HashSet<>(content.equipmentIds());
        if (before != null) {
            added.removeAll(before.equipmentIds());
        }
        if (equipment.findByIdIn(added).stream().filter(Equipment::isListed).count() != added.size()) {
            throw BusinessException.invalidField("equipmentIds", "Có thiết bị không còn trong danh mục");
        }
        if (content.imagePath() != null
                && (before == null || !content.imagePath().equals(before.imagePath()))
                && !isStored(content.imagePath(), MediaKind::isImage)) {
            throw BusinessException.invalidField("imagePath", "Ảnh chưa được tải lên");
        }
        if (content.videoSource() == VideoSource.UPLOAD
                && (before == null || !content.videoUrl().equals(before.videoUrl()))
                && !isStored(content.videoUrl(), MediaKind::isVideo)) {
            throw new BusinessException(ErrorCode.VIDEO_INVALID);
        }
    }

    /** Đường dẫn do trình duyệt gửi lên: phải là tệp của bài tập, có thật và đúng loại. */
    private boolean isStored(String path, Predicate<String> kind) {
        if (!path.startsWith(FileCategory.EXERCISES.folder() + "/") || !kind.test(path)) {
            return false;
        }
        try {
            files.load(path);
            return true;
        } catch (BusinessException e) {
            return false;
        }
    }

    /** Ghi xuống trước khi dựng phản hồi: phần tìm tên trùng đọc thẳng từ CSDL. */
    private ManagedExerciseView saved(Exercise exercise, Viewer viewer) {
        exercises.flush();
        return managedViews(List.of(exercise), viewer).getFirst();
    }

    private List<ManagedExerciseView> managedViews(List<Exercise> found, Viewer viewer) {
        Map<Long, List<Namesake>> namesakes =
                search.namesakesOf(found.stream().map(Exercise::id).toList(), viewer);
        Map<Long, AccountInfo> people = accounts.findAccounts(found.stream()
                .flatMap(exercise -> Stream.of(exercise.createdById(), exercise.reviewedById()))
                .filter(Objects::nonNull)
                .collect(Collectors.toSet()));
        Map<Long, ExerciseView> views =
                views(found).stream().collect(Collectors.toMap(ExerciseView::id, Function.identity()));
        return found.stream()
                .map(exercise -> new ManagedExerciseView(
                        views.get(exercise.id()),
                        exercise.status(),
                        people.get(exercise.createdById()).fullName(),
                        exercise.submittedAt(),
                        exercise.reviewedById() == null ? null : people.get(exercise.reviewedById()).fullName(),
                        exercise.reviewedAt(),
                        exercise.reviewNote(),
                        namesakes.getOrDefault(exercise.id(), List.of()),
                        viewer.reviewer() || exercise.isUnpublished()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExerciseInfo> findPublished() {
        return infos(exercises.findByStatus(ExerciseStatus.PUBLISHED));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExerciseInfo> find(Collection<Long> ids) {
        return ids.isEmpty() ? List.of() : infos(exercises.findByIdIn(ids));
    }

    private List<ExerciseInfo> infos(List<Exercise> found) {
        Set<Long> removed = equipmentOf(found).stream()
                .filter(item -> !item.isListed()).map(Equipment::id).collect(Collectors.toSet());
        Map<Long, Exercise> byId = found.stream().collect(Collectors.toMap(Exercise::id, Function.identity()));
        return views(found).stream()
                .map(view -> new ExerciseInfo(
                        view.summary(),
                        view.content().perSide(),
                        view.secondaryMuscles(),
                        view.content().contraindications(),
                        byId.get(view.id()).isPublished()
                                && Collections.disjoint(view.content().equipmentIds(), removed)))
                .toList();
    }

    private List<Equipment> equipmentOf(List<Exercise> found) {
        return equipment.findByIdIn(found.stream()
                .flatMap(exercise -> exercise.content().equipmentIds().stream())
                .collect(Collectors.toSet()));
    }

    private List<ExerciseView> views(List<Exercise> found) {
        List<MuscleGroup> muscles = muscleGroups.findAllByOrderBySortOrder();
        Map<Long, String> equipmentNames = equipmentOf(found).stream()
                .collect(Collectors.toMap(Equipment::id, Equipment::name));
        return found.stream()
                .map(exercise -> {
                    ExerciseContent content = exercise.content();
                    return new ExerciseView(
                            exercise.id(),
                            content,
                            named(muscles, content.primaryMuscleIds()),
                            named(muscles, content.secondaryMuscleIds()),
                            content.equipmentIds().stream().map(equipmentNames::get).sorted().toList());
                })
                .toList();
    }

    private static List<MuscleGroupInfo> named(List<MuscleGroup> all, Collection<Long> ids) {
        return all.stream().filter(muscle -> ids.contains(muscle.id())).map(ExerciseService::infoOf).toList();
    }

    private static MuscleGroupInfo infoOf(MuscleGroup muscle) {
        return new MuscleGroupInfo(muscle.id(), muscle.code(), muscle.name());
    }
}
