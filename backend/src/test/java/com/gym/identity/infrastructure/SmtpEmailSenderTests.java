package com.gym.identity.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import com.gym.identity.domain.EmailDeliveryException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.MimeMessage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mail.MailSendException;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Nói chuyện với một máy chủ SMTP giả trên cổng ngẫu nhiên. Gửi trọn vẹn qua TLS thì thử ở nhóm {@code live}. */
@ExtendWith(OutputCaptureExtension.class)
@Timeout(20)
class SmtpEmailSenderTests {

    private static final String TO = "nguoi-nhan@example.com";
    private static final String PASSWORD = "mat-khau-smtp-gia";

    private final List<String> commands = Collections.synchronizedList(new ArrayList<>());
    private ServerSocket server;

    @AfterEach
    void stopServer() throws IOException {
        if (server != null) {
            server.close();
        }
    }

    @Test
    void khongCoStarttlsThiKhongGuiMatKhauHayThu() throws IOException {
        startServer(true);

        assertFails(sender(server.getLocalPort()));

        assertThat(commands).anyMatch(line -> line.startsWith("EHLO"))
                .noneMatch(line -> line.startsWith("AUTH") || line.startsWith("MAIL") || line.startsWith("DATA"));
    }

    @Test
    void mayChuTreoThiDungDungHan() throws IOException {
        startServer(false);
        long started = System.nanoTime();

        assertFails(sender(server.getLocalPort()));

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(5));
    }

    /** Máy chủ trả lời từng chút nên không bước nào quá hạn, nhưng cả lần gửi vẫn phải dừng. */
    @Test
    void coHanChungChoCaLanGui() throws IOException {
        startSlowServer();
        long started = System.nanoTime();
        SmtpEmailSender sender = new SmtpEmailSender("127.0.0.1", server.getLocalPort(), "gym", PASSWORD,
                "gym@example.com", Duration.ofSeconds(5), Duration.ofSeconds(1));

        assertFails(sender);

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(4));
    }

    /** Lớn hơn hạn chờ của ứng dụng mobile (30 giây) thì người dùng thấy lỗi mạng dù tài khoản đã tạo. */
    @Test
    void hanChungNhoHonHanChoCuaMobile() {
        assertThat(SmtpEmailSender.TOTAL_TIMEOUT).isLessThanOrEqualTo(Duration.ofSeconds(20));
    }

    @Test
    void khongLoNguoiNhanMatKhauNoiDungKhiLoi(CapturedOutput output) throws IOException {
        startServer(true);

        assertThatExceptionOfType(EmailDeliveryException.class)
                .isThrownBy(() -> sender(server.getLocalPort()).send(TO, "tieu-de-rieng", "noi-dung-rieng"))
                .satisfies(error -> assertThat(error).hasNoCause())
                .withMessageNotContaining(TO);
        assertThat(output).doesNotContain(TO, PASSWORD, "tieu-de-rieng", "noi-dung-rieng");
    }

    /** Máy chủ từ chối người nhận: câu báo lỗi thật có dạng này. */
    @Test
    void chiLayTenLoiVaMaSmtp() {
        MailSendException rejected = new MailSendException(Map.of(
                TO, new SendFailedException("Invalid Addresses", new IOException("550 5.1.1 <" + TO + "> User unknown"))));

        assertThat(SmtpEmailSender.failure(rejected)).hasNoCause()
                .hasMessage("Không gửi được email: IOException 550");
        assertThat(SmtpEmailSender.failure(new IOException("không có mã, cổng 1587")))
                .hasMessage("Không gửi được email: IOException");
    }

    @Test
    void tiengVietTrongTieuDeVaNoiDung() throws Exception {
        MimeMessage message = sender(587).compose(TO, "Mã xác thực của bạn", "Chào bạn, mã là 123456.");
        message.saveChanges();

        assertThat(message.getSubject()).isEqualTo("Mã xác thực của bạn");
        assertThat(message.getContent()).isEqualTo("Chào bạn, mã là 123456.");
        assertThat(message.getContentType()).isEqualToIgnoringCase("text/plain; charset=UTF-8");
        assertThat(message.getFrom()).extracting(Object::toString).containsExactly("gym@example.com");
        assertThat(message.getAllRecipients()).extracting(Object::toString).containsExactly(TO);
        // Mặc định Message-ID chứa tên máy tính.
        assertThat(message.getMessageID()).endsWith("@example.com>");
    }

    @Test
    void nhieuNguoiNhanHoacDiaChiHongBiTuChoi() {
        for (String to : List.of("a@example.com, b@example.com", "a@example.com\r\nBcc: b@example.com", "", "a b c")) {
            assertThatExceptionOfType(EmailDeliveryException.class).isThrownBy(() -> sender(1).send(to, "a", "b"));
        }
    }

    @Test
    void thieuCauHinhThiBaoDungTenBien() {
        assertThatExceptionOfType(EmailDeliveryException.class)
                .isThrownBy(() -> new SmtpEmailSender("", 587, "gym", "", "", Duration.ofSeconds(1), Duration.ofSeconds(2)).send(TO, "a", "b"))
                .withMessageContainingAll("MAIL_HOST", "MAIL_PASSWORD", "MAIL_FROM")
                .withMessageNotContaining("MAIL_USERNAME");
    }

    @Test
    void khongGuiKhiDangMoTransaction() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        try {
            assertThatIllegalStateException().isThrownBy(() -> sender(1).send(TO, "a", "b"));
        } finally {
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }

    private static void assertFails(SmtpEmailSender sender) {
        assertThatExceptionOfType(EmailDeliveryException.class).isThrownBy(() -> sender.send(TO, "a", "b"));
    }

    private static SmtpEmailSender sender(int port) {
        return new SmtpEmailSender("127.0.0.1", port, "gym", PASSWORD, "gym@example.com", Duration.ofSeconds(1),
                Duration.ofSeconds(4));
    }

    private void startSlowServer() throws IOException {
        server = new ServerSocket(0, 5, InetAddress.getLoopbackAddress());
        Thread.ofVirtual().start(() -> {
            try (Socket socket = server.accept()) {
                while (true) {
                    socket.getOutputStream().write("220-cho\r\n".getBytes(StandardCharsets.US_ASCII));
                    Thread.sleep(200);
                }
            } catch (IOException | InterruptedException e) {
                // Phía gửi đóng kết nối.
            }
        });
    }

    /** Không quảng bá STARTTLS. Khi {@code answer} là sai thì nhận kết nối rồi im lặng. */
    private void startServer(boolean answer) throws IOException {
        server = new ServerSocket(0, 5, InetAddress.getLoopbackAddress());
        Thread.ofVirtual().start(() -> {
            try (Socket socket = server.accept();
                    BufferedReader in = new BufferedReader(
                            new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    PrintStream out = new PrintStream(socket.getOutputStream(), true, StandardCharsets.UTF_8)) {
                if (answer) {
                    out.print("220 gia\r\n");
                }
                for (String line = in.readLine(); line != null; line = in.readLine()) {
                    commands.add(line);
                    if (answer) {
                        out.print(line.startsWith("EHLO") ? "250-gia\r\n250 AUTH PLAIN LOGIN\r\n" : "250 OK\r\n");
                    }
                }
            } catch (IOException e) {
                // Phía gửi đóng kết nối.
            }
        });
    }
}
