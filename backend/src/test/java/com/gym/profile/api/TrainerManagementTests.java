package com.gym.profile.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.TestAccounts.Tokens;
import com.gym.appointment.TrainerTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** UC-ADM-02. */
@ExtendWith(OutputCaptureExtension.class)
class TrainerManagementTests extends TrainerTestSupport {

    private static final String EMAIL = "minh@gym.test";
    private static final String PHONE = "0912345678";
    private static final String OWN_PASSWORD = "Mat-khau-rieng-1";

    @Test
    void taoHuanLuyenVienNhanMatKhauTamVaPhaiDoi(CapturedOutput log) throws Exception {
        String body = create(Map.of(
                        "fullName", "  Nguyễn  Quang Minh ", "email", " Minh@Gym.test ", "phone", "+84 912 345 678",
                        "specialties", "Giảm mỡ", "bio", "Dòng 1\r\nDòng 2", "experienceYears", 5))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Nguyễn Quang Minh"))
                .andExpect(jsonPath("$.email").value(EMAIL))
                .andExpect(jsonPath("$.phone").value(PHONE))
                .andExpect(jsonPath("$.specialties").value("Giảm mỡ"))
                .andExpect(jsonPath("$.bio").value("Dòng 1\nDòng 2"))
                .andExpect(jsonPath("$.certificates").value(nullValue()))
                .andExpect(jsonPath("$.experienceYears").value(5))
                .andExpect(jsonPath("$.maxMembers").value(15))
                .andExpect(jsonPath("$.memberCount").value(0))
                .andExpect(jsonPath("$.isPublic").value(true))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn().getResponse().getContentAsString();

        assertThat(emails.sent()).singleElement().satisfies(email -> assertThat(email.to()).isEqualTo(EMAIL));
        String password = temporaryPassword();
        assertThat(body).doesNotContain(password);
        assertThat(log.getAll()).doesNotContain(password);
        assertThat(audit()).containsExactly("TRAINER_CREATED");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log WHERE detail IS NOT NULL", Integer.class))
                .isZero();

        tryLogin(EMAIL, password).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("TRAINER"))
                .andExpect(jsonPath("$.user.mustChangePassword").value(true));
        String bearer = login(EMAIL, password).bearer();
        fetch("/api/me", bearer).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        changePassword(bearer, password, OWN_PASSWORD).andExpect(status().isOk());
        fetch("/api/me", login(EMAIL, OWN_PASSWORD).bearer())
                .andExpect(jsonPath("$.mustChangePassword").value(false))
                .andExpect(jsonPath("$.trainer.trainerId").value(JsonPath.<Integer>read(body, "$.id")))
                .andExpect(jsonPath("$.trainer.specialties").value("Giảm mỡ"))
                .andExpect(jsonPath("$.member").doesNotExist());
    }

    @Test
    void guiThuHongThiKhongLuuGi() throws Exception {
        emails.breakDown();

        create(Map.of()).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("EMAIL_UNAVAILABLE"));

        assertThat(trainerCount()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM app_user WHERE email = ?", Integer.class, EMAIL)).isZero();

        emails.repair();
        create(Map.of()).andExpect(status().isCreated());
    }

    @Test
    void trungEmailHoacSoDienThoaiThiTuChoiVaKhongGuiThu() throws Exception {
        accounts.create("MEMBER", EMAIL);
        create(Map.of()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));

        accounts.create("MEMBER", "khac@gym.test", PHONE, "LOCKED");
        create(Map.of("email", "moi@gym.test"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PHONE_TAKEN"));
        assertThat(emails.sent()).isEmpty();
    }

    /** Email bị chiếm trong lúc đang gửi thư: lớp chặn cuối vẫn trả đúng mã. */
    @Test
    void emailBiChiemTrongLucGuiThu() throws Exception {
        emails.whileSending(() -> accounts.create("MEMBER", EMAIL));

        create(Map.of()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        assertThat(trainerCount()).isZero();
    }

    @Test
    void taiKhoanChuaXacThucKhongGiuCho() throws Exception {
        long stranger = accounts.create("MEMBER", EMAIL, PHONE, "PENDING_VERIFICATION");

        create(Map.of()).andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM app_user WHERE id = ?", Integer.class, stranger)).isZero();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "fullName | null", "fullName | \"  \"", "email | \"minh\"", "email | null", "phone | \"12345\"", "phone | null",
        "experienceYears | -1", "experienceYears | 61", "maxMembers | 0", "maxMembers | 201", "maxMembers | null",
        "isPublic | null", "bio | \"a\\u0000b\"", "specialties | \"a\\nb\""
    })
    void duLieuSaiBaoDungTruong(String field, String json) throws Exception {
        Map<String, Object> fields = new HashMap<>(valid(Map.of()));
        fields.put(field, "@@");
        String body = TestAccounts.json(fields).replace("\"@@\"", json);

        send(put("/api/admin/trainers/1"), body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
        send(post("/api/admin/trainers"), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    @Test
    void gioiHanDoDaiCuaChu() throws Exception {
        for (var limit : Map.of("fullName", 120, "bio", 2_000, "specialties", 255, "certificates", 2_000).entrySet()) {
            create(Map.of(limit.getKey(), "a".repeat(limit.getValue() + 1))).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value(limit.getKey()));
        }
        create(Map.of("bio", "a".repeat(2_000), "specialties", "a".repeat(255), "experienceYears", 60,
                "maxMembers", 200)).andExpect(status().isCreated());
    }

    @Test
    void danhSachTheoTenKemSoHocVienTinhTheoHomNay() throws Exception {
        long minh = trainer("minh", 20);
        long an = trainer("ấn", 15);
        Person ha = withTrainerPackage("ha");
        assign(ha, minh).andExpect(status().isCreated());
        Person old = member("cu");
        long ended = membership(old, packageOf(30, 1_500_000, 8), "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1));
        assignment(old, minh, ended);

        fetch("/api/admin/trainers", admin)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(an))
                .andExpect(jsonPath("$[0].memberCount").value(0))
                .andExpect(jsonPath("$[1].id").value(minh))
                .andExpect(jsonPath("$[1].memberCount").value(1));
    }

    @Test
    void suaHoSoKhongDoiEmailThiKhongGuiThu() throws Exception {
        long id = created();
        emails.reset();

        update(id, Map.of("fullName", "Lê Minh", "maxMembers", 3, "isPublic", false))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Lê Minh"))
                .andExpect(jsonPath("$.maxMembers").value(3))
                .andExpect(jsonPath("$.isPublic").value(false));

        assertThat(emails.sent()).isEmpty();
        assertThat(audit()).containsExactly("TRAINER_CREATED", "TRAINER_UPDATED");
    }

    /** Email đầu tiên có thể đã tới nhầm người: mật khẩu và phiên cũ phải mất tác dụng. */
    @Test
    void doiEmailKhiConMatKhauTamThiGuiMatKhauMoi() throws Exception {
        long id = created();
        String oldPassword = temporaryPassword();
        String stranger = login(EMAIL, oldPassword).bearer();

        update(id, Map.of("email", "dung@gym.test")).andExpect(status().isOk());

        assertThat(emails.sent().getLast().to()).isEqualTo("dung@gym.test");
        assertThat(temporaryPassword()).isNotEqualTo(oldPassword);
        fetch("/api/me", stranger).andExpect(status().isUnauthorized());
        tryLogin("dung@gym.test", oldPassword).andExpect(status().isUnauthorized());
        tryLogin("dung@gym.test", temporaryPassword()).andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(true));
    }

    @Test
    void doiEmailKhiDaTuDatMatKhauThiGiuMatKhauVaPhien() throws Exception {
        long id = created();
        String bearer = "Bearer " + JsonPath.read(changePassword(
                        login(EMAIL, temporaryPassword()).bearer(), temporaryPassword(), OWN_PASSWORD)
                .andReturn().getResponse().getContentAsString(), "$.accessToken");
        emails.reset();

        update(id, Map.of("email", "moi@gym.test")).andExpect(status().isOk());

        assertThat(emails.sent()).isEmpty();
        fetch("/api/me", bearer).andExpect(jsonPath("$.email").value("moi@gym.test"));
        login("moi@gym.test", OWN_PASSWORD);
    }

    @Test
    void tuDatMatKhauTrongLucGuiThuThiKhongBiGhiDe() throws Exception {
        long id = created();
        String password = temporaryPassword();
        String bearer = login(EMAIL, password).bearer();
        emails.whileSending(() -> {
            try {
                changePassword(bearer, password, OWN_PASSWORD).andExpect(status().isOk());
            } catch (Exception e) {
                throw new AssertionError(e);
            }
        });

        update(id, Map.of("email", "moi@gym.test")).andExpect(status().isOk());

        fetch("/api/me", login("moi@gym.test", OWN_PASSWORD).bearer())
                .andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    @Test
    void doiEmailMaThuHongHoacTrungThiKhongDoiGi() throws Exception {
        long id = created();
        emails.breakDown();
        update(id, Map.of("email", "moi@gym.test", "fullName", "Tên khác")).andExpect(status().isServiceUnavailable());

        emails.repair();
        accounts.create("MEMBER", "co@gym.test", "0987654321", "ACTIVE");
        update(id, Map.of("email", "co@gym.test")).andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
        update(id, Map.of("phone", "0987654321")).andExpect(jsonPath("$.code").value("PHONE_TAKEN"));

        fetch("/api/admin/trainers", admin)
                .andExpect(jsonPath("$[0].email").value(EMAIL))
                .andExpect(jsonPath("$[0].fullName").value(TestAccounts.FULL_NAME));
    }

    @Test
    void khoaThiMatPhienNgayVaMoKhoaKhongTraLaiPhienCu() throws Exception {
        long id = trainer("minh", 20);
        Tokens tokens = accounts.login(mockMvc, EMAIL);

        lock(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("LOCKED"));
        fetch("/api/me", tokens.bearer()).andExpect(status().isUnauthorized());
        tryLogin(EMAIL, TestAccounts.PASSWORD).andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));
        lock(id).andExpect(status().isOk());

        unlock(id).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        unlock(id).andExpect(status().isOk());
        fetch("/api/me", tokens.bearer()).andExpect(status().isUnauthorized());
        refresh(tokens).andExpect(status().isUnauthorized());
        accounts.login(mockMvc, EMAIL);

        assertThat(audit()).containsExactly("TRAINER_LOCKED", "TRAINER_UNLOCKED");
        assertThat(jdbc.queryForObject("SELECT detail ->> 'reason' FROM audit_log WHERE action = 'TRAINER_LOCKED'",
                String.class)).isEqualTo("Nghỉ việc");
    }

    @Test
    void conHocVienThiKhongKhoaDuoc() throws Exception {
        long minh = trainer("minh", 20);
        long lan = trainer("lan", 20);
        Person ha = withTrainerPackage("ha");
        assign(ha, minh).andExpect(status().isCreated());

        lock(minh).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TRAINER_HAS_MEMBERS"));

        assign(ha, lan).andExpect(status().isCreated());
        lock(minh).andExpect(status().isOk());
    }

    /**
     * Đăng nhập và khóa cùng chờ một dòng tài khoản. Ai xếp hàng trước cũng không để lại phiên nào sống lại sau khi mở
     * khóa.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void dangNhapCungLucVoiKhoaKhongDeLaiPhien(boolean loginFirst) throws Exception {
        long id = trainer("minh", 20);
        Callable<Integer> login = () -> tryLogin(EMAIL, TestAccounts.PASSWORD).andReturn().getResponse().getStatus();
        Callable<Integer> locking = () -> lock(id).andReturn().getResponse().getStatus();
        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<Integer>> both = transaction.execute(tx -> {
                jdbc.queryForList("SELECT id FROM app_user WHERE email = ? FOR NO KEY UPDATE", EMAIL);
                Future<Integer> first = executor.submit(loginFirst ? login : locking);
                awaitBlocked(1);
                Future<Integer> second = executor.submit(loginFirst ? locking : login);
                awaitBlocked(2);
                return loginFirst ? List.of(first, second) : List.of(second, first);
            });
            assertThat(both.get(0).get(10, TimeUnit.SECONDS)).isEqualTo(loginFirst ? 200 : 403);
            assertThat(both.get(1).get(10, TimeUnit.SECONDS)).isEqualTo(200);
        }
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM refresh_token t JOIN app_user u ON u.id = t.user_id
                WHERE u.email = ? AND t.revoked_at IS NULL""", Integer.class, EMAIL)).isZero();
    }

    @Test
    void lyDoKhoaBatBuocVaHuanLuyenVienKhongCoThiTra404() throws Exception {
        long id = trainer("minh", 20);
        for (String body : List.of("{}", "{\"reason\": \" a \"}", TestAccounts.json(Map.of("reason", "a".repeat(256))))) {
            send(post("/api/admin/trainers/{id}/lock", id), body).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors[0].field").value("reason"));
        }
        lock(999_999_999).andExpect(status().isNotFound());
        unlock(999_999_999).andExpect(status().isNotFound());
        update(999_999_999, Map.of()).andExpect(status().isNotFound());
        assertThat(emails.sent()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({
        "GET, /api/admin/trainers", "POST, /api/admin/trainers", "PUT, /api/admin/trainers/1",
        "POST, /api/admin/trainers/1/lock", "POST, /api/admin/trainers/1/unlock",
        "GET, /api/admin/assignments/pending", "POST, /api/admin/assignments"
    })
    void chiAdminDungDuoc(String method, String path) throws Exception {
        trainer("minh", 20);
        for (String bearer : List.of(member("ha").bearer(), accounts.bearer(mockMvc, EMAIL))) {
            mockMvc.perform(request(HttpMethod.valueOf(method), path).header("Authorization", bearer)
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        }
        mockMvc.perform(request(HttpMethod.valueOf(method), path)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    private static Map<String, Object> valid(Map<String, ?> over) {
        Map<String, Object> fields = new HashMap<>(Map.of(
                "fullName", TestAccounts.FULL_NAME, "email", EMAIL, "phone", PHONE, "maxMembers", 15, "isPublic", true));
        fields.putAll(over);
        return fields;
    }

    private ResultActions create(Map<String, ?> over) throws Exception {
        return send(post("/api/admin/trainers"), TestAccounts.json(valid(over)));
    }

    private long created() throws Exception {
        return idOf(create(Map.of()).andExpect(status().isCreated()));
    }

    private ResultActions update(long id, Map<String, ?> over) throws Exception {
        return send(put("/api/admin/trainers/{id}", id), TestAccounts.json(valid(over)));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(
                request.header("Authorization", admin).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** Trong thư gần nhất. */
    private String temporaryPassword() {
        return emails.sent().getLast().text().lines()
                .filter(line -> line.startsWith("Mật khẩu tạm: "))
                .findFirst().orElseThrow()
                .substring("Mật khẩu tạm: ".length());
    }

    private ResultActions tryLogin(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").header("X-Client-Type", "mobile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(TestAccounts.json(Map.of("identifier", email, "password", password))));
    }

    private Tokens login(String email, String password) throws Exception {
        String body = tryLogin(email, password).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Tokens(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    private ResultActions changePassword(String bearer, String from, String to) throws Exception {
        return mockMvc.perform(post("/api/auth/password/change").header("Authorization", bearer)
                .header("X-Client-Type", "mobile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(TestAccounts.json(Map.of("currentPassword", from, "newPassword", to))));
    }

    private ResultActions refresh(Tokens tokens) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh").header("X-Client-Type", "mobile")
                .contentType(MediaType.APPLICATION_JSON)
                .content(TestAccounts.json(Map.of("refreshToken", tokens.refreshToken()))));
    }

    private int trainerCount() {
        return jdbc.queryForObject("SELECT count(*) FROM trainer", Integer.class);
    }

    private List<String> audit() {
        return jdbc.queryForList("SELECT action FROM audit_log ORDER BY id", String.class);
    }
}
