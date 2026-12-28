package com.gym.appointment.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.appointment.TrainerTestSupport;
import com.gym.appointment.TrainingAvailability.Preference;
import com.gym.membership.MembershipApi;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

/** UC-ADM-03. */
class TrainerAssignmentApiTests extends TrainerTestSupport {

    private static final LocalDate LAST_DAY = TODAY.plusDays(29);

    @Autowired
    private MembershipApi memberships;

    @Test
    void phanCongToiHetGoiVaMoiNoiThayNgay() throws Exception {
        long minh = trainer("minh", 20);
        Person ha = withTrainerPackage("ha");
        fetch("/api/me", ha.bearer()).andExpect(jsonPath("$.member.hasTrainer").value(false));
        current(ha).andExpect(jsonPath("$.trainerName").value(nullValue()));

        assign(ha, minh)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.memberId").value(ha.memberId()))
                .andExpect(jsonPath("$.trainerId").value(minh))
                .andExpect(jsonPath("$.trainerName").value("minh"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.startDate").value(TODAY.toString()))
                .andExpect(jsonPath("$.endDate").value(LAST_DAY.toString()));

        fetch("/api/me", ha.bearer()).andExpect(jsonPath("$.member.hasTrainer").value(true));
        current(ha).andExpect(jsonPath("$.trainerName").value("minh"));
        pending().andExpect(jsonPath("$.length()").value(0));
        assertThat(jdbc.queryForObject("""
                SELECT action || ' ' || (detail ->> 'trainerId') FROM audit_log""", String.class))
                .isEqualTo("TRAINER_ASSIGNED " + minh);
    }

    /** Tác vụ 00:05 chưa chạy tới thì phân công quá ngày cuối vẫn không được tính. */
    @Test
    void quaNgayCuoiThiKhongConHuanLuyenVienDuTacVuChuaChay() throws Exception {
        Person ha = withTrainerPackage("ha");
        assign(ha, trainer("minh", 20)).andExpect(status().isCreated());

        clock.set(LAST_DAY + "T23:00:00");
        fetch("/api/me", ha.bearer()).andExpect(jsonPath("$.member.hasTrainer").value(true));
        clock.set(LAST_DAY.plusDays(1) + "T00:01:00");
        fetch("/api/me", ha.bearer()).andExpect(jsonPath("$.member.hasTrainer").value(false));
        current(ha).andExpect(jsonPath("$.trainerName").value(nullValue()));
        assertThat(activeAssignments()).isOne();
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING_PAYMENT", "UPCOMING", "EXPIRED", "CANCELLED"})
    void goiChuaHoacKhongConHieuLucThiTuChoi(String membershipStatus) throws Exception {
        Person ha = member("ha");
        LocalDate start = membershipStatus.equals("UPCOMING") ? TODAY.plusDays(1) : TODAY.minusDays(3);
        withSessions(membership(ha, packageOf(30, 1_500_000, 8), membershipStatus, start, LAST_DAY), 8);

        assign(ha, trainer("minh", 20))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("NO_PT_PACKAGE"));
        pending().andExpect(jsonPath("$.length()").value(0));
    }

    /** Xét theo gói đã mua: Admin sửa số buổi PT của gói sau đó không đổi gì. */
    @Test
    void goiKemPtXetTheoLucDangKy() throws Exception {
        long minh = trainer("minh", 20);
        Person ha = withTrainerPackage("ha");
        Person an = member("an");
        membership(an, packageOf(30, 1_500_000, 0), "ACTIVE", TODAY, LAST_DAY);
        jdbc.update("UPDATE membership_package SET pt_session_count = 8 - pt_session_count WHERE name = ?", PACKAGE_NAME);

        pending().andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].member.memberId").value(ha.memberId()));
        assign(an, minh).andExpect(jsonPath("$.code").value("NO_PT_PACKAGE"));
        assign(ha, minh).andExpect(status().isCreated());
    }

    @Test
    void huanLuyenVienDaDuHoacBiKhoaThiTuChoi() throws Exception {
        long minh = trainer("minh", 1);
        long lan = trainer("lan", 20);
        lockAccount("lan");
        Person ha = withTrainerPackage("ha");
        assign(ha, minh).andExpect(status().isCreated());
        Person an = withTrainerPackage("an");

        assign(an, minh).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TRAINER_FULL"));
        assign(an, lan).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("TRAINER_LOCKED"));
        assertThat(activeAssignments()).isOne();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"trainerId\": 1} | memberId", "{\"memberId\": 1} | trainerId",
        "{\"memberId\": 999999999, \"trainerId\": 1} | memberId"
    })
    void duLieuSaiBaoDungTruong(String body, String field) throws Exception {
        assign(body).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors[0].field").value(field));
    }

    @Test
    void huanLuyenVienKhongCoThiBaoDungTruong() throws Exception {
        assign(withTrainerPackage("ha"), 999_999_999).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("trainerId"));
    }

    @Test
    void doiNguoiThiPhanCongCuKetThucTuHomNay() throws Exception {
        long minh = trainer("minh", 20);
        long lan = trainer("lan", 20);
        Person ha = withTrainerPackage("ha");
        long first = idOf(assign(ha, minh));

        // Đổi ngay trong ngày: ngày cuối không được trước ngày bắt đầu.
        long second = idOf(assign(ha, lan).andExpect(status().isCreated()));
        clock.set(TODAY.plusDays(3) + "T09:00:00");
        assign(ha, minh).andExpect(status().isCreated()).andExpect(jsonPath("$.startDate").value("2030-03-07"));

        assertThat(List.of(assignmentStatus(first), assignmentStatus(second))).containsOnly("ENDED");
        assertThat(jdbc.queryForList("SELECT end_date FROM trainer_assignment ORDER BY id", LocalDate.class))
                .containsExactly(TODAY, TODAY.plusDays(3), LAST_DAY);
        assertThat(activeAssignments()).isOne();
    }

    /** Bấm lặp, hoặc người đang phụ trách vừa đủ học viên: không tạo dòng mới, không báo đầy. */
    @Test
    void chonLaiDungNguoiDangPhuTrach() throws Exception {
        long minh = trainer("minh", 1);
        Person ha = withTrainerPackage("ha");
        long first = idOf(assign(ha, minh));

        assertThat(idOf(assign(ha, minh).andExpect(status().isCreated()))).isEqualTo(first);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM audit_log", Integer.class)).isOne();
    }

    @Test
    void danhSachChoKemNguyenVongVaGoiYTheoNgayRanh() throws Exception {
        long minh = trainer("minh", 20);
        long lan = trainer("lan", 20);
        long tung = trainer("tùng", 20);
        trainer("khoa", 20);
        lockAccount("khoa");
        workOn(lan, 1, 3, 5);
        workOn(minh, 3);
        jdbc.update("UPDATE trainer_schedule SET is_available = false WHERE trainer_id = ? AND day_of_week = 5", lan);
        Person ha = withTrainerPackage("ha");
        jdbc.update("UPDATE membership SET preferred_trainer_id = ?", tung);
        availability.declared.put(ha.memberId(), new Preference("Tăng cơ", Set.of(5, 1, 3)));

        pending().andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].member.memberCode").value("T" + ha.userId()))
                .andExpect(jsonPath("$[0].packageName").value(PACKAGE_NAME))
                .andExpect(jsonPath("$[0].startDate").value(TODAY.toString()))
                .andExpect(jsonPath("$[0].goalName").value("Tăng cơ"))
                .andExpect(jsonPath("$[0].availableDays[0]").value(1))
                .andExpect(jsonPath("$[0].availableDays[2]").value(5))
                .andExpect(jsonPath("$[0].preferredTrainerId").value(tung))
                .andExpect(jsonPath("$[0].suggestions[1].matchingDays").value(2));
        assertThat(suggested()).containsExactly("tùng", "lan", "minh");
    }

    @Test
    void chuaKhaiHoSoTapThiVanCoGoiY() throws Exception {
        trainer("minh", 20);
        withTrainerPackage("ha");

        pending().andExpect(jsonPath("$[0].goalName").value(nullValue()))
                .andExpect(jsonPath("$[0].availableDays.length()").value(0))
                .andExpect(jsonPath("$[0].preferredTrainerId").value(nullValue()))
                .andExpect(jsonPath("$[0].suggestions[0].matchingDays").value(0));
    }

    /**
     * Đã sang ngày của gói nối tiếp mà tác vụ chưa chạy: danh sách phải có người này, bỏ người có gói vừa hết, và phân
     * công được ngay. Người phụ trách ở gói trước đứng đầu gợi ý.
     */
    @Test
    void tinhTheoHomNayKhiTacVuChuaChay() throws Exception {
        long minh = trainer("minh", 20);
        trainer("an", 50);
        long packageId = packageOf(30, 1_500_000, 8);
        Person ha = member("ha");
        long old = withSessions(membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY), 8);
        long next = withSessions(membership(ha, packageId, "UPCOMING", TODAY.plusDays(1), TODAY.plusDays(30)), 8);
        long oldAssignment = assignment(ha, minh, old);
        Person cu = member("cu");
        withSessions(membership(cu, packageId, "ACTIVE", TODAY.minusDays(29), TODAY), 8);
        assertThat(JsonPath.<List<Number>>read(body(pending()), "$[*].member.memberId"))
                .extracting(Number::longValue).containsExactly(cu.memberId());

        clock.set(TODAY.plusDays(1) + "T08:00:00");
        pending().andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].member.memberId").value(ha.memberId()))
                .andExpect(jsonPath("$[0].membershipId").value(next));
        assertThat(suggested()).containsExactly("minh", "an");

        assign(ha, minh).andExpect(status().isCreated())
                .andExpect(jsonPath("$.endDate").value(TODAY.plusDays(30).toString()));
        assertThat(statusOf(next)).isEqualTo("ACTIVE");
        assertThat(assignmentStatus(oldAssignment)).isEqualTo("ENDED");
        assertThat(jdbc.queryForObject("SELECT end_date FROM trainer_assignment WHERE id = ?", LocalDate.class,
                oldAssignment)).isEqualTo(TODAY);
        assign(cu, minh).andExpect(jsonPath("$.code").value("NO_PT_PACKAGE"));
    }

    @Test
    void haiHoiVienCungGianhChoCuoi() throws Exception {
        long minh = trainer("minh", 1);
        Person ha = withTrainerPackage("ha");
        Person an = withTrainerPackage("an");
        for (int round = 0; round < 5; round++) {
            List<Integer> statuses = together(() -> statusCode(assign(ha, minh)), () -> statusCode(assign(an, minh)));

            assertThat(statuses).containsExactlyInAnyOrder(201, 409);
            assertThat(activeAssignments()).isOne();
            jdbc.update("DELETE FROM trainer_assignment");
        }
    }

    @Test
    void haiLanDoiCungLucChiConMotNguoiPhuTrach() throws Exception {
        long minh = trainer("minh", 20);
        long lan = trainer("lan", 20);
        Person ha = withTrainerPackage("ha");
        for (int round = 0; round < 5; round++) {
            assertThat(together(() -> statusCode(assign(ha, minh)), () -> statusCode(assign(ha, lan))))
                    .containsOnly(201);
            assertThat(activeAssignments()).isOne();
        }
    }

    /** Hai kết quả hợp lệ, không bao giờ có người bị khóa mà còn học viên. */
    @Test
    void phanCongCungLucVoiKhoa() throws Exception {
        long minh = trainer("minh", 20);
        Person ha = withTrainerPackage("ha");
        for (int round = 0; round < 8; round++) {
            List<String> results = together(() -> body(assign(ha, minh)), () -> body(lock(minh)));

            boolean locked = results.get(1).contains("\"status\":\"LOCKED\"");
            if (locked) {
                assertThat(results.get(0)).contains("TRAINER_LOCKED");
                assertThat(activeAssignments()).isZero();
            } else {
                assertThat(results.get(1)).contains("TRAINER_HAS_MEMBERS");
                assertThat(results.get(0)).contains("\"status\":\"ACTIVE\"");
            }
            jdbc.update("DELETE FROM trainer_assignment");
            unlock(minh);
        }
    }

    @Test
    void phanCongCungLucVoiChuyenNgay() throws Exception {
        long minh = trainer("minh", 20);
        long packageId = packageOf(30, 1_500_000, 8);
        clock.set(TODAY.plusDays(1) + "T00:05:00");
        for (int round = 0; round < 5; round++) {
            Person ha = member("ha" + round);
            long old = withSessions(membership(ha, packageId, "ACTIVE", TODAY.minusDays(29), TODAY), 8);
            withSessions(membership(ha, packageId, "UPCOMING", TODAY.plusDays(1), TODAY.plusDays(30)), 8);
            long oldAssignment = assignment(ha, minh, old);

            List<Object> results = together(
                    () -> statusCode(assign(ha, minh)), () -> memberships.rollOver(ha.memberId(), TODAY.plusDays(1)));

            assertThat(results.getFirst()).isEqualTo(201);
            assertThat(assignmentStatus(oldAssignment)).isEqualTo("ENDED");
            assertThat(activeAssignments()).isEqualTo(round + 1);
        }
    }

    private ResultActions pending() throws Exception {
        return fetch("/api/admin/assignments/pending", admin);
    }

    private List<String> suggested() throws Exception {
        return JsonPath.read(body(pending()), "$[0].suggestions[*].fullName");
    }

    private void workOn(long trainerId, int... days) {
        for (int day : days) {
            jdbc.update("""
                    INSERT INTO trainer_schedule(trainer_id, day_of_week, start_time, end_time)
                    VALUES (?, ?, '06:00', '10:00'), (?, ?, '16:00', '20:00')""", trainerId, day, trainerId, day);
        }
    }

    private static String body(ResultActions result) throws Exception {
        return result.andReturn().getResponse().getContentAsString();
    }

    private static int statusCode(ResultActions result) {
        return result.andReturn().getResponse().getStatus();
    }
}
