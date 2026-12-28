package com.gym.appointment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.appointment.domain.TrainerSuggestions.Candidate;
import com.gym.appointment.domain.TrainerSuggestions.Suggestion;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TrainerSuggestionsTests {

    private static final Candidate LAN = new Candidate(1, "Lan", null, 12, 15, Set.of(2, 4, 6));
    private static final Candidate MINH = new Candidate(2, "Minh", null, 5, 20, Set.of(2));
    private static final Candidate TUNG = new Candidate(3, "Tùng", null, 9, 15, Set.of());
    private static final Candidate FULL = new Candidate(4, "Đức", null, 10, 10, Set.of(2, 4, 6));
    private static final List<Candidate> ALL = List.of(FULL, TUNG, MINH, LAN);

    @Test
    void nhieuNgayTrungTruocRoiConNhieuCho() {
        List<Suggestion> ranked = TrainerSuggestions.rank(ALL, Set.of(2, 4), null, null);

        assertThat(ranked).extracting(s -> s.candidate().fullName()).containsExactly("Lan", "Minh", "Tùng", "Đức");
        assertThat(ranked).extracting(Suggestion::matchingDays).containsExactly(2, 1, 0, 2);
    }

    @Test
    void hoiVienChuaKhaiNgayRanhThiXepTheoSoChoTrong() {
        assertThat(names(Set.of(), null, null)).containsExactly("Minh", "Tùng", "Lan", "Đức");
    }

    @Test
    void nguoiMongMuonRoiNguoiCuLenDau() {
        assertThat(names(Set.of(2, 4), 3L, 2L)).containsExactly("Tùng", "Minh", "Lan", "Đức");
        assertThat(names(Set.of(2, 4), 3L, 3L)).containsExactly("Tùng", "Lan", "Minh", "Đức");
    }

    @Test
    void daDuHocVienThiKhongDuocDuaLenDau() {
        assertThat(names(Set.of(2, 4), 4L, null)).containsExactly("Lan", "Minh", "Tùng", "Đức");
        assertThat(names(Set.of(2, 4), null, 4L)).containsExactly("Lan", "Minh", "Tùng", "Đức");
    }

    /** Admin có thể giảm số tối đa xuống dưới số đang phụ trách. */
    @Test
    void vuotSoToiDaCungLaDaDu() {
        assertThat(new Candidate(5, "An", null, 3, 2, Set.of()).hasRoom()).isFalse();
    }

    private static List<String> names(Set<Integer> days, Long preferred, Long previous) {
        return TrainerSuggestions.rank(ALL, days, preferred, previous).stream()
                .map(s -> s.candidate().fullName())
                .toList();
    }
}
