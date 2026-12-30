package com.gym.profile.application;

import com.gym.identity.TrainerProfiles;
import com.gym.identity.TrainerSummary;
import com.gym.profile.domain.TrainerRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Hồ sơ huấn luyện viên cho module {@code identity}, nên không được gọi ngược lại {@code IdentityApi}. */
@Component
class TrainerProfileReader implements TrainerProfiles {

    private final TrainerRepository trainers;

    TrainerProfileReader(TrainerRepository trainers) {
        this.trainers = trainers;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TrainerSummary> find(long userId) {
        return trainers.findByUserId(userId).map(trainer -> new TrainerSummary(
                trainer.id(), trainer.details().specialties(), trainer.details().bio()));
    }
}
