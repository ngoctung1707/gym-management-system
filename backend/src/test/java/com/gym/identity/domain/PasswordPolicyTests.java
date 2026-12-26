package com.gym.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PasswordPolicyTests {

    @Test
    void demKyTuChoMucToiThieuVaDemByteChoMucToiDa() {
        assertThat(PasswordPolicy.isAcceptable("a".repeat(7))).isFalse();
        assertThat(PasswordPolicy.isAcceptable("a".repeat(8))).isTrue();
        assertThat(PasswordPolicy.isAcceptable("ậ".repeat(8))).isTrue();
        assertThat(PasswordPolicy.isAcceptable("a".repeat(72))).isTrue();
        assertThat(PasswordPolicy.isAcceptable("a".repeat(73))).isFalse();
        assertThat(PasswordPolicy.isAcceptable("ậ".repeat(24))).isTrue();
        assertThat(PasswordPolicy.isAcceptable("ậ".repeat(24) + "a")).isFalse();
    }
}
