package com.gym.appointment.domain;

import java.text.Collator;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/** Xếp huấn luyện viên để Admin chọn. Chỉ là gợi ý, không loại ai: người đã đủ học viên đứng cuối. */
public final class TrainerSuggestions {

    private TrainerSuggestions() {
    }

    /**
     * Thứ tự: người hội viên mong muốn, người vừa phụ trách ở gói trước, rồi tới người có nhiều ngày làm việc trùng ngày
     * rảnh nhất, còn nhiều chỗ nhất, theo tên. Người đã đủ học viên không được đưa lên đầu.
     *
     * @param availableDays ngày rảnh của hội viên, 1 là thứ Hai; rỗng khi chưa khai
     * @param preferredId {@code null} nếu không có
     * @param previousId {@code null} nếu không có
     */
    public static List<Suggestion> rank(
            Collection<Candidate> candidates, Set<Integer> availableDays, Long preferredId, Long previousId) {
        Collator vietnamese = Collator.getInstance(Locale.of("vi"));
        return candidates.stream()
                .map(candidate -> new Suggestion(candidate, matchingDays(candidate, availableDays)))
                .sorted(Comparator
                        .comparingInt((Suggestion s) -> group(s.candidate(), preferredId, previousId))
                        .thenComparing(Comparator.comparingInt(Suggestion::matchingDays).reversed())
                        .thenComparing(Comparator.comparingInt((Suggestion s) -> s.candidate().room()).reversed())
                        .thenComparing(s -> s.candidate().fullName(), vietnamese)
                        .thenComparing(s -> s.candidate().trainerId()))
                .toList();
    }

    private static int matchingDays(Candidate candidate, Set<Integer> availableDays) {
        return (int) candidate.workingDays().stream().filter(availableDays::contains).count();
    }

    private static int group(Candidate candidate, Long preferredId, Long previousId) {
        if (!candidate.hasRoom()) {
            return 3;
        }
        if (Objects.equals(candidate.trainerId(), preferredId)) {
            return 0;
        }
        return Objects.equals(candidate.trainerId(), previousId) ? 1 : 2;
    }

    /** @param workingDays các ngày trong tuần có khung giờ, 1 là thứ Hai */
    public record Candidate(
            long trainerId,
            String fullName,
            String specialties,
            int memberCount,
            int maxMembers,
            Set<Integer> workingDays) {

        public boolean hasRoom() {
            return room() > 0;
        }

        int room() {
            return maxMembers - memberCount;
        }
    }

    public record Suggestion(Candidate candidate, int matchingDays) {
    }
}
