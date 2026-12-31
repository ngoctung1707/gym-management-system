package com.gym.body.domain;

import com.gym.exercise.ImpactLevel;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Kết quả đánh giá tại một thời điểm, giữ nguyên sau khi lưu: kế hoạch tập gắn với đúng đánh giá đã dùng. */
@Entity
public class BodyAssessment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;

    /** Lần đo vừa lưu, làm phát sinh đánh giá này. Nhập bù thì đây không phải lần đo mới nhất. */
    private Long bodyMetricId;

    @Enumerated(EnumType.STRING)
    private ImpactLevel maxImpactLevel;

    private Instant assessedAt;

    @ElementCollection
    @CollectionTable(name = "body_assessment_finding", joinColumns = @JoinColumn(name = "assessment_id"))
    private List<BodyAssessmentFinding> findings;

    protected BodyAssessment() {
    }

    public BodyAssessment(long memberId, long bodyMetricId, BodyAssessmentResult result, Instant now) {
        this.memberId = memberId;
        this.bodyMetricId = bodyMetricId;
        this.maxImpactLevel = result.maxImpactLevel();
        this.findings = new ArrayList<>(result.findings());
        this.assessedAt = now;
    }

    /**
     * Lần đo mới nhất mà đánh giá này đã thấy. Lần đo lưu sau có id lớn hơn, lần đo ở sau giờ đánh giá thì không được
     * xét.
     *
     * @param metrics mọi lần đo của hội viên này
     */
    public BodyMetric newestSeen(List<BodyMetric> metrics) {
        return metrics.stream()
                .filter(metric -> metric.id() <= bodyMetricId && !metric.measuredAt().isAfter(assessedAt))
                .max(Comparator.comparing(BodyMetric::measuredAt))
                .orElseThrow();
    }

    public Long id() {
        return id;
    }

    public Long memberId() {
        return memberId;
    }

    public ImpactLevel maxImpactLevel() {
        return maxImpactLevel;
    }

    public Instant assessedAt() {
        return assessedAt;
    }

    public List<BodyAssessmentFinding> findings() {
        return findings.stream().sorted(Comparator.comparing(BodyAssessmentFinding::type)).toList();
    }
}
