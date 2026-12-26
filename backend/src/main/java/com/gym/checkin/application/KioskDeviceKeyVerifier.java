package com.gym.checkin.application;

import com.gym.checkin.domain.KioskDeviceRepository;
import com.gym.config.SecretToken;
import com.gym.identity.KioskKeyVerifier;
import com.gym.identity.KioskPrincipal;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
class KioskDeviceKeyVerifier implements KioskKeyVerifier {

    private final KioskDeviceRepository devices;

    KioskDeviceKeyVerifier(KioskDeviceRepository devices) {
        this.devices = devices;
    }

    @Override
    public Optional<KioskPrincipal> verify(String apiKey) {
        return devices.findByApiKeyHashAndActiveTrue(SecretToken.hash(apiKey))
                .map(device -> new KioskPrincipal(device.id()));
    }
}
