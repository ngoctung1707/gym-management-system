package com.gym.profile.infrastructure;

import com.gym.profile.domain.FaceTemplate;
import com.gym.profile.domain.FaceTemplates;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.StringJoiner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Dùng JDBC thay cho entity: Hibernate cần thêm thư viện mới đọc được kiểu {@code vector}. */
@Repository
class JdbcFaceTemplates implements FaceTemplates {

    /** Số bất kỳ, chỉ cần không trùng khóa khác của hệ thống. */
    private static final long ENROLLMENT_LOCK = 7_105_001L;

    private final JdbcClient jdbc;

    JdbcFaceTemplates(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Match> nearest(FaceTemplate face) {
        return nearest(face, null);
    }

    @Override
    public Optional<Match> nearestExcept(long memberId, FaceTemplate face) {
        return nearest(face, memberId);
    }

    private Optional<Match> nearest(FaceTemplate face, Long excludedMemberId) {
        return jdbc.sql("""
                        SELECT member_id, 1 - (embedding <=> :vector::vector) AS similarity
                        FROM face_data
                        WHERE model_name = :model AND (:excluded::bigint IS NULL OR member_id <> :excluded::bigint)
                        ORDER BY embedding <=> :vector::vector, member_id
                        LIMIT 1""")
                .param("vector", text(face.vector()))
                .param("model", face.modelName())
                .param("excluded", excludedMemberId, Types.BIGINT)
                .query((row, i) -> new Match(row.getLong("member_id"), row.getDouble("similarity")))
                .optional();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockEnrollments() {
        jdbc.sql("SELECT pg_advisory_xact_lock(:key)").param("key", ENROLLMENT_LOCK).query((row, i) -> true).single();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void replace(long memberId, List<FaceTemplate> faces, Instant now) {
        jdbc.sql("DELETE FROM face_data WHERE member_id = :memberId").param("memberId", memberId).update();
        int sampleNo = 1;
        for (FaceTemplate face : faces) {
            jdbc.sql("""
                            INSERT INTO face_data(member_id, sample_no, embedding, model_name, quality_score, created_at)
                            VALUES (:memberId, :sampleNo, :vector::vector, :model, :quality, :now)""")
                    .param("memberId", memberId)
                    .param("sampleNo", sampleNo++)
                    .param("vector", text(face.vector()))
                    .param("model", face.modelName())
                    .param("quality", face.quality(), Types.REAL)
                    .param("now", Timestamp.from(now))
                    .update();
        }
    }

    @Override
    public Stored storedOf(long memberId) {
        return jdbc.sql("SELECT count(*) AS samples, max(created_at) AS enrolled_at FROM face_data WHERE member_id = :id")
                .param("id", memberId)
                .query((row, i) -> {
                    Timestamp enrolledAt = row.getTimestamp("enrolled_at");
                    return new Stored(row.getInt("samples"), enrolledAt == null ? null : enrolledAt.toInstant());
                })
                .single();
    }

    private static String text(float[] vector) {
        StringJoiner text = new StringJoiner(",", "[", "]");
        for (float value : vector) {
            text.add(Float.toString(value));
        }
        return text.toString();
    }
}
