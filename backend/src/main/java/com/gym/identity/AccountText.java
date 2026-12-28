package com.gym.identity;

import com.gym.identity.domain.LoginIdentifier;

/** Dạng chuẩn và mẫu kiểm tra của họ tên, email, SĐT. Mẫu áp dụng sau khi đã chuẩn hóa. */
public final class AccountText {

    /** PostgreSQL không nhận ký tự NUL. */
    public static final String NO_CONTROL = "\\P{Cntrl}*";

    /** Một địa chỉ duy nhất, không nhận tên kèm địa chỉ. */
    public static final String EMAIL = "[a-z0-9._%+-]+@[a-z0-9-]+(\\.[a-z0-9-]+)+";

    public static final String PHONE = "0[0-9]{9}";

    private AccountText() {
    }

    public static String fullName(String text) {
        return text == null ? null : text.strip().replaceAll(" +", " ");
    }

    public static String email(String text) {
        return text == null ? null : LoginIdentifier.normalizeEmail(text);
    }

    public static String phone(String text) {
        return text == null ? null : LoginIdentifier.normalizePhone(text);
    }
}
