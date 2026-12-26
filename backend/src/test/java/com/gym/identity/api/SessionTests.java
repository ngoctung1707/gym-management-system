package com.gym.identity.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts.Tokens;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

/** Làm mới phiên, đăng xuất, đổi mật khẩu. */
class SessionTests extends AuthApiTests {

    private static final String EMAIL = "phien@gym.test";
    private static final String NEW_PASSWORD = "Mat-khau-moi-2";

    private long userId;
    private Tokens tokens;

    @BeforeEach
    void login() throws Exception {
        userId = accounts.create("MEMBER", EMAIL);
        tokens = accounts.login(mockMvc, EMAIL);
    }

    // ------------------------------------------------------------ đường đi của refresh token

    @Test
    void tokenTuNoiDungThiTraTrongNoiDung() throws Exception {
        ResultActions result = refreshByBody(tokens.refreshToken())
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));

        assertThat(read(result, "$.refreshToken")).isNotEqualTo(tokens.refreshToken());
        me("Bearer " + read(result, "$.accessToken")).andExpect(status().isOk());
    }

    /** Mã độc trên trang web thêm header của mobile cũng không đọc được refresh token. */
    @ParameterizedTest
    @ValueSource(strings = {"mobile", "web"})
    void tokenTuCookieThiChiTraQuaCookie(String clientType) throws Exception {
        ResultActions result = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(refreshCookie(tokens.refreshToken())).header("X-Client-Type", clientType))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        var response = result.andReturn().getResponse();
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).startsWith("refresh_token=")
                .contains("; Path=/api/auth;", "; Secure", "; HttpOnly", "; SameSite=Lax");
        assertThat(response.getContentAsString()).doesNotContain(response.getCookie("refresh_token").getValue());
    }

    @Test
    void guiCaHaiDuongThiTra400VaTokenConNguyen() throws Exception {
        expectProblem(mockMvc.perform(json(post("/api/auth/refresh"), Map.of("refreshToken", tokens.refreshToken()))
                .cookie(refreshCookie(tokens.refreshToken()))), 400, "VALIDATION_FAILED");

        assertThat(liveTokens()).isEqualTo(1);
    }

    @Test
    void khongCoTokenHoacTokenLaTra401VaKhongXoaCookie() throws Exception {
        expectSessionExpired(mockMvc.perform(post("/api/auth/refresh")));
        expectSessionExpired(refreshByCookie("khong-co"));
        expectSessionExpired(refreshByBody("khong-co"));
        expectProblem(mockMvc.perform(json(post("/api/auth/refresh"), Map.of())), 400, "VALIDATION_FAILED");
    }

    @Test
    void lamMoiBoQuaHeaderAuthorization() throws Exception {
        realTime.advance(Duration.ofMinutes(16));
        expectProblem(me(tokens.bearer()), 401, "UNAUTHENTICATED");

        mockMvc.perform(json(post("/api/auth/refresh"), Map.of("refreshToken", tokens.refreshToken()))
                        .header("Authorization", tokens.bearer()))
                .andExpect(status().isOk());
    }

    // ------------------------------------------------------------ xoay vòng và dùng lại

    @Test
    void refreshTokenHetHanSau30Ngay() throws Exception {
        realTime.advance(Duration.ofDays(30).minusMinutes(1));
        String next = read(refreshByBody(tokens.refreshToken()).andExpect(status().isOk()), "$.refreshToken");

        realTime.advance(Duration.ofDays(30));
        expectSessionExpired(refreshByBody(next));
    }

    @Test
    void dungLaiTrong10GiayThiConPhien() throws Exception {
        String first = read(refreshByBody(tokens.refreshToken()).andExpect(status().isOk()), "$.refreshToken");
        realTime.advance(Duration.ofSeconds(9));

        String second = read(refreshByBody(tokens.refreshToken()).andExpect(status().isOk()), "$.refreshToken");

        assertThat(second).isNotEqualTo(first);
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT family_id) FROM refresh_token WHERE user_id = ?",
                Integer.class, userId)).isEqualTo(1);
        refreshByBody(first).andExpect(status().isOk());
        refreshByBody(second).andExpect(status().isOk());
    }

    @Test
    void dungLaiSau10GiayThiThuHoiCaChuoi() throws Exception {
        Tokens otherDevice = accounts.login(mockMvc, EMAIL);
        ResultActions rotated = refreshByCookie(tokens.refreshToken()).andExpect(status().isOk());
        String next = rotated.andReturn().getResponse().getCookie("refresh_token").getValue();
        realTime.advance(Duration.ofSeconds(11));

        expectSessionExpired(refreshByCookie(tokens.refreshToken()));

        expectSessionExpired(refreshByCookie(next));
        expectProblem(me("Bearer " + read(rotated, "$.accessToken")), 401, "UNAUTHENTICATED");
        me(otherDevice.bearer()).andExpect(status().isOk());
    }

    @Test
    void khoaTaiKhoanThiKhongConPhienKeCaTrong10Giay() throws Exception {
        String next = read(refreshByBody(tokens.refreshToken()).andExpect(status().isOk()), "$.refreshToken");
        jdbc.update("UPDATE app_user SET status = 'LOCKED' WHERE id = ?", userId);

        expectProblem(me(tokens.bearer()), 401, "UNAUTHENTICATED");
        expectSessionExpired(refreshByBody(tokens.refreshToken()));
        expectSessionExpired(refreshByBody(next));
        assertThat(liveTokens()).isZero();
    }

    // ------------------------------------------------------------ đăng xuất

    @Test
    void dangXuatChiDongThietBiHienTai() throws Exception {
        Tokens otherDevice = accounts.login(mockMvc, EMAIL);
        String next = read(refreshByBody(tokens.refreshToken()).andExpect(status().isOk()), "$.refreshToken");

        String setCookie = mockMvc.perform(post("/api/auth/logout").header("Authorization", tokens.bearer()))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getHeader(HttpHeaders.SET_COOKIE);

        assertThat(setCookie).startsWith("refresh_token=;").contains("; Path=/api/auth;", "; Max-Age=0;");
        expectProblem(me(tokens.bearer()), 401, "UNAUTHENTICATED");
        // Vẫn trong 10 giây kể từ lúc xoay vòng.
        expectSessionExpired(refreshByBody(tokens.refreshToken()));
        expectSessionExpired(refreshByBody(next));
        me(otherDevice.bearer()).andExpect(status().isOk());
    }

    // ------------------------------------------------------------ đổi mật khẩu

    @Test
    void doiMatKhauThiThietBiKhacPhaiDangNhapLai() throws Exception {
        Tokens otherDevice = accounts.login(mockMvc, EMAIL);
        String otherNext =
                read(refreshByBody(otherDevice.refreshToken()).andExpect(status().isOk()), "$.refreshToken");

        Tokens renewed = changePasswordOnMobile();

        expectProblem(me(otherDevice.bearer()), 401, "UNAUTHENTICATED");
        expectSessionExpired(refreshByBody(otherDevice.refreshToken()));
        expectSessionExpired(refreshByBody(otherNext));
        expectProblem(me(tokens.bearer()), 401, "UNAUTHENTICATED");
        expectSessionExpired(refreshByBody(tokens.refreshToken()));
        me(renewed.bearer()).andExpect(status().isOk());
        refreshByBody(renewed.refreshToken()).andExpect(status().isOk());
        expectProblem(login(EMAIL, PASSWORD), 401, "INVALID_CREDENTIALS");
        login(EMAIL, NEW_PASSWORD).andExpect(status().isOk());
    }

    /**
     * Token bị lấy trộm và dùng trong 10 giây kể từ lúc xoay vòng tạo ra nhánh thứ hai trong cùng chuỗi: đổi mật khẩu
     * phải cắt cả hai nhánh.
     */
    @Test
    void doiMatKhauThiCatCaHaiNhanhCuaChuoi() throws Exception {
        ResultActions first = refreshByBody(tokens.refreshToken()).andExpect(status().isOk());
        ResultActions second = refreshByBody(tokens.refreshToken()).andExpect(status().isOk());

        Tokens renewed = changePasswordOnMobile();

        // Vẫn trong 10 giây kể từ lúc xoay vòng.
        for (ResultActions branch : new ResultActions[] {first, second}) {
            expectProblem(me("Bearer " + read(branch, "$.accessToken")), 401, "UNAUTHENTICATED");
            expectSessionExpired(refreshByBody(read(branch, "$.refreshToken")));
        }
        expectSessionExpired(refreshByBody(tokens.refreshToken()));
        // Kẻ trộm dùng lại token cũ không làm thiết bị đang dùng mất phiên.
        me(renewed.bearer()).andExpect(status().isOk());
        realTime.advance(Duration.ofSeconds(11));
        refreshByBody(renewed.refreshToken()).andExpect(status().isOk());
    }

    @Test
    void doiMatKhauTaoChuoiMoiGiuTenThietBi() throws Exception {
        String oldFamily = jdbc.queryForObject(
                "SELECT family_id::text FROM refresh_token WHERE user_id = ?", String.class, userId);
        jdbc.update("UPDATE refresh_token SET device_name = 'Máy của Hà' WHERE user_id = ?", userId);

        changePasswordOnMobile();

        assertThat(jdbc.queryForMap("SELECT family_id::text AS family, device_name FROM refresh_token"
                        + " WHERE user_id = ? AND revoked_at IS NULL", userId))
                .containsEntry("device_name", "Máy của Hà")
                .doesNotContainEntry("family", oldFamily);
    }

    // Phiên mới sau khi đổi mật khẩu: refresh token chỉ vào nội dung khi có header của mobile và không có cookie phiên.

    @Test
    void doiMatKhauMacDinhTraTokenQuaCookie() throws Exception {
        ResultActions result = changePassword(tokens.bearer(), PASSWORD, NEW_PASSWORD);

        refreshByCookie(expectOnlyInCookie(result)).andExpect(status().isOk());
    }

    /** Mã độc trên trang web thêm header của mobile cũng không đọc được refresh token, kể cả khi che cookie bằng giá trị rỗng. */
    @ParameterizedTest
    @ValueSource(strings = {"", "token-khac"})
    void doiMatKhauCoCookieThiChiTraQuaCookie(String cookie) throws Exception {
        expectOnlyInCookie(mockMvc.perform(changePasswordRequest(tokens.bearer(), PASSWORD, NEW_PASSWORD)
                .header("X-Client-Type", "mobile")
                .cookie(refreshCookie(cookie))));
    }

    @Test
    void doiMatKhauTrenMobileTraTokenTrongNoiDung() throws Exception {
        mockMvc.perform(changePasswordRequest(tokens.bearer(), PASSWORD, NEW_PASSWORD)
                        .header("X-Client-Type", "mobile"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.userId").value(userId))
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    // Giới hạn đoán mật khẩu hiện tại, chung bộ đếm với đăng nhập.

    @Test
    void doiMatKhauSaiNamLanThiBiChanKeCaKhiDung() throws Exception {
        for (int i = 0; i < 5; i++) {
            expectProblem(changePassword(tokens.bearer(), "sai-mat-khau", NEW_PASSWORD), 422, "CURRENT_PASSWORD_WRONG");
        }

        expectProblem(changePassword(tokens.bearer(), PASSWORD, NEW_PASSWORD), 429, "RATE_LIMITED");
        me(tokens.bearer()).andExpect(status().isOk());
        realTime.advance(Duration.ofMinutes(15).plusSeconds(1));
        String bearer = "Bearer " + read(refreshByBody(tokens.refreshToken()), "$.accessToken");
        changePassword(bearer, PASSWORD, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void doiMatKhauVaDangNhapDungChungBoDem() throws Exception {
        for (int i = 0; i < 3; i++) {
            expectProblem(changePassword(tokens.bearer(), "sai-mat-khau", NEW_PASSWORD), 422, "CURRENT_PASSWORD_WRONG");
        }
        for (int i = 0; i < 2; i++) {
            expectProblem(login(EMAIL, "sai-mat-khau"), 401, "INVALID_CREDENTIALS");
        }

        expectProblem(changePassword(tokens.bearer(), PASSWORD, NEW_PASSWORD), 429, "RATE_LIMITED");
        expectProblem(login(EMAIL, PASSWORD), 429, "RATE_LIMITED");
    }

    @Test
    void doiMatKhauDungThiXoaBoDem() throws Exception {
        for (int i = 0; i < 4; i++) {
            expectProblem(changePassword(tokens.bearer(), "sai-mat-khau", NEW_PASSWORD), 422, "CURRENT_PASSWORD_WRONG");
        }
        changePasswordOnMobile();

        for (int i = 0; i < 4; i++) {
            expectProblem(login(EMAIL, "sai-mat-khau"), 401, "INVALID_CREDENTIALS");
        }
        login(EMAIL, NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void matKhauTamChiDuocDoiMatKhauVaDangXuat() throws Exception {
        jdbc.update("UPDATE app_user SET must_change_password = true WHERE id = ?", userId);

        expectProblem(me(tokens.bearer()), 403, "PASSWORD_CHANGE_REQUIRED");
        ResultActions changed = changePassword(tokens.bearer(), PASSWORD, NEW_PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(false));
        String renewed = "Bearer " + read(changed, "$.accessToken");
        me(renewed)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));

        jdbc.update("UPDATE app_user SET must_change_password = true WHERE id = ?", userId);
        mockMvc.perform(post("/api/auth/logout").header("Authorization", renewed))
                .andExpect(status().isNoContent());
    }

    @Test
    void matKhauMoiQua72ByteTra400() throws Exception {
        expectNewPasswordRejected(PASSWORD, "a".repeat(73));
        // 25 ký tự nhưng 75 byte.
        expectNewPasswordRejected(PASSWORD, "ậ".repeat(25));
        changePassword(tokens.bearer(), PASSWORD, "ậ".repeat(24)).andExpect(status().isOk());
        login(EMAIL, "ậ".repeat(24)).andExpect(status().isOk());
    }

    @Test
    void matKhauMoiNganHoacTrungMatKhauCuTra400() throws Exception {
        expectNewPasswordRejected(PASSWORD, "ngan");
        expectNewPasswordRejected(PASSWORD, PASSWORD);
        login(EMAIL, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void matKhauHienTaiSaiTra422() throws Exception {
        expectProblem(changePassword(tokens.bearer(), "sai-mat-khau", NEW_PASSWORD), 422, "CURRENT_PASSWORD_WRONG");
        expectProblem(changePassword(tokens.bearer(), "a".repeat(73), NEW_PASSWORD), 422, "CURRENT_PASSWORD_WRONG");
    }

    private Tokens changePasswordOnMobile() throws Exception {
        ResultActions result = mockMvc.perform(changePasswordRequest(tokens.bearer(), PASSWORD, NEW_PASSWORD)
                .header("X-Client-Type", "mobile")).andExpect(status().isOk());
        return new Tokens(read(result, "$.accessToken"), read(result, "$.refreshToken"));
    }

    /** Trả refresh token nằm trong cookie. */
    private static String expectOnlyInCookie(ResultActions result) throws Exception {
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
        var response = result.andReturn().getResponse();
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).startsWith("refresh_token=")
                .contains("; Path=/api/auth;", "; Max-Age=2592000;", "; Secure", "; HttpOnly", "; SameSite=Lax");
        String token = response.getCookie("refresh_token").getValue();
        assertThat(token).isNotEmpty();
        assertThat(response.getContentAsString()).doesNotContain(token);
        return token;
    }

    private void expectNewPasswordRejected(String current, String next) throws Exception {
        expectProblem(changePassword(tokens.bearer(), current, next), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("newPassword"));
    }

    /** Không đụng tới cookie: thẻ trình duyệt khác có thể vừa nhận cookie mới. */
    private static void expectSessionExpired(ResultActions result) throws Exception {
        expectProblem(result, 401, "SESSION_EXPIRED").andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    private int liveTokens() {
        return jdbc.queryForObject(
                "SELECT count(*) FROM refresh_token WHERE user_id = ? AND revoked_at IS NULL", Integer.class, userId);
    }
}
