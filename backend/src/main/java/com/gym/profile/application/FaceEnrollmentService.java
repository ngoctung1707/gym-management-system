package com.gym.profile.application;

import com.gym.config.AuditService;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.profile.domain.ConsentGrantor;
import com.gym.profile.domain.ConsentRecord;
import com.gym.profile.domain.ConsentRecordRepository;
import com.gym.profile.domain.ConsentType;
import com.gym.profile.domain.FaceAnalysis;
import com.gym.profile.domain.FaceAnalysis.Status;
import com.gym.profile.domain.FaceAnalyzer;
import com.gym.profile.domain.FaceServiceUnavailableException;
import com.gym.profile.domain.FaceTemplate;
import com.gym.profile.domain.FaceTemplates;
import com.gym.profile.domain.FaceTemplates.Match;
import com.gym.profile.domain.FaceTemplates.Stored;
import com.gym.profile.domain.Member;
import com.gym.profile.domain.MemberRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Đăng ký khuôn mặt (UC-AUTH-07). Ảnh chỉ đi qua bộ nhớ tới Face Service, không lưu. */
@Service
public class FaceEnrollmentService {

    /** Phiên bản của câu đồng ý ở MB-24. Đổi câu thì đổi giá trị này. */
    static final String CONSENT_VERSION = "2026-12";

    private static final Logger log = LoggerFactory.getLogger(FaceEnrollmentService.class);

    private final MemberRepository members;
    private final ConsentRecordRepository consents;
    private final FaceAnalyzer analyzer;
    private final FaceTemplates templates;
    private final FaceMatcher matcher;
    private final AuditService audit;
    private final TransactionTemplate transaction;
    private final Clock clock;

    FaceEnrollmentService(
            MemberRepository members,
            ConsentRecordRepository consents,
            FaceAnalyzer analyzer,
            FaceTemplates templates,
            FaceMatcher matcher,
            AuditService audit,
            TransactionTemplate transaction,
            Clock clock) {
        this.members = members;
        this.consents = consents;
        this.analyzer = analyzer;
        this.templates = templates;
        this.matcher = matcher;
        this.audit = audit;
        this.transaction = transaction;
        this.clock = clock;
    }

    public FaceDataStatus status(long userId) {
        return statusOf(memberOf(userId));
    }

    /**
     * Hội viên tự đăng ký; đã đăng ký thì thay toàn bộ dữ liệu cũ.
     *
     * @param images đúng {@link FaceAnalyzer#ENROLLMENT_IMAGES} ảnh
     */
    public FaceDataStatus enroll(long userId, List<byte[]> images, boolean consentAccepted) {
        long memberId = memberOf(userId);
        if (!consentAccepted) {
            throw new BusinessException(ErrorCode.CONSENT_REQUIRED);
        }
        List<FaceTemplate> faces = analyze(images);
        Optional<Match> duplicate = transaction.execute(status -> store(userId, memberId, faces));
        // Ném sau khi transaction đã lưu nhật ký: ném bên trong thì nhật ký cũng bị hủy.
        if (duplicate.isPresent()) {
            throw new BusinessException(ErrorCode.FACE_ALREADY_REGISTERED);
        }
        return statusOf(memberId);
    }

    private List<FaceTemplate> analyze(List<byte[]> images) {
        if (images.stream().anyMatch(image -> image.length == 0)) {
            throw new BusinessException(ErrorCode.FILE_INVALID);
        }
        FaceAnalyzer.Enrollment enrollment;
        try {
            enrollment = analyzer.analyzeEnrollment(images);
        } catch (FaceServiceUnavailableException e) {
            log.warn("Không dùng được Face Service: {}", e.getMessage());
            throw new BusinessException(ErrorCode.FACE_SERVICE_UNAVAILABLE);
        }
        List<FaceAnalysis> faces = enrollment.images();
        if (faces.stream().anyMatch(face -> face.status() == Status.IMAGE_INVALID)) {
            throw new BusinessException(ErrorCode.FILE_INVALID);
        }
        faces.stream().filter(face -> face.status() != Status.OK).findFirst().ifPresent(face -> {
            throw new BusinessException(
                    ErrorCode.FACE_NOT_DETECTED, null, Map.of("faceCount", face.faceCount()));
        });
        if (faces.stream().anyMatch(FaceAnalysis::lowQuality)) {
            throw new BusinessException(ErrorCode.FACE_LOW_QUALITY);
        }
        if (enrollment.minSimilarity() == null || enrollment.minSimilarity() < matcher.threshold()) {
            throw new BusinessException(ErrorCode.FACE_MISMATCH);
        }
        return faces.stream().map(FaceAnalysis::template).toList();
    }

    /** Trả về người đã đăng ký khuôn mặt này; khi đó không lưu gì ngoài nhật ký. */
    private Optional<Match> store(long actorId, long memberId, List<FaceTemplate> faces) {
        members.lockById(memberId).orElseThrow();
        templates.lockEnrollments();
        Optional<Match> duplicate = faces.stream()
                .flatMap(face -> templates.nearestExcept(memberId, face).stream())
                .filter(match -> match.similarity() >= matcher.threshold())
                .findFirst();
        if (duplicate.isPresent()) {
            audit.record(actorId, "FACE_DUPLICATE_REJECTED", "Member", memberId,
                    Map.of("otherMemberId", duplicate.get().memberId()));
            return duplicate;
        }

        Instant now = clock.instant();
        templates.replace(memberId, faces, now);
        consents.findByMemberIdAndTypeAndRevokedAtIsNull(memberId, ConsentType.BIOMETRIC)
                .forEach(consent -> consent.revoke(now));
        consents.save(new ConsentRecord(
                memberId, ConsentType.BIOMETRIC, ConsentGrantor.MEMBER, CONSENT_VERSION, now));
        audit.record(actorId, "FACE_ENROLLED", "Member", memberId, null);
        return Optional.empty();
    }

    private FaceDataStatus statusOf(long memberId) {
        Stored stored = templates.storedOf(memberId);
        return new FaceDataStatus(stored.sampleCount() > 0, stored.enrolledAt(), stored.sampleCount());
    }

    private long memberOf(long userId) {
        return members.findByUserId(userId)
                .map(Member::id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }
}
