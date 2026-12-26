package com.gym.config;

import java.math.BigDecimal;
import java.time.LocalTime;

/** Đọc tham số hệ thống. Luôn đọc từ CSDL, nên sửa tham số có hiệu lực ngay. Gọi sai kiểu của khóa thì báo lỗi. */
public interface SettingService {

    int getInt(SettingKey key);

    BigDecimal getDecimal(SettingKey key);

    String getString(SettingKey key);

    LocalTime getTime(SettingKey key);
}
