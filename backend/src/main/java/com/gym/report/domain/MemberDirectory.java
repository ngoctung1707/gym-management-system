package com.gym.report.domain;

import com.gym.membership.MembershipStatus;
import java.time.LocalDate;
import java.util.List;

/** Tra danh sách hội viên, chỉ đọc. */
public interface MemberDirectory {

    /** Theo tên. */
    List<Entry> find(Filter filter, int limit, long offset);

    long count(Filter filter);

    /**
     * Phần nào {@code null} thì không lọc.
     *
     * @param text một phần của tên (không phân biệt dấu, hoa thường), SĐT hoặc mã hội viên
     * @param trainerId huấn luyện viên đang phụ trách
     * @param endingBy gói đang dùng hết hạn từ hôm nay tới hết ngày này
     */
    record Filter(
            String text, MembershipStatus membershipStatus, LocalDate endingBy, Long trainerId, LocalDate today) {
    }

    /**
     * @param membershipStatus gói đáng quan tâm nhất: đang dùng, nối tiếp, chờ thanh toán, rồi mới tới gói đã kết thúc.
     *         Tính theo ngày hôm nay nên không phụ thuộc tác vụ chuyển ngày đã chạy hay chưa. {@code null} khi chưa có
     *         gói nào
     * @param trainerId huấn luyện viên đang phụ trách, {@code null} khi chưa có
     */
    record Entry(
            long memberId,
            String memberCode,
            String fullName,
            String phone,
            String userStatus,
            MembershipStatus membershipStatus,
            String packageName,
            LocalDate membershipEndDate,
            LocalDate lastCheckInDate,
            Long trainerId,
            String trainerName) {
    }
}
