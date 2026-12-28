package com.gym.identity.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.identity.MemberProfiles;
import com.gym.identity.domain.User;
import com.gym.identity.domain.UserRepository;
import com.gym.identity.domain.UserStatus;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tài khoản chưa xác thực không giữ chỗ email, SĐT: nếu không, người gõ sai email sẽ không đăng ký lại được, và người
 * lạ có thể chiếm trước email của người khác.
 */
@Component
class UnverifiedAccounts {

    private final UserRepository users;
    private final MemberProfiles members;

    UnverifiedAccounts(UserRepository users, MemberProfiles members) {
        this.users = users;
        this.members = members;
    }

    /**
     * Báo sớm, chưa đổi gì.
     *
     * @param ownerId tài khoản đang được sửa, {@code null} khi tạo mới
     */
    @Transactional(readOnly = true)
    public void requireFree(String email, String phone, Long ownerId) {
        requireReplaceable(users.findByEmailOrPhone(email, phone), email, ownerId);
    }

    /**
     * Xóa tài khoản chưa xác thực đang dùng email hoặc SĐT này. Khóa dòng rồi mới xét trạng thái, để không xóa tài khoản
     * vừa được xác thực.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void replace(String email, String phone, Long ownerId) {
        List<Long> ids = requireReplaceable(users.lockByEmailOrPhone(email, phone), email, ownerId);
        if (!ids.isEmpty()) {
            members.deleteUnverified(ids);
            users.deleteUnverified(ids);
        }
    }

    private static List<Long> requireReplaceable(List<User> holders, String email, Long ownerId) {
        List<User> others = holders.stream().filter(holder -> !holder.id().equals(ownerId)).toList();
        for (User holder : others) {
            if (holder.status() != UserStatus.PENDING_VERIFICATION) {
                throw new BusinessException(
                        email.equals(holder.email()) ? ErrorCode.EMAIL_TAKEN : ErrorCode.PHONE_TAKEN);
            }
        }
        return others.stream().map(User::id).toList();
    }
}
