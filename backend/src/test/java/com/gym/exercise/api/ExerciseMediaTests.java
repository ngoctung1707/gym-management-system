package com.gym.exercise.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestAccounts;
import com.gym.TestcontainersConfiguration;
import com.gym.profile.FakeFaceService;
import com.jayway.jsonpath.JsonPath;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * {@code uploadExerciseMedia} và {@code getFile} trên Tomcat thật: giới hạn tệp nằm ở servlet nên MockMvc không đi qua.
 * Đường nhận video là servlet riêng, nên kiểm luôn rằng servlet chính không bị ảnh hưởng.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@Timeout(60)
class ExerciseMediaTests {

    private static final int MEGABYTE = 1024 * 1024;
    private static final byte[] JPEG = latin("\u00ff\u00d8\u00ff\u00e0 anh thu");
    private static final byte[] PNG = latin("\u0089PNG\r\n\u001a\n anh thu");
    private static final byte[] MP4 = latin("\0\0\0\u0018ftypisom video thu 0123456789");
    private static final String MEDIA = "/api/exercise-media";

    @TempDir
    private static Path tomcatDir;

    @TempDir
    private static Path storageDir;

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient client = HttpClient.newHttpClient();
    private TestAccounts accounts;
    private String trainer;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry properties) {
        properties.add("gym.face-service.url", () -> FakeFaceService.get().url());
        properties.add("server.tomcat.basedir", () -> tomcatDir.toString());
        properties.add("gym.storage.dir", () -> storageDir.toString());
    }

    @BeforeEach
    void setUp() throws Exception {
        accounts = new TestAccounts(jdbc);
        FakeFaceService.get().reset();
        accounts.create("TRAINER", "minh@gym.test");
        trainer = login("minh@gym.test");
    }

    @AfterEach
    void cleanUp() throws IOException {
        accounts.deleteAll();
        assertThat(filesIn(tomcatDir)).as("tệp tạm còn sót").isEmpty();
        for (Path file : filesIn(storageDir)) {
            Files.delete(file);
        }
    }

    @Test
    void nhanVideoDungMotTramMegabyteVaTuChoiKhiQua() throws Exception {
        HttpResponse<String> exact = upload(trainer, padded(MP4, 100 * MEGABYTE));
        assertThat(exact.statusCode()).as(exact.body()).isEqualTo(201);
        String path = JsonPath.read(exact.body(), "$.path");
        assertThat(path).matches("exercises/[0-9a-f-]{36}\\.mp4");
        assertThat(JsonPath.<String>read(exact.body(), "$.url")).isEqualTo("/api/files/" + path);
        assertThat(storageDir.resolve(path)).hasSize(100 * MEGABYTE);

        assertRejected(upload(trainer, padded(MP4, 100 * MEGABYTE + 1)), 422, "FILE_INVALID");
        assertRejected(upload(trainer, padded(MP4, 102 * MEGABYTE)), 422, "FILE_INVALID");
        assertThat(filesIn(storageDir)).hasSize(1);
    }

    @Test
    void anhToiDaNamMegabyte() throws Exception {
        for (byte[] image : List.of(JPEG, PNG)) {
            HttpResponse<String> exact = upload(trainer, padded(image, 5 * MEGABYTE));
            assertThat(exact.statusCode()).as(exact.body()).isEqualTo(201);
            assertRejected(upload(trainer, padded(image, 5 * MEGABYTE + 1)), 422, "FILE_INVALID");
        }
    }

    /** Tên {@code a.mp4} và loại khai báo là video nhưng nội dung là thứ khác. */
    @Test
    void khongTinTenTepVaLoaiDoNguoiGuiKhai() throws Exception {
        for (byte[] content : List.of(latin("<script>alert(1)</script>"), latin("GIF89a......"), new byte[0])) {
            assertRejected(upload(trainer, content), 422, "FILE_INVALID");
        }
        assertThat(JsonPath.<String>read(upload(trainer, JPEG).body(), "$.path")).endsWith(".jpg");
        assertThat(filesIn(storageDir)).hasSize(1);
    }

    @Test
    void thieuTepBaoDungTruong() throws Exception {
        HttpResponse<String> response = client.send(
                multipart(MEDIA, "khac", JPEG).header("Authorization", trainer).build(), BodyHandlers.ofString());
        assertRejected(response, 400, "VALIDATION_FAILED");
        assertThat(JsonPath.<String>read(response.body(), "$.fieldErrors[0].field")).isEqualTo("file");
    }

    /** Người gửi phải đọc được mã lỗi dù yêu cầu dài 100 MB: web dựa vào 401 để làm mới phiên rồi gửi lại. */
    @Test
    void khongCoQuyenThiBiChanTruocKhiNhanTep() throws Exception {
        accounts.create("MEMBER", "ha@gym.test");
        byte[] video = padded(MP4, 100 * MEGABYTE);

        assertRejected(client.send(multipart(MEDIA, "file", video).build(), BodyHandlers.ofString()),
                401, "UNAUTHENTICATED");
        assertThat(filesIn(tomcatDir)).isEmpty();
        assertRejected(upload("Bearer sai", video), 401, "UNAUTHENTICATED");
        assertRejected(upload(login("ha@gym.test"), video), 403, "FORBIDDEN");
        assertThat(filesIn(storageDir)).isEmpty();
    }

    @Test
    void duongDanGanGiongKhongLotQuaServletRieng() throws Exception {
        for (String path : List.of(MEDIA + "/", MEDIA + "/x", "/api//exercise-media")) {
            HttpResponse<String> response = client.send(
                    multipart(path, "file", JPEG).header("Authorization", trainer).build(), BodyHandlers.ofString());
            assertThat(response.statusCode()).as(path).isBetween(400, 499);
        }
        HttpResponse<String> get = get(MEDIA, trainer);
        assertThat(get.statusCode()).isEqualTo(404);
        assertThat(get.headers().firstValue("Content-Type")).hasValue("application/problem+json");
    }

    @Test
    void servletChinhKhongDoi() throws Exception {
        accounts.create("MEMBER", "ha@gym.test");
        jdbc.update("""
                INSERT INTO member(user_id, member_code, gender, date_of_birth, qr_secret)
                SELECT id, 'T1', 'FEMALE', '2000-01-01', 'q' FROM app_user WHERE email = 'ha@gym.test'""");
        String ha = login("ha@gym.test");

        HttpResponse<String> wrongPassword = client.send(json("/api/auth/login",
                "{\"identifier\":\"ha@gym.test\",\"password\":\"Sai-mat-khau-1\"}"), BodyHandlers.ofString());
        assertRejected(wrongPassword, 401, "INVALID_CREDENTIALS");
        assertRejected(get("/api/admin/trainers", ha), 403, "FORBIDDEN");
        assertRejected(get("/api/managed-exercises", ha), 403, "FORBIDDEN");
        byte[] tooLarge = padded(JPEG, 8 * MEGABYTE + 1);
        assertRejected(client.send(multipart("/api/me/face-data", "images", tooLarge)
                .header("Authorization", ha).build(), BodyHandlers.ofString()), 422, "FILE_INVALID");
        assertThat(filesIn(tomcatDir)).isEmpty();
    }

    @Test
    void xemTepKhongCanDangNhapVaTuaDuoc() throws Exception {
        String url = JsonPath.read(upload(trainer, MP4).body(), "$.url");

        HttpResponse<byte[]> whole = client.send(HttpRequest.newBuilder(uri(url)).build(), BodyHandlers.ofByteArray());
        assertThat(whole.statusCode()).isEqualTo(200);
        assertThat(whole.body()).isEqualTo(MP4);
        assertThat(whole.headers().firstValue("Content-Type")).hasValue("video/mp4");
        assertThat(whole.headers().firstValue("X-Content-Type-Options")).hasValue("nosniff");
        assertThat(whole.headers().firstValue("Accept-Ranges")).hasValue("bytes");
        assertThat(whole.headers().allValues("Cache-Control")).containsExactly("max-age=31536000, public, immutable");

        HttpResponse<byte[]> part = client.send(
                HttpRequest.newBuilder(uri(url)).header("Range", "bytes=4-7").build(), BodyHandlers.ofByteArray());
        assertThat(part.statusCode()).isEqualTo(206);
        assertThat(part.body()).isEqualTo(latin("ftyp"));
        assertThat(part.headers().firstValue("Content-Range")).hasValue("bytes 4-7/" + MP4.length);

        String image = JsonPath.read(upload(trainer, PNG).body(), "$.url");
        assertThat(get(image, null).headers().firstValue("Content-Type")).hasValue("image/png");
    }

    @Test
    void nhomTepKhacVaDuongDanLa() throws Exception {
        String name = "00000000-0000-0000-0000-000000000000.jpg";
        for (String folder : List.of("chat", "avatars")) {
            Files.createDirectories(storageDir.resolve(folder));
            Files.write(storageDir.resolve(folder).resolve(name), JPEG);
            assertRejected(get("/api/files/" + folder + "/" + name, null), 401, "UNAUTHENTICATED");
            assertRejected(get("/api/files/" + folder + "/" + name, trainer), 404, "NOT_FOUND");
        }
        assertRejected(get("/api/files/khac/" + name, null), 401, "UNAUTHENTICATED");
        for (String path : List.of(name, "a.jpg", "..%5Cchat%5C" + name, name + ".part")) {
            HttpResponse<String> response = get("/api/files/exercises/" + path, null);
            assertThat(response.statusCode()).as(path).isBetween(400, 404);
            assertThat(response.body()).doesNotContain("anh thu");
        }
        for (String path : List.of("..%2Fchat%2F" + name, "%2e%2e/chat/" + name)) {
            assertThat(get("/api/files/exercises/" + path, null).body()).doesNotContain("anh thu");
        }
    }

    private HttpResponse<String> upload(String bearer, byte[] content) throws Exception {
        return client.send(
                multipart(MEDIA, "file", content).header("Authorization", bearer).build(), BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String bearer) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(uri(path));
        if (bearer != null) {
            request.header("Authorization", bearer);
        }
        return client.send(request.build(), BodyHandlers.ofString());
    }

    private String login(String email) throws Exception {
        HttpResponse<String> response = client.send(json("/api/auth/login",
                "{\"identifier\":\"" + email + "\",\"password\":\"" + TestAccounts.PASSWORD + "\"}"),
                BodyHandlers.ofString());
        return "Bearer " + JsonPath.read(response.body(), "$.accessToken");
    }

    private HttpRequest json(String path, String body) {
        return HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                .POST(BodyPublishers.ofString(body)).build();
    }

    private HttpRequest.Builder multipart(String path, String field, byte[] file) {
        byte[] head = latin("--ranh-gioi\r\nContent-Disposition: form-data; name=\"" + field
                + "\"; filename=\"a.mp4\"\r\nContent-Type: video/mp4\r\n\r\n");
        return HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "multipart/form-data; boundary=ranh-gioi")
                .POST(BodyPublishers.ofByteArrays(List.of(head, file, latin("\r\n--ranh-gioi--\r\n"))));
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private static void assertRejected(HttpResponse<String> response, int status, String code) {
        assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(JsonPath.<String>read(response.body(), "$.code")).isEqualTo(code);
    }

    private static List<Path> filesIn(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(Files::isRegularFile).toList();
        }
    }

    private static byte[] padded(byte[] content, int size) {
        return Arrays.copyOf(content, size);
    }

    private static byte[] latin(String text) {
        return text.getBytes(StandardCharsets.ISO_8859_1);
    }
}
