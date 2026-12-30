package com.gym.exercise.domain;

import com.gym.config.ErrorCode;
import com.gym.config.IllegalStateTransitionException;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.ExerciseCategory;
import com.gym.exercise.ImpactLevel;
import com.gym.exercise.Level;
import com.gym.exercise.MeasurementType;
import com.gym.exercise.Mechanic;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.annotations.BatchSize;

/** Bài tập: {@code DRAFT → PENDING_REVIEW → PUBLISHED}, từ chối thì về {@code DRAFT}. Ẩn và thu hồi làm ở T2-13. */
@Entity
public class Exercise {

    private static final int PAGE = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String nameVi;
    private String instructions;

    @Enumerated(EnumType.STRING)
    private ExerciseCategory category;

    @Enumerated(EnumType.STRING)
    private Mechanic mechanic;

    @Enumerated(EnumType.STRING)
    private Level difficulty;

    @Enumerated(EnumType.STRING)
    private ImpactLevel impactLevel;

    @Enumerated(EnumType.STRING)
    private MeasurementType measurementType;

    private boolean perSide;
    private String imagePath;

    @Enumerated(EnumType.STRING)
    private VideoSource videoSource;

    private String videoUrl;

    @Enumerated(EnumType.STRING)
    private ExerciseStatus status;

    @Column(updatable = false)
    private Long createdById;

    /** Cũng là phiên bản của bài đang chờ duyệt: Admin chỉ duyệt được đúng bản đã xem. */
    private Instant submittedAt;

    private Long reviewedById;
    private Instant reviewedAt;
    private String reviewNote;

