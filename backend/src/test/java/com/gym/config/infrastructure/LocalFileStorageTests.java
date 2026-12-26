package com.gym.config.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.FileCategory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class LocalFileStorageTests {

    private static final byte[] CONTENT = {1, 2, 3};

    @TempDir
    private Path temp;

    private Path root;
    private Path outside;
    private LocalFileStorage storage;

    @BeforeEach
    void setUp() throws IOException {
        root = temp.resolve("files");
        outside = Files.write(temp.resolve("bi-mat.txt"), CONTENT);
        storage = new LocalFileStorage(root.toString());
    }

    @Test
    void luuRoiDocLaiDungNoiDung() throws IOException {
        String path = save();

        assertThat(path).matches("exercises/[0-9a-f-]{36}\\.jpg");
        assertThat(storage.load(path).getContentAsByteArray()).isEqualTo(CONTENT);
        assertThat(root.resolve(path)).exists();
    }

    @Test
    void moiLanLuuMotTenKhac() {
        assertThat(save()).isNotEqualTo(save());
    }

    @Test
    void xoaXongThiKhongDocDuoc() {
        String path = save();

        storage.delete(path);
        storage.delete(path);

        assertNotFound(() -> storage.load(path));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "", "/", "exercises", "exercises/", "bi-mat.txt",
        "../bi-mat.txt", "..\\bi-mat.txt", "exercises/../../bi-mat.txt", "exercises\\..\\..\\bi-mat.txt",
        "exercises/%2e%2e/bi-mat.txt", "/etc/passwd", "C:\\Windows\\win.ini", "exercises/a\0.jpg",
        "khac/00000000-0000-0000-0000-000000000000.jpg",
        "../files/exercises/00000000-0000-0000-0000-000000000000.jpg",
        "exercises/00000000-0000-0000-0000-000000000000.jpg/../../../bi-mat.txt",
        "exercises/00000000-0000-0000-0000-000000000000.jpg"
    })
    void duongDanLaHoacKhongCoTra404(String path) {
        assertNotFound(() -> storage.load(path));
        assertThat(outside).exists();
    }

    @ParameterizedTest
    @ValueSource(strings = {"../bi-mat.txt", "..\\bi-mat.txt", "exercises/../../bi-mat.txt"})
    void khongXoaDuocTepNgoaiThuMuc(String path) {
        assertNotFound(() -> storage.delete(path));
        assertThat(outside).exists();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", ".jpg", "JPG", "jpg/../../x", "../x", "a.b"})
    void duoiTepLaBiTuChoi(String extension) {
        assertThatIllegalArgumentException().isThrownBy(
                () -> storage.save(FileCategory.EXERCISES, extension, new ByteArrayInputStream(CONTENT)));
        assertThat(root).doesNotExist();
    }

    @Test
    void dangLuuMaLoiThiKhongDeLaiTepDo() throws IOException {
        InputStream broken = new InputStream() {
            private int count;

            @Override
            public int read() throws IOException {
                if (count++ < 10) {
                    return 1;
                }
                throw new IOException("đứt kết nối");
            }
        };

        assertThatExceptionOfType(UncheckedIOException.class)
                .isThrownBy(() -> storage.save(FileCategory.EXERCISES, "mp4", broken));

        try (Stream<Path> files = Files.walk(root)) {
            assertThat(files.filter(Files::isRegularFile)).isEmpty();
        }
    }

    private String save() {
        return storage.save(FileCategory.EXERCISES, "jpg", new ByteArrayInputStream(CONTENT));
    }

    private static void assertNotFound(org.assertj.core.api.ThrowableAssert.ThrowingCallable call) {
        assertThatExceptionOfType(BusinessException.class)
                .isThrownBy(call)
                .satisfies(ex -> assertThat(ex.code()).isEqualTo(ErrorCode.NOT_FOUND));
    }
}
