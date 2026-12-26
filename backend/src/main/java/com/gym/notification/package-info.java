/** Hộp thư, gửi push, tin động viên. Các module ngoài phần nền chỉ để nghe sự kiện. */
@ApplicationModule(allowedDependencies = {
        "config", "identity", "profile",
        "membership", "exercise", "plan", "appointment", "payment", "chat"})
package com.gym.notification;

import org.springframework.modulith.ApplicationModule;
