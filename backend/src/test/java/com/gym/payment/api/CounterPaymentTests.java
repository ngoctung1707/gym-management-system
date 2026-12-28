package com.gym.payment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.membership.MembershipActivated;
import com.gym.payment.PaymentSucceeded;
import com.gym.payment.PaymentTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** UC-PAY-04. */
class CounterPaymentTests extends PaymentTestSupport {

    private String admin;

    @BeforeEach
    void loginAdmin() throws Exception {
        admin = admin();
    }

    @Test
    void thuTienXongGoiHieuLucNgayVaCoNhatKy() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, PRICE, 8);

        String body = collect(ha.memberId(), packageId, Map.of("method", "CASH", "note", " Khách đưa 2 triệu "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.method").value("CASH"))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.amount").value(PRICE))
                .andExpect(jsonPath("$.refundRequired").value(false))
                .andExpect(jsonPath("$.paidAt").value("2030-03-04T09:00:00+07:00"))
                .andExpect(jsonPath("$.membership.status").value("ACTIVE"))
                .andExpect(jsonPath("$.membership.startDate").value("2030-03-04"))
                .andExpect(jsonPath("$.membership.endDate").value("2030-04-02"))
                .andExpect(jsonPath("$.membership.paymentDeadline").value(nullValue()))
                .andExpect(jsonPath("$.membership.previousMembershipId").value(nullValue()))
                .andReturn().getResponse().getContentAsString();

        String ref = JsonPath.read(body, "$.transactionRef");
        long membershipId = JsonPath.<Number>read(body, "$.membership.id").longValue();
        long paymentId = JsonPath.<Number>read(body, "$.id").longValue();
        long adminId = jdbc.queryForObject("SELECT id FROM app_user WHERE email = 'admin@gym.test'", Long.class);
        assertThat(ref).matches("TQ300304[2-9A-Z]{10}");
        assertThat(paymentOf(ref)).containsEntry("recorded_by_id", adminId);
        assertThat(jdbc.queryForObject(
                "SELECT total FROM pt_session_balance WHERE membership_id = ?", Integer.class, membershipId)).isEqualTo(8);
        assertThat(jdbc.queryForMap("SELECT actor_id, action, target_type, target_id FROM audit_log"))
                .containsEntry("actor_id", adminId).containsEntry("action", "COUNTER_PAYMENT")
                .containsEntry("target_type", "Payment").containsEntry("target_id", paymentId);
        assertThat(jdbc.queryForObject("SELECT detail::text FROM audit_log", String.class))
                .contains("\"note\": \"Khách đưa 2 triệu\"", "\"amount\": " + PRICE, ref)
                .doesNotContain("cancelledMembershipId");
        assertThat(events.all())
                .containsExactly(new MembershipActivated(ha.memberId(), membershipId, TODAY, TODAY.plusDays(29)));
        assertThat(paymentEvents.all)
                .containsExactly(new PaymentSucceeded(ha.memberId(), paymentId, membershipId, PRICE));
    }

    @Test
    void giaHanThiNoiTiepGoiCu() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, PRICE, 0);
        long active = membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));

        collect(ha.memberId(), packageId, Map.of("method", "BANK_TRANSFER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.membership.status").value("UPCOMING"))
                .andExpect(jsonPath("$.membership.startDate").value("2030-03-14"))
                .andExpect(jsonPath("$.membership.endDate").value("2030-04-12"))
                .andExpect(jsonPath("$.membership.previousMembershipId").value(active));
        assertThat(statusOf(active)).isEqualTo("ACTIVE");
        assertThat(events.all()).isEmpty();

        collect(ha.memberId(), packageId, Map.of("method", "CASH"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UPCOMING_MEMBERSHIP_EXISTS"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment", Integer.class)).isOne();
        assertThat(auditActions()).hasSize(1);
    }

    /** Tác vụ 00:05 chưa chạy tới. */
    @Test
    void goiCuVuaHetHanThiBatDauHomNay() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, PRICE, 0);
        long old = membership(ha, packageId, "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1));

        collect(ha.memberId(), packageId, Map.of("method", "CASH"))
                .andExpect(jsonPath("$.membership.status").value("ACTIVE"))
                .andExpect(jsonPath("$.membership.startDate").value("2030-03-04"));
        assertThat(statusOf(old)).isEqualTo("EXPIRED");
    }

    /** Hội viên đang chờ trả tiền trên ứng dụng: gói chờ bị hủy, tiền online về sau thì phải hoàn. */
    @Test
    void goiDangChoBiHuyVaTienOnlineVeSauPhaiHoan() throws Exception {
        Person ha = member("ha");
        long waiting = pending(ha);
        String online = checkout(ha, waiting);

        collect(ha.memberId(), packageOf(90, 3_000_000, 0), Map.of("method", "CASH"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.membership.status").value("ACTIVE"));

        assertThat(statusOf(waiting)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT cancel_reason FROM membership WHERE id = ?", String.class, waiting))
                .isEqualTo("Đã mua gói tại quầy");
        assertThat(jdbc.queryForObject("SELECT detail::text FROM audit_log", String.class))
                .contains("\"cancelledMembershipId\": " + waiting);
        assertThat(paid(online)).isEqualTo("00");
        assertThat(paymentOf(online)).containsEntry("status", "SUCCESS").containsEntry("refund_required", true);
    }

    @Test
    void goiAnHoacKhongCoThiTuChoi() throws Exception {
        Person ha = member("ha");
        long hidden = packageOf(30, PRICE, 0);
        jdbc.update("UPDATE membership_package SET status = 'HIDDEN' WHERE id = ?", hidden);

        for (long id : List.of(hidden, 999_999_999L)) {
            collect(ha.memberId(), id, Map.of("method", "CASH"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PACKAGE_UNAVAILABLE"));
        }
    }

    /** BR-49: 16–17 tuổi không đăng nhập được nhưng vẫn mua được gói thường tại quầy. */
    @Test
    void duoi18TuoiChiMuaDuocGoiKhongKemPt() throws Exception {
        long khoa = young(TODAY.minusYears(18).plusDays(1));

        collect(khoa, packageOf(30, PRICE, 8), Map.of("method", "CASH"))
                .andExpect(status().is(422))
                .andExpect(jsonPath("$.code").value("PT_PACKAGE_NOT_ALLOWED"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM membership", Integer.class)).isZero();
        collect(khoa, packageOf(30, PRICE, 0), Map.of("method", "CASH"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.membership.status").value("ACTIVE"));
    }

    @Test
    void vuaDu18TuoiThiMuaDuocGoiKemPt() throws Exception {
        collect(young(TODAY.minusYears(18)), packageOf(30, PRICE, 8), Map.of("method", "CASH"))
                .andExpect(status().isCreated());
    }

    @ParameterizedTest
    @ValueSource(strings = {"LOCKED", "PENDING_VERIFICATION"})
    void taiKhoanBiKhoaHoacChuaXacThucThiTuChoi(String userStatus) throws Exception {
        Person ha = member("ha");
        jdbc.update("UPDATE app_user SET status = ? WHERE id = ?", userStatus, ha.userId());

        collect(ha.memberId(), packageOf(30, PRICE, 0), Map.of("method", "CASH"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("memberId"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment", Integer.class)).isZero();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"packageId\": 1, \"method\": \"CASH\"} | memberId",
        "{\"memberId\": 1, \"method\": \"CASH\"} | packageId",
        "{\"memberId\": 1, \"packageId\": 1} | method",
        "{\"memberId\": 1, \"packageId\": 1, \"method\": \"VNPAY\"} | method",
        "{\"memberId\": 999999999, \"packageId\": 1, \"method\": \"CASH\"} | memberId"
    })
    void duLieuSaiBaoDungTruong(String body, String field) throws Exception {
        send(admin, body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    /** Ở quầy chọn được cả người không hiện công khai. */
    @Test
    void nhanHuanLuyenVienMongMuon() throws Exception {
        long hidden = trainer("minh", 20);
        jdbc.update("UPDATE trainer SET is_public = false WHERE id = ?", hidden);
        trainer("khoa", 20);
        long locked = jdbc.queryForObject("SELECT max(id) FROM trainer", Long.class);
        lockAccount("khoa");
        Person ha = member("ha");
        long packageId = packageOf(30, PRICE, 8);
        String body = "{\"memberId\": %d, \"packageId\": %d, \"method\": \"CASH\", \"preferredTrainerId\": %d}";

        send(admin, body.formatted(ha.memberId(), packageId, locked))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("preferredTrainerId"));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM payment", Integer.class)).isZero();

        send(admin, body.formatted(ha.memberId(), packageId, hidden)).andExpect(status().isCreated());
        assertThat(jdbc.queryForObject("SELECT preferred_trainer_id FROM membership", Long.class)).isEqualTo(hidden);
    }

    @Test
    void thieuQuyenHoacChuaDangNhapThiBiChan() throws Exception {
        send(member("ha").bearer(), "{}").andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/counter-payments").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    private long young(LocalDate dateOfBirth) {
        long userId = accounts.create("MEMBER", null, "0911111111", "NO_LOGIN");
        return jdbc.queryForObject("""
                INSERT INTO member(user_id, member_code, gender, date_of_birth, qr_secret,
                                   guardian_name, guardian_phone, guardian_relation)
                VALUES (?, ?, 'MALE', ?, ?, 'Người giám hộ', '0922222222', 'Bố') RETURNING id""",
                Long.class, userId, "T" + userId, dateOfBirth, "qr" + userId);
    }

    private ResultActions collect(long memberId, long packageId, Map<String, String> fields) throws Exception {
        Map<String, Object> body = new HashMap<>(fields);
        body.put("memberId", memberId);
        body.put("packageId", packageId);
        return send(admin, TestAccounts.json(body));
    }

    private ResultActions send(String bearer, String body) throws Exception {
        return mockMvc.perform(post("/api/admin/counter-payments").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