    @Column(updatable = false)
    private Instant createdAt;

    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "exercise_muscle_group", joinColumns = @JoinColumn(name = "exercise_id"))
    @BatchSize(size = PAGE)
    private Set<TargetMuscle> muscles = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "exercise_contraindication", joinColumns = @JoinColumn(name = "exercise_id"))
    @Column(name = "body_region")
    @Enumerated(EnumType.STRING)
    @BatchSize(size = PAGE)
    private Set<BodyRegion> contraindications = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "exercise_equipment", joinColumns = @JoinColumn(name = "exercise_id"))
    @Column(name = "equipment_id")
    @BatchSize(size = PAGE)
    private Set<Long> equipmentIds = new HashSet<>();

    protected Exercise() {
    }

    /** Bản nháp của {@code authorId}. */
    public Exercise(ExerciseContent content, long authorId, Instant now) {
        this.status = ExerciseStatus.DRAFT;
        this.createdById = authorId;
        this.createdAt = now;
        write(content, now);
    }

    /** Người đăng sửa bài chưa công khai. Bài đang chờ duyệt thành một bản khác, xếp lại cuối hàng chờ. */
    public void reviseByAuthor(ExerciseContent content, Instant now) {
        if (!isUnpublished()) {
            throw changed();
        }
        write(content, now);
        if (status == ExerciseStatus.PENDING_REVIEW) {
            submittedAt = version(now);
        }
    }

    /**
     * Admin sửa bài của bất kỳ ai, trạng thái giữ nguyên.
     *
     * @param seen {@code submittedAt} Admin đang thấy, chỉ xét khi bài chờ duyệt
     */
    public void reviseByReviewer(ExerciseContent content, Instant seen, Instant now) {
        if (status == ExerciseStatus.PENDING_REVIEW && !submittedAt.equals(seen)) {
            throw changed();
        }
        write(content, now);
    }

    public void submit(Instant now) {
        require(ExerciseStatus.DRAFT);
        status = ExerciseStatus.PENDING_REVIEW;
        submittedAt = version(now);
        updatedAt = now;
    }

    /** Admin đăng bài của mình thì không qua bước chờ duyệt (BR-35). */
    public void publish(long reviewerId, Instant now) {
        require(ExerciseStatus.DRAFT);
        finishReview(ExerciseStatus.PUBLISHED, reviewerId, null, now);
    }

    /** @param seen {@code submittedAt} của bản Admin đã xem */
    public void approve(long reviewerId, Instant seen, Instant now) {
        require(ExerciseStatus.PENDING_REVIEW);
        if (!submittedAt.equals(seen)) {
            throw changed();
        }
        finishReview(ExerciseStatus.PUBLISHED, reviewerId, null, now);
    }

    public void reject(long reviewerId, String reason, Instant now) {
        require(ExerciseStatus.PENDING_REVIEW);
        finishReview(ExerciseStatus.DRAFT, reviewerId, reason, now);
    }

    private void finishReview(ExerciseStatus result, long reviewerId, String note, Instant now) {
        status = result;
        reviewedById = reviewerId;
        reviewedAt = now;
        reviewNote = note;
        updatedAt = now;
    }

    private void write(ExerciseContent content, Instant now) {
        name = content.name();
        nameVi = content.nameVi();
        instructions = content.instructions();
        category = content.category();
        mechanic = content.mechanic();
        difficulty = content.difficulty();
        impactLevel = content.impactLevel();
        measurementType = content.measurementType();
        perSide = content.perSide();
        imagePath = content.imagePath();
        videoSource = content.videoSource();
        videoUrl = content.videoUrl();
        Set<TargetMuscle> targets = new HashSet<>();
        content.primaryMuscleIds().forEach(muscle -> targets.add(new TargetMuscle(muscle, MuscleRole.PRIMARY)));
        content.secondaryMuscleIds().forEach(muscle -> targets.add(new TargetMuscle(muscle, MuscleRole.SECONDARY)));
        replace(muscles, targets);
        replace(contraindications, content.contraindications());
        replace(equipmentIds, content.equipmentIds());
        updatedAt = now;
    }

    /** Sửa ngay trên tập đang có, để chỉ ghi phần khác. */
    private static <T> void replace(Set<T> current, Set<T> next) {
        current.retainAll(next);
        current.addAll(next);
    }

    /** CSDL giữ tới micro giây; cắt trước để số trả ra ngay sau khi lưu đúng bằng số đọc lại. */
    private static Instant version(Instant now) {
        return now.truncatedTo(ChronoUnit.MICROS);
    }

    private void require(ExerciseStatus expected) {
        if (status != expected) {
            throw changed();
        }
    }

    private static IllegalStateTransitionException changed() {
        return new IllegalStateTransitionException(ErrorCode.EXERCISE_STATE_CHANGED);
    }

    public boolean isCreatedBy(long userId) {
        return createdById == userId;
    }

    public boolean isPublished() {
        return status == ExerciseStatus.PUBLISHED;
    }

    public boolean isDraft() {
        return status == ExerciseStatus.DRAFT;
    }

    /** Người đăng còn sửa được. */
    public boolean isUnpublished() {
        return status == ExerciseStatus.DRAFT || status == ExerciseStatus.PENDING_REVIEW;
    }

    public Long id() {
        return id;
    }

    public ExerciseContent content() {
        return new ExerciseContent(name, nameVi, instructions, category, mechanic, difficulty, impactLevel,
                measurementType, perSide, muscleIds(MuscleRole.PRIMARY), muscleIds(MuscleRole.SECONDARY),
                Set.copyOf(contraindications), Set.copyOf(equipmentIds), imagePath, videoSource, videoUrl);
    }

    private Set<Long> muscleIds(MuscleRole role) {
        return muscles.stream()
                .filter(muscle -> muscle.role() == role)
                .map(TargetMuscle::muscleGroupId)
                .collect(Collectors.toUnmodifiableSet());
    }

    public ExerciseStatus status() {
        return status;
    }

    public Long createdById() {
        return createdById;
    }

    public Instant submittedAt() {
        return submittedAt;
    }

    public Long reviewedById() {
        return reviewedById;
    }

    public Instant reviewedAt() {
        return reviewedAt;
    }

    public String reviewNote() {
        return reviewNote;
    }
}
