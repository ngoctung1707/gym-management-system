package com.gym.identity.application;

import com.gym.identity.IdentityApi;
import com.gym.identity.domain.UserRepository;
import com.gym.identity.domain.UserStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class IdentityService implements IdentityApi {

    private final UserRepository users;

    IdentityService(UserRepository users) {
        this.users = users;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isInService(long userId) {
        return users.findById(userId)
                .filter(user -> user.status() == UserStatus.ACTIVE || user.status() == UserStatus.NO_LOGIN)
                .isPresent();
    }
}
