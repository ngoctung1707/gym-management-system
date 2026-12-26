package com.gym.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.AdjustableRealTime;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AccessTokenServiceTests {

    private static final String SECRET = "a".repeat(32);

    private final AdjustableRealTime realTime = new AdjustableRealTime();
    private final AccessTokenService service = new AccessTokenService(SECRET, realTime);
    private final UUID sessionId = UUID.randomUUID();

    @Test
    void docLaiDungNguoiVaPhien() {
        String token = service.issue(7, sessionId).value();

        assertThat(service.parse(token)).hasValue(new AccessTokenService.Claims(7, sessionId));
    }

    @Test
    void chiChuaIdNguoiDungVaIdPhien() {
        String payload = service.issue(7, sessionId).value().split("\\.")[1];

        assertThat(new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8))
                .matches("\\{(\"(sub|sid|iat|exp)\":[^,]+,?){4}}");
    }

    @Test
    void hetHanDungSau15Phut() {
        String token = service.issue(7, sessionId).value();

        realTime.advance(Duration.ofMinutes(14).plusSeconds(50));
        assertThat(service.parse(token)).isPresent();
        realTime.advance(Duration.ofSeconds(11));
        assertThat(service.parse(token)).isEmpty();
    }

    @Test
    void kyBangKhoaKhacHoacKhongKyThiBiTuChoi() {
        String other = new AccessTokenService("b".repeat(32), realTime).issue(7, sessionId).value();
        String valid = service.issue(7, sessionId).value();
        String unsigned = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8))
                + "." + valid.split("\\.")[1] + ".";

        assertThat(service.parse(other)).isEmpty();
        assertThat(service.parse(unsigned)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "a.b.c"})
    void chuoiHongThiBiTuChoi(String token) {
        assertThat(service.parse(token)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "doi-khoa-nay", "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void khoaThieuHoacNganThiKhongKhoiDong(String secret) {
        assertThatThrownBy(() -> new AccessTokenService(secret, realTime))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }
}
