package com.gym.profile.api;

import com.gym.profile.application.FaceDataStatus;
import java.time.Instant;

/** Schema {@code FaceDataStatus}. */
record FaceDataStatusResponse(boolean enrolled, Instant enrolledAt, int sampleCount) {

    static FaceDataStatusResponse of(FaceDataStatus status) {
        return new FaceDataStatusResponse(status.enrolled(), status.enrolledAt(), status.sampleCount());
    }
}
