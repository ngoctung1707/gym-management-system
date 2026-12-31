package com.gym.plan.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.plan.application.PlanGenerationService;
import com.gym.plan.application.PlanGenerationView;
import com.gym.plan.application.SplitOptionsView;
import com.gym.plan.application.WorkoutPlanDetailView;
import com.gym.plan.application.WorkoutPlanService;
import com.gym.plan.application.WorkoutPlanSummaryView;
import com.gym.plan.domain.PlanStatus;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Hội viên lấy từ phiên đăng nhập, không nhận id từ ngoài. */
@RestController
@RequestMapping("/api/me")
class MyWorkoutPlanController {

    private final PlanGenerationService generations;
    private final WorkoutPlanService plans;

    MyWorkoutPlanController(PlanGenerationService generations, WorkoutPlanService plans) {
        this.generations = generations;
        this.plans = plans;
    }

    @GetMapping("/workout-plans/split-options")
    @EndpointPermission("plan:write:own")
    SplitOptionsView getSplitOptions(@AuthenticationPrincipal CurrentUser current) {
        return generations.splitOptions(current.userId());
    }

    @PostMapping("/workout-plans/generations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @EndpointPermission("plan:write:own")
    PlanGenerationView requestWorkoutPlan(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody WorkoutGenerationRequest request) {
        return generations.request(current.userId(), request.splitId());
    }

    @GetMapping("/plan-generations/{id}")
    @EndpointPermission("plan:read:own")
    PlanGenerationView getPlanGeneration(@AuthenticationPrincipal CurrentUser current, @PathVariable long id) {
        return generations.get(current.userId(), id);
    }

    @GetMapping("/workout-plans")
    @EndpointPermission("plan:read:own")
    List<WorkoutPlanSummaryView> listMyWorkoutPlans(
            @AuthenticationPrincipal CurrentUser current, @RequestParam(required = false) PlanStatus status) {
        return plans.list(current.userId(), status);
    }

    @GetMapping("/workout-plans/{id}")
    @EndpointPermission("plan:read:own")
    WorkoutPlanDetailView getMyWorkoutPlan(@AuthenticationPrincipal CurrentUser current, @PathVariable long id) {
        return plans.get(current.userId(), id);
    }

    @PostMapping("/workout-plans/{id}/apply")
    @EndpointPermission("plan:write:own")
    WorkoutPlanSummaryView applyWorkoutPlan(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody ApplyPlanRequest request) {
        return plans.apply(current.userId(), id, request.disclaimerAccepted());
    }
}
