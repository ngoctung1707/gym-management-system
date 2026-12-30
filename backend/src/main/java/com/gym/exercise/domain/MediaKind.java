package com.gym.exercise.domain;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/** Loại tệp nhận được, xác định theo nội dung đầu tệp chứ không theo tên hay loại do người gửi khai. */
public enum MediaKind {
    JPEG("jpg", 5),
    PNG("png", 5),
    MP4("mp4", 100);

    /** Số byte đầu tệp cần đọc để nhận dạng. */
    public static final int HEADER_LENGTH = 12;

    private static final byte[] JPEG_START = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_START = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private final String extension;
    private final long maxBytes;

    MediaKind(String extension, int maxMegabytes) {
        this.extension = extension;
        this.maxBytes = maxMegabytes * 1024L * 1024L;
    }

    public static Optional<MediaKind> of(byte[] header) {
        if (startsWith(header, JPEG_START)) {
            return Optional.of(JPEG);
        }
        if (startsWith(header, PNG_START)) {
            return Optional.of(PNG);
        }
        return isMp4(header) ? Optional.of(MP4) : Optional.empty();
    }

    public static boolean isImage(String path) {
        return path.endsWith("." + JPEG.extension) || path.endsWith("." + PNG.extension);
    }

    public static boolean isVideo(String path) {
        return path.endsWith("." + MP4.extension);
    }

    /** Ảnh HEIC và video MOV của iPhone cũng có {@code ftyp}, phải xét cả nhãn đứng sau. */
    private static boolean isMp4(byte[] header) {
        if (header.length < HEADER_LENGTH || !ascii(header, 4).equals("ftyp")) {
            return false;
        }
        String brand = ascii(header, 8);
        return brand.startsWith("iso") || brand.startsWith("mp4") || brand.startsWith("M4V")
                || brand.equals("avc1") || brand.equals("MSNV") || brand.equals("dash");
    }

    private static String ascii(byte[] bytes, int from) {
        return new String(bytes, from, 4, StandardCharsets.US_ASCII);
    }

    private static boolean startsWith(byte[] bytes, byte[] prefix) {
        return bytes.length >= prefix.length && Arrays.equals(Arrays.copyOf(bytes, prefix.length), prefix);
    }

    public String extension() {
        return extension;
    }

    public long maxBytes() {
        return maxBytes;
    }
}
