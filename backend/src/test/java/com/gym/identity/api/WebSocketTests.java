package com.gym.identity.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.gym.TestAccounts;
import com.gym.TestAccounts.Tokens;
import com.gym.TestcontainersConfiguration;
import com.gym.identity.TopicPermission;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;

/** {@code /ws} qua kết nối thật. Tự ghép khung STOMP để gửi được cả khung mà thư viện không cho gửi. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfiguration.class, WebSocketTests.Topics.class})
@Timeout(60)
class WebSocketTests {

    private static final String TOPIC = "/topic/thu";
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private SimpMessagingTemplate messages;

    private TestAccounts accounts;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc);
    }

    @AfterEach
    void cleanUp() {
        accounts.deleteAll();
    }

    @Test
    void adminNhanDuocTin() throws Exception {
        try (Client client = subscribed(login("ADMIN"))) {
            messages.convertAndSend(TOPIC, (Object) Map.of("so", 7));

            assertThat(client.next("MESSAGE")).contains("destination:" + TOPIC).contains("{\"so\":7}");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Authorization:Bearer hong\n", "Authorization:hong\n"})
    void khongCoTokenDungThiKhongKetNoiDuoc(String header) throws Exception {
        try (Client client = new Client()) {
            client.send("CONNECT\naccept-version:1.2\n" + header + "\n");

            client.expectRefusal("UNAUTHENTICATED");
        }
    }

    @Test
    void conMatKhauTamThiKhongKetNoiDuoc() throws Exception {
        Tokens admin = login("ADMIN");
        jdbc.update("UPDATE app_user SET must_change_password = true WHERE email = 'ws@gym.test'");
        try (Client client = new Client()) {
            client.connect(admin);

            client.expectRefusal("PASSWORD_CHANGE_REQUIRED");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"MEMBER", "TRAINER"})
    void thieuQuyenThiKhongNgheDuoc(String role) throws Exception {
        try (Client client = new Client()) {
            client.connect(login(role));
            client.next("CONNECTED");
            client.subscribe(TOPIC);

            client.expectRefusal("FORBIDDEN");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/topic/la", "/topic/*", "/topic/**", "/topic/thu/", "/user/queue/messages", "/queue/a"})
    void kenhKhongKhaiBaoThiKhongAiNgheDuoc(String destination) throws Exception {
        try (Client client = new Client()) {
            client.connect(login("ADMIN"));
            client.next("CONNECTED");
            client.subscribe(destination);

            client.expectRefusal("FORBIDDEN");
        }
    }

    @Test
    void chuaKetNoiMaNgheThiBiTuChoi() throws Exception {
        try (Client client = new Client()) {
            client.subscribe(TOPIC);

            // Spring tự chặn trước khi tới StompAuthorization.
            client.expectRefusal("");
        }
    }

    /** WebSocket chỉ để nhận: Admin cũng không tự gửi được tin giả lên kênh. */
    @ParameterizedTest
    @CsvSource({"SEND", "BEGIN", "ACK"})
    void khongGuiDuocGi(String command) throws Exception {
        Tokens admin = login("ADMIN");
        try (Client listener = subscribed(admin); Client sender = new Client()) {
            sender.connect(admin);
            sender.next("CONNECTED");
            sender.send(command + "\ndestination:" + TOPIC + "\nid:1\ntransaction:1\n\n" + (command.equals("SEND") ? "gia" : ""));

            sender.expectRefusal("FORBIDDEN");
            messages.convertAndSend(TOPIC, "that");
            assertThat(listener.next("MESSAGE")).contains("that").doesNotContain("gia");
        }
    }

    @Test
    void dangXuatThiKhongNhanThemTin() throws Exception {
        Tokens admin = login("ADMIN");
        try (Client client = subscribed(admin)) {
            HttpResponse<String> logout = HTTP.send(HttpRequest.newBuilder(uri("http", "/api/auth/logout"))
                    .header("Authorization", admin.bearer())
                    .POST(HttpRequest.BodyPublishers.noBody()).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(logout.statusCode()).isEqualTo(204);

            messages.convertAndSend(TOPIC, "bi-mat");

            client.expectRefusal("UNAUTHENTICATED");
            assertThat(client.frames).noneMatch(frame -> frame.contains("bi-mat"));
        }
    }

    @Test
    void biKhoaTaiKhoanThiKhongNhanThemTin() throws Exception {
        try (Client client = subscribed(login("ADMIN"))) {
            jdbc.update("UPDATE app_user SET status = 'LOCKED' WHERE email = 'ws@gym.test'");

            messages.convertAndSend(TOPIC, "bi-mat");

            client.expectRefusal("UNAUTHENTICATED");
            assertThat(client.frames).noneMatch(frame -> frame.contains("bi-mat"));
        }
    }

    /** Để hai bên biết đường truyền đã đứt, và để các chặng ở giữa không cắt kết nối im lặng. */
    @Test
    void mayChuGuiNhipTim() throws Exception {
        try (Client client = new Client()) {
            client.send("CONNECT\naccept-version:1.2\nheart-beat:10000,10000\nAuthorization:" + login("ADMIN").bearer()
                    + "\n\n");

            assertThat(client.next("CONNECTED")).contains("heart-beat:10000,10000");
        }
    }

    /** Next.js đổi {@code Host} nên {@code Origin} của trang luôn khác. */
    @Test
    void ketNoiDuocKhiOriginKhacHost() throws Exception {
        Tokens admin = login("ADMIN");
        try (Client client = new Client("http://phong-gym.example")) {
            client.connect(admin);

            client.next("CONNECTED");
        }
    }

    private Client subscribed(Tokens tokens) throws Exception {
        Client client = new Client();
        client.connect(tokens);
        client.next("CONNECTED");
        client.subscribe(TOPIC);
        // SUBSCRIBE được xử lý ở luồng khác và máy chủ không báo lại: gửi tin dò tới khi nhận được.
        await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(50)).until(() -> {
            messages.convertAndSend(TOPIC, "do");
            return client.frames.stream().anyMatch(frame -> frame.startsWith("MESSAGE"));
        });
        Thread.sleep(200);
        client.frames.clear();
        return client;
    }

    private Tokens login(String role) throws Exception {
        accounts.create(role, "ws@gym.test");
        HttpResponse<String> response = HTTP.send(HttpRequest.newBuilder(uri("http", "/api/auth/login"))
                .header("Content-Type", "application/json").header("X-Client-Type", "mobile")
                .POST(HttpRequest.BodyPublishers.ofString(TestAccounts.json(
                        Map.of("identifier", "ws@gym.test", "password", TestAccounts.PASSWORD)))).build(),
                HttpResponse.BodyHandlers.ofString());
        return new Tokens(
                JsonPath.read(response.body(), "$.accessToken"), JsonPath.read(response.body(), "$.refreshToken"));
    }

    private URI uri(String scheme, String path) {
        return URI.create(scheme + "://127.0.0.1:" + port + path);
    }

    private class Client implements AutoCloseable, WebSocket.Listener {

        final List<String> frames = new CopyOnWriteArrayList<>();
        private final StringBuilder partial = new StringBuilder();
        private final WebSocket socket;
        private volatile boolean closed;

        Client() throws Exception {
            this("http://127.0.0.1:" + port);
        }

        Client(String origin) throws Exception {
            socket = HTTP.newWebSocketBuilder().header("Origin", origin).subprotocols("v12.stomp")
                    .buildAsync(uri("ws", "/ws"), this).get(10, TimeUnit.SECONDS);
        }

        void connect(Tokens tokens) {
            send("CONNECT\naccept-version:1.2\nAuthorization:" + tokens.bearer() + "\n\n");
        }

        void subscribe(String destination) {
            send("SUBSCRIBE\nid:1\ndestination:" + destination + "\n\n");
        }

        void send(String frame) {
            socket.sendText(frame + "\0", true).join();
        }

        String next(String command) {
            await().atMost(Duration.ofSeconds(10))
                    .until(() -> frames.stream().anyMatch(frame -> frame.startsWith(command)));
            return frames.stream().filter(frame -> frame.startsWith(command)).findFirst().orElseThrow();
        }

        void expectRefusal(String code) {
            assertThat(next("ERROR")).contains("message:" + code);
            await().atMost(Duration.ofSeconds(10)).until(() -> closed);
        }

        @Override
        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
            partial.append(data);
            if (last) {
                frames.add(partial.toString());
                partial.setLength(0);
            }
            webSocket.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
            closed = true;
            return null;
        }

        @Override
        public void onError(WebSocket webSocket, Throwable error) {
            closed = true;
        }

        @Override
        public void close() {
            socket.abort();
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Topics {

        @Bean
        TopicPermission sampleTopic() {
            return new TopicPermission(TOPIC, "checkin:read:any");
        }
    }
}
