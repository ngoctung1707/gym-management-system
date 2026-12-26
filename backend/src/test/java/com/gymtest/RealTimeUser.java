package com.gymtest;

import com.gym.config.RealTime;
import java.time.Instant;

/** Mẫu vi phạm: lớp nghiệp vụ dùng giờ thật mà không có trong danh sách được phép. */
class RealTimeUser {

    Instant now(RealTime realTime) {
        return realTime.now();
    }
}
