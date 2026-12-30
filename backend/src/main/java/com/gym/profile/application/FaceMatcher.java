package com.gym.profile.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.profile.FaceIdentification;
import com.gym.profile.FaceIdentification.Result;
import com.gym.profile.domain.FaceAnalysis;
import com.gym.profile.domain.FaceAnalyzer;
import com.gym.profile.domain.FaceServiceUnavailableException;
import com.gym.profile.domain.FaceTemplates;
import com.gym.profile.domain.FaceTemplates.Match;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Nhận ra hội viên từ một khung hình. */
@Component
class FaceMatcher {

    private static final Logger log = LoggerFactory.getLogger(FaceMatcher.class);

    private final FaceAnalyzer analyzer;
    private final FaceTemplates templates;
    private final SettingService settings;

    FaceMatcher(FaceAnalyzer analyzer, FaceTemplates templates, SettingService settings) {
        this.analyzer = analyzer;
        this.templates = templates;
        this.settings = settings;
    }

    boolean isUp() {
        return analyzer.isUp();
    }

    /** Ảnh kém chất lượng vẫn được so: người ở quầy chỉ cần được nhận ra, không lưu lại gì. */
    FaceIdentification identify(byte[] image) {
        FaceAnalysis face;
        try {
            face = analyzer.analyze(image);
        } catch (FaceServiceUnavailableException e) {
            log.warn("Không dùng được Face Service: {}", e.getMessage());
            throw new BusinessException(ErrorCode.FACE_SERVICE_UNAVAILABLE);
        }
        return switch (face.status()) {
            case IMAGE_INVALID -> without(Result.IMAGE_INVALID, face);
            case NO_FACE -> without(Result.NO_FACE, face);
            case MULTIPLE_FACES -> without(Result.MULTIPLE_FACES, face);
            case OK -> isSpoofSuspected(face) ? without(Result.SPOOF_SUSPECTED, face) : match(face);
        };
    }

    private boolean isSpoofSuspected(FaceAnalysis face) {
        return face.spoofScore() != null
                && face.spoofScore() >= settings.getDecimal(SettingKey.FACE_SPOOF_THRESHOLD).doubleValue();
    }

    private FaceIdentification match(FaceAnalysis face) {
        Match nearest = templates.nearest(face.template()).orElse(null);
        if (nearest == null) {
            log.info("Không nhận ra khuôn mặt: chưa ai đăng ký");
            return without(Result.NOT_RECOGNIZED, face);
        }
        if (nearest.similarity() < threshold()) {
            // Để dò ngưỡng khi thử tay. Không ghi người gần nhất: họ không phải người đang đứng trước Kiosk.
            log.info("Không nhận ra khuôn mặt: độ tương đồng cao nhất {}",
                    String.format(Locale.ROOT, "%.3f", nearest.similarity()));
            return without(Result.NOT_RECOGNIZED, face);
        }
        return new FaceIdentification(Result.MATCHED, nearest.memberId(), nearest.similarity(), face.faceCount());
    }

    double threshold() {
        return settings.getDecimal(SettingKey.FACE_SIMILARITY_THRESHOLD).doubleValue();
    }

    private static FaceIdentification without(Result result, FaceAnalysis face) {
        return new FaceIdentification(result, null, null, face.faceCount());
    }
}
