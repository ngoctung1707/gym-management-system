package com.gym.appointment.application;

import com.gym.appointment.AppointmentApi;
import com.gym.appointment.TrainerAssignmentEnded;
import com.gym.appointment.TrainingAvailability;
import com.gym.appointment.TrainingAvailability.Preference;
import com.gym.appointment.domain.TrainerAssignment;
import com.gym.appointment.domain.TrainerAssignmentRepository;
import com.gym.appointment.domain.TrainerScheduleRepository;
import com.gym.appointment.domain.TrainerScheduleRepository.WorkingDay;
import com.gym.appointment.domain.TrainerSuggestions;
import com.gym.appointment.domain.TrainerSuggestions.Candidate;
import com.gym.config.AuditService;
import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.GymCalendar;
import com.gym.membership.MembershipApi;
import com.gym.membership.MembershipEnded;
import com.gym.membership.MembershipInfo;
import com.gym.membership.TrainerMembership;
import com.gym.profile.MemberContact;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import com.gym.profile.TrainerInfo;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Phân công huấn luyện viên (UC-ADM-03). Thứ tự khóa: {@code member}, {@code membership}, {@code trainer}. */
@Service
public class TrainerAssignmentService implements AppointmentApi {

    private static final Preference NOT_DECLARED = new Preference(null, Set.of());

    private final TrainerAssignmentRepository assignments;
    private final TrainerScheduleRepository schedules;
    private final TrainerAssignments load;
    private final MembershipApi memberships;
    private final ProfileApi profiles;
    private final ObjectProvider<TrainingAvailability> availability;
    private final AuditService audit;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    TrainerAssignmentService(
            TrainerAssignmentRepository assignments,
            TrainerScheduleRepository schedules,
            TrainerAssignments load,
            MembershipApi memberships,
            ProfileApi profiles,
            ObjectProvider<TrainingAvailability> availability,
            AuditService audit,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.assignments = assignments;
        this.schedules = schedules;
        this.load = load;
        this.memberships = memberships;
        this.profiles = profiles;
        this.availability = availability;
        this.audit = audit;
        this.calendar = calendar;
        this.events = events;
        this.clock = clock;
    }

    /** Tính theo hôm nay nên không phụ thuộc tác vụ chuyển ngày đã chạy hay chưa. Gói bắt đầu trước đứng trước. */
    @Transactional(readOnly = true)
    public List<PendingAssignmentView> pending() {
        LocalDate today = calendar.today();
        List<TrainerMembership> withTrainer = memberships.withTrainerOn(today);
        if (withTrainer.isEmpty()) {
            return List.of();
        }
        Map<Long, TrainerAssignment> latest = assignments
                .findLatest(withTrainer.stream().map(TrainerMembership::memberId).toList()).stream()
                .collect(Collectors.toMap(TrainerAssignment::memberId, Function.identity()));
        List<TrainerMembership> waiting = withTrainer.stream()
                .filter(m -> !latest.containsKey(m.memberId()) || !latest.get(m.memberId()).isEffectiveOn(today))
                .toList();
        List<Long> memberIds = waiting.stream().map(TrainerMembership::memberId).toList();
        Map<Long, MemberContact> contacts = profiles.findContacts(memberIds);
        TrainingAvailability source = availability.getIfAvailable();
        Map<Long, Preference> preferences = source == null ? Map.of() : source.find(memberIds);
        List<Candidate> candidates = candidates();
        return waiting.stream()
                .map(membership -> {
                    long memberId = membership.memberId();
                    Preference preference = preferences.getOrDefault(memberId, NOT_DECLARED);
                    TrainerAssignment previous = latest.get(memberId);
                    return new PendingAssignmentView(
                            contacts.get(memberId),
                            membership,
                            preference,
                            TrainerSuggestions.rank(
                                    candidates,
                                    preference.availableDays(),
                                    membership.preferredTrainerId(),
                                    previous == null ? null : previous.trainerId()));
                })
                .toList();
    }

