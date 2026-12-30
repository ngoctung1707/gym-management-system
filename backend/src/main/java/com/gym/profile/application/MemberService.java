package com.gym.profile.application;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.config.SecretToken;
import com.gym.identity.Gender;
import com.gym.identity.MemberProfiles;
import com.gym.identity.MemberSummary;
import com.gym.profile.TrainerAssignments;
import com.gym.profile.domain.Member;
import com.gym.profile.domain.MemberRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Hồ sơ hội viên cho module {@code identity}, nên không được gọi ngược lại {@code IdentityApi}. */
@Service
class MemberService implements MemberProfiles {

    private final MemberRepository members;
    private final TrainerAssignments assignments;
    private final GymCalendar calendar;
    private final Clock clock;

    MemberService(MemberRepository members, TrainerAssignments assignments, GymCalendar calendar, Clock clock) {
        this.members = members;
        this.assignments = assignments;
        this.calendar = calendar;
        this.clock = clock;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void createForApp(long userId, Gender gender, LocalDate dateOfBirth) {
        Member member = Member.selfRegistered(
                userId, nextCode(), gender, dateOfBirth, SecretToken.generate(), clock.instant());
        if (!member.isAppEligible(calendar.today())) {
            throw new BusinessException(ErrorCode.UNDER_AGE_APP);
        }
        members.save(member);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void deleteUnverified(List<Long> userIds) {
        members.deleteByUserIds(userIds);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberSummary> find(long userId) {
        return members.findByUserId(userId).map(member -> new MemberSummary(
                member.id(),
                member.memberCode(),
                member.gender(),
                member.dateOfBirth(),
                assignments.currentTrainer(member.id()).isPresent()));
    }

    /** Khác dạng {@code HVD001} của dữ liệu demo nên không bao giờ trùng. */
    private String nextCode() {
        return "HV%04d".formatted(members.nextCodeNumber());
    }
}
