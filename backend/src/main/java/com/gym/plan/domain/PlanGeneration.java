package com.gym.plan.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Một yêu cầu tạo kế hoạch: {@code QUEUED → RUNNING → SUCCEEDED | FAILED} (05 mục 7.6). */
@Entity
public class PlanGeneration {

    @Id
    @GeneratedValue(strategy = jakarta.persistence.GenerationType.IDENTITY)
    private Long id;

    @Column(updatable = false)
    private Long memberId;

    @Enumerated(EnumType.STRING)
    @Column(updatable = false)
    private GenerationType type;

    @Enumerated(EnumType.STRING)
    private GenerationStatus status;

    @Column(updatable = false)
    private Long splitId;

    private Long workoutPlanId;
    private String provider;
    private String model;

    /** Số lần đã gọi AI. */
    @JdbcTypeCode(SqlTypes.SMALLINT)
    private int attempts;

    private String errorCode;

    /** Chỉ mã lỗi và tên lớp lỗi. Không ghi nội dung gửi, nhận hay câu báo lỗi có thể chứa dữ liệu hội viên. */
    private String errorDetail;

    @Column(updatable = false)
    private Instant createdAt;

    private Instant finishedAt;

    protected PlanGeneration() {
    }

    public static PlanGeneration workout(long memberId, long splitId, Instant now) {
        PlanGeneration generation = new PlanGeneration();
        generation.memberId = memberId;
        generation.type = GenerationType.WORKOUT;
        generation.status = GenerationStatus.QUEUED;
        generation.splitId = splitId;
        generation.createdAt = now;
        return generation;
    }

    public void start() {
        if (status != GenerationStatus.QUEUED) {
            throw new IllegalStateException("Yêu cầu " + id + " không còn chờ chạy: " + status);
        }
        status = GenerationStatus.RUNNING;
    }

    /** Ghi lại đã nhờ AI tới đâu, kể cả khi cuối cùng dùng bộ quy tắc. */
    public void recordAi(String provider, String model, int attempts) {
        this.provider = provider;
        this.model = model;
        this.attempts = attempts;
    }

    /** @param note vì sao phải dùng bộ quy tắc, {@code null} khi AI chọn được */
    public void succeed(long planId, String note, Instant now) {
        finish(GenerationStatus.SUCCEEDED, now);
        workoutPlanId = planId;
        errorDetail = note;
    }

    public void fail(String code, String detail, Instant now) {
        finish(GenerationStatus.FAILED, now);
        errorCode = code;
        errorDetail = detail;
    }

    private void finish(GenerationStatus result, Instant now) {
        if (!isOpen()) {
            throw new IllegalStateException("Yêu cầu " + id + " đã kết thúc: " + status);
        }
        status = result;
        finishedAt = now;
    }

    public boolean isOpen() {
        return status == GenerationStatus.QUEUED || status == GenerationStatus.RUNNING;
    }

    public Long id() {
        return id;
    }

    public Long memberId() {
        return memberId;
    }

    public GenerationType type() {
        return type;
    }

    public GenerationStatus status() {
        return status;
    }

    public Long splitId() {
        return splitId;
    }

    public Long workoutPlanId() {
        return workoutPlanId;
    }

    public String errorCode() {
        return errorCode;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant finishedAt() {
        return finishedAt;
    }
}
