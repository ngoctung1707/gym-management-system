package com.gym.checkin.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts;
import com.gym.checkin.FaceTestSupport;
import com.gym.config.SecretToken;
import com.jayway.jsonpath.JsonPath;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Thiết bị Kiosk (UC-CHK-01). */
@ExtendWith(OutputCaptureExtension.class)
class KioskDeviceTests extends FaceTestSupport {

    @Test
    void khoaChiTraMotLan(CapturedOutput output) throws Exception {
        String admin = admin();
        ResultActions created = create(admin, " Quầy A ").andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Quầy A"))
                .andExpect(jsonPath("$.length()").value(3));
        String key = JsonPath.read(created.andReturn().getResponse().getContentAsString(), "$.apiKey");

        useKey(key).andExpect(status().isOk());

        String list = list(admin).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(idOf(created)))
                .andExpect(jsonPath("$[0].name").value("Quầy A"))
                .andExpect(jsonPath("$[0].isActive").value(true))
                .andExpect(jsonPath("$[0].lastSeenAt").value("2030-03-04T02:00:00Z"))
                .andReturn().getResponse().getContentAsString();
        String stored = jdbc.queryForObject("SELECT api_key_hash FROM kiosk_device", String.class);
        String audit = jdbc.queryForObject(
                "SELECT string_agg(detail::text, '') FROM audit_log WHERE action = 'KIOSK_DEVICE_CREATED'", String.class);
        assertThat(stored).isEqualTo(SecretToken.hash(key));
        assertThat(list + audit + output).doesNotContain(key).doesNotContain(stored);
        assertThat(audit).contains("Quầy A");
    }

    @Test
    void voHieuHoaRoiBatLai() throws Exception {
        String admin = admin();
        long id = kiosk();
        useKey(KIOSK_KEY).andExpect(status().isOk());

        update(admin, id, "{\"isActive\": false}").andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false))
                .andExpect(jsonPath("$.name").value(KIOSK_NAME));
        useKey(KIOSK_KEY).andExpect(status().is(401)).andExpect(jsonPath("$.code").value("KIOSK_KEY_INVALID"));

        update(admin, id, "{\"isActive\": true, \"name\": \"Cửa sau\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.name").value("Cửa sau"))
                .andExpect(jsonPath("$.lastSeenAt").value("2030-03-04T02:00:00Z"));
        useKey(KIOSK_KEY).andExpect(status().isOk());
        assertThat(jdbc.queryForObject(
                "SELECT count(*) FROM audit_log WHERE action = 'KIOSK_DEVICE_UPDATED'", Integer.class)).isEqualTo(2);
    }

    @Test
    void khoaSaiHoacThieu() throws Exception {
        kiosk();
        useKey("sai").andExpect(status().is(401)).andExpect(jsonPath("$.code").value("KIOSK_KEY_INVALID"));
        mockMvc.perform(get("/api/kiosk/status")).andExpect(status().is(401));
    }

    /** Không ghi CSDL ở mỗi yêu cầu; giờ giả lập lùi lại thì vẫn phải ghi mới. */
    @Test
    void lanCuoiHoatDongGhiThua() throws Exception {
        kiosk();
        useKey(KIOSK_KEY);
        clock.set(TODAY + "T09:00:59");
        useKey(KIOSK_KEY);
        assertThat(lastSeen()).isEqualTo("09:00:00");
        clock.set(TODAY + "T09:01:00");
        useKey(KIOSK_KEY);
        assertThat(lastSeen()).isEqualTo("09:01:00");
        clock.set(TODAY + "T07:00:00");
        useKey(KIOSK_KEY);
        assertThat(lastSeen()).isEqualTo("07:00:00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "a\\u0007b",
        "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa"})
    void tenKhongHopLe(String name) throws Exception {
        String admin = admin();
        long id = kiosk();
        String body = "{\"name\": \"" + name + "\"}";

        mockMvc.perform(post("/api/admin/kiosk-devices").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(400)).andExpect(jsonPath("$.fieldErrors[0].field").value("name"));
        update(admin, id, body).andExpect(status().is(400));
    }

    @Test
    void khongCoThietBiHoacKhongCoQuyen() throws Exception {
        String admin = admin();
        update(admin, 999_999, "{\"isActive\": false}").andExpect(status().is(404));
        String member = member("an").bearer();
        long id = kiosk();
        list(member).andExpect(status().is(403));
        create(member, "X").andExpect(status().is(403));
        update(member, id, "{\"isActive\": false}").andExpect(status().is(403));
        // Khóa Kiosk không mở được phần của Admin.
        mockMvc.perform(get("/api/admin/kiosk-devices").header("X-Kiosk-Key", KIOSK_KEY)).andExpect(status().is(401));
    }

    private String lastSeen() {
        return jdbc.queryForObject("""
                SELECT to_char(last_seen_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'HH24:MI:SS') FROM kiosk_device""",
                String.class);
    }

    private ResultActions useKey(String key) throws Exception {
        return mockMvc.perform(get("/api/kiosk/status").header("X-Kiosk-Key", key));
    }

    private ResultActions list(String bearer) throws Exception {
        return mockMvc.perform(get("/api/admin/kiosk-devices").header("Authorization", bearer));
    }

    private ResultActions create(String bearer, String name) throws Exception {
        return mockMvc.perform(post("/api/admin/kiosk-devices").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(Map.of("name", name))));
    }

    private ResultActions update(String bearer, long id, String body) throws Exception {
        return mockMvc.perform(patch("/api/admin/kiosk-devices/{id}", id).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
