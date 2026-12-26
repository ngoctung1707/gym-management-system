package com.gym.identity.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.TestAccounts.Tokens;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.support.TransactionTemplate;

class ConcurrentSessionTests extends AuthApiTests {

    private static final String EMAIL = "dong-thoi@gym.test";
    private static final String NEW_PASSWORD = "Mat-khau-moi-2";

    @Autowired
    private TransactionTemplate transaction;

    @Test
    void haiYeuCauLamMoiCungLucDeuConPhien() throws Exception {
        accounts.create("MEMBER", EMAIL);
        for (int round = 0; round < 10; round++) {
            Tokens tokens = accounts.login(mockMvc, EMAIL);

            List<MockHttpServletResponse> responses = inParallel(2,
                    () -> refreshByCookie(tokens.refreshToken()).andReturn().getResponse());

            assertThat(responses).extracting(MockHttpServletResponse::getStatus).containsOnly(200);
            for (MockHttpServletResponse response : responses) {
                assertThat(refreshByCookie(response.getCookie("refresh_token").getValue())
                        .andReturn().getResponse().getStatus()).isEqualTo(200);
            }
        }
    }

    @Test
    void doMatKhauCungLucKhongVuotDuocGioiHan() throws Exception {
        accounts.create("MEMBER", EMAIL);

        List<MockHttpServletResponse> responses =
                inParallel(12, () -> login(EMAIL, "sai-mat-khau").andReturn().getResponse());

        assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                .containsOnly(401, 429)
                .filteredOn(status -> status == 401).hasSize(5);
    }

    @Test
    void doMatKhauHienTaiCungLucKhongVuotDuocGioiHan() throws Exception {
        accounts.create("MEMBER", EMAIL);
        String bearer = accounts.bearer(mockMvc, EMAIL);

        List<MockHttpServletResponse> responses = inParallel(12,
                () -> changePassword(bearer, "sai-mat-khau", NEW_PASSWORD).andReturn().getResponse());

        assertThat(responses).extracting(MockHttpServletResponse::getStatus)
                .containsOnly(422, 429)
                .filteredOn(status -> status == 422).hasSize(5);
    }

