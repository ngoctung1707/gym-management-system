package com.gym.identity.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.TestAccounts.Tokens;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

class ConcurrentSessionTests extends AuthApiTests {

    private static final String EMAIL = "dong-thoi@gym.test";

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
