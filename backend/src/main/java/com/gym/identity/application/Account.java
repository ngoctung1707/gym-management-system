package com.gym.identity.application;

import com.gym.identity.domain.User;
import java.util.List;

public record Account(
        long userId,
        String role,
        List<String> permissions,
        String fullName,
        String email,
        String phone,
        boolean mustChangePassword) {

    static Account of(User user) {
        return new Account(
                user.id(),
                user.role().code(),
                List.copyOf(user.role().permissionCodes()),
                user.fullName(),
                user.email(),
                user.phone(),
                user.mustChangePassword());
    }
}
