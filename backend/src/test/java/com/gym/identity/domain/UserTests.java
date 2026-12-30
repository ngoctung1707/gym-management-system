package com.gym.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class UserTests {

    private static final Instant NOW = Instant.parse("2030-03-04T02:00:00Z");

    @Test
    void huanLuyenVienMoiPhaiDoiMatKhau() {
        User trainer = trainer();

        assertThat(trainer.canLogin()).isTrue();
        assertThat(trainer.mustChangePassword()).isTrue();
    }

    @Test
    void khoaVaMoKhoaChiDoiMotLan() {
        User trainer = trainer();

        assertThat(trainer.unlock(NOW)).isFalse();
        assertThat(trainer.lock(NOW)).isTrue();
        assertThat(trainer.canLogin()).isFalse();
        assertThat(trainer.lock(NOW)).isFalse();
        assertThat(trainer.unlock(NOW)).isTrue();
        assertThat(trainer.status()).isEqualTo(UserStatus.ACTIVE);
    }

    /** Mở khóa một tài khoản chưa xác thực sẽ bỏ qua bước xác thực email. */
    @Test
    void taiKhoanChuaXacThucKhongKhoaMoDuoc() {
        User unverified = User.selfRegistered(null, "Hà", "ha@gym.test", "0912345678", "x", NOW);

        assertThatThrownBy(() -> unverified.lock(NOW)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> unverified.unlock(NOW)).isInstanceOf(IllegalStateException.class);
        assertThat(unverified.status()).isEqualTo(UserStatus.PENDING_VERIFICATION);
    }

    private static User trainer() {
        return User.trainer(null, "Minh", "minh@gym.test", "0912345678", "x", NOW);
    }
}
