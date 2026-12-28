/** Truy vấn tổng hợp, danh sách vắng tập; chỉ đọc. */
@ApplicationModule(allowedDependencies = {
        "config", "identity", "profile",
        "plan", "checkin", "payment", "appointment", "membership"})
package com.gym.report;

import org.springframework.modulith.ApplicationModule;
