package com.gym.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.gym.TestcontainersConfiguration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuditServiceTests {

    private static final String ACTION = "KIEM_THU";

    @Autowired
    private AuditService audit;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void ghiDuCacCot() {
        transaction.executeWithoutResult(status -> {
            Long actorId = jdbc.queryForObject("SELECT id FROM app_user WHERE email = 'system@gym.local'", Long.class);

            audit.record(actorId, ACTION, "SystemSetting", 7L, Map.of("key", "gym.name", "soLan", 2));

            assertThat(jdbc.queryForMap("""
                    SELECT actor_id, target_type, target_id, detail->>'key' AS key, (detail->>'soLan')::int AS so_lan
                    FROM audit_log WHERE action = ?""", ACTION))
                    .isEqualTo(Map.of(
                            "actor_id", actorId,
                            "target_type", "SystemSetting",
                            "target_id", 7L,
                            "key", "gym.name",
                            "so_lan", 2));
            status.setRollbackOnly();
        });
    }

    /** Tác vụ định kỳ không có người thực hiện. */
    @Test
    void choPhepThieuNguoiThucHienVaChiTiet() {
        transaction.executeWithoutResult(status -> {
            audit.record(null, ACTION, "Membership", null, null);

            assertThat(jdbc.queryForObject(
                            "SELECT count(*) FROM audit_log WHERE action = ? AND actor_id IS NULL AND detail IS NULL",
                            Integer.class, ACTION))
                    .isOne();
            status.setRollbackOnly();
        });
    }

    @Test
    void thaoTacBiHuyThiNhatKyCungBiHuy() {
        transaction.executeWithoutResult(status -> {
            audit.record(null, ACTION, "Membership", 1L, null);
            status.setRollbackOnly();
        });

        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE action = ?", Integer.class, ACTION))
                .isZero();
    }

    @Test
    void goiNgoaiTransactionBaoLoi() {
        assertThatExceptionOfType(IllegalTransactionStateException.class)
                .isThrownBy(() -> audit.record(null, ACTION, "Membership", 1L, null));
    }
}
