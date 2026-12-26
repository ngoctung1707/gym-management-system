package com.gym.identity.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

class LoginTests extends AuthApiTests {

    private static final String EMAIL = "ha@gym.test";
    private static final String PHONE = "0912345678";

    @ParameterizedTest
    @ValueSource(strings = {EMAIL, " HA@Gym.Test ", PHONE, "+84 912 345 678"})
    void dangNhapBangEmailHoacSdt(String identifier) throws Exception {
        long id = accounts.create("MEMBER", EMAIL, PHONE, "ACTIVE");

        login(identifier, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.accessTokenExpiresAt").isNotEmpty())
                .andExpect(jsonPath("$.user.userId").value(id))
                .andExpect(jsonPath("$.user.role").value("MEMBER"))
                .andExpect(jsonPath("$.user.permissions.length()").value(18))
                .andExpect(jsonPath("$.user.mustChangePassword").value(false));
    }

    @Test
    void webChiNhanRefreshTokenQuaCookie() throws Exception {
        accounts.create("ADMIN", EMAIL);

        String setCookie = login(EMAIL, PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).startsWith("refresh_token=")
                .contains("; Path=/api/auth;", "; Max-Age=2592000;", "; Secure", "; HttpOnly", "; SameSite=Lax")
                .doesNotContain("Domain");
    }

    @Test
    void mobileNhanRefreshTokenTrongNoiDung() throws Exception {
        accounts.create("MEMBER", EMAIL);

        mockMvc.perform(loginRequest(EMAIL, PASSWORD).header("X-Client-Type", "mobile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void csdlChiLuuBanBam() throws Exception {
        accounts.create("MEMBER", EMAIL);

        String token = accounts.login(mockMvc, EMAIL).refreshToken();

        assertThat(jdbc.queryForList("SELECT token_hash FROM refresh_token", String.class))
                .isNotEmpty().allMatch(hash -> hash.matches("[0-9a-f]{64}") && !hash.contains(token));
    }

    @ParameterizedTest
    @CsvSource({"LOCKED, ACCOUNT_LOCKED", "PENDING_VERIFICATION, ACCOUNT_NOT_VERIFIED"})
    void trangThaiTaiKhoanChiBaoKhiMatKhauDung(String status, String code) throws Exception {
        accounts.create("MEMBER", EMAIL, PHONE, status);

        expectProblem(login(EMAIL, "sai-mat-khau"), 401, "INVALID_CREDENTIALS");
        expectProblem(login(EMAIL, PASSWORD), 403, code)
                .andExpect(cookie().doesNotExist("refresh_token"));
    }

    /** Ba trường hợp trả lời giống hệt nhau, trừ traceId. */
    @Test
    void khongLoTaiKhoanNaoTonTai() throws Exception {
        accounts.create("MEMBER", EMAIL);
        accounts.create("MEMBER", null, "0900000017", "NO_LOGIN");

        String wrongPassword = bodyOf(login(EMAIL, "sai-mat-khau"));
        String unknown = bodyOf(login("khong-co@gym.test", PASSWORD));
        String noLogin = bodyOf(login("0900000017", PASSWORD));

        assertThat(unknown).isEqualTo(wrongPassword);
        assertThat(noLogin).isEqualTo(wrongPassword);
    }

    /** Kể cả khi có người sửa thẳng CSDL. */
    @Test
    void taiKhoanHeThongKhongBaoGioDangNhapDuoc() throws Exception {
        expectProblem(login("system@gym.local", "!"), 401, "INVALID_CREDENTIALS");
        jdbc.update("UPDATE app_user SET status = 'ACTIVE', password_hash = ? WHERE email = 'system@gym.local'",
                new BCryptPasswordEncoder(4).encode(PASSWORD));

        try {
            expectProblem(login("system@gym.local", PASSWORD), 401, "INVALID_CREDENTIALS");
            expectProblem(login("SYSTEM@gym.local", PASSWORD), 401, "INVALID_CREDENTIALS");
        } finally {
            jdbc.update("UPDATE app_user SET status = 'LOCKED', password_hash = '!' WHERE email = 'system@gym.local'");
        }
    }

    /** BCrypt chỉ xét 72 byte đầu: không chặn thì mật khẩu dài hơn vẫn khớp. */
    @Test
    void matKhauQua72ByteLaSaiThongTin() throws Exception {
        long id = accounts.create("MEMBER", EMAIL);
        String longest = "ậ".repeat(24);
        jdbc.update("UPDATE app_user SET password_hash = ? WHERE id = ?", new BCryptPasswordEncoder(4).encode(longest), id);

        login(EMAIL, longest).andExpect(status().isOk());
        expectProblem(login(EMAIL, longest + "x"), 401, "INVALID_CREDENTIALS");
        expectProblem(login("khong-co@gym.test", longest + "x"), 401, "INVALID_CREDENTIALS");
    }

    @Test
    void saiNamLanThiBiChanDenHet15Phut() throws Exception {
        accounts.create("MEMBER", EMAIL);
        for (int i = 0; i < 5; i++) {
            expectProblem(login(EMAIL, "sai-mat-khau"), 401, "INVALID_CREDENTIALS");
        }

        expectProblem(login(EMAIL, PASSWORD), 429, "RATE_LIMITED");
        realTime.advance(Duration.ofMinutes(14));
        expectProblem(login(EMAIL, PASSWORD), 429, "RATE_LIMITED");
        realTime.advance(Duration.ofMinutes(1).plusSeconds(1));
        login(EMAIL, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void emailVaSdtDungChungBoDem() throws Exception {
        accounts.create("MEMBER", EMAIL, PHONE, "ACTIVE");
        accounts.create("MEMBER", "an@gym.test");
        for (String identifier : new String[] {EMAIL, PHONE, "HA@gym.test", "+84912345678", EMAIL}) {
            expectProblem(login(identifier, "sai-mat-khau"), 401, "INVALID_CREDENTIALS");
        }

        expectProblem(login(PHONE, PASSWORD), 429, "RATE_LIMITED");
        expectProblem(login(EMAIL, PASSWORD), 429, "RATE_LIMITED");
        // Không tính theo IP: người khác không bị ảnh hưởng.
        login("an@gym.test", PASSWORD).andExpect(status().isOk());
    }

    @Test
    void dinhDanhKhongTonTaiCungBiDem() throws Exception {
        for (int i = 0; i < 5; i++) {
            expectProblem(login("ma@gym.test", PASSWORD), 401, "INVALID_CREDENTIALS");
        }

        expectProblem(login(" MA@gym.test", PASSWORD), 429, "RATE_LIMITED");
        expectProblem(login("ma-khac@gym.test", PASSWORD), 401, "INVALID_CREDENTIALS");
    }

    @Test
    void dangNhapDungThiXoaBoDem() throws Exception {
        accounts.create("MEMBER", EMAIL);
        for (int round = 0; round < 2; round++) {
            for (int i = 0; i < 4; i++) {
                expectProblem(login(EMAIL, "sai-mat-khau"), 401, "INVALID_CREDENTIALS");
            }
            login(EMAIL, PASSWORD).andExpect(status().isOk());
        }
    }

    @Test
    void matKhauDungNhungBiKhoaThiKhongTinhLaSai() throws Exception {
        accounts.create("MEMBER", EMAIL, PHONE, "LOCKED");

        for (int i = 0; i < 7; i++) {
            expectProblem(login(EMAIL, PASSWORD), 403, "ACCOUNT_LOCKED");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bearer hong", "Bearer a.b.c", "Basic YTpi", "Bearer "})
    void boQuaHeaderAuthorization(String authorization) throws Exception {
        accounts.create("MEMBER", EMAIL);

        mockMvc.perform(loginRequest(EMAIL, PASSWORD).header("Authorization", authorization))
                .andExpect(status().isOk());
    }

    @Test
    void accessTokenHetHanKhongChanDangNhapLai() throws Exception {
        accounts.create("MEMBER", EMAIL);
        String expired = accounts.bearer(mockMvc, EMAIL);
        realTime.advance(Duration.ofMinutes(16));

        expectProblem(me(expired), 401, "UNAUTHENTICATED");
        mockMvc.perform(loginRequest(EMAIL, PASSWORD).header("Authorization", expired)).andExpect(status().isOk());
    }

    @Test
    void duLieuSaiTra400() throws Exception {
        expectProblem(login(" ", PASSWORD), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("identifier"));
        expectProblem(login("a\u0000b", PASSWORD), 400, "VALIDATION_FAILED");
        expectProblem(login(EMAIL, ""), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("password"));
        expectProblem(mockMvc.perform(json(
                        post("/api/auth/login"),
                        Map.of("identifier", EMAIL, "password", PASSWORD, "deviceName", "x".repeat(121)))),
                400, "VALIDATION_FAILED");
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void logKhongCoMatKhauHayToken(CapturedOutput output) throws Exception {
        accounts.create("MEMBER", EMAIL);

        var tokens = accounts.login(mockMvc, EMAIL);
        login(EMAIL, "sai-mat-khau");
        refreshByBody(tokens.refreshToken());
        refreshByBody("token-la-khong-co-trong-csdl");
        changePassword(tokens.bearer(), "sai-hien-tai", "Mat-khau-moi-2");
        String renewed = read(mockMvc.perform(changePasswordRequest(tokens.bearer(), PASSWORD, "Mat-khau-moi-2")
                .header("X-Client-Type", "mobile")).andExpect(status().isOk()), "$.refreshToken");

        assertThat(output).contains("INVALID_CREDENTIALS").doesNotContain(
                PASSWORD, "sai-mat-khau", "sai-hien-tai", "Mat-khau-moi-2", "token-la-khong-co-trong-csdl",
                tokens.accessToken(), tokens.refreshToken(), renewed);
    }

    private static String bodyOf(ResultActions result) throws Exception {
        expectProblem(result, 401, "INVALID_CREDENTIALS");
        return result.andReturn().getResponse().getContentAsString().replaceAll("\"traceId\":\"[0-9a-f]+\"", "");
    }
}
