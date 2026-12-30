/** Gọi các tác vụ theo lịch, ghi job_run. */
@ApplicationModule(allowedDependencies = {
        "config", "identity", "profile",
        "plan", "appointment", "payment", "membership", "body"})
package com.gym.job;

import org.springframework.modulith.ApplicationModule;
