package com.gym.appointment.api;

import com.gym.appointment.application.TrainerAssignmentService;
import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/assignments")
class AdminAssignmentController {

    private static final String ASSIGN = "trainer:assign";

    private final TrainerAssignmentService assignments;

    AdminAssignmentController(TrainerAssignmentService assignments) {
        this.assignments = assignments;
    }

    @GetMapping("/pending")
    @EndpointPermission(ASSIGN)
    List<PendingAssignmentResponse> listPendingAssignments() {
        return assignments.pending().stream().map(PendingAssignmentResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(ASSIGN)
    TrainerAssignmentResponse assignTrainer(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody AssignTrainerRequest request) {
        return TrainerAssignmentResponse.of(
                assignments.assign(current.userId(), request.memberId(), request.trainerId()));
    }
}
