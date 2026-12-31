package com.gym.config.api;

import com.gym.config.ErrorCode;
import java.util.Map;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Ràng buộc trong CSDL là lớp chặn cuối khi hai yêu cầu đến cùng lúc. Chỉ khai báo ràng buộc mà người dùng có thể gặp;
 * ràng buộc khác bị vi phạm là lỗi của hệ thống.
 */
final class ConstraintErrors {

    static final Map<String, ErrorCode> CODES = Map.of(
            "app_user_email_key", ErrorCode.EMAIL_TAKEN,
            "app_user_phone_key", ErrorCode.PHONE_TAKEN,
            "ux_membership_pending", ErrorCode.PENDING_MEMBERSHIP_EXISTS,
            "ux_membership_upcoming", ErrorCode.UPCOMING_MEMBERSHIP_EXISTS,
            "body_metric_member_id_measured_at_key", ErrorCode.DUPLICATE_MEASUREMENT,
            "ux_plan_generation_running", ErrorCode.GENERATION_IN_PROGRESS,
            "ux_workout_plan_pending", ErrorCode.REVIEW_IN_PROGRESS);

    private ConstraintErrors() {
    }

    static ErrorCode codeOf(DataIntegrityViolationException error) {
        return error.getCause() instanceof ConstraintViolationException violation && violation.getConstraintName() != null
                ? CODES.getOrDefault(violation.getConstraintName(), ErrorCode.INTERNAL_ERROR)
                : ErrorCode.INTERNAL_ERROR;
    }
}
