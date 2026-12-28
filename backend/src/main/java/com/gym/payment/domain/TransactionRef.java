package com.gym.payment.domain;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/** Mã giao dịch, ví dụ {@code GD2612287K3M9QXTBC}: đọc qua điện thoại được, không đoán được mã của người khác. */
public final class TransactionRef {

    /** Bỏ 0, 1, I, L, O, U cho khỏi đọc nhầm. */
    private static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTVWXYZ";
    private static final int RANDOM_LENGTH = 10;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");
    private static final SecureRandom RANDOM = new SecureRandom();

    private TransactionRef() {
    }

    public static String online(LocalDate date) {
        return generate("GD", date);
    }

    public static String atCounter(LocalDate date) {
        return generate("TQ", date);
    }

    /** Đúng dạng mã giao dịch không: chỉ chữ, số, gạch ngang nên ghép vào đường dẫn được. */
    public static boolean isWellFormed(String text) {
        return text != null && text.matches("[A-Za-z0-9-]{1,40}");
    }

    private static String generate(String prefix, LocalDate date) {
        StringBuilder ref = new StringBuilder(prefix).append(DATE.format(date));
        RANDOM.ints(RANDOM_LENGTH, 0, ALPHABET.length()).forEach(i -> ref.append(ALPHABET.charAt(i)));
        return ref.toString();
    }
}
