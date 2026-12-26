package com.gym.config.infrastructure;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.FileCategory;
import com.gym.config.FileStorage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/** Kho tệp là một thư mục trên máy (01, KT-07). */
@Component
class LocalFileStorage implements FileStorage {

    private static final Pattern EXTENSION = Pattern.compile("[a-z0-9]{1,5}");

    /** Chỉ nhận đúng dạng mà {@link #save} sinh ra, nên không có đường nào ra ngoài thư mục gốc. */
    private static final Pattern STORED_PATH = Pattern.compile(
            Arrays.stream(FileCategory.values()).map(FileCategory::folder).collect(Collectors.joining("|", "(", ")"))
                    + "/[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\." + EXTENSION.pattern());

    private final Path root;

    LocalFileStorage(@Value("${gym.storage.dir}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    @Override
    public String save(FileCategory category, String extension, InputStream content) {
        if (extension == null || !EXTENSION.matcher(extension).matches()) {
            throw new IllegalArgumentException("Đuôi tệp không hợp lệ");
        }
        String path = category.folder() + "/" + UUID.randomUUID() + "." + extension;
        Path target = root.resolve(path);
        Path partial = target.resolveSibling(target.getFileName() + ".part");
        try {
            Files.createDirectories(target.getParent());
            try {
                // Ghi xong mới đổi tên: không ai đọc được tệp còn dở.
                Files.copy(content, partial);
                Files.move(partial, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(partial);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return path;
    }

    @Override
    public Resource load(String path) {
        Path file = resolve(path);
        if (!Files.isRegularFile(file)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return new FileSystemResource(file);
    }

    @Override
    public void delete(String path) {
        try {
            Files.deleteIfExists(resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path resolve(String path) {
        if (path == null || !STORED_PATH.matcher(path).matches()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return root.resolve(path);
    }
}
