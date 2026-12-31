package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

@Tag("algorithm")
class WeekScheduleGeneratorTests {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);
    private static final Set<String> UPPER = Set.of("CHEST", "BACK");
    private static final Set<String> LOWER = Set.of("QUADS", "GLUTES");

    static Stream<Arguments> cases() {
        return AlgorithmCases.of("02-lui-lich.json", "generateWeek");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        List<WeekScheduleGenerator.PlanDay> plan = AlgorithmCases.stream(input.get("planSessions"))
                .map(node -> new WeekScheduleGenerator.PlanDay(node.get("order").asInt(), node.get("day").asInt(),
                        Set.copyOf(AlgorithmCases.strings(node.get("muscles")))))
                .toList();

        List<GeneratedSession> result = WeekScheduleGenerator.generate(plan,
                date(input, "weekStart"), date(input, "planStart"), date(input, "planEnd"),
                AlgorithmCases.strings(input.get("closures")).stream().map(LocalDate::parse)
                        .collect(Collectors.toSet()),
                AlgorithmCases.stream(input.get("confirmedAppointments")).map(node -> date(node, "date"))
                        .collect(Collectors.toSet()),
                Set.of());

        assertThat(result).hasSize(expected.size());
        for (int i = 0; i < result.size(); i++) {
            JsonNode node = expected.get(i);
            WeekSession session = result.get(i).session();
            assertThat(session.muscles()).isEqualTo(Set.copyOf(AlgorithmCases.strings(node.get("muscles"))));
            Map<String, Object> actual = new LinkedHashMap<>();
            actual.put("id", session.id());
            actual.put("date", session.date().toString());
            actual.put("type", session.type().name());
            actual.put("status", session.status().name());
            actual.put("reason", session.reason() == null ? null : session.reason().name());
            actual.put("muscles", AlgorithmCases.strings(node.get("muscles")));
            actual.put("from", session.fromId());
            assertThat(AlgorithmCases.JSON.<JsonNode>valueToTree(actual)).isEqualTo(node);
        }
    }

    @Test
    void duBaCa() {
        assertThat(cases()).hasSize(3);
    }

    /** Buổi tạo do lùi lịch vẫn biết nó thuộc buổi mẫu nào, để lấy bài từ kế hoạch. */
    @Test
    void buoiDaLuiGiuThuTuBuoiMau() {
        List<GeneratedSession> result = generate(
                List.of(day(1, 1, UPPER), day(2, 3, LOWER)), Set.of(MONDAY), Set.of(), Set.of());

        assertThat(result).filteredOn(item -> item.session().status() == SessionStatus.PLANNED)
                .singleElement().satisfies(item -> {
                    assertThat(item.planOrder()).isEqualTo(1);
                    assertThat(item.session().fromId()).isEqualTo("S1");
                    assertThat(item.session().date()).isEqualTo(MONDAY.plusDays(2));
                });
    }

    /** Nghỉ lễ thứ Hai: lùi được, trừ khi buổi dồn vào Chủ nhật trùng nhóm cơ với thứ Hai tuần sau. */
    @Test
    void xetBuoiThuHaiTuanSau() {
        List<WeekScheduleGenerator.PlanDay> plan =
                List.of(day(1, 1, UPPER), day(2, 3, LOWER), day(3, 5, UPPER), day(4, 7, LOWER));

        assertThat(generate(plan, Set.of(MONDAY), Set.of(), Set.of())).hasSize(5);
        assertThat(generate(plan, Set.of(MONDAY), Set.of(), UPPER)).hasSize(4)
                .first().satisfies(item -> {
                    assertThat(item.session().status()).isEqualTo(SessionStatus.SKIPPED);
                    assertThat(item.session().reason()).isEqualTo(SessionStatusReason.HOLIDAY);
                });
    }

    /** Kế hoạch hết giữa tuần, và cả tuần nằm ngoài kế hoạch. */
    @Test
    void boNgayNgoaiKeHoach() {
        List<WeekScheduleGenerator.PlanDay> plan = List.of(day(1, 1, UPPER), day(2, 3, LOWER));

        assertThat(WeekScheduleGenerator.generate(plan, MONDAY, MONDAY.minusDays(20), MONDAY.plusDays(1),
                Set.of(), Set.of(), Set.of())).extracting(GeneratedSession::planOrder).containsExactly(1);
        assertThat(WeekScheduleGenerator.generate(plan, MONDAY, MONDAY.plusDays(7), MONDAY.plusDays(60),
                Set.of(), Set.of(), Set.of())).isEmpty();
    }

    private static List<GeneratedSession> generate(List<WeekScheduleGenerator.PlanDay> plan,
            Set<LocalDate> closures, Set<LocalDate> appointments, Set<String> nextMonday) {
        return WeekScheduleGenerator.generate(plan, MONDAY, MONDAY.minusDays(7), MONDAY.plusDays(49),
                closures, appointments, nextMonday);
    }

    private static WeekScheduleGenerator.PlanDay day(int order, int dayOfWeek, Set<String> muscles) {
        return new WeekScheduleGenerator.PlanDay(order, dayOfWeek, muscles);
    }

    private static LocalDate date(JsonNode node, String field) {
        return LocalDate.parse(node.get(field).asString());
    }
}
