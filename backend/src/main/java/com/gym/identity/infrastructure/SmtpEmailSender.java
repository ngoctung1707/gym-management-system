package com.gym.identity.infrastructure;

import com.gym.config.ExternalCalls;
import com.gym.identity.domain.EmailDeliveryException;
import com.gym.identity.domain.EmailSender;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/**
 * SMTP bắt buộc STARTTLS.
 *
 * <p>Cấu hình ở {@code gym.mail.*}, không phải {@code spring.mail.*}: Spring Boot thấy {@code spring.mail.host} thì thêm
 * SMTP vào {@code /actuator/health}, máy chủ thư hỏng sẽ làm Docker coi cả backend là hỏng.
 */
@Component
class SmtpEmailSender implements EmailSender {

    /**
     * Hạn của cả lần gửi. Người dùng đang chờ phản hồi, mà ứng dụng mobile chỉ chờ 30 giây: nhiều bước cộng lại không
     * được vượt mức đó.
     */
    static final Duration TOTAL_TIMEOUT = Duration.ofSeconds(20);

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final Pattern SMTP_CODE = Pattern.compile("(?<![\\d.])([45]\\d{2})[ -]");

    private final Map<String, String> required = new LinkedHashMap<>();
    private final JavaMailSenderImpl mail = new JavaMailSenderImpl();
    private final String from;
    private final Duration totalTimeout;

    @Autowired
    SmtpEmailSender(
            @Value("${gym.mail.host}") String host,
            @Value("${gym.mail.port}") int port,
            @Value("${gym.mail.username}") String username,
            @Value("${gym.mail.password}") String password,
            @Value("${gym.mail.from}") String from) {
        this(host, port, username, password, from, TIMEOUT, TOTAL_TIMEOUT);
    }

    /** @param timeout hạn của mỗi bước: kết nối, một lần đọc, một lần ghi */
    SmtpEmailSender(
            String host,
            int port,
            String username,
            String password,
            String from,
            Duration timeout,
            Duration totalTimeout) {
        required.put("MAIL_HOST", host);
        required.put("MAIL_USERNAME", username);
        required.put("MAIL_PASSWORD", password);
        required.put("MAIL_FROM", from);
        this.from = from;
        this.totalTimeout = totalTimeout;

        String millis = Long.toString(timeout.toMillis());
        Properties properties = new Properties();
        properties.put("mail.smtp.auth", "true");
        properties.put("mail.smtp.starttls.enable", "true");
        properties.put("mail.smtp.starttls.required", "true");
        properties.put("mail.smtp.ssl.checkserveridentity", "true");
        properties.put("mail.smtp.connectiontimeout", millis);
        properties.put("mail.smtp.timeout", millis);
        properties.put("mail.smtp.writetimeout", millis);
        // Không đặt thì Message-ID chứa tên máy tính.
        properties.put("mail.from", from);
        mail.setJavaMailProperties(properties);
        mail.setHost(host);
        mail.setPort(port);
        mail.setUsername(username);
        mail.setPassword(password);
    }

    @Override
    public void send(String to, String subject, String text) {
        ExternalCalls.requireNoTransaction("SMTP");
        String missing = String.join(", ", required.entrySet().stream()
                .filter(variable -> variable.getValue().isBlank())
                .map(Map.Entry::getKey)
                .toList());
        if (!missing.isEmpty()) {
            throw new EmailDeliveryException("Chưa cấu hình email, thiếu " + missing);
        }
        try {
            sendInTime(compose(to, subject, text));
        } catch (MailException | MessagingException e) {
            throw failure(e);
        }
    }

    /** Ngắt luồng ảo đang chờ mạng thì kết nối được đóng, nên quá hạn không để lại lần gửi nào chạy ngầm. */
    private void sendInTime(MimeMessage message) {
        FutureTask<Void> task = new FutureTask<>(() -> mail.send(message), null);
        Thread.ofVirtual().name("email").start(task);
        try {
            task.get(totalTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            task.cancel(true);
            throw new EmailDeliveryException("Không gửi được email: quá " + totalTimeout.toSeconds() + " giây");
        } catch (InterruptedException e) {
            task.cancel(true);
            Thread.currentThread().interrupt();
            throw new EmailDeliveryException("Không gửi được email: bị ngắt");
        } catch (ExecutionException e) {
            throw failure(e.getCause());
        }
    }

    MimeMessage compose(String to, String subject, String text) throws MessagingException {
        MimeMessage message = mail.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, StandardCharsets.UTF_8.name());
        helper.setFrom(from);
        helper.setTo(to);
        helper.setSubject(subject);
        helper.setText(text);
        return message;
    }

    /** Không giữ ngoại lệ gốc: máy chủ thư thường nhắc lại địa chỉ người nhận trong câu báo lỗi. */
    static EmailDeliveryException failure(Throwable error) {
        return new EmailDeliveryException("Không gửi được email: " + describe(error));
    }

    /** Tên lỗi gốc và mã SMTP nếu có, ví dụ {@code AuthenticationFailedException 535}. */
    private static String describe(Throwable error) {
        Throwable root = error;
        String code = "";
        while (root != null) {
            Matcher matcher = SMTP_CODE.matcher(String.valueOf(root.getMessage()));
            if (matcher.find()) {
                code = " " + matcher.group(1);
            }
            Throwable next = root instanceof MailSendException failed && failed.getMessageExceptions().length > 0
                    ? failed.getMessageExceptions()[0]
                    : root.getCause();
            if (next == null || next == root) {
                break;
            }
            root = next;
        }
        return root.getClass().getSimpleName() + code;
    }
}
