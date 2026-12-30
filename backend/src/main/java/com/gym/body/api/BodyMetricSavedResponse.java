package com.gym.body.api;

import com.gym.body.application.BodyMetricService.Saved;

record BodyMetricSavedResponse(BodyMetricResponse metric, BodyAssessmentResponse assessment, boolean proposalCreated) {

    static BodyMetricSavedResponse of(Saved saved) {
        return new BodyMetricSavedResponse(
                BodyMetricResponse.of(saved.metric()),
                BodyAssessmentResponse.of(saved.assessment()),
                saved.proposalCreated());
    }
}
