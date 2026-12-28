package com.gym.identity.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.config.EndpointPermission;
import com.gym.config.SecretToken;
import com.gym.identity.CurrentUser;
import com.gym.identity.KioskPrincipal;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Phân quyền theo vai trò và theo khóa Kiosk, trên controller mẫu với các quyền thật trong CSDL. */
@Import({EndpointAuthorizationTests.SampleController.class, EndpointAuthorizationTests.SampleKioskController.class})
class EndpointAuthorizationTests extends AuthApiTests {

    private static final String KIOSK_KEY = "khoa-kiosk-de-thu";

    @ParameterizedTest(name = "{0} gọi {1}: {2}")
    @CsvSource({
        "MEMBER, member, 200", "MEMBER, trainer, 403", "MEMBER, admin, 403", "MEMBER, chung, 200",
        "TRAINER, member, 403", "TRAINER, trainer, 200", "TRAINER, admin, 403", "TRAINER, chung, 200",
        "ADMIN, member, 403", "ADMIN, trainer, 403", "ADMIN, admin, 200", "ADMIN, chung, 200",
        "MEMBER, dang-nhap, 200", "TRAINER, dang-nhap, 200", "ADMIN, dang-nhap, 200",
        "MEMBER, cong-khai, 200",
        "MEMBER, cong-thanh-toan, 200",
        "ADMIN, quen-khai-bao, 403", "ADMIN, kiosk-dat-nham-cho, 403",
        "ADMIN, cong-viet-hoa, 403", "ADMIN, cong-them-duoi, 403"
    })
    void tungVaiTro(String role, String endpoint, int expected) throws Exception {
        accounts.create(role, "vai-tro@gym.test");

        ResultActions result = mockMvc.perform(get("/api/mau/" + endpoint)
                .header("Authorization", accounts.bearer(mockMvc, "vai-tro@gym.test")));

        if (expected == 403) {
            expectProblem(result, 403, "FORBIDDEN");
        } else {
            result.andExpect(status().isOk());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"member", "trainer", "admin", "dang-nhap", "quen-khai-bao",
        "cong-viet-hoa", "cong-them-duoi"})
    void chuaDangNhapTra401(String endpoint) throws Exception {
        expectProblem(mockMvc.perform(get("/api/mau/" + endpoint)), 401, "UNAUTHENTICATED");
        expectProblem(mockMvc.perform(get("/api/mau/" + endpoint).header("Authorization", "Bearer hong")),
                401, "UNAUTHENTICATED");
    }

    @Test
    void endpointCongKhaiKhongCanDangNhap() throws Exception {
        mockMvc.perform(get("/api/mau/cong-khai")).andExpect(status().isOk());
        mockMvc.perform(get("/api/mau/cong-khai").header("Authorization", "Bearer hong")).andExpect(status().isOk());
    }

    /** Cổng thanh toán không có tài khoản, controller tự kiểm chữ ký. */
    @Test
    void endpointCuaCongThanhToanKhongCanDangNhap() throws Exception {
        mockMvc.perform(get("/api/mau/cong-thanh-toan")).andExpect(status().isOk());
        mockMvc.perform(get("/api/mau/cong-thanh-toan").header("Authorization", "Bearer hong"))
                .andExpect(status().isOk());
    }

    /** Người không có quyền không biết được dữ liệu gửi lên đúng hay sai. */
    @Test
    void kiemTraQuyenTruocKhiDocNoiDung() throws Exception {
        accounts.create("MEMBER", "vai-tro@gym.test");
        MockHttpServletRequestBuilder broken =
                post("/api/mau/admin").contentType(MediaType.APPLICATION_JSON).content("{hong");

        expectProblem(mockMvc.perform(broken), 401, "UNAUTHENTICATED");
        expectProblem(mockMvc.perform(broken.header("Authorization", accounts.bearer(mockMvc, "vai-tro@gym.test"))),
                403, "FORBIDDEN");
    }

    @Test
    void loiPhanQuyenTrongControllerKhongThanh500() throws Exception {
        expectProblem(mockMvc.perform(get("/api/mau/tu-choi-ben-trong")), 403, "FORBIDDEN");
    }

    @Test
    void duongDanKhongCoHoacSaiPhuongThucVanTra404() throws Exception {
        expectProblem(mockMvc.perform(get("/api/mau/khong-co")), 404, "NOT_FOUND");
        expectProblem(mockMvc.perform(get("/api/kiosk/khong-co")), 404, "NOT_FOUND");
        expectProblem(mockMvc.perform(post("/api/mau/member")), 404, "NOT_FOUND");
    }

    @Test
    void controllerNhanDungNguoiDangNhap() throws Exception {
        long id = accounts.create("TRAINER", "vai-tro@gym.test");

        mockMvc.perform(get("/api/mau/dang-nhap")
                        .header("Authorization", accounts.bearer(mockMvc, "vai-tro@gym.test")))
                .andExpect(content().string(Long.toString(id)));
    }

