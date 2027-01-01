package com.gym.profile;

import com.gym.identity.Gender;

/**
 * @param age tính đến hôm nay
 * @param appEligible đủ 18 tuổi tính đến hôm nay (BR-49, BR-50)
 */
public record MemberInfo(long memberId, long userId, Gender gender, int age, boolean appEligible) {
}
