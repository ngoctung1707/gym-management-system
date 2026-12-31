package com.gym.plan.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.gym.exercise.Level;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import tools.jackson.databind.JsonNode;

@Tag("algorithm")
class WeekShiftCalculatorTests {

    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 21);
    private static final Set<String> UPPER = Set.of("CHEST", "BACK");
    private static final Set<String> LOWER = Set.of("QUADS", "GLUTES");

    static Stream<Arguments> cases() {
        return AlgorithmCases.of("02-lui-lich.json", "shift");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void quaHetCaKiemThu(String name, JsonNode input, JsonNode expected) {
        List<WeekSession> week = AlgorithmCases.stream(input.get("sessions"))
                .map(node -> new WeekSession(
                        node.get("id").asString(), LocalDate.parse(node.get("date").asString()),
                        SessionType.valueOf(node.get("type").asString()),
                        SessionStatus.valueOf(node.get("status").asString()), null,
                        Set.copyOf(AlgorithmCases.strings(node.get("muscles"))), null))
                .toList();

        ShiftResult result = WeekShiftCalculator.shift(week, input.get("missedId").asString(),
                AlgorithmCases.strings(input.get("closures")).stream().map(LocalDate::parse)
                        .collect(Collectors.toSet()),
                SessionStatusReason.valueOf(input.get("reason").asString()), Set.of());

        assertThat(AlgorithmCases.JSON.<JsonNode>valueToTree(toMap(result))).isEqualTo(expected);
    }

    @Test
    void duBayCa() {
        assertThat(cases()).hasSize(7);
    }

    /** Trên, Dưới, Trên, Dưới vào thứ 2, 4, 6, Chủ nhật: lùi thì Chủ nhật là Trên, sát buổi Trên thứ Hai tuần sau. */
    @Test
    void khongLuiKhiChuNhatTrungNhomCoVoiThuHaiTuanSau() {
        List<WeekSession> week = List.of(
                self("A", 1, UPPER), self("B", 3, LOWER), self("C", 5, UPPER), self("D", 7, LOWER));

        ShiftResult blocked = shift(week, "A", Set.of(), UPPER);
        assertThat(blocked.shifted()).isFalse();
        assertThat(blocked.obstacle()).isEqualTo(ShiftResult.Obstacle.RECOVERY_CONFLICT);
        assertThat(blocked.missed().status()).isEqualTo(SessionStatus.MISSED);

        assertThat(shift(week, "A", Set.of(), LOWER).shifted()).isTrue();
        assertThat(shift(week, "A", Set.of(), Set.of()).shifted()).isTrue();
    }

    /** Chỉ buổi Chủ nhật mới sát thứ Hai tuần sau. */
    @Test
    void buoiThuBayKhongBiSoVoiThuHaiTuanSau() {
        List<WeekSession> week = List.of(self("A", 1, UPPER), self("B", 3, LOWER), self("C", 6, LOWER));

        assertThat(shift(week, "A", Set.of(), LOWER).shifted()).isTrue();
    }

    /**
     * Mọi lịch của danh mục khởi tạo, không có hoặc có một buổi PT ở mọi vị trí, lỡ từng buổi, không nghỉ hoặc nghỉ một
     * ngày bất kỳ. Xét cả Chủ nhật sang thứ Hai tuần sau.
     */
    @ParameterizedTest
    @EnumSource(value = SessionStatusReason.class, names = {"MISSED_SHIFT", "HOLIDAY"})
    void moiLichLuiDeuAnToan(SessionStatusReason reason) {
        int shifted = 0;
        for (List<PlacedSession> placed : seedSchedules()) {
            Set<String> nextMonday = nextMonday(placed);
            for (int trainerAt = -1; trainerAt < placed.size(); trainerAt++) {
                List<WeekSession> week = week(placed, trainerAt);
                for (WeekSession missed : week) {
                    if (missed.type() == SessionType.WITH_TRAINER) {
                        continue;
                    }
                    for (int closed = 0; closed <= 7; closed++) {
                        Set<LocalDate> closures = closed == 0 ? Set.of() : Set.of(MONDAY.plusDays(closed - 1));
                        ShiftResult result = WeekShiftCalculator.shift(
                                week, missed.id(), closures, reason, nextMonday);
                        if (result.shifted()) {
                            shifted++;
                            assertSafe(week, result.applyTo(week, "NEW"), closures, missed, nextMonday);
                        } else {
                            assertThat(result.moved()).isEmpty();
                            assertThat(result.created()).isNull();
                            assertThat(result.skipped()).isNull();
                        }
                    }
                }
            }
        }
        assertThat(shifted).isPositive();
    }

    /** Số liệu đối chiếu với bản tham chiếu: 581 lần lùi được khi chưa xét tuần sau, 102 lần trong đó nay bị chặn. */
    @Test
    void khopSoLieuCuaBanThamChieu() {
        List<List<PlacedSession>> schedules = seedSchedules();
        int before = 0;
        int blocked = 0;
        for (List<PlacedSession> placed : schedules) {
            List<WeekSession> week = week(placed, -1);
            for (WeekSession missed : week) {
                boolean alone = shift(week, missed.id(), Set.of(), Set.of()).shifted();
                before += alone ? 1 : 0;
                blocked += alone && !shift(week, missed.id(), Set.of(), nextMonday(placed)).shifted() ? 1 : 0;
            }
        }
        assertThat(schedules).hasSize(252);
        assertThat(before).isEqualTo(581);
        assertThat(blocked).isEqualTo(102);
    }

    @Test
    void dauVaoSaiThiBaoLoi() {
        List<WeekSession> week = List.of(self("A", 1, UPPER),
                new WeekSession("P", MONDAY.plusDays(1), SessionType.WITH_TRAINER, SessionStatus.PLANNED, null,
                        LOWER, null));

        assertThatThrownBy(() -> shift(week, "P", Set.of(), Set.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> shift(week, "?", Set.of(), Set.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> WeekShiftCalculator.shift(
                week, "A", Set.of(), SessionStatusReason.PLAN_REPLACED, Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> shift(
                List.of(self("A", 1, UPPER), self("B", 8, LOWER)), "A", Set.of(), Set.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static void assertSafe(List<WeekSession> before, List<WeekSession> after, Set<LocalDate> closures,
            WeekSession missed, Set<String> nextMonday) {
        List<WeekSession> active = after.stream()
                .filter(session -> session.status() == SessionStatus.PLANNED).toList();
        assertThat(active).extracting(WeekSession::date).doesNotHaveDuplicates();
        assertThat(after).hasSize(before.size() + 1);
        assertThat(after.stream().filter(session -> session.type() == SessionType.WITH_TRAINER).toList())
                .isEqualTo(before.stream().filter(session -> session.type() == SessionType.WITH_TRAINER).toList());
        Map<String, LocalDate> dates = before.stream().collect(Collectors.toMap(WeekSession::id, WeekSession::date));
        for (WeekSession session : active) {
            assertThat(session.date()).isBetween(MONDAY, MONDAY.plusDays(6));
            if (!session.date().equals(dates.get(session.id()))) {
                assertThat(closures).doesNotContain(session.date());
                assertThat(session.date()).isAfter(missed.date());
            }
            if (session.date().getDayOfWeek() == DayOfWeek.SUNDAY) {
                assertThat(Collections.disjoint(session.muscles(), nextMonday)).isTrue();
            }
            for (WeekSession other : active) {
                if (session.date().plusDays(1).equals(other.date())) {
                    assertThat(Collections.disjoint(session.muscles(), other.muscles())).isTrue();
                }
            }
        }
    }

    private static ShiftResult shift(
            List<WeekSession> week, String missedId, Set<LocalDate> closures, Set<String> nextMonday) {
        return WeekShiftCalculator.shift(week, missedId, closures, SessionStatusReason.MISSED_SHIFT, nextMonday);
    }

    private static WeekSession self(String id, int day, Set<String> muscles) {
        return new WeekSession(id, MONDAY.plusDays(day - 1), SessionType.SELF, SessionStatus.PLANNED, null,
                muscles, null);
    }

    private static List<WeekSession> week(List<PlacedSession> placed, int trainerAt) {
        List<WeekSession> week = new ArrayList<>();
        for (int i = 0; i < placed.size(); i++) {
            week.add(new WeekSession("S" + i, MONDAY.plusDays(placed.get(i).dayOfWeek() - 1),
                    i == trainerAt ? SessionType.WITH_TRAINER : SessionType.SELF, SessionStatus.PLANNED, null,
                    placed.get(i).template().muscles(), null));
        }
        return week;
    }

    private static Set<String> nextMonday(List<PlacedSession> placed) {
        return placed.getFirst().dayOfWeek() == 1 ? placed.getFirst().template().muscles() : Set.of();
    }

    /** Mọi lịch khác nhau (kiểu lịch, ngày tập) mà hệ thống có thể đưa ra. */
    private static List<List<PlacedSession>> seedSchedules() {
        SplitCatalog catalog = AlgorithmCases.seedCatalog();
        SplitSchedulingService service = new SplitSchedulingService(catalog, AlgorithmCases.MAX_SESSIONS);
        Set<String> seen = new LinkedHashSet<>();
        List<List<PlacedSession>> schedules = new ArrayList<>();
        for (SplitCatalog.Goal goal : catalog.goals()) {
            for (Level level : Level.values()) {
                for (int mask = 1; mask < 128; mask++) {
                    for (SplitOption option : service.determineSplitOptions(
                            goal.code(), level, SplitSchedulingServiceTests.daysOf(mask), null).options()) {
                        List<Integer> days = option.sessions().stream().map(PlacedSession::dayOfWeek).toList();
                        if (seen.add(option.split().code() + days)) {
                            schedules.add(option.sessions());
                        }
                    }
                }
            }
        }
        return schedules;
    }

    private static Map<String, Object> toMap(ShiftResult result) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("outcome", result.shifted() ? "SHIFTED" : "NOT_SHIFTED");
        Map<String, Object> missed = new LinkedHashMap<>();
        missed.put("id", result.missed().sessionId());
        missed.put("status", result.missed().status().name());
        missed.put("statusReason", result.missed().reason() == null ? null : result.missed().reason().name());
        map.put("missed", missed);
        map.put("created", result.created() == null ? null : Map.of(
                "fromId", result.created().fromId(), "date", result.created().date().toString()));
        map.put("moved", result.moved().stream()
                .map(move -> Map.of("id", move.sessionId(), "date", move.date().toString())).toList());
        map.put("skipped", result.skipped() == null ? null : Map.of(
                "id", result.skipped().sessionId(), "statusReason", result.skipped().reason().name()));
        if (result.obstacle() != null) {
            map.put("why", result.obstacle().name());
        }
        return map;
    }
}
