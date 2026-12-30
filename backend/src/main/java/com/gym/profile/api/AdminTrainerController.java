package com.gym.profile.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import com.gym.profile.application.TrainerService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/trainers")
class AdminTrainerController {

    private static final String MANAGE = "trainer:manage";

    private final TrainerService trainers;

    AdminTrainerController(TrainerService trainers) {
        this.trainers = trainers;
    }

    @GetMapping
    @EndpointPermission(MANAGE)
    List<TrainerRowResponse> listTrainers() {
        return trainers.list().stream().map(TrainerRowResponse::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @EndpointPermission(MANAGE)
    TrainerRowResponse createTrainer(
            @AuthenticationPrincipal CurrentUser current, @Valid @RequestBody TrainerRequest request) {
        return TrainerRowResponse.of(trainers.create(current.userId(), request.account(), request.details()));
    }

    @PutMapping("/{id}")
    @EndpointPermission(MANAGE)
    TrainerRowResponse updateTrainer(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody TrainerRequest request) {
        return TrainerRowResponse.of(trainers.update(current.userId(), id, request.account(), request.details()));
    }

    @PostMapping("/{id}/lock")
    @EndpointPermission(MANAGE)
    TrainerRowResponse lockTrainer(
            @AuthenticationPrincipal CurrentUser current,
            @PathVariable long id,
            @Valid @RequestBody LockRequest request) {
        return TrainerRowResponse.of(trainers.lock(current.userId(), id, request.reason()));
    }

    @PostMapping("/{id}/unlock")
    @EndpointPermission(MANAGE)
    TrainerRowResponse unlockTrainer(@AuthenticationPrincipal CurrentUser current, @PathVariable long id) {
        return TrainerRowResponse.of(trainers.unlock(current.userId(), id));
    }
}
