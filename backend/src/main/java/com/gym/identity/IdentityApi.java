package com.gym.identity;

import java.util.Collection;
import java.util.Map;
import java.util.function.LongConsumer;

/** Phần của module {@code identity} cho module khác gọi. */
public interface IdentityApi {

    /**
     * Tài khoản đang được phục vụ: đã xác thực và không bị khóa. Gồm cả hội viên 16–17 tuổi không có quyền đăng nhập
     * (BR-49).
     */
    boolean isInService(long userId);

    /** Theo {@code userId}; id không có thật thì không có dòng. */
    Map<Long, AccountInfo> findAccounts(Collection<Long> userIds);

    /**
     * Tạo tài khoản huấn luyện viên với mật khẩu tạm gửi qua email. Không gọi khi đang mở transaction.
     *
     * <p>Thư được gửi trước khi ghi CSDL, để không bao giờ có tài khoản mà không ai biết mật khẩu.
     *
     * @param inSameTransaction nhận id tài khoản để ghi phần hồ sơ trong cùng transaction
     * @throws com.gym.config.BusinessException {@code EMAIL_TAKEN}, {@code PHONE_TAKEN}, {@code EMAIL_UNAVAILABLE}
     */
    void createTrainer(AccountDetails details, LongConsumer inSameTransaction);

    /**
     * Sửa họ tên, email, SĐT. Email đổi mà người này chưa bỏ mật khẩu tạm thì gửi mật khẩu tạm mới tới email mới và
     * đóng mọi phiên: mật khẩu cũ có thể đã tới nhầm người. Không gọi khi đang mở transaction.
     *
     * @param inSameTransaction chạy trước khi khóa dòng tài khoản
     * @throws com.gym.config.BusinessException như {@link #createTrainer}
     */
    void updateTrainer(long userId, AccountDetails details, Runnable inSameTransaction);

    /**
     * Khóa tài khoản và đóng mọi phiên. Chạy trong transaction của nơi gọi.
     *
     * @return {@code false} khi đã khóa từ trước
     */
    boolean lock(long userId);

    /**
     * Phiên đã đóng lúc khóa không dùng lại được. Chạy trong transaction của nơi gọi.
     *
     * @return {@code false} khi không bị khóa
     */
    boolean unlock(long userId);
}
