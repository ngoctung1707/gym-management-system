package com.gym.checkin.infrastructure;

import com.gym.checkin.CheckInMethod;
import com.gym.checkin.RejectionReason;
import com.gym.checkin.domain.CheckInLog;
import com.gym.checkin.domain.CheckInResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcCheckInLog implements CheckInLog {

    private static final String ENTRIES = """
            FROM (
              SELECT 'ACCEPTED' AS result, id, checked_in_at AS occurred_at, method, member_id,
                     NULL AS reason_code, reason AS note, kiosk_device_id
              FROM check_in WHERE checked_in_at >= :from AND checked_in_at < :to
              UNION ALL
              SELECT 'REJECTED', id, occurred_at, method, member_id, reason_code, NULL, kiosk_device_id
              FROM check_in_rejection WHERE occurred_at >= :from AND occurred_at < :to) entry
            """;
    private static final String FILTER = " WHERE :result::text IS NULL OR entry.result = :result::text ";

    private final JdbcClient jdbc;

    JdbcCheckInLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Entry> find(Period period, CheckInResult result, int limit, long offset) {
        return query("SELECT entry.*, d.name AS kiosk_name " + ENTRIES
                + " LEFT JOIN kiosk_device d ON d.id = entry.kiosk_device_id " + FILTER
                + " ORDER BY entry.occurred_at DESC, entry.result, entry.id DESC LIMIT :limit OFFSET :offset",
                period, result)
                .param("limit", limit)
                .param("offset", offset)
                .query((row, i) -> entry(row))
                .list();
    }

    @Override
    public long count(Period period, CheckInResult result) {
        return query("SELECT count(*) " + ENTRIES + FILTER, period, result).query(Long.class).single();
    }

    private JdbcClient.StatementSpec query(String sql, Period period, CheckInResult result) {
        return jdbc.sql(sql)
                .param("from", Timestamp.from(period.from()))
                .param("to", Timestamp.from(period.to()))
                .param("result", result == null ? null : result.name(), Types.VARCHAR);
    }

    private static Entry entry(ResultSet row) throws SQLException {
        String reason = row.getString("reason_code");
        return new Entry(
                row.getTimestamp("occurred_at").toInstant(),
                CheckInMethod.valueOf(row.getString("method")),
                row.getObject("member_id", Long.class),
                reason == null ? null : RejectionReason.valueOf(reason),
                row.getString("note"),
                row.getString("kiosk_name"));
    }
}
