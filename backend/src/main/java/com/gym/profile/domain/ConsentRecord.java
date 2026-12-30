package com.gym.profile.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;

/** Một lần đồng ý. Rút lại thì đóng bản ghi chứ không xóa, để còn biết đã từng đồng ý câu nào, lúc nào. */
@Entity
public class ConsentRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long memberId;

    @Enumerated(EnumType.STRING)
    private ConsentType type;

    @Enumerated(EnumType.STRING)
    private ConsentGrantor grantedBy;

    /** Phiên bản của câu đã hiện cho người đồng ý. */
    private String docVersion;

    private Instant grantedAt;
    private Instant revokedAt;

    protected ConsentRecord() {
    }

    public ConsentRecord(Long memberId, ConsentType type, ConsentGrantor grantedBy, String docVersion, Instant now) {
        this.memberId = memberId;
        this.type = type;
        this.grantedBy = grantedBy;
        this.docVersion = docVersion;
        this.grantedAt = now;
    }

    /** Đã rút thì giữ nguyên lúc rút đầu tiên. */
    public void revoke(Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
        }
    }
}
