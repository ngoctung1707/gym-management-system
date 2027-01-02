package com.gym.body.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.body.BodyAssessmentDetails;
import com.gym.body.BodyMeasurement;
import com.gym.body.FindingBasis;
import com.gym.body.FindingType;
import com.gym.body.GoalCatalog;
import com.gym.body.ImpactChangeHandler;
import com.gym.body.domain.AssessmentThresholds;
import com.gym.body.domain.BodyAssessment;
import com.gym.body.domain.BodyAssessmentFinding;
import com.gym.body.domain.BodyAssessmentRepository;
import com.gym.body.domain.BodyAssessmentResult;
import com.gym.body.domain.BodyAssessmentService;
import com.gym.body.domain.BodyMetric;
import com.gym.body.domain.BodyMetricRepository;
import com.gym.body.domain.MetricSource;
import com.gym.body.domain.SuggestedGoals;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.exercise.ImpactLevel;
import com.gym.profile.ProfileApi;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lưu chỉ số cơ thể, đánh giá thể trạng và đọc lại (UC-BODY-02, 06, 07). */
@Service
public class BodyMetricService implements BodyApi {

    private final BodyMetricRepository metrics;
    private final BodyAssessmentRepository assessments;
    private final ProfileApi profiles;
    private final SettingService settings;
    private final GymCalendar calendar;
    private final Clock clock;
    private final GoalCatalog goals;
    private final ObjectProvider<ImpactChangeHandler> impactChanges;

    BodyMetricService(
            BodyMetricRepository metrics,
            BodyAssessmentRepository assessments,
            ProfileApi profiles,
            SettingService settings,
            GymCalendar calendar,
            Clock clock,
            GoalCatalog goals,
            ObjectProvider<ImpactChangeHandler> impactChanges) {
        this.metrics = metrics;
        this.assessments = assessments;
        this.profiles = profiles;
        this.settings = settings;
        this.calendar = calendar;
        this.clock = clock;
        this.goals = goals;
        this.impactChanges = impactChanges;
    }

    /**
     * Hội viên tự nhập.
     *
     * @throws BusinessException {@code FUTURE_DATE}, {@code DUPLICATE_MEASUREMENT}
     */
    @Transactional
    public Saved create(long userId, BodyMeasurement measurement) {
        return save(memberOf(userId), measurement);
    }

