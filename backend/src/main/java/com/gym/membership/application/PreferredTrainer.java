package com.gym.membership.application;

import com.gym.config.BusinessException;
import com.gym.membership.domain.MembershipPackage;
import com.gym.profile.ProfileApi;
import com.gym.profile.TrainerInfo;
import org.springframework.stereotype.Component;

/** Huấn luyện viên mong muốn chỉ là nguyện vọng: không giữ chỗ, không tự phân công. */
@Component
class PreferredTrainer {

    private static final String FIELD = "preferredTrainerId";

    private final ProfileApi profiles;

    PreferredTrainer(ProfileApi profiles) {
        this.profiles = profiles;
    }

    /**
     * @param trainerId {@code null} thì bỏ qua
     * @param publicOnly hội viên tự chọn thì chỉ được chọn người hiện công khai
     */
    void check(Long trainerId, MembershipPackage chosen, boolean publicOnly) {
        if (trainerId == null) {
            return;
        }
        if (!chosen.includesTrainer()) {
            throw BusinessException.invalidField(FIELD, "Gói này không kèm huấn luyện viên");
        }
        profiles.findTrainer(trainerId)
                .filter(TrainerInfo::active)
                .filter(trainer -> trainer.isPublic() || !publicOnly)
                .orElseThrow(() -> BusinessException.invalidField(FIELD, "Không chọn được huấn luyện viên này"));
    }
}
