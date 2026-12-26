/** Hồ sơ tập, danh mục mục tiêu và kiểu lịch, kế hoạch, buổi tập, chuyên cần, dinh dưỡng. */
@ApplicationModule(allowedDependencies = {
        "config", "identity", "profile",
        "membership", "appointment", "checkin", "body", "exercise"})
package com.gym.plan;

import org.springframework.modulith.ApplicationModule;
