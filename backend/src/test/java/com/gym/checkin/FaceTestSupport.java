package com.gym.checkin;

import static com.gym.profile.FakeFaceService.face;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.config.SecretToken;
import com.gym.membership.MembershipTestSupport;
import com.gym.profile.FakeFaceService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

/** Phần chung của kiểm thử khuôn mặt và check-in, chạy với {@link FakeFaceService}. */
public abstract class FaceTestSupport extends MembershipTestSupport {

    protected static final String KIOSK_KEY = "khoa-kiosk-thu";
    protected static final String KIOSK_NAME = "Quầy chính";

    protected final FakeFaceService faceService = FakeFaceService.get();

    @DynamicPropertySource
    static void useFakeFaceService(DynamicPropertyRegistry properties) {
        properties.add("gym.face-service.url", () -> FakeFaceService.get().url());
    }

    @BeforeEach
    void resetFaceService() {
        faceService.reset();
    }

    @AfterEach
    void deleteFacesAndCheckIns() {
        jdbc.update("DELETE FROM check_in");
        jdbc.update("DELETE FROM check_in_rejection");
        jdbc.update("DELETE FROM kiosk_device");
        jdbc.update("DELETE FROM face_data");
        jdbc.update("DELETE FROM consent_record");
        jdbc.update("UPDATE system_setting SET value = '120' WHERE key = 'checkin.dedup_minutes'");
    }

    protected long kiosk() {
        return jdbc.queryForObject("INSERT INTO kiosk_device(name, api_key_hash) VALUES (?, ?) RETURNING id",
                Long.class, KIOSK_NAME, SecretToken.hash(KIOSK_KEY));
    }

    protected ResultActions scan(byte[] image) throws Exception {
        return mockMvc.perform(multipart("/api/kiosk/check-ins/face")
                .file(new MockMultipartFile("image", "khung.jpg", "image/jpeg", image))
                .header("X-Kiosk-Key", KIOSK_KEY));
    }

    protected ResultActions enroll(Person person, List<byte[]> images, String consentAccepted) throws Exception {
        return enrollAs(person.bearer(), images, consentAccepted);
    }

    protected ResultActions enrollAs(String bearer, List<byte[]> images, String consentAccepted) throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/me/face-data");
        for (byte[] image : images) {
            request.file(new MockMultipartFile("images", "anh.jpg", "image/jpeg", image));
        }
        if (consentAccepted != null) {
            request.param("consentAccepted", consentAccepted);
        }
        return mockMvc.perform(request.header("Authorization", bearer));
    }

    /** Hội viên đã đăng ký khuôn mặt; tên cũng là tên khuôn mặt. */
    protected Person enrolled(String name) throws Exception {
        Person person = member(name);
        enroll(person, List.of(face(name), face(name), face(name)), "true").andExpect(status().isCreated());
        return person;
    }

    /** Gói đang hiệu lực từ hôm qua, còn đúng {@code daysLeft} ngày. */
    protected long activeMembership(Person person, int daysLeft) {
        LocalDate end = TODAY.plusDays(daysLeft);
        return membership(person, packageOf(30, 500_000, 0), "ACTIVE", TODAY.minusDays(1), end);
    }

    protected int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}
