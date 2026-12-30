package com.gym.checkin.application;

import com.gym.checkin.domain.KioskDevice;
import com.gym.checkin.domain.KioskDeviceRepository;
import com.gym.config.SecretToken;
import com.gym.identity.KioskKeyVerifier;
import com.gym.identity.KioskPrincipal;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
class KioskDeviceKeyVerifier implements KioskKeyVerifier {

    private final KioskDeviceRepository devices;
    private final Clock clock;

    KioskDeviceKeyVerifier(KioskDeviceRepository devices, Clock clock) {
        this.devices = devices;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Optional<KioskPrincipal> verify(String apiKey) {
        Optional<KioskDevice> device = devices.findByApiKeyHashAndActiveTrue(SecretToken.hash(apiKey));
        Instant now = clock.instant();
        device.filter(found -> found.needsSeenUpdate(now)).ifPresent(found -> devices.markSeen(found.id(), now));
        return device.map(found -> new KioskPrincipal(found.id()));
    }
}
