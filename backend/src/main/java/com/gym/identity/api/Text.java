package com.gym.identity.api;

/** Mẫu dùng chung khi kiểm tra chữ người dùng nhập. */
final class Text {

    /** PostgreSQL không nhận ký tự NUL. */
    static final String NO_CONTROL = "\\P{Cntrl}*";

    /** Áp dụng sau khi đã đổi sang chữ thường. Một địa chỉ duy nhất, không nhận tên kèm địa chỉ. */
    static final String EMAIL = "[a-z0-9._%+-]+@[a-z0-9-]+(\\.[a-z0-9-]+)+";

    private Text() {
    }
}
