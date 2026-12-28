package com.gym;

import com.gym.identity.domain.EmailDeliveryException;
import com.gym.identity.domain.EmailSender;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Hộp thư giả, thay cho SMTP. */
public class RecordingEmailSender implements EmailSender {

    private static final Pattern CODE = Pattern.compile("(?<!\\d)\\d{6}(?!\\d)");

    private final List<Email> sent = new CopyOnWriteArrayList<>();
    private volatile boolean broken;
    private volatile Runnable whileSending = () -> { };

    @Override
    public void send(String to, String subject, String text) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new AssertionError("Gửi email khi đang mở transaction");
        }
        if (broken) {
            throw new EmailDeliveryException("Máy chủ thư giả đang hỏng");
        }
        sent.add(new Email(to, subject, text));
        whileSending.run();
    }

    public List<Email> sent() {
        return sent;
    }

    public void breakDown() {
        broken = true;
    }

    /** Việc xảy ra trong lúc thư đang được gửi. */
    public void whileSending(Runnable action) {
        whileSending = action;
    }

    public void repair() {
        broken = false;
    }

    public void reset() {
        broken = false;
        whileSending = () -> { };
        sent.clear();
    }

    /** Mã trong thư gần nhất. */
    public String lastCode() {
        Matcher matcher = CODE.matcher(sent.getLast().text());
        if (!matcher.find()) {
            throw new AssertionError("Thư không có mã 6 số");
        }
        return matcher.group();
    }

    public record Email(String to, String subject, String text) {
    }

    @TestConfiguration(proxyBeanMethods = false)
    public static class Configuration {

        @Bean
        @Primary
        RecordingEmailSender recordingEmailSender() {
            return new RecordingEmailSender();
        }
    }
}
