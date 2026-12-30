package com.gym.checkin.api;

import com.gym.checkin.application.CheckInService;
import com.gym.config.EndpointPermission;
import com.gym.identity.KioskPrincipal;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Thiết bị Kiosk gọi bằng {@code X-Kiosk-Key}, không có người dùng đăng nhập. */
@RestController
@RequestMapping("/api/kiosk")
class KioskController {

    private static final String CHECK_IN = "kiosk:checkin";

    private final CheckInService checkIns;

    KioskController(CheckInService checkIns) {
        this.checkIns = checkIns;
    }

    @GetMapping("/status")
    @EndpointPermission(CHECK_IN)
    KioskStatusResponse getKioskStatus() {
        return KioskStatusResponse.of(checkIns.state());
    }

    @PostMapping(path = "/check-ins/face", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @EndpointPermission(CHECK_IN)
    KioskCheckInResponse checkInByFace(
            @AuthenticationPrincipal KioskPrincipal kiosk, @RequestParam MultipartFile image) throws IOException {
        return KioskCheckInResponse.of(checkIns.checkInByFace(kiosk.deviceId(), image.getBytes()));
    }
}
