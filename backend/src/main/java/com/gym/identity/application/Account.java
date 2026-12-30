package com.gym.identity.application;

import com.gym.identity.MemberSummary;
import com.gym.identity.TrainerSummary;
import java.util.List;

/**
 * @param member {@code null} nếu không phải Member
 * @param trainer {@code null} nếu không phải Trainer
 */
public record Account(
        long userId,
        String role,
        List<String> permissions,
        String fullName,
        String email,
        String phone,
        boolean mustChangePassword,
        MemberSummary member,
        TrainerSummary trainer) {
}
