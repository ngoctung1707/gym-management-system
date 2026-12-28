package com.gym.profile.domain;

import com.gym.identity.Gender;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;

/** Chưa ánh xạ người giám hộ và {@code created_by_id}: T2-05 bổ sung khi làm đăng ký tại quầy. */
@Entity
public class Member {

    /** Tuổi tối thiểu để dùng ứng dụng (BR-50). */
    public static final int APP_MIN_AGE = 18;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;
    private String memberCode;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private LocalDate dateOfBirth;
    private String qrSecret;
    private Instant createdAt;

    protected Member() {
    }

    public static Member selfRegistered(
            Long userId, String memberCode, Gender gender, LocalDate dateOfBirth, String qrSecret, Instant now) {
        Member member = new Member();
        member.userId = userId;
        member.memberCode = memberCode;
        member.gender = gender;
        member.dateOfBirth = dateOfBirth;
        member.qrSecret = qrSecret;
        member.createdAt = now;
        return member;
    }

    public int ageOn(LocalDate date) {
        return Period.between(dateOfBirth, date).getYears();
    }

    public boolean isAppEligible(LocalDate date) {
        return ageOn(date) >= APP_MIN_AGE;
    }

    public Long id() {
        return id;
    }

    public Long userId() {
        return userId;
    }

    public String memberCode() {
        return memberCode;
    }

    public Gender gender() {
        return gender;
    }

    public LocalDate dateOfBirth() {
        return dateOfBirth;
    }
}