    /** Mới nhất trước; {@code from}, {@code to} tính cả hai đầu, {@code null} là không giới hạn. */
    @Transactional(readOnly = true)
    public List<BodyMetricView> list(long userId, LocalDate from, LocalDate to) {
        return upToNow(metrics.findByMemberIdOrderByMeasuredAtDesc(memberOf(userId)), clock.instant()).stream()
                .filter(metric -> {
                    LocalDate date = metric.measuredAt().atZone(clock.getZone()).toLocalDate();
                    return (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
                })
                .map(BodyMetricView::of)
                .toList();
    }

    /** @throws BusinessException {@code NOT_FOUND} khi chưa có lần đo nào */
    @Transactional(readOnly = true)
    public BodyAssessmentDetails latestAssessment(long userId) {
        return assessmentDetails(memberOf(userId)).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BodyAssessmentDetails> assessmentDetails(long memberId) {
        return assessments.findFirstByMemberIdOrderByIdDesc(memberId).map(assessment -> {
            List<BodyMetric> all = metrics.findByMemberIdOrderByMeasuredAtDesc(memberId);
            List<BodyMetric> known = upToNow(all, clock.instant());
            boolean suggestMeasure = !known.isEmpty() && assess(memberId, known).suggestMeasure();
            return detailsOf(assessment, all, suggestMeasure);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasMetrics(long memberId) {
        return metrics.existsByMemberId(memberId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AssessmentInfo> currentAssessment(long memberId) {
        return assessments.findFirstByMemberIdOrderByIdDesc(memberId).map(this::infoOf);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AssessmentInfo> findAssessment(long assessmentId) {
        return assessments.findById(assessmentId).map(this::infoOf);
    }

    private AssessmentInfo infoOf(BodyAssessment assessment) {
        Instant measuredAt = assessment
                .newestSeen(metrics.findByMemberIdOrderByMeasuredAtDesc(assessment.memberId())).measuredAt();
        long age = ChronoUnit.DAYS.between(measuredAt.atZone(clock.getZone()).toLocalDate(), calendar.today());
        Map<String, String> suggested = new HashMap<>();
        SuggestedGoals.withReasons(assessment.maxImpactLevel(), assessment.findings())
                .forEach((goal, findings) -> suggested.put(goal, reasonOf(findings)));
        return new AssessmentInfo(assessment.id(), assessment.maxImpactLevel(), measuredAt,
                age > settings.getInt(SettingKey.BODY_METRIC_VALID_DAYS), suggested);
    }

    private static String reasonOf(Collection<FindingType> findings) {
        return findings.stream()
                .map(finding -> switch (finding) {
                    case HIGH_BMI -> "BMI cao";
                    case HIGH_BODY_FAT -> "tỉ lệ mỡ cao";
                    case HIGH_VISCERAL_FAT -> "mỡ nội tạng cao";
                    case LOW_MUSCLE_MASS -> "khối cơ dưới mức chuẩn";
                })
                .collect(Collectors.joining(", ", "Gợi ý vì ", ""));
    }

    @Override
    @Transactional
    public void recordMetric(long memberId, BodyMeasurement measurement) {
        save(memberId, measurement);
    }

    private Saved save(long memberId, BodyMeasurement measurement) {
        Instant now = clock.instant();
        if (measurement.measuredAt().isAfter(now)) {
            throw new BusinessException(ErrorCode.FUTURE_DATE);
        }
        // Hai lần lưu cùng lúc phải chạy lần lượt, nếu không mỗi lần đánh giá mà không thấy số của lần kia.
        profiles.lockMember(memberId);
        if (metrics.existsByMemberIdAndMeasuredAt(memberId, measurement.measuredAt())) {
            throw new BusinessException(ErrorCode.DUPLICATE_MEASUREMENT);
        }
        BodyMetric metric = metrics.save(new BodyMetric(memberId, MetricSource.MANUAL, measurement, now));
        List<BodyMetric> known = upToNow(metrics.findByMemberIdOrderByMeasuredAtDesc(memberId), now);
        BodyAssessmentResult result = assess(memberId, known);
        BodyAssessment assessment = assessments.save(new BodyAssessment(memberId, metric.id(), result, now));
        ImpactChangeHandler handler = impactChanges.getIfAvailable();
        boolean proposalCreated =
                handler != null && handler.onAssessed(memberId, assessment.id(), result.maxImpactLevel());
        return new Saved(BodyMetricView.of(metric), detailsOf(assessment, known, result.suggestMeasure()), proposalCreated);
    }

    private BodyAssessmentResult assess(long memberId, List<BodyMetric> known) {
        AssessmentThresholds thresholds = new AssessmentThresholds(
                settings.getDecimal(SettingKey.BODY_BMI_MODERATE),
                settings.getDecimal(SettingKey.BODY_BMI_HIGH),
                settings.getDecimal(SettingKey.BODY_FAT_HIGH_MALE),
                settings.getDecimal(SettingKey.BODY_FAT_HIGH_FEMALE),
                settings.getDecimal(SettingKey.BODY_VISCERAL_HIGH),
                settings.getDecimal(SettingKey.BODY_SMM_LOW_PERCENT),
                settings.getInt(SettingKey.BODY_METRIC_VALID_DAYS));
        return new BodyAssessmentService(
                        profiles.findMember(memberId).orElseThrow().gender(), thresholds, calendar.today(),
                        clock.getZone())
                .assess(known.stream().map(BodyMetric::measurement).toList());
    }

    private BodyAssessmentDetails detailsOf(
            BodyAssessment assessment, List<BodyMetric> metrics, boolean suggestMeasure) {
        List<BodyAssessmentFinding> findings = assessment.findings();
        return new BodyAssessmentDetails(
                assessment.id(),
                assessment.assessedAt(),
                PlainNumber.of(assessment.newestSeen(metrics).measurement().bmi()),
                assessment.maxImpactLevel(),
                findings.stream().map(finding -> new BodyAssessmentDetails.Finding(
                        finding.type(),
                        PlainNumber.of(finding.measuredValue()),
                        PlainNumber.of(finding.thresholdValue()),
                        finding.basis(),
                        finding.measuredAt(),
                        effectOf(finding.type(), assessment.maxImpactLevel()))).toList(),
                goals.findActive(SuggestedGoals.of(assessment.maxImpactLevel(), findings)),
                suggestMeasure || findings.stream().anyMatch(finding -> finding.basis() == FindingBasis.ESTIMATED),
                BodyAssessmentDetails.DISCLAIMER);
    }

    private static String effectOf(FindingType type, ImpactLevel maxImpactLevel) {
        return switch (type) {
            case HIGH_BMI -> "Kế hoạch tập chỉ dùng bài va đập thấp";
            // % mỡ cao mà BMI dưới ngưỡng vừa thì không hạ mức va đập.
            case HIGH_BODY_FAT -> maxImpactLevel == ImpactLevel.HIGH
                    ? "Không hạn chế bài tập"
                    : "Kế hoạch tập không dùng bài va đập cao";
            case HIGH_VISCERAL_FAT, LOW_MUSCLE_MASS -> "Không hạn chế bài tập";
        };
    }

    /** Đồng hồ demo lùi lại thì có lần đo nằm ở tương lai: coi như chưa có. */
    private static List<BodyMetric> upToNow(List<BodyMetric> metrics, Instant now) {
        return metrics.stream().filter(metric -> !metric.measuredAt().isAfter(now)).toList();
    }

    private long memberOf(long userId) {
        return profiles.findMemberId(userId).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    public record Saved(BodyMetricView metric, BodyAssessmentDetails assessment, boolean proposalCreated) {
    }
}
