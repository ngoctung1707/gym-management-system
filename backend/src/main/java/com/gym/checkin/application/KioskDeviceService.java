package com.gym.checkin.application;

import com.gym.checkin.domain.KioskDevice;
import com.gym.checkin.domain.KioskDeviceRepository;
import com.gym.config.AuditService;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.SecretToken;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Admin quản lý thiết bị Kiosk. */
@Service
public class KioskDeviceService {

    private static final String AUDIT_TARGET = "KioskDevice";

    private final KioskDeviceRepository devices;
    private final AuditService audit;

    KioskDeviceService(KioskDeviceRepository devices, AuditService audit) {
        this.devices = devices;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public List<KioskDeviceView> list() {
        return devices.findAllByOrderById().stream().map(KioskDeviceView::of).toList();
    }

    @Transactional
    public Created create(long adminId, String name) {
        String apiKey = SecretToken.generate();
        KioskDevice device = devices.save(new KioskDevice(name, SecretToken.hash(apiKey)));
        audit.record(adminId, "KIOSK_DEVICE_CREATED", AUDIT_TARGET, device.id(), Map.of("name", name));
        return new Created(device.id(), name, apiKey);
    }

    /** Phần nào {@code null} thì giữ nguyên. */
    @Transactional
    public KioskDeviceView update(long adminId, long id, String name, Boolean active) {
        KioskDevice device = devices.lockById(id).orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (name != null) {
            device.rename(name);
        }
        if (Boolean.TRUE.equals(active)) {
            device.activate();
        } else if (Boolean.FALSE.equals(active)) {
            device.deactivate();
        }
        audit.record(adminId, "KIOSK_DEVICE_UPDATED", AUDIT_TARGET, id,
                Map.of("name", device.name(), "isActive", device.isActive()));
        return KioskDeviceView.of(device);
    }

    /** @param apiKey chỉ có ở đây, không đọc lại được */
    public record Created(long id, String name, String apiKey) {

        @Override
        public String toString() {
            return "Created[id=" + id + "]";
        }
    }
}
