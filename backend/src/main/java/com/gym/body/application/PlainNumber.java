package com.gym.body.application;

import java.math.BigDecimal;

public final class PlainNumber {

    private PlainNumber() {
    }

    /** Bỏ số 0 thừa của cột CSDL: {@code 62.40} thành {@code 62.4}, {@code 30.00} thành {@code 30}. */
    public static BigDecimal of(BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal stripped = value.stripTrailingZeros();
        // Không để ra dạng 3E+1.
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }
}