    private List<Candidate> candidates() {
        Map<Long, Integer> counts = load.memberCounts();
        Map<Long, Set<Integer>> workingDays = schedules.findWorkingDays().stream()
                .collect(Collectors.groupingBy(
                        WorkingDay::getTrainerId,
                        Collectors.mapping(day -> day.getDayOfWeek().intValue(), Collectors.toSet())));
        return profiles.activeTrainers().stream()
                .map(trainer -> new Candidate(
                        trainer.trainerId(),
                        trainer.fullName(),
                        trainer.specialties(),
                        counts.getOrDefault(trainer.trainerId(), 0),
                        trainer.maxMembers(),
                        workingDays.getOrDefault(trainer.trainerId(), Set.of())))
                .toList();
    }

    /** Phân công mới hoặc đổi người. Chọn lại đúng người đang phụ trách thì trả phân công hiện tại. */
    @Transactional
    public AssignmentView assign(long adminId, long memberId, long trainerId) {
        if (profiles.findMember(memberId).isEmpty()) {
            throw BusinessException.invalidField("memberId", "Không tìm thấy hội viên");
        }
        MembershipInfo membership = memberships.lockActive(memberId)
                .filter(active -> memberships.includesTrainer(active.id()))
                .orElseThrow(() -> new BusinessException(ErrorCode.NO_PT_PACKAGE));
        // Khóa trước khi đếm: hai hội viên có thể cùng giành chỗ cuối, và tài khoản có thể đang bị khóa.
        TrainerInfo trainer = profiles.lockTrainer(trainerId)
                .orElseThrow(() -> BusinessException.invalidField("trainerId", "Không tìm thấy huấn luyện viên"));
        if (!trainer.active()) {
            throw new BusinessException(ErrorCode.TRAINER_LOCKED);
        }
        LocalDate today = calendar.today();
        TrainerAssignment current = assignments.lockActive(memberId).orElse(null);
        if (current != null && current.isEffectiveOn(today) && current.trainerId() == trainerId) {
            return AssignmentView.of(current, trainer.fullName());
        }
        if (load.memberCount(trainerId) >= trainer.maxMembers()) {
            throw new BusinessException(ErrorCode.TRAINER_FULL);
        }
        if (current != null) {
            end(current, today);
            // ux_assignment_active kiểm tra từng câu lệnh: phân công cũ phải rời ACTIVE trong CSDL trước.
            assignments.flush();
        }
        TrainerAssignment started = assignments.save(TrainerAssignment.start(
                memberId, trainerId, membership.id(), today, membership.endDate(), adminId, clock.instant()));
        audit.record(
                adminId,
                "TRAINER_ASSIGNED",
                "TrainerAssignment",
                started.id(),
                current == null
                        ? Map.of("memberId", memberId, "trainerId", trainerId)
                        : Map.of("memberId", memberId, "trainerId", trainerId, "previousTrainerId", current.trainerId()));
        return AssignmentView.of(started, trainer.fullName());
    }

    /** Phân công kết thúc cùng ngày với gói. Nơi phát sự kiện đã khóa {@code member}. */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void onMembershipEnded(MembershipEnded event) {
        assignments.lockActive(event.memberId())
                .filter(assignment -> assignment.membershipId() == event.membershipId())
                .ifPresent(assignment -> end(assignment, event.endDate()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> membersWithOverdueAssignment(LocalDate date) {
        return assignments.findMembersOverdue(date);
    }

    @Override
    @Transactional
    public boolean endOverdueAssignment(long memberId, LocalDate date) {
        profiles.lockMember(memberId);
        return assignments.lockActive(memberId)
                .filter(assignment -> !assignment.isEffectiveOn(date))
                .map(assignment -> {
                    end(assignment, date);
                    return true;
                })
                .orElse(false);
    }

    private void end(TrainerAssignment assignment, LocalDate date) {
        assignment.end(date);
        events.publishEvent(new TrainerAssignmentEnded(assignment.memberId(), assignment.trainerId()));
    }
}
