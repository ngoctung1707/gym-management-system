package com.gym.config.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestcontainersConfiguration;
import com.gym.config.ErrorCode;
import java.sql.SQLException;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class ConstraintErrorsTests {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void moiTenTrongBangDeuCoTrongCsdl() {
        // Chỉ mục duy nhất có điều kiện không nằm trong pg_constraint nhưng PostgreSQL vẫn báo tên như ràng buộc.
        assertThat(jdbc.queryForList("""
                SELECT conname FROM pg_constraint
                UNION SELECT indexrelid::regclass::text FROM pg_index WHERE indisunique""", String.class))
                .containsAll(ConstraintErrors.CODES.keySet());
    }

    @Test
    void doiTenRangBuocThanhMaLoi() {
        assertThat(ConstraintErrors.codeOf(violation("app_user_email_key"))).isEqualTo(ErrorCode.EMAIL_TAKEN);
        assertThat(ConstraintErrors.codeOf(violation("app_user_phone_key"))).isEqualTo(ErrorCode.PHONE_TAKEN);
        assertThat(ConstraintErrors.codeOf(violation("ux_membership_pending")))
                .isEqualTo(ErrorCode.PENDING_MEMBERSHIP_EXISTS);
        assertThat(ConstraintErrors.codeOf(violation("ux_membership_upcoming")))
                .isEqualTo(ErrorCode.UPCOMING_MEMBERSHIP_EXISTS);
        assertThat(ConstraintErrors.codeOf(violation("body_metric_member_id_measured_at_key")))
                .isEqualTo(ErrorCode.DUPLICATE_MEASUREMENT);
        assertThat(ConstraintErrors.codeOf(violation("ux_plan_generation_running")))
                .isEqualTo(ErrorCode.GENERATION_IN_PROGRESS);
        assertThat(ConstraintErrors.codeOf(violation("ux_workout_plan_pending")))
                .isEqualTo(ErrorCode.REVIEW_IN_PROGRESS);
        assertThat(ConstraintErrors.codeOf(violation("rang_buoc_la"))).isEqualTo(ErrorCode.INTERNAL_ERROR);
        assertThat(ConstraintErrors.codeOf(violation(null))).isEqualTo(ErrorCode.INTERNAL_ERROR);
        assertThat(ConstraintErrors.codeOf(new DataIntegrityViolationException("a"))).isEqualTo(ErrorCode.INTERNAL_ERROR);
    }

    private static DataIntegrityViolationException violation(String constraint) {
        return new DataIntegrityViolationException("a", new ConstraintViolationException("b", new SQLException(), constraint));
    }
}
