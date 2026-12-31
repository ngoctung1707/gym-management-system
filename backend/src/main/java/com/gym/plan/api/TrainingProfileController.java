package com.gym.plan.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.plan.application.TrainingGoalView;
import com.gym.plan.application.TrainingProfileService;
import com.gym.plan.application.TrainingProfileView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Hội viên lấy từ phiên đăng nhập, không nhận id từ ngoài. */
@RestController
@RequestMapping("/api")
class TrainingProfileController {

    private final TrainingProfileService profiles;

    TrainingProfileController(TrainingProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/training-goals")
    @EndpointPermission(EndpointPermission.AUTH)
    List<TrainingGoalView> listTrainingGoals(@AuthenticationPrincipal CurrentUser current) {
        return profiles.goals(current.userId());
    }

    @GetMapping("/me/training-profile")
    @EndpointPermission("plan:read:own")
    TrainingProfileView getTrainingProfile(@AuthenticationPrincipal CurrentUser current) {
        return profiles.get(current.userId());
    }

    @PutMapping("/me/training-profile")
    @EndpointPermission("plan:write:own")
    TrainingProfileView saveTrainingProfile(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody TrainingProfileRequest request) {
        return profiles.save(current.userId(), request.toPreferences());
    }
}
