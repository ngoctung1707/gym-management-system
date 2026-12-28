package com.gym.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TemporaryPasswordTests {

    @Test
    void datQuyDinhKhongCoKyTuDeNhamVaKhongTrung() {
        var passwords = Stream.generate(TemporaryPassword::generate).limit(1_000).toList();

        assertThat(passwords).doesNotHaveDuplicates()
                .allMatch(PasswordPolicy::isAcceptable)
                .allMatch(password -> password.matches("[a-zA-Z2-9]{12}"))
                .noneMatch(password -> password.matches(".*[0O1lI].*"));
    }
}
