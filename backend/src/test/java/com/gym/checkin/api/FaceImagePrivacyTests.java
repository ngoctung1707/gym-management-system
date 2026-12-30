package com.gym.checkin.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestAccounts;
import com.gym.TestcontainersConfiguration;
import com.gym.config.SecretToken;
import com.gym.profile.FakeFaceService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Ảnh khuôn mặt không chạm đĩa, không vào log. Chạy Tomcat thật: MockMvc không ghi tệp tạm. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
@Timeout(60)
class FaceImagePrivacyTests {

    private static final int MAX_BYTES = 8 * 1024 * 1024;
    private static final String KIOSK_KEY = "khoa-kiosk-rieng-tu";
    private static final String BOUNDARY = "ranh-gioi-thu";

    @TempDir
    private static Path tomcatDir;

    private final FakeFaceService faceService = FakeFaceService.get();
    private final List<Path> filesDuringRequest = new CopyOnWriteArrayList<>();
    private final AtomicInteger calls = new AtomicInteger();

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private TestAccounts accounts;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry properties) {
        properties.add("gym.face-service.url", () -> FakeFaceService.get().url());
        properties.add("server.tomcat.basedir", () -> tomcatDir.toString());
    }

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc);
        faceService.reset();
        faceService.duringRequest(() -> {
            calls.incrementAndGet();
            filesDuringRequest.addAll(uploadedFiles());
        });
        jdbc.update("INSERT INTO kiosk_device(name, api_key_hash) VALUES ('Quầy', ?)", SecretToken.hash(KIOSK_KEY));
    }

    @AfterEach
    void cleanUp() {
        for (String table : List.of(
                "check_in_rejection", "kiosk_device", "face_data", "consent_record", "audit_log")) {
            jdbc.update("DELETE FROM " + table);
        }
        accounts.deleteAll();
    }

    @Test
    void anhLonNhatVanChiNamTrongBoNho(CapturedOutput output) throws Exception {
        long userId = accounts.create("MEMBER", "an@gym.test");
        jdbc.update("""
                INSERT INTO member(user_id, member_code, gender, date_of_birth, qr_secret)
                VALUES (?, 'T1', 'FEMALE', '2000-01-01', 'q')""", userId);
        byte[] image = padded(FakeFaceService.face("an"), MAX_BYTES);
        HttpResponse<String> login = send(HttpRequest.newBuilder(uri("/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"identifier\":\"an@gym.test\",\"password\":\"" + TestAccounts.PASSWORD + "\"}")));
        String token = com.jayway.jsonpath.JsonPath.read(login.body(), "$.accessToken");

        HttpResponse<String> enrolled = send(multipart("/api/me/face-data", "images", image, image, image)
                .header("Authorization", "Bearer " + token));
        HttpResponse<String> scanned = send(multipart("/api/kiosk/check-ins/face", "image", image)
                .header("X-Kiosk-Key", KIOSK_KEY));

        assertThat(enrolled.statusCode()).as(enrolled.body()).isEqualTo(201);
        assertThat(scanned.body()).contains("NO_MEMBERSHIP");
        assertThat(calls).hasValue(2);
        assertThat(filesDuringRequest).isEmpty();
        assertThat(uploadedFiles()).isEmpty();
        String encoded = java.util.Base64.getEncoder().encodeToString(Arrays.copyOf(image, 30));
        assertThat(output.getAll() + enrolled.body() + scanned.body())
                .doesNotContain(FakeFaceService.MARKER)
                .doesNotContain(encoded)
                .doesNotContainPattern("0\\.0, ?0\\.0, ?0\\.0")
                .doesNotContain("embedding");
    }

    /** Người gửi phải đọc được mã lỗi, không bị ngắt kết nối giữa chừng. */
    @Test
    void anhQuaLonBiTuChoi() throws Exception {
        byte[] tooLarge = padded(FakeFaceService.face("an"), MAX_BYTES + 1);

        HttpResponse<String> one = send(multipart("/api/kiosk/check-ins/face", "image", tooLarge)
                .header("X-Kiosk-Key", KIOSK_KEY));
        HttpResponse<String> four = send(multipart(
                "/api/kiosk/check-ins/face", "image", new byte[MAX_BYTES], new byte[MAX_BYTES], new byte[MAX_BYTES], new byte[2 * 1024 * 1024])
                .header("X-Kiosk-Key", KIOSK_KEY));

        for (HttpResponse<String> response : List.of(one, four)) {
            assertThat(response.statusCode()).isEqualTo(422);
            assertThat(response.body()).contains("FILE_INVALID");
        }
        assertThat(calls).hasValue(0);
        assertThat(uploadedFiles()).isEmpty();
    }

    private static List<Path> uploadedFiles() {
        try (Stream<Path> files = Files.walk(tomcatDir)) {
            return files.filter(Files::isRegularFile).toList();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] padded(byte[] content, int size) {
        byte[] padded = Arrays.copyOf(content, size);
        Arrays.fill(padded, content.length, size, (byte) ' ');
        return padded;
    }

    private HttpRequest.Builder multipart(String path, String field, byte[]... files) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        for (byte[] file : files) {
            body.write(("--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"" + field
                    + "\"; filename=\"a.jpg\"\r\nContent-Type: image/jpeg\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(file);
            body.write("\r\n".getBytes(StandardCharsets.UTF_8));
        }
        body.write(("--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"consentAccepted\"\r\n\r\ntrue\r\n--"
                + BOUNDARY + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY)
                .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()));
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return HttpClient.newHttpClient().send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
