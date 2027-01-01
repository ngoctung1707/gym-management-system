package com.gym.profile.application;

import com.gym.config.GymCalendar;
import com.gym.identity.AccountInfo;
import com.gym.identity.IdentityApi;
import com.gym.profile.FaceIdentification;
import com.gym.profile.MemberContact;
import com.gym.profile.MemberInfo;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import com.gym.profile.TrainerInfo;
import com.gym.profile.domain.ConsentGrantor;
import com.gym.profile.domain.ConsentRecord;
import com.gym.profile.domain.ConsentRecordRepository;
import com.gym.profile.domain.ConsentType;
import com.gym.profile.domain.Member;
import com.gym.profile.domain.MemberRepository;
import com.gym.profile.domain.Trainer;
import com.gym.profile.domain.TrainerRepository;
import java.time.Clock;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProfileService implements ProfileApi {

    private final MemberRepository members;
    private final TrainerRepository trainers;
    private final TrainerAssignments assignments;
    private final IdentityApi accounts;
    private final GymCalendar calendar;
    private final FaceMatcher faces;
    private final ConsentRecordRepository consents;
    private final Clock clock;

    ProfileService(
            MemberRepository members,
            TrainerRepository trainers,
            TrainerAssignments assignments,
            IdentityApi accounts,
            GymCalendar calendar,
            FaceMatcher faces,
            ConsentRecordRepository consents,
            Clock clock) {
        this.members = members;
        this.trainers = trainers;
        this.assignments = assignments;
        this.accounts = accounts;
        this.calendar = calendar;
        this.faces = faces;
        this.consents = consents;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findMemberId(long userId) {
        return members.findByUserId(userId).map(Member::id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MemberInfo> findMember(long memberId) {
        return members.findById(memberId).map(member -> new MemberInfo(
                member.id(),
                member.userId(),
                member.gender(),
                member.ageOn(calendar.today()),
                member.isAppEligible(calendar.today())));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, MemberContact> findContacts(Collection<Long> memberIds) {
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        List<Member> found = members.findAllByIds(memberIds);
        Map<Long, AccountInfo> users = accounts.findAccounts(found.stream().map(Member::userId).toList());
        return found.stream()
                .map(member -> {
                    AccountInfo user = users.get(member.userId());
                    return new MemberContact(member.id(), member.memberCode(), user.fullName(), user.phone());
                })
                .collect(Collectors.toMap(MemberContact::memberId, Function.identity()));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockMember(long memberId) {
        members.lockById(memberId).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findTrainerId(long userId) {
        return trainers.findByUserId(userId).map(Trainer::id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TrainerInfo> findTrainer(long trainerId) {
        return trainers.findById(trainerId).map(this::infoOf);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<TrainerInfo> lockTrainer(long trainerId) {
        return trainers.lockById(trainerId).map(this::infoOf);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TrainerInfo> activeTrainers() {
        List<Trainer> all = trainers.findAll();
        Map<Long, AccountInfo> users = accounts.findAccounts(all.stream().map(Trainer::userId).toList());
        return all.stream()
                .map(trainer -> infoOf(trainer, users.get(trainer.userId())))
                .filter(TrainerInfo::active)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> currentTrainerName(long memberId) {
        return assignments.currentTrainer(memberId).flatMap(this::findTrainer).map(TrainerInfo::fullName);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordPlanDisclaimer(long memberId, String docVersion) {
        consents.save(new ConsentRecord(
                memberId, ConsentType.PLAN_DISCLAIMER, ConsentGrantor.MEMBER, docVersion, clock.instant()));
    }

    @Override
    public FaceIdentification identifyFace(byte[] image) {
        return faces.identify(image);
    }

    @Override
    public boolean isFaceServiceUp() {
        return faces.isUp();
    }

    private TrainerInfo infoOf(Trainer trainer) {
        return infoOf(trainer, accounts.findAccounts(List.of(trainer.userId())).get(trainer.userId()));
    }

    private static TrainerInfo infoOf(Trainer trainer, AccountInfo user) {
        return new TrainerInfo(
                trainer.id(),
                trainer.userId(),
                user.fullName(),
                trainer.details().specialties(),
                trainer.details().maxMembers(),
                trainer.details().isPublic(),
                user.active());
    }
}