    // ------------------------------------------------------------ Kiosk

    @Test
    void khoaKioskDungThiVaoDuocApiKiosk() throws Exception {
        long id = createKiosk(true);

        mockMvc.perform(get("/api/kiosk/mau").header("X-Kiosk-Key", KIOSK_KEY))
                .andExpect(status().isOk())
                .andExpect(content().string(Long.toString(id)));
    }

    @Test
    void khoaKioskThieuSaiHoacDaTatTra401() throws Exception {
        createKiosk(false);

        expectProblem(mockMvc.perform(get("/api/kiosk/mau")), 401, "KIOSK_KEY_INVALID");
        expectProblem(mockMvc.perform(get("/api/kiosk/mau").header("X-Kiosk-Key", "")), 401, "KIOSK_KEY_INVALID");
        expectProblem(mockMvc.perform(get("/api/kiosk/mau").header("X-Kiosk-Key", "sai")), 401, "KIOSK_KEY_INVALID");
        expectProblem(mockMvc.perform(get("/api/kiosk/mau").header("X-Kiosk-Key", KIOSK_KEY)),
                401, "KIOSK_KEY_INVALID");
    }

    @Test
    void khoaKioskKhongMoDuocApiKhac() throws Exception {
        createKiosk(true);

        for (String endpoint : new String[] {"member", "trainer", "admin", "dang-nhap", "kiosk-dat-nham-cho"}) {
            expectProblem(mockMvc.perform(get("/api/mau/" + endpoint).header("X-Kiosk-Key", KIOSK_KEY)),
                    401, "UNAUTHENTICATED");
        }
        expectProblem(mockMvc.perform(get("/api/kiosk/can-dang-nhap").header("X-Kiosk-Key", KIOSK_KEY)),
                403, "FORBIDDEN");
    }

    @Test
    void phienAdminKhongVaoDuocApiKiosk() throws Exception {
        accounts.create("ADMIN", "vai-tro@gym.test");

        expectProblem(mockMvc.perform(get("/api/kiosk/mau")
                .header("Authorization", accounts.bearer(mockMvc, "vai-tro@gym.test"))), 401, "KIOSK_KEY_INVALID");
    }

    @AfterEach
    void deleteKiosk() {
        jdbc.update("DELETE FROM kiosk_device WHERE api_key_hash = ?", SecretToken.hash(KIOSK_KEY));
    }

    private long createKiosk(boolean active) {
        return jdbc.queryForObject(
                "INSERT INTO kiosk_device(name, api_key_hash, is_active) VALUES ('Quầy', ?, ?) RETURNING id",
                Long.class, SecretToken.hash(KIOSK_KEY), active);
    }

    @RestController
    @RequestMapping("/api/mau")
    static class SampleController {

        @GetMapping("/member")
        @EndpointPermission("plan:write:own")
        void member() {
        }

        @GetMapping("/trainer")
        @EndpointPermission("plan:approve:assigned")
        void trainer() {
        }

        @GetMapping("/admin")
        @EndpointPermission("member:manage")
        void admin() {
        }

        @PostMapping("/admin")
        @EndpointPermission("member:manage")
        void adminWrite(@RequestBody Map<String, String> body) {
        }

        @GetMapping("/chung")
        @EndpointPermission("exercise:read")
        void shared() {
        }

        @GetMapping("/dang-nhap")
        @EndpointPermission(EndpointPermission.AUTH)
        long authenticated(@AuthenticationPrincipal CurrentUser user) {
            return user.userId();
        }

        @GetMapping("/cong-khai")
        @EndpointPermission(EndpointPermission.PUBLIC)
        void open() {
        }

        @GetMapping("/cong-thanh-toan")
        @EndpointPermission(EndpointPermission.GATEWAY)
        void gateway() {
        }

        @GetMapping("/cong-viet-hoa")
        @EndpointPermission("Gateway")
        void misspelledGateway() {
        }

        @GetMapping("/cong-them-duoi")
        @EndpointPermission("gateway:x")
        void suffixedGateway() {
        }

        @GetMapping("/tu-choi-ben-trong")
        @EndpointPermission(EndpointPermission.PUBLIC)
        void deniedInside() {
            throw new AccessDeniedException("không được");
        }

        @GetMapping("/quen-khai-bao")
        void forgotten() {
        }

        @GetMapping("/kiosk-dat-nham-cho")
        @EndpointPermission("kiosk:checkin")
        void misplacedKiosk() {
        }
    }

    @RestController
    @RequestMapping("/api/kiosk")
    static class SampleKioskController {

        @GetMapping("/mau")
        @EndpointPermission("kiosk:checkin")
        long kiosk(@AuthenticationPrincipal KioskPrincipal kiosk) {
            return kiosk.deviceId();
        }

        @GetMapping("/can-dang-nhap")
        @EndpointPermission(EndpointPermission.AUTH)
        void authenticated() {
        }
    }
}
