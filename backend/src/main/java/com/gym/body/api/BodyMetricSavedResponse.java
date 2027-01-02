package com.gym.body.api;

import com.gym.body.BodyAssessmentDetails;
import com.gym.body.application.BodyMetricService.Saved;

record BodyMetricSavedResponse(BodyMetricResponse metric, BodyAssessmentDetails assessment, boolean proposalCreated) {

    static BodyMetricSavedResponse of(Saved saved) {
        return new BodyMetricSavedResponse(
                BodyMetricResponse.of(saved.metric()),
                saved.assessment(),
                saved.proposalCreated());
    }
}
