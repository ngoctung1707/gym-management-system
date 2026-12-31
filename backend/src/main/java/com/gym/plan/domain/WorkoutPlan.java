package com.gym.plan.domain;

import com.gym.config.ErrorCode;
import com.gym.config.IllegalStateTransitionException;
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
import java.util.List;
import java.util.Set;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Kế hoạch tập: {@code DRAFT → ACTIVE} khi hội viên không có PT, {@code DRAFT → PENDING_REVIEW → ACTIVE} khi có, và kết
 * thúc ở {@code ARCHIVED} (baseline mục 7.4). Từ chối duyệt làm ở T1-10.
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
        this.availableDays = Days.toColumn(preferences.availableDays());
        this.maxSessionMinutes = preferences.maxSessionMinutes();
        this.status = PlanStatus.DRAFT;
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
    public void submitForReview() {
        require(PlanStatus.DRAFT, ErrorCode.PLAN_NOT_DRAFT);
        status = PlanStatus.PENDING_REVIEW;
    }

    /** Hội viên không có PT bấm Áp dụng. */
    public void activate(LocalDate start, int weeks) {
        require(PlanStatus.DRAFT, ErrorCode.PLAN_NOT_DRAFT);
        begin(start, weeks);
    }

    /** @param reviewerUserId tài khoản của PT đang phụ trách */
    public void approve(long reviewerUserId, LocalDate start, int weeks, Instant now) {
        require(PlanStatus.PENDING_REVIEW, ErrorCode.PLAN_NOT_PENDING_REVIEW);
        reviewedById = reviewerUserId;
        reviewedAt = now;
        begin(start, weeks);
    }

    private void begin(LocalDate start, int weeks) {
        status = PlanStatus.ACTIVE;
        startDate = start;
        endDate = start.plusWeeks(weeks).minusDays(1);
    }

    /** Có kế hoạch khác thay, hoặc bản nháp bị bỏ. */
    public void archive(Instant now) {
        if (status == PlanStatus.ARCHIVED) {
            throw new IllegalStateTransitionException(ErrorCode.PLAN_NOT_DRAFT);
        }
        status = PlanStatus.ARCHIVED;
        archivedAt = now;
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
        return status == PlanStatus.DRAFT && createdAt.plus(timeToLive).isBefore(now);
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
