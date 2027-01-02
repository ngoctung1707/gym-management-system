package com.gym.plan.application;

import com.gym.body.AssessmentInfo;
import com.gym.body.BodyApi;
import com.gym.config.GymCalendar;
import com.gym.exercise.BodyRegion;
import com.gym.exercise.Level;
import com.gym.plan.PlanApi;
import com.gym.plan.PlanPendingReview;
import com.gym.plan.PlanSetup;
import com.gym.plan.application.PlanDrafts.Owner;
import com.gym.plan.domain.PlanSource;
import com.gym.plan.domain.RuleBasedExerciseSelector;
import com.gym.plan.domain.RuleSelection;
import com.gym.plan.domain.SplitOption;
import com.gym.plan.domain.TrainingGoal;
import com.gym.plan.domain.TrainingGoalRepository;
import com.gym.plan.domain.TrainingPreferences;
import com.gym.plan.domain.TrainingProfile;
import com.gym.plan.domain.TrainingProfileRepository;
import com.gym.plan.domain.WorkoutPlan;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerAssignments;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PlanFacade implements PlanApi {

    private final TrainingProfileRepository trainingProfiles;
    private final TrainingGoalRepository goals;
    private final PlanningReader reader;
    private final PlanDrafts drafts;
    private final PlanActivation activation;
    private final BodyApi body;
    private final ProfileApi profiles;
    private final TrainerAssignments assignments;
    private final GymCalendar calendar;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    PlanFacade(
            TrainingProfileRepository trainingProfiles,
            TrainingGoalRepository goals,
            PlanningReader reader,
            PlanDrafts drafts,
            PlanActivation activation,
            BodyApi body,
            ProfileApi profiles,
            TrainerAssignments assignments,
            GymCalendar calendar,
            ApplicationEventPublisher events,
            Clock clock) {
        this.trainingProfiles = trainingProfiles;
        this.goals = goals;
        this.reader = reader;
        this.drafts = drafts;
        this.activation = activation;
        this.body = body;
        this.profiles = profiles;
        this.assignments = assignments;
        this.calendar = calendar;
        this.events = events;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasTrainingProfile(long memberId) {
        return trainingProfiles.existsByMemberId(memberId);
    }

    @Override
    @Transactional
    public void prepare(long memberId, PlanSetup setup) {
        profiles.lockMember(memberId);
        LocalDate preparedOn = setup.startDate() == null ? calendar.today() : setup.startDate().minusDays(1);
        Instant evening = preparedOn.atTime(LocalTime.of(20, 0)).atZone(clock.getZone()).toInstant();
        Instant preparedAt = evening.isAfter(clock.instant()) ? clock.instant() : evening;
        long goalId = goals.findByActiveTrueOrderBySortOrderAscIdAsc().stream()
                .filter(goal -> goal.code().equals(setup.goal())).map(TrainingGoal::id).findFirst().orElseThrow();
        TrainingPreferences preferences = new TrainingPreferences(goalId, Level.valueOf(setup.level()),
                setup.availableDays(), setup.maxSessionMinutes(),
                setup.injuredRegions().stream().map(BodyRegion::valueOf).collect(Collectors.toSet()), Set.of(), null);
        trainingProfiles.save(new TrainingProfile(memberId, preferences, preparedAt));

        AssessmentInfo assessment = body.currentAssessment(memberId).orElseThrow();
        Planning planning = reader.read(preferences, assessment.maxImpactLevel());
        SplitOption option = planning.options().options().stream()
                .filter(candidate -> candidate.split().code().equals(setup.split())).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Kiểu lịch không hợp với hồ sơ: " + setup.split()));
        RuleSelection selection = RuleBasedExerciseSelector.select(planning.requestFor(option));
        if (selection.failure() != null) {
            throw new IllegalArgumentException("Không soạn được kế hoạch: " + selection.failure());
        }
        WorkoutPlan plan = drafts.replace(
                new Owner(memberId, profiles.findMember(memberId).orElseThrow().userId()),
                planning, option, assessment.id(), selection.sessions(), PlanSource.RULE, preparedAt);

        profiles.recordPlanDisclaimer(memberId, WorkoutPlanService.DISCLAIMER_VERSION);
        Optional<Long> trainerId = assignments.currentTrainer(memberId);
        if (trainerId.isEmpty()) {
            activation.activate(plan, setup.startDate() == null ? calendar.today().plusDays(1) : setup.startDate());
            return;
        }
        plan.submitForReview(preparedAt);
        if (setup.startDate() == null) {
            events.publishEvent(new PlanPendingReview(plan.id(), memberId, trainerId.get()));
        } else {
            activation.approve(plan, profiles.findTrainer(trainerId.get()).orElseThrow().userId(),
                    preferences, setup.startDate(), preparedAt);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Long> membersWithExpiredDraft() {
        return drafts.membersWithExpired();
    }

    @Override
    @Transactional
    public boolean archiveExpiredDraft(long memberId) {
        profiles.lockMember(memberId);
        return drafts.archiveExpired(memberId);
    }
}
