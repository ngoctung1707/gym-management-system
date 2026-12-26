package com.gym.config;

import java.math.BigDecimal;
import java.time.LocalTime;

/**
 * Đọc tham số hệ thống. Gọi sai kiểu của khóa thì báo lỗi.
 *
 * <p>Không lưu đệm giữa các transaction: sửa xong thì transaction mở sau đó thấy ngay. Trong cùng một transaction, đọc
 * lại một khóa vẫn ra giá trị của lần đọc đầu.
 */
public interface SettingService {

    int getInt(SettingKey key);

    BigDecimal getDecimal(SettingKey key);

    String getString(SettingKey key);

    LocalTime getTime(SettingKey key);
}
