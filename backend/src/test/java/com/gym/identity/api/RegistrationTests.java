package com.gym.identity.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** UC-AUTH-01, UC-AUTH-09. */
@ExtendWith(OutputCaptureExtension.class)
class RegistrationTests extends AuthApiTests {

    private static final String EMAIL = "moi@gym.test";
    private static final String PHONE = "0912000001";

    @Autowired
    private Clock clock;

    @Autowired
    private TransactionTemplate transaction;

    // ----------------------------------------------------------------- Đăng ký

    @Test
    void dangKyTaoTaiKhoanChoXacThucVaGuiMa() throws Exception {
        ResultActions result = register(form()).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.maskedEmail").value("m***@gym.test"));

        assertThat(jdbc.queryForMap("""
                SELECT u.status, u.email, u.phone, u.must_change_password, r.code AS role, m.member_code, m.gender,
                       m.date_of_birth::text AS born, length(m.qr_secret) AS secret
                FROM app_user u JOIN role r ON r.id = u.role_id JOIN member m ON m.user_id = u.id"""
                        + " WHERE u.email = ?", EMAIL))
                .containsEntry("status", "PENDING_VERIFICATION")
                .containsEntry("phone", PHONE)
                .containsEntry("must_change_password", false)
                .containsEntry("role", "MEMBER")
                .containsEntry("gender", "FEMALE")
                .containsEntry("born", "2000-05-17")
                .containsEntry("secret", 43)
                .hasEntrySatisfying("member_code", code -> assertThat((String) code).matches("HV\\d{4,}"));
        assertThat(emails.sent()).singleElement().satisfies(email -> {
            assertThat(email.to()).isEqualTo(EMAIL);
            assertThat(email.text()).contains("Nếu bạn không đăng ký, hãy bỏ qua thư này và không đưa mã cho ai")
                    .doesNotContain(TestAccounts.FULL_NAME, PHONE, PASSWORD);
        });
        assertThat(emails.lastCode()).matches("\\d{6}");
        OffsetDateTime expires = OffsetDateTime.parse(read(result, "$.expiresAt"));
        OffsetDateTime resend = OffsetDateTime.parse(read(result, "$.resendAfter"));
        assertThat(Duration.between(resend, expires)).isEqualTo(Duration.ofMinutes(4));
    }

    @Test
    void chuanHoaEmailVaSdtTruocKhiLuu() throws Exception {
        register(form(Map.of("email", "  MOI@Gym.Test ", "phone", "+84 912-000.001", "fullName", "  Người   thử ")))
                .andExpect(status().isAccepted());

        assertThat(jdbc.queryForMap("SELECT full_name, phone FROM app_user WHERE email = ?", EMAIL))
                .containsEntry("full_name", TestAccounts.FULL_NAME)
                .containsEntry("phone", PHONE);
    }

    @Test
    void chuaDu18TuoiThiKhongTaoGi() throws Exception {
        LocalDate almost = LocalDate.now(clock).minusYears(18).plusDays(1);
        List<Long> before = counts();

        expectProblem(register(form(Map.of("dateOfBirth", almost.toString()))), 422, "UNDER_AGE_APP");
        expectProblem(register(form(Map.of("dateOfBirth", "2999-01-01"))), 422, "UNDER_AGE_APP");

        assertThat(counts()).isEqualTo(before);
        assertThat(emails.sent()).isEmpty();
        register(form(Map.of("dateOfBirth", LocalDate.now(clock).minusYears(18).toString())))
                .andExpect(status().isAccepted());
    }

    @ParameterizedTest
    @CsvSource({
        "moi@gym.test, 0912000009, EMAIL_TAKEN", "MOI@GYM.TEST, 0912000009, EMAIL_TAKEN",
        "khac@gym.test, 0912000001, PHONE_TAKEN", "khac@gym.test, +84912000001, PHONE_TAKEN"
    })
    void trungEmailHoacSdt(String email, String phone, String code) throws Exception {
        accounts.create("MEMBER", EMAIL, PHONE, "ACTIVE");

        expectProblem(register(form(Map.of("email", email, "phone", phone))), 409, code);

        assertThat(emails.sent()).isEmpty();
    }

