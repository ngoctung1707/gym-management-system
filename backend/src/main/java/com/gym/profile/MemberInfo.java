package com.gym.profile;

import com.gym.identity.Gender;

/** @param appEligible đủ 18 tuổi tính đến hôm nay (BR-49, BR-50) */
public record MemberInfo(long memberId, long userId, Gender gender, boolean appEligible) {
}
