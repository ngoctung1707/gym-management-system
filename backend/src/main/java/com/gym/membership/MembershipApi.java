package com.gym.membership;

import java.time.LocalDate;
import java.util.List;

/** Phần của module {@code membership} cho module khác gọi. */
public interface MembershipApi {

    /**
     * Kích hoạt gói vừa trả tiền, ngày hiệu lực tính lại theo hôm nay (BR-01). Chạy trong transaction của nơi gọi; nơi gọi
     * khóa {@code payment} trước, không khóa {@code membership}. Quá hạn trả tiền mà chưa bị hủy thì vẫn kích hoạt.
     *
     * @return {@code false} khi gói không còn chờ thanh toán, hoặc hội viên đã có gói nối tiếp khác: tiền phải được hoàn
     */
    boolean activatePaid(long membershipId);

    /** Hội viên có gói phải đổi trạng thái khi sang {@code date}. */
    List<Long> membersToRollOver(LocalDate date);

    /**
     * Chuyển trạng thái gói của một hội viên khi sang {@code date}, trong một transaction riêng. Chạy lại không đổi gì.
     *
     * @return có gói nào đổi trạng thái không
     */
    boolean rollOver(long memberId, LocalDate date);

    /** Hội viên có gói quá hạn thanh toán, tính theo giờ hiện tại của {@code Clock}. */
    List<Long> membersWithOverduePayment();

    /**
     * Hủy gói quá hạn thanh toán của một hội viên, trong một transaction riêng (BR-02).
     *
     * @return {@code false} khi gói vừa được trả tiền hoặc đã hủy
     */
    boolean cancelOverduePayment(long memberId);
}
