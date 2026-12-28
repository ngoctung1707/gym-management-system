package com.gym.membership.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Số buổi PT của một gói, tạo ngay lúc đăng ký để giữ đúng số buổi hội viên đã chọn. Vì vậy gói đang chờ, đã hủy, nối
 * tiếp cũng có dòng này: chỉ được dùng số buổi của gói {@code ACTIVE}. Giữ chỗ và trừ buổi làm ở T2-01.
 */
@Entity
public class PtSessionBalance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long membershipId;
    private int total;
    private int used;
    private int reserved;

    @Version
    private int version;

    protected PtSessionBalance() {
    }

    public PtSessionBalance(Long membershipId, int total) {
        this.membershipId = membershipId;
        this.total = total;
    }

    public int total() {
        return total;
    }

    public int used() {
        return used;
    }

    public int reserved() {
        return reserved;
    }

    public int available() {
        return total - used - reserved;
    }
}
