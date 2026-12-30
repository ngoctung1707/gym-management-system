package com.gym.report.application;

import com.gym.config.GymCalendar;
import com.gym.config.PageResponse;
import com.gym.membership.MembershipStatus;
import com.gym.report.domain.MemberDirectory;
import com.gym.report.domain.MemberDirectory.Entry;
import com.gym.report.domain.MemberDirectory.Filter;
import java.text.Normalizer;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberDirectoryService {

    private final MemberDirectory directory;
    private final GymCalendar calendar;

    MemberDirectoryService(MemberDirectory directory, GymCalendar calendar) {
        this.directory = directory;
        this.calendar = calendar;
    }

    /** @param expiringInDays gói đang dùng còn không quá từng này ngày; tham số nào {@code null} thì không lọc */
    @Transactional(readOnly = true)
    public PageResponse<Entry> search(
            String text, MembershipStatus status, Integer expiringInDays, Long trainerId, int page, int size) {
        LocalDate today = calendar.today();
        // Bàn phím có thể gửi dấu tách rời chữ, unaccent chỉ bỏ được dấu dính liền.
        String normalized =
                text == null || text.isBlank() ? null : Normalizer.normalize(text.strip(), Normalizer.Form.NFC);
        Filter filter = new Filter(
                normalized,
                status,
                expiringInDays == null ? null : today.plusDays(expiringInDays),
                trainerId,
                today);
        return new PageResponse<>(
                directory.find(filter, size, (long) page * size), page, size, directory.count(filter));
    }
}
