package com.gym.job.domain;

public enum JobStatus {

    RUNNING, SUCCEEDED, PARTIAL, FAILED;

    /** Không phải chạy lại. {@code RUNNING} còn sót sau khi tắt máy giữa chừng thì phải chạy lại. */
    public boolean isFinished() {
        return this == SUCCEEDED || this == PARTIAL;
    }
}
