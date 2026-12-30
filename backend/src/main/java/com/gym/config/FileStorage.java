package com.gym.config;

import java.io.InputStream;
import org.springframework.core.io.Resource;

/**
 * Kho tệp. Không kiểm tra loại, dung lượng tệp và quyền xem: đó là việc của nơi gọi.
 *
 * <p>Đường dẫn lạ hoặc không có tệp thì báo {@link ErrorCode#NOT_FOUND}.
 */
public interface FileStorage {

    /** Địa chỉ để hiển thị, tính từ gốc của máy chủ; {@code null} khi không có tệp. */
    static String urlOf(String path) {
        return path == null ? null : "/api/files/" + path;
    }

    /**
     * Lưu với tên do hệ thống sinh, không dùng tên tệp của người gửi.
     *
     * @param extension đuôi tệp không có dấu chấm, suy từ loại tệp đã kiểm tra; chữ thường và số
     * @return đường dẫn tương đối dạng {@code exercises/<uuid>.jpg}, để lưu vào CSDL
     */
    String save(FileCategory category, String extension, InputStream content);

    Resource load(String path);

    /** Tệp đã xóa rồi thì bỏ qua. */
    void delete(String path);
}
