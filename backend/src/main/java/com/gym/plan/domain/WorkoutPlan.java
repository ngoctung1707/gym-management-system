package com.gym.plan.domain;

import com.gym.config.ErrorCode;
import com.gym.config.IllegalStateTransitionException;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Kế hoạch tập: {@code DRAFT → ACTIVE} khi hội viên không có PT, {@code DRAFT → PENDING_REVIEW → ACTIVE} khi có, và kết
 * thúc ở {@code ARCHIVED} (baseline mục 7.4).
 */
@Entity
public class WorkoutPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long memberId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goal_id", updatable = false)
    private TrainingGoal goal;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "split_id", updatable = false)
    private WorkoutSplit split;

    @Column(updatable = false)
    private Long bodyAssessmentId;

    @Enumerated(EnumType.STRING)
    private Level level;

    private Integer[] availableDays;

    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int maxSessionMinutes;

    private String[] injuredRegions;

    @Enumerated(EnumType.STRING)
    private PlanStatus status;

    @Enumerated(EnumType.STRING)
    private PlanSource generatedBy;

    @Column(updatable = false)
    private Long createdById;

    private Long reviewedById;
    private Instant reviewedAt;
    private String rejectReason;
    private LocalDate startDate;

    /** Ngày cuối, tính cả ngày này. */
    private LocalDate endDate;

    @Column(updatable = false)
    private Instant createdAt;

    private Instant archivedAt;

    /** Lúc vào trạng thái hiện tại. */
    private Instant statusChangedAt;

    @OneToMany(mappedBy = "plan", cascade = CascadeType.PERSIST)
    @OrderBy("sessionOrder")
    @BatchSize(size = 20)
    private List<WorkoutPlanSession> sessions = new ArrayList<>();

    protected WorkoutPlan() {
    }

    /** Bản nháp chưa có buổi nào, thêm bằng {@link #addSession}. */
    public WorkoutPlan(
            long memberId,
            TrainingGoal goal,
            WorkoutSplit split,
            long bodyAssessmentId,
            TrainingPreferences preferences,
            PlanSource generatedBy,
            long createdById,
            Instant now) {
        this.memberId = memberId;
        this.goal = goal;
        this.split = split;
        this.bodyAssessmentId = bodyAssessmentId;
        this.level = preferences.level();
        snapshot(preferences);
        this.status = PlanStatus.DRAFT;
        this.statusChangedAt = now;
        this.generatedBy = generatedBy;
        this.createdById = createdById;
        this.createdAt = now;
    }

    /** Thêm buổi kế tiếp, bài theo đúng thứ tự tập. */
    public void addSession(int dayOfWeek, int estimatedMinutes, List<SelectedExercise> exercises) {
        int order = sessions.size() + 1;
        sessions.add(new WorkoutPlanSession(
                this, split.templateOf(order), order, dayOfWeek, estimatedMinutes, exercises));
    }

    /** Hội viên có PT bấm Áp dụng. */
    public void submitForReview(Instant now) {
        require(PlanStatus.DRAFT, ErrorCode.PLAN_NOT_DRAFT);
        changeTo(PlanStatus.PENDING_REVIEW, now);
    }

    /** Hết phân công PT khi còn chờ duyệt: hội viên tự quyết định, hạn của bản nháp tính lại từ đầu. */
    public void returnToDraft(Instant now) {
        require(PlanStatus.PENDING_REVIEW, ErrorCode.PLAN_NOT_PENDING_REVIEW);
        changeTo(PlanStatus.DRAFT, now);
    }

    /**
     * PT sửa kế hoạch đang chờ duyệt. Kiểu lịch, số buổi và thứ tự buổi giữ nguyên.
     *
     * <p>Bài cũ phải được xóa khỏi CSDL trước bằng {@link #clearExercises}: ràng buộc trùng thứ tự, trùng bài kiểm tra từng
     * câu lệnh.
     *
     * @param edited theo thứ tự buổi, đã qua {@link TrainerPlanChecker}
     * @param estimatedMinutes thời lượng của từng buổi
     */
    public void edit(List<EditedSession> edited, List<Integer> estimatedMinutes, TrainingPreferences preferences) {
        requireEditable();
        for (int i = 0; i < sessions.size(); i++) {
            sessions.get(i).edit(edited.get(i), estimatedMinutes.get(i));
        }
        snapshot(preferences);
    }

    public void clearExercises() {
        requireEditable();
        sessions.forEach(WorkoutPlanSession::clearExercises);
    }

    /** @throws IllegalStateTransitionException {@code PLAN_NOT_EDITABLE} */
    public void requireEditable() {
        require(PlanStatus.PENDING_REVIEW, ErrorCode.PLAN_NOT_EDITABLE);
    }

    /** Hội viên không có PT bấm Áp dụng. */
    public void activate(LocalDate start, int weeks, Instant now) {
        require(PlanStatus.DRAFT, ErrorCode.PLAN_NOT_DRAFT);
        begin(start, weeks, now);
    }

    /**
     * Chụp lại hồ sơ lúc duyệt: PT đã quyết định dựa trên hồ sơ này, nên chỉ thay đổi về sau mới đáng báo (BR-25).
     *
     * @param reviewerUserId tài khoản của PT đang phụ trách
     */
    public void approve(
            long reviewerUserId, TrainingPreferences preferences, LocalDate start, int weeks, Instant now) {
        require(PlanStatus.PENDING_REVIEW, ErrorCode.PLAN_NOT_PENDING_REVIEW);
        reviewedById = reviewerUserId;
        reviewedAt = now;
        snapshot(preferences);
        begin(start, weeks, now);
    }

    /** PT trả lại. Kế hoạch đang tập của hội viên không bị ảnh hưởng. */
    public void reject(long reviewerUserId, String reason, Instant now) {
        require(PlanStatus.PENDING_REVIEW, ErrorCode.PLAN_NOT_PENDING_REVIEW);
        reviewedById = reviewerUserId;
        reviewedAt = now;
        rejectReason = reason;
        archive(now);
    }

    private void snapshot(TrainingPreferences preferences) {
        availableDays = Days.toColumn(preferences.availableDays());
        maxSessionMinutes = preferences.maxSessionMinutes();
        injuredRegions = preferences.injuredRegions().stream().sorted().map(Enum::name).toArray(String[]::new);
    }

    private void begin(LocalDate start, int weeks, Instant now) {
        changeTo(PlanStatus.ACTIVE, now);
        startDate = start;
        endDate = start.plusWeeks(weeks).minusDays(1);
    }

    /** Có kế hoạch khác thay, hoặc bản nháp bị bỏ. */
    public void archive(Instant now) {
        if (status == PlanStatus.ARCHIVED) {
            throw new IllegalStateTransitionException(ErrorCode.PLAN_NOT_DRAFT);
        }
        changeTo(PlanStatus.ARCHIVED, now);
        archivedAt = now;
    }

    private void changeTo(PlanStatus next, Instant now) {
        status = next;
        statusChangedAt = now;
    }

    /**
     * Hội viên đổi ngày rảnh mà kiểu lịch và số buổi vẫn như cũ (BR-25). Buổi đã sinh không đổi theo.
     *
     * @param days ngày mới của từng buổi, theo thứ tự buổi
     */
    public void moveTrainingDays(List<Integer> days, Set<Integer> newAvailableDays) {
        for (int i = 0; i < sessions.size(); i++) {
            sessions.get(i).moveTo(days.get(i));
        }
        availableDays = Days.toColumn(newAvailableDays);
    }

    /** Ngày rảnh đổi mà lịch tập không đổi. */
    public void acceptAvailableDays(Set<Integer> newAvailableDays) {
        availableDays = Days.toColumn(newAvailableDays);
    }

    private void require(PlanStatus expected, ErrorCode otherwise) {
        if (status != expected) {
            throw new IllegalStateTransitionException(otherwise);
        }
    }

    /** Bản nháp để quá lâu không áp dụng. */
    public boolean isExpiredDraft(Duration timeToLive, Instant now) {
        return status == PlanStatus.DRAFT && statusChangedAt.plus(timeToLive).isBefore(now);
    }

    /** Bản nháp hội viên tự tạo mà chưa từng gửi thì PT không được xem. */
    public boolean isVisibleToTrainer() {
        return status == PlanStatus.PENDING_REVIEW
                || startDate != null
                || reviewedById != null
                || generatedBy == PlanSource.TRAINER;
    }

    public boolean isReviewed() {
        return reviewedById != null;
    }

    /** Tuần thứ mấy của kế hoạch, từ 1; {@code null} khi không đang chạy vào ngày đó. */
    public Integer weekOn(LocalDate date) {
        return status != PlanStatus.ACTIVE || date.isBefore(startDate) || date.isAfter(endDate)
                ? null
                : (int) ChronoUnit.WEEKS.between(startDate, date) + 1;
    }

    /** Số tuần đã chốt lúc áp dụng, {@code null} khi chưa áp dụng. */
    public Integer totalWeeks() {
        return startDate == null ? null : (int) ChronoUnit.WEEKS.between(startDate, endDate.plusDays(1));
    }

    public Long id() {
        return id;
    }

    public Long memberId() {
        return memberId;
    }

    public TrainingGoal goal() {
        return goal;
    }

    public WorkoutSplit split() {
        return split;
    }

    public Long bodyAssessmentId() {
        return bodyAssessmentId;
    }

    public Level level() {
        return level;
    }

    public Set<Integer> availableDays() {
        return Days.fromColumn(availableDays);
    }

    public int maxSessionMinutes() {
        return maxSessionMinutes;
    }

    /** Vùng chấn thương lúc soạn, hoặc lúc PT sửa hay duyệt. Dữ liệu sức khỏe: không ghi log. */
    public Set<BodyRegion> injuredRegions() {
        return Arrays.stream(injuredRegions).map(BodyRegion::valueOf).collect(Collectors.toUnmodifiableSet());
    }

    public Instant statusChangedAt() {
        return statusChangedAt;
    }

    public PlanStatus status() {
        return status;
    }

    public PlanSource generatedBy() {
        return generatedBy;
    }

    public Long reviewedById() {
        return reviewedById;
    }

    public Instant reviewedAt() {
        return reviewedAt;
    }

    public String rejectReason() {
        return rejectReason;
    }

    public LocalDate startDate() {
        return startDate;
    }

    public LocalDate endDate() {
        return endDate;
    }

    public Instant createdAt() {
        return createdAt;
    }

    /** Theo thứ tự buổi. */
    public List<WorkoutPlanSession> sessions() {
        return List.copyOf(sessions);
    }
}
