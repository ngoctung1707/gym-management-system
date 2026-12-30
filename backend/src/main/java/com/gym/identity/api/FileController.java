package com.gym.identity.api;

import com.gym.config.BusinessException;
import com.gym.config.EndpointPermission;
import com.gym.config.ErrorCode;
import com.gym.config.FileCategory;
import com.gym.config.FileStorage;
import com.gym.identity.CurrentUser;
import java.time.Duration;
import java.util.Map;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * Trả tệp trong kho. Chỉ tệp của bài tập xem được khi chưa đăng nhập; ảnh chat (T2-02) và ảnh đại diện (T2-12) chưa có
 * quy tắc xem nên chưa ai xem được.
 *
 * <p>Nằm ở {@code identity} vì {@code config} không được biết người gọi là ai.
 */
@RestController
class FileController {

    /** Đuôi tệp do hệ thống đặt theo loại đã nhận dạng lúc tải lên. */
    private static final Map<String, MediaType> TYPES = Map.of(
            "jpg", MediaType.IMAGE_JPEG,
            "png", MediaType.IMAGE_PNG,
            "mp4", MediaType.valueOf("video/mp4"));

    private final FileStorage files;

    FileController(FileStorage files) {
        this.files = files;
    }

    /** Spring tự trả từng phần theo header {@code Range}. */
    @GetMapping("/api/files/{category}/{name}")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<Resource> getFile(
            @AuthenticationPrincipal CurrentUser current, @PathVariable String category, @PathVariable String name) {
        if (!category.equals(FileCategory.EXERCISES.folder())) {
            throw new BusinessException(current == null ? ErrorCode.UNAUTHENTICATED : ErrorCode.NOT_FOUND);
        }
        Resource file = files.load(category + "/" + name);
        return ResponseEntity.ok()
                .contentType(TYPES.getOrDefault(
                        name.substring(name.lastIndexOf('.') + 1), MediaType.APPLICATION_OCTET_STREAM))
                // Tên tệp không bao giờ được dùng lại cho nội dung khác.
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(file);
    }
}
