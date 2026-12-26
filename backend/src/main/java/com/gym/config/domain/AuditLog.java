package com.gym.config.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Chỉ ghi thêm, không sửa. */
@Entity
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long actorId;
    private String action;
    private String targetType;
    private Long targetId;

    @JdbcTypeCode(SqlTypes.JSON)
    private Map<String, Object> detail;

    private Instant createdAt;

    protected AuditLog() {
    }

    public AuditLog(
            Long actorId,
            String action,
            String targetType,
            Long targetId,
            Map<String, Object> detail,
            Instant createdAt) {
        this.actorId = actorId;
        this.action = action;
        this.targetType = targetType;
        this.targetId = targetId;
        this.detail = detail;
        this.createdAt = createdAt;
    }
}
