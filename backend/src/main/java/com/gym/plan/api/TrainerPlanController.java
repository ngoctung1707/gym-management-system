package com.gym.plan.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.plan.application.PlanCheckView;
import com.gym.plan.application.PlanReviewItemView;
import com.gym.plan.application.TrainerPlanDetailView;
import com.gym.plan.application.TrainerPlanService;
import com.gym.plan.application.WorkoutPlanSummaryView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Huấn luyện viên lấy từ phiên đăng nhập, không nhận id từ ngoài. */
@RestController
@RequestMapping("/api/trainer")
class TrainerPlanController {

    private final TrainerPlanService plans;

    TrainerPlanController(TrainerPlanService plans) {
        this.plans = plans;
    }

    @GetMapping("/plan-reviews")
    @EndpointPermission("plan:approve:assigned")
    List<PlanReviewItemView> listPlanReviews(@AuthenticationPrincipal CurrentUser current) {
        return plans.pending(current.userId());
    }

    @GetMapping("/workout-plans/{id}")
    @EndpointPermission("plan:read:assigned")
    TrainerPlanDetailView getTrainerPlan(@AuthenticationPrincipal CurrentUser current, @PathVariable long id) {
        return plans.get(current.userId(), id);
    }

    @PutMapping("/workout-plans/{id}")
    @EndpointPermission("plan:write:assigned")
    TrainerPlanDetailView updateTrainerPlan(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody TrainerPlanRequest request) {
        return plans.update(
                current.userId(), id, request.splitId(), TrainerPlanSessionRequest.toEdited(request.sessions()));
    }

    @PostMapping("/workout-plans/check")
    @EndpointPermission("plan:write:assigned")
    PlanCheckView checkTrainerPlan(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody TrainerPlanCheckRequest request) {
        return plans.check(current.userId(), request.memberId(), request.splitId(),
                TrainerPlanSessionRequest.toEdited(request.sessions()));
    }

    @PostMapping("/workout-plans/{id}/approve")
    @EndpointPermission("plan:approve:assigned")
    WorkoutPlanSummaryView approvePlan(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody(required = false) ApprovePlanRequest request) {
        return plans.approve(current.userId(), id, request == null ? null : request.comment());
    }

    @PostMapping("/workout-plans/{id}/reject")
    @EndpointPermission("plan:approve:assigned")
    WorkoutPlanSummaryView rejectPlan(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody RejectPlanRequest request) {
        return plans.reject(current.userId(), id, request.reason());
    }
}
