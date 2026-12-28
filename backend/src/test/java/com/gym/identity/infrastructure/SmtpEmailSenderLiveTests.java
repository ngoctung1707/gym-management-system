package com.gym.identity.infrastructure;

import com.gym.LiveReport;
import java.time.Duration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Gửi một email thật tới địa chỉ người chạy nhập vào. */
@Tag("live")
class SmtpEmailSenderLiveTests {

    @Test
    void guiMotEmail() throws Exception {
        SmtpEmailSender sender = new SmtpEmailSender(
                LiveReport.env("MAIL_HOST"), Integer.parseInt(LiveReport.env("MAIL_PORT")),
                LiveReport.env("MAIL_USERNAME"), LiveReport.env("MAIL_PASSWORD"), LiveReport.env("MAIL_FROM"),
                Duration.ofSeconds(10));
        String to = LiveReport.env("LIVE_MAIL_TO");

        LiveReport.measure("EMAIL (may chu thu da nhan)", () -> {
            sender.send(to, "Phòng gym: thử gửi email", "Nếu bạn đọc được dòng này thì hệ thống gửi email được.");
            return null;
        });
    }
}
