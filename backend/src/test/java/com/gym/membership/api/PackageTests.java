package com.gym.membership.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.membership.MembershipTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** UC-PKG-01, UC-PKG-07. */
class PackageTests extends MembershipTestSupport {

    // --------------------------------------------------------------- Xem gói

    @Test
    void khachXemDuocGoiDangBanTheoThoiHanRoiGia() throws Exception {
        long expensive = packageOf(3_000, 900_000, 0);
        long cheap = packageOf(3_000, 800_000, 12);
        long shorter = packageOf(2_999, 990_000, 0);
        long hidden = packageOf(3_000, 700_000, 0);
        hide(hidden);

        String body = mockMvc.perform(get("/api/packages")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(JsonPath.<List<Integer>>read(body, "$[?(@.name == '" + PACKAGE_NAME + "')].id"))
                .containsExactly((int) shorter, (int) cheap, (int) expensive);
        assertThat(JsonPath.<List<Map<String, Object>>>read(body, "$").getFirst()).containsOnlyKeys(
                "id", "name", "description", "durationDays", "price", "ptSessionCount", "maxFreezeDays");
        mockMvc.perform(get("/api/packages/{id}", cheap))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(800_000))
                .andExpect(jsonPath("$.ptSessionCount").value(12))
                .andExpect(jsonPath("$.expectedStartDate").value(nullValue()))
                .andExpect(jsonPath("$.expectedEndDate").value(nullValue()));
        for (long id : List.of(hidden, 999_999_999L)) {
            mockMvc.perform(get("/api/packages/{id}", id))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @Test
    void hoiVienThayNgayDuKien() throws Exception {
        Person ha = member("ha");
        long packageId = packageOf(30, 500_000, 0);
        expectDates(ha.bearer(), packageId, "2030-03-04", "2030-04-02");

        long active = membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        expectDates(ha.bearer(), packageId, "2030-03-14", "2030-04-12");

        membership(ha, packageId, "UPCOMING", TODAY.plusDays(10), TODAY.plusDays(39));
        expectDates(ha.bearer(), packageId, null, null);

        jdbc.update("DELETE FROM membership WHERE status = 'UPCOMING'");
        jdbc.update("UPDATE membership SET end_date = ? WHERE id = ?", TODAY.minusDays(1), active);
        expectDates(ha.bearer(), packageId, "2030-03-04", "2030-04-02");

        expectDates(admin(), packageId, null, null);
    }

    private void expectDates(String bearer, long packageId, String start, String end) throws Exception {
        mockMvc.perform(get("/api/packages/{id}", packageId).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expectedStartDate").value(start))
                .andExpect(jsonPath("$.expectedEndDate").value(end));
    }

    // --------------------------------------------------------------- Quản lý

    @Test
    void taoGoiMoiLaBanNgay() throws Exception {
        long id = idOf(send(post("/api/admin/packages"), admin(),
                form("name", "  " + PACKAGE_NAME + " 3 tháng ", "description", "Dòng một\r\nDòng hai "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(PACKAGE_NAME + " 3 tháng"))
                .andExpect(jsonPath("$.description").value("Dòng một\nDòng hai"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.activeMemberCount").value(0)));

        mockMvc.perform(get("/api/packages/{id}", id)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT created_at::date::text FROM membership_package WHERE id = ?",
                String.class, id)).isEqualTo("2030-03-04");
    }

    @Test
    void moTaTrongLuuThanhNull() throws Exception {
        send(post("/api/admin/packages"), admin(), form("description", " \n "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value(nullValue()));
    }

    @Test
    void nhanCaHaiDauCuaTungKhoang() throws Exception {
        String admin = admin();
        send(post("/api/admin/packages"), admin,
                form("durationDays", 1, "price", 5_000, "ptSessionCount", 0, "maxFreezeDays", 0))
                .andExpect(status().isCreated());
        send(post("/api/admin/packages"), admin,
                form("name", PACKAGE_NAME + "x".repeat(120 - PACKAGE_NAME.length()), "description", "x".repeat(1_000),
                        "durationDays", 3_650, "price", 999_999_999, "ptSessionCount", 365, "maxFreezeDays", 365))
                .andExpect(status().isCreated());
    }

    @Test
    void giaTriNgoaiKhoangChiRaDungO() throws Exception {
        String admin = admin();
        long existing = packageOf(30, 500_000, 0);
        Object[][] wrong = {
            {"name", " "}, {"name", null}, {"name", "x".repeat(121)}, {"name", "a\u0000b"}, {"name", "a\nb"},
            {"description", "x".repeat(1_001)}, {"description", "a\u0000b"},
            {"durationDays", 0}, {"durationDays", 3_651}, {"durationDays", null}, {"durationDays", "ba"},
            {"price", 4_999}, {"price", 1_000_000_000}, {"price", null},
            {"ptSessionCount", -1}, {"ptSessionCount", 366}, {"ptSessionCount", null},
            {"maxFreezeDays", -1}, {"maxFreezeDays", 366}, {"maxFreezeDays", null},
        };
        for (Object[] sample : wrong) {
            Map<String, Object> body = form(sample);
            for (MockHttpServletRequestBuilder request
                    : List.of(post("/api/admin/packages"), put("/api/admin/packages/{id}", existing))) {
                send(request, admin, body)
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                        .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                        .andExpect(jsonPath("$.fieldErrors[0].field").value(sample[0]));
            }
        }
        assertThat(jdbc.queryForObject("SELECT price FROM membership_package WHERE id = ?", Long.class, existing))
                .isEqualTo(500_000);
    }

    /** Tiêu chí của UC-PKG-07: sửa gói không đổi gói đã bán, kể cả gói đang chờ thanh toán. */
    @Test
    void suaGoiKhongDoiGoiDaBan() throws Exception {
        Person ha = member("ha");
        Person minh = member("minh");
        long packageId = packageOf(30, 500_000, 8);
        long sold = membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        long pending = idOf(register(minh, packageId));

        send(put("/api/admin/packages/{id}", packageId), admin(),
                form("durationDays", 90, "price", 2_000_000, "ptSessionCount", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(2_000_000))
                .andExpect(jsonPath("$.activeMemberCount").value(1));

        current(ha)
                .andExpect(jsonPath("$.active.price").value(1_000_000))
                .andExpect(jsonPath("$.daysLeft").value(9));
        current(minh)
                .andExpect(jsonPath("$.pending.price").value(500_000))
                .andExpect(jsonPath("$.pending.endDate").value("2030-04-02"));
        assertThat(datesOf(sold)).containsExactly(TODAY.minusDays(20), TODAY.plusDays(9));
        assertThat(jdbc.queryForObject("SELECT total FROM pt_session_balance WHERE membership_id = ?",
                Integer.class, pending)).isEqualTo(8);
    }

    @Test
    void anGoiThiThoiBanMaNguoiDangDungKhongAnhHuong() throws Exception {
        Person ha = member("ha");
        String admin = admin();
        long packageId = packageOf(30, 500_000, 0);
        long active = membership(ha, packageId, "ACTIVE", TODAY, TODAY.plusDays(29));

        setStatus(admin, packageId, "HIDDEN")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("HIDDEN"))
                .andExpect(jsonPath("$.activeMemberCount").value(1));

        mockMvc.perform(get("/api/packages/{id}", packageId)).andExpect(status().isNotFound());
        current(ha).andExpect(jsonPath("$.active.id").value(active));
        setStatus(admin, packageId, "ACTIVE").andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(get("/api/packages/{id}", packageId)).andExpect(status().isOk());
        setStatus(admin, packageId, "XOA").andExpect(status().isBadRequest());
    }

    @Test
    void danhSachLocTheoTrangThaiVaDemNguoiDangDung() throws Exception {
        String admin = admin();
        long packageId = packageOf(30, 500_000, 0);
        long hidden = packageOf(31, 500_000, 0);
        hide(hidden);
        oneMemberPerStatus(packageId);

        assertThat(countOf(admin, "", packageId)).containsExactly(2);
        assertThat(countOf(admin, "", hidden)).containsExactly(0);
        assertThat(countOf(admin, "?status=HIDDEN", packageId)).isEmpty();
        assertThat(countOf(admin, "?status=HIDDEN", hidden)).containsExactly(0);
        mockMvc.perform(get("/api/admin/packages?status=XOA").header("Authorization", admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("status"));
    }

    private List<Integer> countOf(String admin, String query, long packageId) throws Exception {
        String body = mockMvc.perform(get("/api/admin/packages" + query).header("Authorization", admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$[?(@.id == " + packageId + ")].activeMemberCount");
    }

    /** Hai người đang dùng (một đang bảo lưu); chờ thanh toán, nối tiếp, hết hạn, đã hủy không tính. */
    private void oneMemberPerStatus(long packageId) throws Exception {
        for (String status : List.of("ACTIVE", "PAUSED", "PENDING_PAYMENT", "UPCOMING", "EXPIRED", "CANCELLED")) {
            membership(member(status.toLowerCase()), packageId, status, TODAY, TODAY.plusDays(29));
        }
    }

    @Test
    void goiKhongCoTra404ThieuQuyenTra403() throws Exception {
        String admin = admin();
        String member = member("ha").bearer();
        List<MockHttpServletRequestBuilder> missing = List.of(
                put("/api/admin/packages/999999999"), patch("/api/admin/packages/999999999/status"));
        for (MockHttpServletRequestBuilder request : missing) {
            send(request, admin, form("status", "HIDDEN")).andExpect(status().isNotFound());
        }
        for (String bearer : List.of(member, "")) {
            for (MockHttpServletRequestBuilder request : List.of(
                    get("/api/admin/packages"), post("/api/admin/packages"),
                    put("/api/admin/packages/1"), patch("/api/admin/packages/1/status"))) {
                mockMvc.perform(bearer.isEmpty() ? request : request.header("Authorization", bearer))
                        .andExpect(bearer.isEmpty() ? status().isUnauthorized() : status().isForbidden());
            }
        }
    }

    private void hide(long packageId) {
        jdbc.update("UPDATE membership_package SET status = 'HIDDEN' WHERE id = ?", packageId);
    }

    private ResultActions setStatus(String admin, long packageId, String status) throws Exception {
        return send(patch("/api/admin/packages/{id}/status", packageId), admin, Map.of("status", status));
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String bearer, Map<String, ?> body)
            throws Exception {
        return mockMvc.perform(request.header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(body)));
    }

    /** Biểu mẫu hợp lệ, thay các ô được chỉ ra. */
    private static Map<String, Object> form(Object... changes) {
        Map<String, Object> form = new HashMap<>(Map.of(
                "name", PACKAGE_NAME, "description", "Mô tả", "durationDays", 30,
                "price", 500_000, "ptSessionCount", 8, "maxFreezeDays", 7));
        for (int i = 0; i < changes.length; i += 2) {
            form.put((String) changes[i], changes[i + 1]);
        }
        return form;
    }
}
