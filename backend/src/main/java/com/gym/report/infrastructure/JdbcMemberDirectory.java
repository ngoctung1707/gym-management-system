package com.gym.report.infrastructure;

import com.gym.membership.MembershipStatus;
import com.gym.report.domain.MemberDirectory;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcMemberDirectory implements MemberDirectory {

    private static final String FILTERED = """
            FROM (
              SELECT m.id, m.member_code, u.full_name, u.phone, u.status AS user_status,
                     shown.status AS membership_status, shown.package_name, shown.end_date,
                     t.id AS trainer_id, tu.full_name AS trainer_name
              FROM member m
              JOIN app_user u ON u.id = m.user_id
              LEFT JOIN trainer_assignment a
                     ON a.member_id = m.id AND a.status = 'ACTIVE' AND a.end_date >= :today
              LEFT JOIN trainer t ON t.id = a.trainer_id
              LEFT JOIN app_user tu ON tu.id = t.user_id
              LEFT JOIN LATERAL (
                SELECT dated.* FROM (
                  SELECT s.id, s.end_date, p.name AS package_name,
                         CASE WHEN s.status IN ('ACTIVE', 'UPCOMING') AND s.end_date < :today THEN 'EXPIRED'
                              WHEN s.status = 'UPCOMING' AND s.start_date <= :today THEN 'ACTIVE'
                              ELSE s.status END AS status
                  FROM membership s
                  JOIN membership_package p ON p.id = s.package_id
                  WHERE s.member_id = m.id) dated
                ORDER BY array_position(
                           ARRAY['ACTIVE', 'PAUSED', 'UPCOMING', 'PENDING_PAYMENT', 'EXPIRED', 'CANCELLED'],
                           dated.status::text),
                         dated.end_date DESC, dated.id DESC
                LIMIT 1) shown ON true) found
            WHERE (:text::text IS NULL
                   OR strpos(unaccent(lower(full_name)), unaccent(lower(:text::text))) > 0
                   OR strpos(lower(member_code), lower(:text::text)) > 0
                   OR strpos(phone, nullif(regexp_replace(:text::text, '[ .-]', '', 'g'), '')) > 0)
              AND (:membershipStatus::text IS NULL OR membership_status = :membershipStatus::text)
              AND (:endingBy::date IS NULL
                   OR (membership_status = 'ACTIVE' AND end_date BETWEEN :today AND :endingBy::date))
              AND (:trainerId::bigint IS NULL OR trainer_id = :trainerId::bigint)
            """;

    private final JdbcClient jdbc;

    JdbcMemberDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Entry> find(Filter filter, int limit, long offset) {
        return query("""
                SELECT found.*, (SELECT max(c.business_date) FROM check_in c WHERE c.member_id = found.id) AS last_check_in
                """ + FILTERED + "ORDER BY unaccent(lower(full_name)), id LIMIT :limit OFFSET :offset", filter)
                .param("limit", limit)
                .param("offset", offset)
                .query((row, i) -> entry(row))
                .list();
    }

    @Override
    public long count(Filter filter) {
        return query("SELECT count(*) " + FILTERED, filter).query(Long.class).single();
    }

    private JdbcClient.StatementSpec query(String sql, Filter filter) {
        MembershipStatus status = filter.membershipStatus();
        return jdbc.sql(sql)
                .param("today", filter.today())
                .param("text", filter.text(), Types.VARCHAR)
                .param("membershipStatus", status == null ? null : status.name(), Types.VARCHAR)
                .param("endingBy", filter.endingBy(), Types.DATE)
                .param("trainerId", filter.trainerId(), Types.BIGINT);
    }

    private static Entry entry(ResultSet row) throws SQLException {
        String status = row.getString("membership_status");
        return new Entry(
                row.getLong("id"),
                row.getString("member_code"),
                row.getString("full_name"),
                row.getString("phone"),
                row.getString("user_status"),
                status == null ? null : MembershipStatus.valueOf(status),
                row.getString("package_name"),
                row.getObject("end_date", LocalDate.class),
                row.getObject("last_check_in", LocalDate.class),
                row.getObject("trainer_id", Long.class),
                row.getString("trainer_name"));
    }
}
