package com.gym.config;

import java.util.Map;

/** Nhật ký thao tác. */
public interface AuditService {

    /**
     * Ghi trong transaction đang mở của thao tác gốc: thao tác bị hủy thì nhật ký cũng bị hủy.
     *
     * @param actorId người thực hiện, {@code null} nếu là tác vụ định kỳ
     * @param targetId {@code null} nếu đối tượng không có id dạng số
     * @param detail không được chứa mật khẩu, token, vector, nội dung chat, khóa bí mật; {@code null} nếu không có
     */
    void record(Long actorId, String action, String targetType, Long targetId, Map<String, Object> detail);
}