    /** Hội viên 16–17 tuổi và tài khoản bị khóa vẫn giữ SĐT. */
    @ParameterizedTest
    @ValueSource(strings = {"LOCKED", "NO_LOGIN"})
    void chiTaiKhoanChoXacThucMoiMatCho(String status) throws Exception {
        long id = accounts.create("MEMBER", status.equals("NO_LOGIN") ? null : "cu@gym.test", PHONE, status);

        expectProblem(register(form()), 409, "PHONE_TAKEN");

        assertThat(jdbc.queryForObject("SELECT status FROM app_user WHERE id = ?", String.class, id)).isEqualTo(status);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "fullName | ' '", "fullName | A\u0000B", "email | khong-phai-email", "email | a@b", "email | 'a b@gym.test'",
        "email | 'a@gym.test,b@gym.test'", "phone | 091200000", "phone | 1912000001", "phone | abc", "password | 1234567",
        "gender | OTHER", "dateOfBirth | 31/12/2000", "dateOfBirth | 1899-12-31", "acceptTerms | false"
    })
    void duLieuSaiThiBaoDungO(String field, String value) throws Exception {
        expectProblem(register(form(Map.of(field, value))), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "fullName", "email", "phone", "password", "gender", "dateOfBirth", "acceptTerms"
    })
    void thieuTruongThiBaoDungO(String field) throws Exception {
        Map<String, Object> form = form();
        form.remove(field);

        expectProblem(register(form), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    @Test
    void quaDaiThiBaoLoiChuKhongLoi500() throws Exception {
        expectProblem(register(form(Map.of("fullName", "a".repeat(121)))), 400, "VALIDATION_FAILED");
        expectProblem(register(form(Map.of("email", "a".repeat(152) + "@gym.test"))), 400, "VALIDATION_FAILED");
        expectProblem(register(form(Map.of("password", "ộ".repeat(25)))), 400, "VALIDATION_FAILED");
    }

    @Test
    void haiNguoiDangKyCungLucChiMotThanhCong() throws Exception {
        for (int round = 0; round < 5; round++) {
            String email = "dua" + round + "@gym.test";
            String phone = "091200010" + round;
            List<MockHttpServletResponse> responses = inParallel(4,
                    () -> register(form(Map.of("email", email, "phone", phone))).andReturn().getResponse());

            assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                    .isSubsetOf(202, 409, 429).filteredOn(status -> status == 202).hasSize(1);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM app_user WHERE email = ?", Long.class, email))
                    .isEqualTo(1);
        }
    }

    // ------------------------------------------------- Đăng ký lại khi chưa xác thực

    @Test
    void goSaiEmailThiDangKyLaiDuocBangSdtCu() throws Exception {
        register(form(Map.of("email", "go-sai@gym.test"))).andExpect(status().isAccepted());
        String oldCode = emails.lastCode();

        register(form()).andExpect(status().isAccepted());

        assertThat(jdbc.queryForList("SELECT email FROM app_user WHERE phone = ?", String.class, PHONE))
                .containsExactly(EMAIL);
        expectProblem(verify("go-sai@gym.test", oldCode), 422, "OTP_INVALID");
        verify(EMAIL, emails.lastCode()).andExpect(status().isOk());
    }

    /** Ứng dụng mất phản hồi rồi gửi lại: không tạo trùng, mã đã nhận vẫn dùng được. */
    @Test
    void dangKyLaiCungEmailPhaiCach60Giay() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String code = emails.lastCode();

        expectProblem(register(form(Map.of("password", "Mat-khau-khac-2"))), 429, "RATE_LIMITED");
        assertThat(emails.sent()).hasSize(1);

        verify(EMAIL, code).andExpect(status().isOk());
        login(EMAIL, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void dangKyLaiSau60GiayThayTaiKhoanCuVaMaCu() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String oldCode = emails.lastCode();
        realTime.advance(Duration.ofSeconds(61));

        register(form(Map.of("password", "Mat-khau-khac-2", "gender", "MALE"))).andExpect(status().isAccepted());

        assertThat(jdbc.queryForList("""
                SELECT m.gender FROM member m JOIN app_user u ON u.id = m.user_id WHERE u.email = ?""",
                String.class, EMAIL)).containsExactly("MALE");
        if (!oldCode.equals(emails.lastCode())) {
            expectProblem(verify(EMAIL, oldCode), 422, "OTP_INVALID");
        }
        verify(EMAIL, emails.lastCode()).andExpect(status().isOk());
        expectProblem(login(EMAIL, PASSWORD), 401, "INVALID_CREDENTIALS");
        login(EMAIL, "Mat-khau-khac-2").andExpect(status().isOk());
    }

    /** Yêu cầu đăng ký lại đang chờ khóa thì tài khoản được xác thực: không được xóa tài khoản vừa kích hoạt. */
    @Test
    void khongXoaTaiKhoanVuaDuocXacThuc() throws Exception {
        register(form()).andExpect(status().isAccepted());
        long userId = userId();

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<MockHttpServletResponse> again = transaction.execute(tx -> {
                jdbc.queryForList("SELECT id FROM app_user WHERE id = ? FOR UPDATE", userId);
                var waiting = executor.submit(
                        () -> register(form(Map.of("email", "khac@gym.test"))).andReturn().getResponse());
                awaitBlocked();
                jdbc.update("UPDATE app_user SET status = 'ACTIVE' WHERE id = ?", userId);
                return waiting;
            });

            MockHttpServletResponse response = again.get(10, TimeUnit.SECONDS);
            assertThat(response.getStatus()).isEqualTo(409);
            assertThat(response.getContentAsString()).contains("PHONE_TAKEN");
        }
        assertThat(userId()).isEqualTo(userId);
    }

    @Test
    void xacThucVaDangKyLaiCungLucKhongBaoGioMatTaiKhoanDaKichHoat() throws Exception {
        for (int round = 0; round < 10; round++) {
            String email = "canh-tranh" + round + "@gym.test";
            String phone = "091200020" + round;
            register(form(Map.of("email", email, "phone", phone))).andExpect(status().isAccepted());
            String code = emails.lastCode();
            CyclicBarrier start = new CyclicBarrier(2);
            try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
                Future<Integer> verified = executor.submit(() -> {
                    start.await();
                    return verify(email, code).andReturn().getResponse().getStatus();
                });
                Future<Integer> registered = executor.submit(() -> {
                    start.await();
                    return register(form(Map.of("email", "x" + email, "phone", phone)))
                            .andReturn().getResponse().getStatus();
                });

                boolean activated = verified.get() == 200;
                assertThat(registered.get()).isEqualTo(activated ? 409 : 202);
                assertThat(jdbc.queryForMap("SELECT email, status FROM app_user WHERE phone = ?", phone))
                        .containsEntry("email", activated ? email : "x" + email)
                        .containsEntry("status", activated ? "ACTIVE" : "PENDING_VERIFICATION");
            }
        }
    }

    // ----------------------------------------------------------------- Xác thực

    @Test
    void xacThucXongThiCoPhienVaDangNhapDuoc() throws Exception {
        register(form()).andExpect(status().isAccepted());
        expectProblem(login(EMAIL, PASSWORD), 403, "ACCOUNT_NOT_VERIFIED");

        ResultActions result = verify(EMAIL, emails.lastCode())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(cookie().httpOnly("refresh_token", true))
                .andExpect(jsonPath("$.user.role").value("MEMBER"))
                .andExpect(jsonPath("$.user.member.gender").value("FEMALE"))
                .andExpect(jsonPath("$.user.member.dateOfBirth").value("2000-05-17"))
                .andExpect(jsonPath("$.user.member.hasTrainer").value(false));

        me("Bearer " + read(result, "$.accessToken")).andExpect(status().isOk())
                .andExpect(jsonPath("$.member.memberCode").value(org.hamcrest.Matchers.startsWith("HV")));
        assertThat(jdbc.queryForObject("SELECT status FROM app_user WHERE email = ?", String.class, EMAIL))
                .isEqualTo("ACTIVE");
        login(PHONE, PASSWORD).andExpect(status().isOk());
    }

    @Test
    void mobileNhanRefreshTokenTrongNoiDung() throws Exception {
        register(form()).andExpect(status().isAccepted());

        ResultActions result = mockMvc.perform(json(post("/api/auth/register/verify"),
                        Map.of("email", EMAIL, "code", emails.lastCode(), "deviceName", "CPH2325"))
                        .header("X-Client-Type", "mobile"))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));

        refreshByBody(read(result, "$.refreshToken")).andExpect(status().isOk());
        assertThat(jdbc.queryForList("SELECT DISTINCT device_name FROM refresh_token WHERE user_id = ?",
                String.class, userId())).containsExactly("CPH2325");
    }

    @Test
    void maChiDungMotLan() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String code = emails.lastCode();
        verify(EMAIL, code).andExpect(status().isOk());

        expectProblem(verify(EMAIL, code), 422, "OTP_INVALID");
        // Bản thân mã đã hết giá trị, không chỉ nhờ tài khoản không còn chờ xác thực.
        jdbc.update("UPDATE app_user SET status = 'PENDING_VERIFICATION' WHERE id = ?", userId());
        expectProblem(verify(EMAIL, code), 422, "OTP_INVALID");
    }

    @Test
    void maHetHanSau5Phut() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String code = emails.lastCode();

        realTime.advance(Duration.ofMinutes(5));
        expectProblem(verify(EMAIL, code), 422, "OTP_EXPIRED");
        realTime.reset();
        realTime.advance(Duration.ofMinutes(4).plusSeconds(30));
        verify(EMAIL, code).andExpect(status().isOk());
    }

    @Test
    void saiNamLanThiMaDungCungBiChan() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String code = emails.lastCode();
        for (int i = 0; i < 5; i++) {
            expectProblem(verify(EMAIL, wrong(code)), 422, "OTP_INVALID");
        }

        expectProblem(verify(EMAIL, code), 429, "OTP_TOO_MANY_ATTEMPTS");

        realTime.advance(Duration.ofSeconds(61));
        resend(EMAIL).andExpect(status().isAccepted());
        verify(EMAIL, emails.lastCode()).andExpect(status().isOk());
    }

    @Test
    void doMaCungLucKhongVuotDuocGioiHan() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String wrong = wrong(emails.lastCode());

        List<MockHttpServletResponse> responses =
                inParallel(12, () -> verify(EMAIL, wrong).andReturn().getResponse());

        assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                .containsOnly(422, 429).filteredOn(status -> status == 422).hasSize(5);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "12345", "1234567", "12345a", "１２３４５６"})
    void maSaiDangLaLoiNhapLieu(String code) throws Exception {
        expectProblem(verify(EMAIL, code), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("code"));
    }

    @Test
    void emailLaThiMaKhongDung() throws Exception {
        expectProblem(verify("khong-co@gym.test", "123456"), 422, "OTP_INVALID");
    }

    // ----------------------------------------------------------------- Gửi lại

    @Test
    void guiLaiPhaiCach60GiayVaMaCuHetGiaTri() throws Exception {
        register(form()).andExpect(status().isAccepted());
        String oldCode = emails.lastCode();

        realTime.advance(Duration.ofSeconds(55));
        expectProblem(resend(EMAIL), 429, "RATE_LIMITED");
        realTime.advance(Duration.ofSeconds(6));
        resend(" MOI@gym.test ").andExpect(status().isAccepted());

        assertThat(emails.sent()).hasSize(2);
        if (!oldCode.equals(emails.lastCode())) {
            expectProblem(verify(EMAIL, oldCode), 422, "OTP_INVALID");
        }
        verify(EMAIL, emails.lastCode()).andExpect(status().isOk());
    }

    @Test
    void toiDa10MaTrong24Gio() throws Exception {
        register(form()).andExpect(status().isAccepted());
        for (int i = 1; i < 10; i++) {
            realTime.advance(Duration.ofSeconds(61));
            resend(EMAIL).andExpect(status().isAccepted());
        }

        realTime.advance(Duration.ofHours(1));
        expectProblem(resend(EMAIL), 429, "RATE_LIMITED");
        expectProblem(register(form()), 429, "RATE_LIMITED");
        assertThat(emails.sent()).hasSize(10);
        realTime.advance(Duration.ofHours(23));
        resend(EMAIL).andExpect(status().isAccepted());
    }

    @Test
    void emailKhongChoXacThucThiVan202NhungKhongGui() throws Exception {
        accounts.create("MEMBER", EMAIL);

        for (String email : List.of(EMAIL, "khong-co@gym.test", "system@gym.local")) {
            resend(email).andExpect(status().isAccepted()).andExpect(jsonPath("$.resendAfter").isNotEmpty());
        }

        assertThat(emails.sent()).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM otp_code", Long.class)).isZero();
    }

    // ----------------------------------------------------------------- Email hỏng, dữ liệu nhạy cảm

    @Test
    void khongGuiDuocEmailThiThuLaiDuocNgay() throws Exception {
        emails.breakDown();
        expectProblem(register(form()), 503, "EMAIL_UNAVAILABLE");
        expectProblem(resend(EMAIL), 503, "EMAIL_UNAVAILABLE");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM otp_code WHERE consumed_at IS NULL", Long.class)).isZero();

        emails.repair();
        register(form()).andExpect(status().isAccepted());
        verify(EMAIL, emails.lastCode()).andExpect(status().isOk());
    }

    @Test
    void khongLuuHayGhiLogMatKhauVaMa(CapturedOutput output) throws Exception {
        int before = output.length();
        register(form()).andExpect(status().isAccepted());
        String code = emails.lastCode();
        expectProblem(verify(EMAIL, wrong(code)), 422, "OTP_INVALID");
        emails.breakDown();
        realTime.advance(Duration.ofSeconds(61));
        expectProblem(resend(EMAIL), 503, "EMAIL_UNAVAILABLE");

        assertThat(output.toString().substring(before))
                .contains("Chưa gửi được mã xác thực")
                .doesNotContain(PASSWORD, code, EMAIL, PHONE);
        assertThat(jdbc.queryForList("SELECT code_hash FROM otp_code", String.class))
                .isNotEmpty().allMatch(hash -> hash.startsWith("$2"));
    }

    /** Tua giờ demo không đụng tới OTP; ngày tạo tài khoản vẫn theo {@code Clock}. */
    @Test
    void otpTheoGioThat() throws Exception {
        realTime.advance(Duration.ofDays(400));

        register(form()).andExpect(status().isAccepted());

        OffsetDateTime issued = jdbc.queryForObject("SELECT created_at FROM otp_code", OffsetDateTime.class);
        OffsetDateTime joined = jdbc.queryForObject(
                "SELECT created_at FROM member WHERE user_id = ?", OffsetDateTime.class, userId());
        assertThat(issued.toInstant()).isAfter(clock.instant().plus(Duration.ofDays(399)));
        assertThat(joined.toInstant()).isBeforeOrEqualTo(clock.instant());
    }

    @Test
    void adminKhongCoPhanMember() throws Exception {
        accounts.create("ADMIN", EMAIL);

        me(accounts.bearer(mockMvc, EMAIL)).andExpect(status().isOk())
                .andExpect(jsonPath("$.member").doesNotExist());
    }

    // ----------------------------------------------------------------- Phụ trợ

    private static Map<String, Object> form() {
        return form(Map.of());
    }

    private static Map<String, Object> form(Map<String, ?> changes) {
        Map<String, Object> form = new HashMap<>(Map.of(
                "fullName", TestAccounts.FULL_NAME, "email", EMAIL, "phone", PHONE, "password", PASSWORD,
                "gender", "FEMALE", "dateOfBirth", "2000-05-17", "acceptTerms", true));
        form.putAll(changes);
        return form;
    }

    private ResultActions register(Map<String, ?> form) throws Exception {
        return mockMvc.perform(json(post("/api/auth/register"), form));
    }

    private ResultActions verify(String email, String code) throws Exception {
        return mockMvc.perform(json(post("/api/auth/register/verify"), Map.of("email", email, "code", code)));
    }

    private ResultActions resend(String email) throws Exception {
        return mockMvc.perform(json(post("/api/auth/otp/resend"), Map.of("email", email)));
    }

    private static String wrong(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    private long userId() {
        return jdbc.queryForObject("SELECT id FROM app_user WHERE phone = ?", Long.class, PHONE);
    }

    private List<Long> counts() {
        return List.of("app_user", "member", "otp_code").stream()
                .map(table -> jdbc.queryForObject("SELECT count(*) FROM " + table, Long.class))
                .toList();
    }

    private void awaitBlocked() {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (jdbc.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) < 1) {
            assertThat(System.nanoTime()).as("yêu cầu chưa chờ khóa").isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    private static <T> List<T> inParallel(int count, Callable<T> action) throws Exception {
        CyclicBarrier start = new CyclicBarrier(count);
        try (ExecutorService executor = Executors.newFixedThreadPool(count)) {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return action.call();
                }));
            }
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}
