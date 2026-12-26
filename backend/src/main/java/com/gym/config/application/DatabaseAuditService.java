package com.gym.config.application;

import com.gym.config.AuditService;
import com.gym.config.domain.AuditLog;
import com.gym.config.domain.AuditLogRepository;
import java.time.Clock;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class DatabaseAuditService implements AuditService {

    private final Clock clock;
    private final AuditLogRepository logs;

    DatabaseAuditService(Clock clock, AuditLogRepository logs) {
        this.clock = clock;
        this.logs = logs;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Long actorId, String action, String targetType, Long targetId, Map<String, Object> detail) {
        logs.save(new AuditLog(actorId, action, targetType, targetId, detail, clock.instant()));
    }
}
