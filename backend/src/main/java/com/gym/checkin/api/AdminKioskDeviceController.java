package com.gym.checkin.api;

import com.gym.checkin.application.KioskDeviceService;
import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/kiosk-devices")
class AdminKioskDeviceController {

    private static final String MANAGE = "kiosk:manage";

    private final KioskDeviceService devices;

    AdminKioskDeviceController(KioskDeviceService devices) {
        this.devices = devices;
    }

    @GetMapping
    @EndpointPermission(MANAGE)
    List<KioskDeviceResponse> listKioskDevices() {
        return devices.list().stream().map(KioskDeviceResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(MANAGE)
    KioskDeviceService.Created createKioskDevice(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody KioskDeviceRequest request) {
        return devices.create(current.userId(), request.name());
    }

    @PatchMapping("/{id}")
    @EndpointPermission(MANAGE)
    KioskDeviceResponse updateKioskDevice(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody KioskDeviceUpdate request) {
        return KioskDeviceResponse.of(devices.update(current.userId(), id, request.name(), request.isActive()));
    }
}
