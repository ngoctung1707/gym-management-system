package com.gym.plan.application;

import com.gym.appointment.TrainerAssignmentEnded;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** PT thôi phụ trách thì kế hoạch đang chờ người đó duyệt quay về cho hội viên tự quyết định. */
@Component
class PendingReviewListener {

    private final PlanDrafts drafts;

    PendingReviewListener(PlanDrafts drafts) {
        this.drafts = drafts;
    }

    /** Nơi phát sự kiện đã khóa {@code member}. */
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void on(TrainerAssignmentEnded event) {
        drafts.takeBackPending(event.memberId());
    }
}
