package com.gym.plan.application;

import com.gym.body.BodyAssessmentDetails;
import com.gym.identity.Gender;
import com.gym.profile.MemberContact;
import java.util.List;

/**
 * Schema {@code TrainerPlanDetail}.
 *
 * @param lockedDays ngày nghỉ cố định của học viên, 1 = thứ Hai … 7 = Chủ nhật
 */
public record TrainerPlanDetailView(
        WorkoutPlanDetailView plan,
        long splitId,
        MemberContact member,
        Gender gender,
        int age,
        TrainingProfileView trainingProfile,
        BodyAssessmentDetails assessment,
        List<Integer> lockedDays,
        PlanCheckView check) {

    /** Không in hồ sơ sức khỏe. */
    @Override
    public String toString() {
        return "TrainerPlanDetailView[]";
    }
}
