package com.gym.profile;

/** Phần để nhận ra một hội viên trong danh sách của Admin. */
public record MemberContact(long memberId, String memberCode, String fullName, String phone) {

    @Override
    public String toString() {
        return "MemberContact[memberId=" + memberId + "]";
    }
}