    /** Làm mới chạy trước hay sau thì chuỗi cũ cũng không còn token nào hiệu lực. */
    @Test
    void lamMoiCungLucVoiDoiMatKhauKhongSotToken() throws Exception {
        long userId = accounts.create("MEMBER", EMAIL);
        String current = PASSWORD;
        for (int round = 0; round < 10; round++) {
            Tokens tokens = login(current);
            String oldFamily = liveFamilies(userId).getLast();
            String from = current;
            String to = round % 2 == 0 ? NEW_PASSWORD : PASSWORD;

            List<MockHttpServletResponse> responses;
            try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
                CyclicBarrier start = new CyclicBarrier(2);
                Future<MockHttpServletResponse> refresh = executor.submit(() -> {
                    start.await();
                    return refreshByBody(tokens.refreshToken()).andReturn().getResponse();
                });
                Future<MockHttpServletResponse> change = executor.submit(() -> {
                    start.await();
                    return changePassword(tokens.bearer(), from, to).andReturn().getResponse();
                });
                responses = List.of(refresh.get(), change.get());
            }

            assertOnlyNewSessionLeft(userId, oldFamily, responses.get(0), responses.get(1));
            current = to;
        }
    }

    /**
     * Giữ khóa dòng tài khoản: cả hai yêu cầu phải cùng đứng chờ. {@code FOR NO KEY UPDATE} không chặn khóa ngoại của
     * {@code refresh_token}, nên yêu cầu nào quên khóa dòng tài khoản sẽ chạy qua và bị phát hiện.
     */
    @Test
    void lamMoiVaDoiMatKhauCungKhoaDongTaiKhoan() throws Exception {
        long userId = accounts.create("MEMBER", EMAIL);
        Tokens tokens = login(PASSWORD);
        String oldFamily = liveFamilies(userId).getLast();

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            List<Future<MockHttpServletResponse>> futures = transaction.execute(tx -> {
                lockUser(userId);
                var refresh = executor.submit(
                        () -> refreshByBody(tokens.refreshToken()).andReturn().getResponse());
                var change = executor.submit(
                        () -> changePassword(tokens.bearer(), PASSWORD, NEW_PASSWORD).andReturn().getResponse());
                awaitBlocked(2);
                return List.of(refresh, change);
            });

            assertOnlyNewSessionLeft(userId, oldFamily,
                    futures.get(0).get(10, TimeUnit.SECONDS), futures.get(1).get(10, TimeUnit.SECONDS));
        }
    }

    /** Yêu cầu đã qua bộ lọc nhưng phiên bị đóng trong lúc chờ khóa: không được cấp phiên mới. */
    @Test
    void phienBiDongTrongLucChoThiKhongDoiDuocMatKhau() throws Exception {
        long userId = accounts.create("MEMBER", EMAIL);
        Tokens tokens = login(PASSWORD);

        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<MockHttpServletResponse> change = transaction.execute(tx -> {
                lockUser(userId);
                var waiting = executor.submit(
                        () -> changePassword(tokens.bearer(), PASSWORD, NEW_PASSWORD).andReturn().getResponse());
                awaitBlocked(1);
                jdbc.update("UPDATE refresh_token SET revoked_at = now() WHERE user_id = ?", userId);
                return waiting;
            });

            MockHttpServletResponse response = change.get(10, TimeUnit.SECONDS);
            assertThat(response.getStatus()).isEqualTo(401);
            assertThat(response.getContentAsString()).contains("UNAUTHENTICATED");
        }
        assertThat(liveFamilies(userId)).isEmpty();
        login(EMAIL, PASSWORD).andExpect(status().isOk());
    }

    private void assertOnlyNewSessionLeft(
            long userId, String oldFamily, MockHttpServletResponse refresh, MockHttpServletResponse change)
            throws Exception {
        assertThat(change.getStatus()).isEqualTo(200);
        assertThat(refresh.getStatus()).isIn(200, 401);
        assertThat(liveFamilies(userId)).hasSize(1).doesNotContain(oldFamily);
        if (refresh.getStatus() == 200) {
            String body = refresh.getContentAsString();
            assertThat(refreshByBody(JsonPath.read(body, "$.refreshToken")).andReturn().getResponse().getStatus())
                    .isEqualTo(401);
            assertThat(me("Bearer " + JsonPath.read(body, "$.accessToken")).andReturn().getResponse().getStatus())
                    .isEqualTo(401);
        }
        assertThat(refreshByCookie(change.getCookie("refresh_token").getValue())
                .andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    private Tokens login(String password) throws Exception {
        String body = mockMvc.perform(loginRequest(EMAIL, password).header("X-Client-Type", "mobile"))
                .andReturn().getResponse().getContentAsString();
        return new Tokens(JsonPath.read(body, "$.accessToken"), JsonPath.read(body, "$.refreshToken"));
    }

    /** Mỗi token còn hiệu lực một dòng, mới nhất ở cuối. */
    private List<String> liveFamilies(long userId) {
        return jdbc.queryForList(
                "SELECT family_id::text FROM refresh_token WHERE user_id = ? AND revoked_at IS NULL ORDER BY id",
                String.class, userId);
    }

    private void lockUser(long userId) {
        jdbc.queryForList("SELECT id FROM app_user WHERE id = ? FOR NO KEY UPDATE", userId);
    }

    private void awaitBlocked(int count) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (jdbc.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) < count) {
            assertThat(System.nanoTime()).as("chưa đủ " + count + " yêu cầu chờ khóa").isLessThan(deadline);
            Thread.onSpinWait();
        }
    }

    private static <T> List<T> inParallel(int count, Callable<T> action) throws Exception {
        CyclicBarrier start = new CyclicBarrier(count);
        try (ExecutorService executor = Executors.newFixedThreadPool(count)) {
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return action.call();
                }));
            }
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}
