package com.gym.report.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.membership.MembershipTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.ResultActions;

/** {@code listMembers}. */
class MemberDirectoryTests extends MembershipTestSupport {

    private String admin;
    private long packageId;

    @BeforeEach
    void prepare() throws Exception {
        admin = admin();
        packageId = packageOf(30, 1_500_000, 0);
    }

    /** Tài khoản được dọn theo tên. */
    @AfterEach
    void restoreNames() {
        jdbc.update("UPDATE app_user SET full_name = ? WHERE email LIKE '%@gym.test'", TestAccounts.FULL_NAME);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "vu thu ha", "Vũ Thu Hà", " THU ", "0912 345 678", "0912.345.678", "345678", "hv-ha", "đang thi", "Dang"
    })
    void timTheoTenKhongDauMaVaSoDienThoai(String text) throws Exception {
        named(member("ha"), "Vũ Thu Hà", "HV-HA", "0912345678");
        named(member("minh"), "Đặng Thị Minh", "HV-MINH", "0987000111");

        assertThat(codes("q", text)).containsExactly(text.matches("(?i)[dđ]ang.*") ? "HV-MINH" : "HV-HA");
    }

    /** Dấu tách rời chữ, và ký tự có nghĩa riêng trong LIKE. */
    @Test
    void chuCoDauTachRoiVaKyTuDacBiet() throws Exception {
        named(member("ha"), "Vũ Thu Hà", "HV-HA", "0912345678");

        assertThat(codes("q", "Vu\u0303 Thu Ha\u0300")).containsExactly("HV-HA");
        assertThat(codes("q", "%")).isEmpty();
        assertThat(codes("q", "_")).isEmpty();
        assertThat(codes("q", "-")).as("không phải số điện thoại rỗng").containsExactly("HV-HA");
        assertThat(codes("q", "...")).isEmpty();
        assertThat(codes("q", "  ")).hasSize(1);
    }

    @Test
    void traDuThongTinGoiDangDung() throws Exception {
        Person ha = member("ha");
        named(ha, "Vũ Thu Hà", "HV-HA", "0912345678");
        membership(ha, packageId, "EXPIRED", TODAY.minusDays(60), TODAY.minusDays(31));
        membership(ha, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(9));
        membership(ha, packageId, "UPCOMING", TODAY.plusDays(10), TODAY.plusDays(39));

        search("q", "HV-HA")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].member.memberId").value(ha.memberId()))
                .andExpect(jsonPath("$.items[0].member.fullName").value("Vũ Thu Hà"))
                .andExpect(jsonPath("$.items[0].member.phone").value("0912345678"))
                .andExpect(jsonPath("$.items[0].userStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.items[0].membershipStatus").value("ACTIVE"))
                .andExpect(jsonPath("$.items[0].packageName").value(PACKAGE_NAME))
                .andExpect(jsonPath("$.items[0].membershipEndDate").value("2030-03-13"))
                .andExpect(jsonPath("$.items[0].lastCheckInDate").value(nullValue()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalItems").value(1));
    }

    /** Trạng thái theo ngày hôm nay, không đợi tác vụ 00:05. */
    @Test
    void trangThaiDungKhiTacVuChuaChay() throws Exception {
        Person ha = member("ha");
        named(ha, "Hà", "HV-HA", null);
        membership(ha, packageId, "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1));
        assertThat(codes("membershipStatus", "EXPIRED")).containsExactly("HV-HA");
        assertThat(codes("membershipStatus", "ACTIVE")).isEmpty();

        membership(ha, packageId, "UPCOMING", TODAY, TODAY.plusDays(29));
        assertThat(codes("membershipStatus", "ACTIVE")).containsExactly("HV-HA");
    }

    @Test
    void locGoiSapHetHan() throws Exception {
        for (int days : List.of(0, 7, 8)) {
            Person person = member("con" + days);
            named(person, "Còn " + days, "HV-" + days, null);
            membership(person, packageId, "ACTIVE", TODAY.minusDays(20), TODAY.plusDays(days));
        }
        named(member("chua"), "Chưa mua", "HV-CHUA", null);

        assertThat(codes("expiringInDays", "7")).containsExactly("HV-0", "HV-7");
        assertThat(codes("expiringInDays", "0")).containsExactly("HV-0");
        assertThat(codes("q", "HV-")).containsExactly("HV-CHUA", "HV-0", "HV-7", "HV-8");
    }

    /** Chỉ tính phân công còn hiệu lực hôm nay. */
    @Test
    void locTheoHuanLuyenVienDangPhuTrach() throws Exception {
        long minh = trainer("minh", 20);
        long lan = trainer("lan", 20);
        Person ha = member("ha");
        named(ha, "Hà", "HV-HA", null);
        assignment(ha, minh, membership(ha, packageId, "ACTIVE", TODAY, TODAY.plusDays(29)));
        Person old = member("cu");
        named(old, "Cũ", "HV-CU", null);
        assignment(old, minh, membership(old, packageId, "ACTIVE", TODAY.minusDays(30), TODAY.minusDays(1)));

        search("trainerId", Long.toString(minh))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].member.memberCode").value("HV-HA"))
                .andExpect(jsonPath("$.items[0].trainerId").value(minh))
                .andExpect(jsonPath("$.items[0].trainerName").value("minh"));
        assertThat(codes("trainerId", Long.toString(lan))).isEmpty();
        search("q", "HV-CU").andExpect(jsonPath("$.items[0].trainerId").value(nullValue()));
    }

    @Test
    void phanTrang() throws Exception {
        for (String name : List.of("c", "a", "b")) {
            named(member(name), "Hội viên " + name, "HV-" + name, null);
        }

        assertThat(codes("size", "2")).containsExactly("HV-a", "HV-b");
        search("size", "2", "page", "1")
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalItems").value(3));
        assertThat(codes("page", "9")).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"size, 0", "size, 101", "page, -1", "membershipStatus, LA", "expiringInDays, -1"})
    void thamSoSaiBiTuChoi(String name, String value) throws Exception {
        search(name, value).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void thieuQuyenHoacChuaDangNhapThiBiChan() throws Exception {
        mockMvc.perform(get("/api/admin/members")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/members").header("Authorization", member("ha").bearer()))
                .andExpect(status().isForbidden());
    }

    private void named(Person person, String fullName, String code, String phone) {
        jdbc.update("UPDATE member SET member_code = ? WHERE id = ?", code, person.memberId());
        jdbc.update("UPDATE app_user SET full_name = ?, phone = ? WHERE id = ?", fullName, phone, person.userId());
    }

    private List<String> codes(String... params) throws Exception {
        return JsonPath.read(search(params).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(),
                "$.items[*].member.memberCode");
    }

    private ResultActions search(String... params) throws Exception {
        var request = get("/api/admin/members").header("Authorization", admin);
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i], params[i + 1]);
        }
        return mockMvc.perform(request);
    }
}
