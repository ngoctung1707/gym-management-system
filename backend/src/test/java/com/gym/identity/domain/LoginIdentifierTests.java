package com.gym.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LoginIdentifierTests {

    @ParameterizedTest
    @CsvSource({
        "' An@Gym.Test ', an@gym.test",
        "0912345678, 0912345678",
        "0912 345.678, 0912345678",
        "+84 912-345-678, 0912345678"
    })
    void duaVeMotDangChuan(String input, String expected) {
        assertThat(LoginIdentifier.normalize(input)).isEqualTo(expected);
    }
}
