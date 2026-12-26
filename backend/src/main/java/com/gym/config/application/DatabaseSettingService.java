package com.gym.config.application;

import com.gym.config.SettingKey;
import com.gym.config.SettingService;
import com.gym.config.SettingValueType;
import com.gym.config.domain.SystemSetting;
import com.gym.config.domain.SystemSettingRepository;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalTime;
import java.util.function.Function;
import org.springframework.stereotype.Service;

@Service
class DatabaseSettingService implements SettingService {

    private final SystemSettingRepository settings;

    DatabaseSettingService(SystemSettingRepository settings) {
        this.settings = settings;
    }

    @Override
    public int getInt(SettingKey key) {
        return read(key, SettingValueType.INT, Integer::valueOf);
    }

    @Override
    public BigDecimal getDecimal(SettingKey key) {
        return read(key, SettingValueType.DECIMAL, BigDecimal::new);
    }

    @Override
    public String getString(SettingKey key) {
        return read(key, SettingValueType.STRING, Function.identity());
    }

    @Override
    public LocalTime getTime(SettingKey key) {
        return read(key, SettingValueType.TIME, LocalTime::parse);
    }

    private <T> T read(SettingKey key, SettingValueType type, Function<String, T> parser) {
        if (key.type() != type) {
            throw new IllegalArgumentException("Tham số " + key.key() + " có kiểu " + key.type() + ", không phải " + type);
        }
        String value = settings.findById(key.key())
                .map(SystemSetting::value)
                .orElseThrow(() -> new IllegalStateException("Thiếu tham số " + key.key()));
        try {
            return parser.apply(value);
        } catch (NumberFormatException | DateTimeException e) {
            throw new IllegalStateException("Tham số " + key.key() + " có giá trị không đúng kiểu " + type, e);
        }
    }
}
