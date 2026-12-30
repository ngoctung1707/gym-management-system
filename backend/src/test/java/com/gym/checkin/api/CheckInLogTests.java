package com.gym.checkin.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.checkin.FaceTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

/** Nhật ký check-in của Admin (UC-CHK-05). */
class CheckInLogTests extends FaceTestSupport {

    private String admin;
    private Person an;
    private long membershipId;
    private long kioskId;

    @BeforeEach
    void createData() throws Exception {
        admin = admin();
        an = member("an");
        membershipId = activeMembership(an, 20);
        kioskId = kiosk();
        clock.set(TODAY + "T18:00:00");
    }

    @Test
    void gopHaiBangMoiNhatTruoc() throws Exception {
        accepted("2030-03-04T09:00:00");
        rejected("2030-03-04T17:30:00", null, "NOT_RECOGNIZED");
        accepted("2030-03-04T16:30:00");
        rejected("2030-03-04T08:00:00", an.memberId(), "MEMBERSHIP_PAUSED");

        log("").andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(4))
                .andExpect(jsonPath("$.items[0].occurredAt").value("2030-03-04T10:30:00Z"))
                .andExpect(jsonPath("$.items[0].result").value("REJECTED"))
                .andExpect(jsonPath("$.items[0].method").value("FACE"))
                .andExpect(jsonPath("$.items[0].reasonCode").value("NOT_RECOGNIZED"))
                .andExpect(jsonPath("$.items[0].member").value((Object) null))
                .andExpect(jsonPath("$.items[0].kioskName").value(KIOSK_NAME))
                .andExpect(jsonPath("$.items[1].result").value("ACCEPTED"))
                .andExpect(jsonPath("$.items[1].reasonCode").value((Object) null))
                .andExpect(jsonPath("$.items[1].member.memberId").value(an.memberId()))
                .andExpect(jsonPath("$.items[1].member.memberCode").value("T" + an.userId()))
                .andExpect(jsonPath("$.items[2].occurredAt").value("2030-03-04T02:00:00Z"))
                .andExpect(jsonPath("$.items[3].member.memberId").value(an.memberId()))
                .andExpect(jsonPath("$.items[3].reasonCode").value("MEMBERSHIP_PAUSED"));
        log("?result=REJECTED").andExpect(jsonPath("$.totalItems").value(2));
        log("?result=ACCEPTED").andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].result").value("ACCEPTED"));
    }

    /** 23:30 ngày 03 và 00:30 ngày 05 giờ Việt Nam đều là ngày 03, 04 theo UTC: không được lọt vào ngày 04. */
    @Test
    void ranhGioiNgayTheoGioVietNam() throws Exception {
        accepted("2030-03-03T23:59:59");
        accepted("2030-03-04T00:00:00");
        rejected("2030-03-04T23:59:59", null, "NOT_RECOGNIZED");
        rejected("2030-03-05T00:00:00", null, "NOT_RECOGNIZED");

        log("").andExpect(jsonPath("$.totalItems").value(2));
        log("?date=2030-03-04").andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[1].occurredAt").value("2030-03-03T17:00:00Z"));
        log("?date=2030-03-03").andExpect(jsonPath("$.totalItems").value(1));
        log("?date=2030-03-05").andExpect(jsonPath("$.totalItems").value(1));
        log("?date=2030-03-06").andExpect(jsonPath("$.totalItems").value(0)).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void phanTrang() throws Exception {
        for (int minute = 10; minute < 15; minute++) {
            accepted("2030-03-04T09:" + minute + ":00");
        }

        log("?page=1&size=2")
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].occurredAt").value("2030-03-04T02:12:00Z"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalItems").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));
        log("?size=101").andExpect(status().is(400));
        log("?page=-1").andExpect(status().is(400));
        log("?result=X").andExpect(status().is(400));
        log("?date=04-03-2030").andExpect(status().is(400));
    }

    @Test
    void baSoLieu() throws Exception {
        accepted("2030-03-03T23:00:00");
        accepted("2030-03-04T09:00:00");
        accepted("2030-03-04T16:00:00");
        accepted("2030-03-04T16:00:01");
        accepted("2030-03-04T18:00:00");
        rejected("2030-03-04T17:00:00", null, "NOT_RECOGNIZED");
        rejected("2030-03-03T17:00:00", null, "NOT_RECOGNIZED");

        summary().andExpect(status().isOk())
                .andExpect(jsonPath("$.todayCount").value(4))
                .andExpect(jsonPath("$.lastTwoHoursCount").value(3))
                .andExpect(jsonPath("$.rejectedTodayCount").value(1));
    }

    @Test
    void chiAdminXemDuoc() throws Exception {
        admin = an.bearer();
        log("").andExpect(status().is(403));
        summary().andExpect(status().is(403));
    }

    private ResultActions log(String query) throws Exception {
        return mockMvc.perform(get("/api/admin/check-ins" + query).header("Authorization", admin));
    }

    private ResultActions summary() throws Exception {
        return mockMvc.perform(get("/api/admin/check-ins/summary").header("Authorization", admin));
    }

    private void accepted(String vietnamTime) {
        jdbc.update("""
                INSERT INTO check_in(member_id, membership_id, method, checked_in_at, business_date, kiosk_device_id)
                VALUES (?, ?, 'FACE', ?::timestamptz, ?::date, ?)""",
                an.memberId(), membershipId, vietnamTime + "+07:00", vietnamTime.substring(0, 10), kioskId);
    }

    private void rejected(String vietnamTime, Long memberId, String reason) {
        jdbc.update("""
                INSERT INTO check_in_rejection(member_id, kiosk_device_id, method, reason_code, occurred_at)
                VALUES (?, ?, 'FACE', ?, ?::timestamptz)""", memberId, kioskId, reason, vietnamTime + "+07:00");
    }
}
