package com.gym.membership;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.gym.AdjustableClock;
import com.gym.TestAccounts;
import com.gym.TestcontainersConfiguration;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/**
 * Phần chung của kiểm thử gói tập; mọi lớp con dùng chung một context. Dữ liệu được lưu thật nên phải tự dọn.
 *
 * <p>Hôm nay là 04/03/2030: context khác chạy tác vụ theo giờ thật thì không đụng tới dữ liệu ở đây.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import({
    TestcontainersConfiguration.class,
    AdjustableClock.Configuration.class,
    MembershipTestSupport.Configuration.class
})
public abstract class MembershipTestSupport {

    protected static final LocalDate TODAY = LocalDate.of(2030, 3, 4);

    /** Để dọn đúng gói do kiểm thử tạo. */
    protected static final String PACKAGE_NAME = "Gói thử";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected AdjustableClock clock;

    @Autowired
    protected RecordedEvents events;

    /** Tác vụ định kỳ không tự chạy, kiểm thử gọi khi cần. */
    @MockitoBean
    TaskScheduler taskScheduler;

    protected TestAccounts accounts;

    @BeforeEach
    void setUp() {
        accounts = new TestAccounts(jdbc);
        clock.set(TODAY + "T09:00:00");
        events.reset();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("DELETE FROM job_run");
        jdbc.update("DELETE FROM audit_log");
        jdbc.update("DELETE FROM trainer_assignment");
        jdbc.update("DELETE FROM trainer_schedule");
        jdbc.update("DELETE FROM pt_session_balance");
        jdbc.update("DELETE FROM membership");
        jdbc.update("DELETE FROM membership_package WHERE name LIKE ?", PACKAGE_NAME + "%");
        accounts.deleteAll();
    }

    /** Hội viên mới, email {@code <name>@gym.test}. */
    protected Person member(String name) throws Exception {
        long userId = accounts.create("MEMBER", name + "@gym.test");
        long memberId = jdbc.queryForObject("""
                INSERT INTO member(user_id, member_code, gender, date_of_birth, qr_secret)
                VALUES (?, ?, 'FEMALE', '2000-01-01', ?) RETURNING id""", Long.class, userId, "T" + userId, "qr" + userId);
        return new Person(userId, memberId, accounts.bearer(mockMvc, name + "@gym.test"));
    }

    protected String admin() throws Exception {
        accounts.create("ADMIN", "admin@gym.test");
        return accounts.bearer(mockMvc, "admin@gym.test");
    }

    protected long packageOf(int days, long price, int ptSessions) {
        return jdbc.queryForObject("""
                INSERT INTO membership_package(name, duration_days, price, pt_session_count, max_freeze_days, status)
                VALUES (?, ?, ?, ?, 0, 'ACTIVE') RETURNING id""", Long.class, PACKAGE_NAME, days, price, ptSessions);
    }

    /** Ghi thẳng một gói đã có trạng thái. */
    protected long membership(Person person, long packageId, String status, LocalDate start, LocalDate end) {
        return jdbc.queryForObject("""
                INSERT INTO membership(member_id, package_id, status, price, start_date, end_date, payment_deadline, created_at)
                VALUES (?, ?, ?, 1000000, ?, ?, ?::timestamptz, ?::timestamptz) RETURNING id""",
                Long.class, person.memberId(), packageId, status, start, end,
                TODAY + "T09:15:00+07:00", TODAY + "T09:00:00+07:00");
    }

    /** Số buổi PT giữ lúc đăng ký: có dòng này thì gói mới là gói kèm PT. */
    protected long withSessions(long membershipId, int sessions) {
        jdbc.update("INSERT INTO pt_session_balance(membership_id, total) VALUES (?, ?)", membershipId, sessions);
        return membershipId;
    }

    /** Huấn luyện viên đang hoạt động, email {@code <name>@gym.test}, họ tên là {@code name}. Trả về {@code trainer.id}. */
    protected long trainer(String name, int maxMembers) {
        long userId = accounts.create("TRAINER", name + "@gym.test");
        jdbc.update("UPDATE app_user SET full_name = ? WHERE id = ?", name, userId);
        return jdbc.queryForObject("INSERT INTO trainer(user_id, max_members) VALUES (?, ?) RETURNING id",
                Long.class, userId, maxMembers);
    }

    protected void lockAccount(String name) {
        jdbc.update("UPDATE app_user SET status = 'LOCKED' WHERE email = ?", name + "@gym.test");
    }

    /** Ghi thẳng một phân công {@code ACTIVE} theo thời hạn của gói. */
    protected long assignment(Person person, long trainerId, long membershipId) {
        return jdbc.queryForObject("""
                INSERT INTO trainer_assignment(member_id, trainer_id, membership_id, status, start_date, end_date,
                                               assigned_by_id, created_at)
                SELECT member_id, ?, id, 'ACTIVE', start_date, end_date, ?, created_at FROM membership WHERE id = ?
                RETURNING id""", Long.class, trainerId, person.userId(), membershipId);
    }

    protected String assignmentStatus(long assignmentId) {
        return jdbc.queryForObject("SELECT status FROM trainer_assignment WHERE id = ?", String.class, assignmentId);
    }

    protected String statusOf(long membershipId) {
        return jdbc.queryForObject("SELECT status FROM membership WHERE id = ?", String.class, membershipId);
    }

    /** {@code [ngày bắt đầu, ngày cuối]}. */
    protected List<LocalDate> datesOf(long membershipId) {
        return jdbc.queryForObject("SELECT start_date, end_date FROM membership WHERE id = ?",
                (row, i) -> List.of(row.getObject(1, LocalDate.class), row.getObject(2, LocalDate.class)), membershipId);
    }

    protected ResultActions register(Person person, long packageId) throws Exception {
        return mockMvc.perform(post("/api/me/memberships").header("Authorization", person.bearer())
                .contentType(MediaType.APPLICATION_JSON).content(TestAccounts.json(Map.of("packageId", packageId))));
    }

    protected ResultActions cancel(Person person, long membershipId) throws Exception {
        return mockMvc.perform(post("/api/me/memberships/{id}/cancel", membershipId)
                .header("Authorization", person.bearer()));
    }

    protected ResultActions current(Person person) throws Exception {
        return mockMvc.perform(get("/api/me/memberships/current").header("Authorization", person.bearer()));
    }

    protected static long idOf(ResultActions result) throws Exception {
        return JsonPath.<Number>read(result.andReturn().getResponse().getContentAsString(), "$.id").longValue();
    }

    /** Chạy cùng lúc; kết quả theo đúng thứ tự truyền vào, lỗi của việc nào thì ném ra. */
    @SafeVarargs
    protected static <T> List<T> together(Callable<? extends T>... tasks) throws Exception {
        CyclicBarrier barrier = new CyclicBarrier(tasks.length);
        ExecutorService pool = Executors.newFixedThreadPool(tasks.length);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<? extends T> task : tasks) {
                futures.add(pool.submit(() -> {
                    barrier.await(10, TimeUnit.SECONDS);
                    return task.call();
                }));
            }
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get(30, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }

    protected record Person(long userId, long memberId, String bearer) {
    }

    /** Ghi lại sự kiện của module, đóng vai module nghe. */
    public static class RecordedEvents {

        private final List<Object> all = new CopyOnWriteArrayList<>();
        private final Set<Long> failingMembers = ConcurrentHashMap.newKeySet();

        /** Từ giờ người nghe ném lỗi khi gói của hội viên này đổi trạng thái. */
        public void failFor(long memberId) {
            failingMembers.add(memberId);
        }

        public void reset() {
            all.clear();
            failingMembers.clear();
        }

        public List<Object> all() {
            return all;
        }

        @EventListener
        void on(MembershipActivated event) {
            record(event.memberId(), event);
        }

        @EventListener
        void on(MembershipEnded event) {
            record(event.memberId(), event);
        }

        private void record(long memberId, Object event) {
            if (failingMembers.contains(memberId)) {
                throw new IllegalStateException("Người nghe lỗi");
            }
            all.add(event);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuration {

        @Bean
        RecordedEvents recordedEvents() {
            return new RecordedEvents();
        }
    }
}
