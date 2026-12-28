package com.gym.membership.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.membership.MembershipTestSupport;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** UC-PKG-02 và phần đang dùng của UC-PKG-04. */
class MembershipRegistrationTests extends MembershipTestSupport {

    @Test
    void dangKyLanDauChoThanhToan15PhutVaGiuGiaSoBuoi() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 1_500_000, 8);

        long id = idOf(register(ha, packageId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.package.id").value(packageId))
                .andExpect(jsonPath("$.package.name").value(PACKAGE_NAME))
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.price").value(1_500_000))
                .andExpect(jsonPath("$.startDate").value("2030-03-04"))
                .andExpect(jsonPath("$.endDate").value("2030-04-02"))
                .andExpect(jsonPath("$.paymentDeadline").value("2030-03-04T09:15:00+07:00"))
                .andExpect(jsonPath("$.createdAt").value("2030-03-04T09:00:00+07:00"))
                .andExpect(jsonPath("$.previousMembershipId").value(nullValue()))
                .andExpect(jsonPath("$.cancelReason").value(nullValue())));

        assertThat(jdbc.queryForMap("SELECT total, used, reserved FROM pt_session_balance WHERE membership_id = ?", id))
                .containsEntry("total", 8).containsEntry("used", 0).containsEntry("reserved", 0);
        assertThat(jdbc.queryForObject("SELECT created_by_id FROM membership WHERE id = ?", Long.class, id))
                .isEqualTo(ha.userId());
        assertThat(events.all()).isEmpty();
    }

    @Test
    void goiKhongKemPtKhongCoDongSoBuoi() throws Exception {
        register(member("ha"), packageOf(30, 500_000, 0)).andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("SELECT count(*) FROM pt_session_balance", Integer.class)).isZero();
    }

    @Test
    void hanThanhToanLayTuThamSoHeThong() throws Exception {
        jdbc.update("UPDATE system_setting SET value = '20' WHERE key = 'payment.pending_timeout_minutes'");
        try {
            register(member("ha"), packageOf(30, 500_000, 0))
                    .andExpect(jsonPath("$.paymentDeadline").value("2030-03-04T09:20:00+07:00"));
        } finally {
            jdbc.update("UPDATE system_setting SET value = '15' WHERE key = 'payment.pending_timeout_minutes'");
        }
    }

    @Test
    void giaHanNoiTiepTuNgaySauNgayCuoi() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long active = membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));

        register(ha, packageId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startDate").value("2030-03-14"))
                .andExpect(jsonPath("$.endDate").value("2030-04-12"))
                .andExpect(jsonPath("$.previousMembershipId").value(active));
        assertThat(statusOf(active)).isEqualTo("ACTIVE");
    }

    @Test
    void dangCoGoiChoThanhToanThiTuChoi() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        register(ha, packageId).andExpect(status().isCreated());

        register(ha, packageId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PENDING_MEMBERSHIP_EXISTS"));
    }

    @Test
    void daCoGoiNoiTiepThiTuChoi() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        membership(ha, packageId, "UPCOMING", TODAY.plusDays(10), TODAY.plusDays(39));

        register(ha, packageId)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("UPCOMING_MEMBERSHIP_EXISTS"));
    }

    @Test
    void goiAnHoacKhongCoThiTuChoi() throws Exception {
        Person ha = member("ha");
        long hidden = packageOf(30, 500_000, 0);
        jdbc.update("UPDATE membership_package SET status = 'HIDDEN' WHERE id = ?", hidden);

        for (long id : List.of(hidden, 999_999_999L)) {
            register(ha, id)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PACKAGE_UNAVAILABLE"));
        }
    }

    @Test
    void chiNhanHuanLuyenVienMongMuonHopLe() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 8);
        long hidden = trainer("an", 20);
        jdbc.update("UPDATE trainer SET is_public = false WHERE id = ?", hidden);
        long locked = trainer("khoa", 20);
        lockAccount("khoa");

        for (long trainerId : List.of(hidden, locked, 999_999_999L)) {
            send(ha, "{\"packageId\": " + packageId + ", \"preferredTrainerId\": " + trainerId + "}", "preferredTrainerId");
        }
        send(ha, "{\"packageId\": " + packageOf(30, 500_000, 0) + ", \"preferredTrainerId\": " + trainer("lan", 20) + "}",
                "preferredTrainerId");
        send(ha, "{}", "packageId");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM membership", Integer.class)).isZero();

        mockMvc.perform(post("/api/me/memberships").header("Authorization", ha.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"packageId\": " + packageId + ", \"preferredTrainerId\": null}"))
                .andExpect(status().isCreated());
    }

    @Test
    void luuNguyenVongNhungKhongTuPhanCong() throws Exception {
        long minh = trainer("minh", 20);

        mockMvc.perform(post("/api/me/memberships").header("Authorization", member("ha").bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"packageId\": " + packageOf(30, 500_000, 8) + ", \"preferredTrainerId\": " + minh + "}"))
                .andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("SELECT preferred_trainer_id FROM membership", Long.class)).isEqualTo(minh);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM trainer_assignment", Integer.class)).isZero();
    }

    private void send(Person person, String body, String wrongField) throws Exception {
        mockMvc.perform(post("/api/me/memberships").header("Authorization", person.bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(wrongField));
    }

    /** Tác vụ mỗi phút chưa chạy tới. */
    @Test
    void goiChoDaQuaHanThiDangKyLaiDuoc() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long first = idOf(register(ha, packageId));

        clock.set(TODAY + "T09:14:59");
        register(ha, packageId).andExpect(status().isConflict());
        clock.set(TODAY + "T09:15:00");
        register(ha, packageId).andExpect(status().isCreated());

        assertThat(statusOf(first)).isEqualTo("CANCELLED");
        assertThat(jdbc.queryForObject("SELECT cancel_reason FROM membership WHERE id = ?", String.class, first))
                .isEqualTo("Quá hạn thanh toán");
    }

    /** Tác vụ 00:05 chưa chạy tới: gói cũ hết hạn hôm qua, gói mới phải bắt đầu hôm nay. */
    @Test
    void goiCuVuaHetHanThiGoiMoiBatDauHomNay() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long old = membership(ha, packageId, "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1));

        register(ha, packageId)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startDate").value("2030-03-04"))
                .andExpect(jsonPath("$.previousMembershipId").value(nullValue()));
        assertThat(statusOf(old)).isEqualTo("EXPIRED");
    }

    @RepeatedTest(5)
    void haiYeuCauCungLucChiMotThanhCong() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        Callable<Integer> request = () -> register(ha, packageId).andReturn().getResponse().getStatus();

        assertThat(together(request, request)).containsExactlyInAnyOrder(201, 409);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM membership", Integer.class)).isOne();
    }

    // --------------------------------------------------------------------- Hủy

    @Test
    void huyGoiChoRoiDangKyLai() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long id = idOf(register(ha, packageId));
        clock.set(TODAY + "T09:05:00");

        cancel(ha, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancelReason").value("Hội viên hủy"));
        cancel(ha, id)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEMBERSHIP_NOT_PAYABLE"));
        register(ha, packageId).andExpect(status().isCreated());
    }

    @Test
    void khongHuyDuocGoiDaTraTien() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        long active = membership(ha, packageId, "ACTIVE", TODAY, TODAY.plusDays(29));
        long upcoming = membership(ha, packageId, "UPCOMING", TODAY.plusDays(30), TODAY.plusDays(59));

        for (long id : List.of(active, upcoming)) {
            cancel(ha, id)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("MEMBERSHIP_NOT_PAYABLE"));
        }
        assertThat(statusOf(active)).isEqualTo("ACTIVE");
        assertThat(statusOf(upcoming)).isEqualTo("UPCOMING");
    }

    @Test
    void goiCuaNguoiKhacTra404() throws Exception {
        Person ha = member("ha");
        Person minh = member("minh");
        long id = idOf(register(ha, packageOf(30, 500_000, 0)));

        cancel(minh, id).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        cancel(minh, 999_999_999L).andExpect(status().isNotFound());
        assertThat(statusOf(id)).isEqualTo("PENDING_PAYMENT");
        current(minh).andExpect(status().isOk()).andExpect(jsonPath("$.pending").value(nullValue()));
    }

    @Test
    void thieuQuyenHoacChuaDangNhapThiBiChan() throws Exception {
        String admin = admin();
        mockMvc.perform(post("/api/me/memberships").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/me/memberships").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/me/memberships/current").header("Authorization", admin))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/me/memberships/1/cancel").header("Authorization", admin))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------ Gói đang dùng

    @Test
    void chuaCoGoiThiMoiPhanDeuNull() throws Exception {
        current(member("ha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(nullValue()))
                .andExpect(jsonPath("$.upcoming").value(nullValue()))
                .andExpect(jsonPath("$.pending").value(nullValue()))
                .andExpect(jsonPath("$.daysLeft").value(nullValue()))
                .andExpect(jsonPath("$.ptBalance").value(nullValue()))
                .andExpect(jsonPath("$.trainerName").value(nullValue()));
    }

    @Test
    void goiDangDungKemSoNgayVaSoBuoiPt() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 8);
        long active = membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        jdbc.update("INSERT INTO pt_session_balance(membership_id, total, used, reserved) VALUES (?, 8, 3, 1)", active);
        long pending = idOf(register(ha, packageId));

        current(ha)
                .andExpect(jsonPath("$.active.id").value(active))
                .andExpect(jsonPath("$.pending.id").value(pending))
                .andExpect(jsonPath("$.daysLeft").value(9))
                .andExpect(jsonPath("$.ptBalance.total").value(8))
                .andExpect(jsonPath("$.ptBalance.used").value(3))
                .andExpect(jsonPath("$.ptBalance.reserved").value(1))
                .andExpect(jsonPath("$.ptBalance.available").value(4));
    }

    @Test
    void ngayCuoiConDungNgaySauThiKhong() throws Exception {
        Person ha = member("ha");
        LocalDate last = TODAY.plusDays(9);
        membership(ha, packageOf(30, 500_000, 0), "ACTIVE", TODAY.minusDays(20), last);

        clock.set(last + "T23:59:00");
        current(ha).andExpect(jsonPath("$.active.status").value("ACTIVE")).andExpect(jsonPath("$.daysLeft").value(0));
        clock.set(last.plusDays(1) + "T00:01:00");
        current(ha).andExpect(jsonPath("$.active").value(nullValue())).andExpect(jsonPath("$.daysLeft").value(nullValue()));
    }
}
