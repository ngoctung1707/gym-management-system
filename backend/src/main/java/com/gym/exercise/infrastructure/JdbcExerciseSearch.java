package com.gym.exercise.infrastructure;

import com.gym.exercise.domain.ExerciseSearch;
import java.sql.Types;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcExerciseSearch implements ExerciseSearch {

    private static final String FILTERED = """
            FROM exercise e
            WHERE (:text::text IS NULL
                   OR strpos(unaccent(lower(e.name)), unaccent(lower(:text::text))) > 0
                   OR strpos(unaccent(lower(e.name_vi)), unaccent(lower(:text::text))) > 0)
              AND (:status::text IS NULL OR e.status = :status::text)
              AND (:createdById::bigint IS NULL OR e.created_by_id = :createdById::bigint)
              AND (:category::text IS NULL OR e.category = :category::text)
              AND (:difficulty::text IS NULL OR e.difficulty = :difficulty::text)
              AND (:primaryMuscle::text IS NULL OR EXISTS (
                     SELECT 1 FROM exercise_muscle_group g JOIN muscle_group m ON m.id = g.muscle_group_id
                     WHERE g.exercise_id = e.id AND g.role = 'PRIMARY' AND m.code = :primaryMuscle::text))
              AND (:equipmentId::bigint IS NULL OR EXISTS (
                     SELECT 1 FROM exercise_equipment q
                     WHERE q.exercise_id = e.id AND q.equipment_id = :equipmentId::bigint))
            """;

    /** Ghép với {@code e(id, name, name_vi)}. Nháp của người khác không bao giờ được nhắc tới. */
    private static final String NAMESAKES = """
            JOIN exercise o
              ON (unaccent(lower(o.name)) = unaccent(lower(e.name))
                  OR unaccent(lower(o.name_vi)) = unaccent(lower(e.name_vi)))
             AND (o.created_by_id = :viewer
                  OR o.status IN ('PUBLISHED', 'ARCHIVED')
                  OR (:reviewer AND o.status = 'PENDING_REVIEW'))
            """;

    private final JdbcClient jdbc;

    JdbcExerciseSearch(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Long> find(Filter filter, Order order, int limit, long offset) {
        String ordering = switch (order) {
            case NAME -> "lower(e.name), e.id";
            case REVIEW_QUEUE -> """
                    e.status = 'PENDING_REVIEW' DESC,
                    CASE WHEN e.status = 'PENDING_REVIEW' THEN e.submitted_at END,
                    e.updated_at DESC, e.id DESC""";
        };
        return query("SELECT e.id " + FILTERED + "ORDER BY " + ordering + " LIMIT :limit OFFSET :offset", filter)
                .param("limit", limit)
                .param("offset", offset)
                .query(Long.class)
                .list();
    }

    @Override
    public long count(Filter filter) {
        return query("SELECT count(*) " + FILTERED, filter).query(Long.class).single();
    }

    @Override
    public List<Namesake> namesakes(String name, String nameVi, Viewer viewer) {
        return jdbc.sql("SELECT o.id, o.name FROM (SELECT :name::text AS name, :nameVi::text AS name_vi) e "
                        + NAMESAKES + "ORDER BY o.id")
                .param("name", name)
                .param("nameVi", nameVi)
                .param("viewer", viewer.userId())
                .param("reviewer", viewer.reviewer())
                .query((row, i) -> new Namesake(row.getLong(1), row.getString(2)))
                .list();
    }

    @Override
    public Map<Long, List<Namesake>> namesakesOf(Collection<Long> exerciseIds, Viewer viewer) {
        if (exerciseIds.isEmpty()) {
            return Map.of();
        }
        record Pair(long exerciseId, Namesake namesake) {
        }
        return jdbc.sql("SELECT e.id, o.id, o.name FROM exercise e " + NAMESAKES
                        + "WHERE e.id IN (:ids) AND o.id <> e.id ORDER BY o.id")
                .param("ids", exerciseIds)
                .param("viewer", viewer.userId())
                .param("reviewer", viewer.reviewer())
                .query((row, i) -> new Pair(row.getLong(1), new Namesake(row.getLong(2), row.getString(3))))
                .list()
                .stream()
                .collect(Collectors.groupingBy(
                        Pair::exerciseId, Collectors.mapping(Pair::namesake, Collectors.toList())));
    }

    private JdbcClient.StatementSpec query(String sql, Filter filter) {
        return jdbc.sql(sql)
                .param("text", filter.text(), Types.VARCHAR)
                .param("status", nameOf(filter.status()), Types.VARCHAR)
                .param("createdById", filter.createdById(), Types.BIGINT)
                .param("primaryMuscle", filter.primaryMuscle(), Types.VARCHAR)
                .param("category", nameOf(filter.category()), Types.VARCHAR)
                .param("difficulty", nameOf(filter.difficulty()), Types.VARCHAR)
                .param("equipmentId", filter.equipmentId(), Types.BIGINT);
    }

    private static String nameOf(Enum<?> value) {
        return value == null ? null : value.name();
    }
}
