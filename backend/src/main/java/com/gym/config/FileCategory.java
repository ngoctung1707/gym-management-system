package com.gym.config;

import java.util.Locale;

/** Nhóm tệp, cũng là tên thư mục con và {@code category} trong đường dẫn {@code /files/{category}/{name}}. */
public enum FileCategory {
    AVATARS, CHAT, EXERCISES;

    public String folder() {
        return name().toLowerCase(Locale.ROOT);
    }
}
