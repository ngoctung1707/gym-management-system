package com.gym.identity.application;

import com.gym.identity.MemberProfiles;
import com.gym.identity.domain.Role;
import com.gym.identity.domain.User;
import java.util.List;
import org.springframework.stereotype.Component;

/** Ghép tài khoản với hồ sơ hội viên. */
@Component
class AccountReader {

    private final MemberProfiles members;

    AccountReader(MemberProfiles members) {
        this.members = members;
    }

    Account read(User user) {
        Role role = user.role();
        return new Account(
                user.id(),
                role.code(),
                List.copyOf(role.permissionCodes()),
                user.fullName(),
                user.email(),
                user.phone(),
                user.mustChangePassword(),
                Role.MEMBER.equals(role.code()) ? members.find(user.id()).orElse(null) : null);
    }
}
