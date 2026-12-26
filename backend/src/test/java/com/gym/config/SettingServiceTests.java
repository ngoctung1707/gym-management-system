package com.gym.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.TestcontainersConfiguration;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class SettingServiceTests {

    @Autowired
    private SettingService settings;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void khoaTrongMaKhopCsdlCaTenVaKieu() {
        Map<String, String> inDatabase = new HashMap<>();
        jdbc.query("SELECT key, value_type FROM system_setting",
                row -> {
                    inDatabase.put(row.getString("key"), row.getString("value_type"));
                });

        assertThat(Arrays.stream(SettingKey.values())
                        .collect(Collectors.toMap(SettingKey::key, key -> key.type().name())))
                .isEqualTo(inDatabase);
    }

    @Test
    void moiThamSoDeuDocDuocTheoKieu() {
        for (SettingKey key : SettingKey.values()) {
            Object value = switch (key.type()) {
                case INT -> settings.getInt(key);
                case DECIMAL -> settings.getDecimal(key);
                case TIME -> settings.getTime(key);
                case STRING, BOOLEAN -> settings.getString(key);
            };
            assertThat(value).as(key.key()).isNotNull();
        }
    }

    @Test
    void docDungGiaTri() {
        assertThat(settings.getInt(SettingKey.CHECKIN_DEDUP_MINUTES)).isEqualTo(120);
        assertThat(settings.getDecimal(SettingKey.ATTENDANCE_LOW_RATIO)).isEqualByComparingTo("0.6");
        assertThat(settings.getString(SettingKey.GYM_NAME)).isEqualTo("SBL Fitness");
        assertThat(settings.getTime(SettingKey.GYM_OPEN_TIME)).isEqualTo(LocalTime.of(5, 30));
    }

    /** Mỗi bước một transaction riêng: đọc trước để lộ ra nếu giá trị cũ bị lưu đệm. */
    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void suaTrongCsdlCoHieuLucNgay() {
        assertThat(readInNewTransaction()).isEqualTo(120);
        try {
            transaction.executeWithoutResult(status -> update("30"));

            assertThat(readInNewTransaction()).isEqualTo(30);
        } finally {
            transaction.executeWithoutResult(status -> update("120"));
        }
    }

    @Test
    void docSaiKieuBaoLoi() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> settings.getInt(SettingKey.GYM_NAME))
                .withMessageContaining("gym.name");
    }

    @Test
    void giaTriHongHoacThieuThamSoBaoRoKhoa() {
        update("nhiều");
        assertThatIllegalStateException()
                .isThrownBy(() -> settings.getInt(SettingKey.CHECKIN_DEDUP_MINUTES))
                .withMessageContaining("checkin.dedup_minutes");

        jdbc.update("DELETE FROM system_setting WHERE key = 'plan.cycle_weeks'");
        assertThatIllegalStateException()
                .isThrownBy(() -> settings.getInt(SettingKey.PLAN_CYCLE_WEEKS))
                .withMessageContaining("plan.cycle_weeks");
    }

    private Integer readInNewTransaction() {
        return transaction.execute(status -> settings.getInt(SettingKey.CHECKIN_DEDUP_MINUTES));
    }

    private void update(String value) {
        jdbc.update("UPDATE system_setting SET value = ? WHERE key = 'checkin.dedup_minutes'", value);
    }
}
