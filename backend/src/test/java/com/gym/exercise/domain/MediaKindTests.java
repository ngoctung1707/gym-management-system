package com.gym.exercise.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class MediaKindTests {

    @Test
    void nhanDangAnh() {
        assertThat(MediaKind.of(bytes("\u00ff\u00d8\u00ff\u00e0........"))).hasValue(MediaKind.JPEG);
        assertThat(MediaKind.of(bytes("\u0089PNG\r\n\u001a\n...."))).hasValue(MediaKind.PNG);
    }

    @ParameterizedTest
    @ValueSource(strings = {"isom", "iso6", "mp41", "mp42", "avc1", "M4V ", "MSNV", "dash"})
    void nhanDangMp4(String brand) {
        assertThat(MediaKind.of(bytes("\0\0\0\u0018ftyp" + brand))).hasValue(MediaKind.MP4);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "", "ftyp", "\u00ff\u00d8", "GIF89a......", "<svg xmlns=\"h", "<!DOCTYPE ht", "RIFF....WEBP", "%PDF-1.7....",
        "\0\0\0\u0018ftypheic", "\0\0\0\u0014ftypqt  ", "\0\0\0\u0018ftypmif1", "\0\0\0\u0018ftypis"
    })
    void loaiKhacBiTuChoi(String header) {
        assertThat(MediaKind.of(bytes(header))).isEmpty();
    }

    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }
}
