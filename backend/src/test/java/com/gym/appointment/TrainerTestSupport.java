package com.gym.appointment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.gym.RecordingEmailSender;
import com.gym.TestAccounts;
import com.gym.membership.MembershipTestSupport;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

/** Phần chung của kiểm thử quản lý và phân công huấn luyện viên: hộp thư giả, ngày rảnh giả. */
@Import({RecordingEmailSender.Configuration.class, TrainerTestSupport.Configuration.class})
public abstract class TrainerTestSupport extends MembershipTestSupport {

    @Autowired
    protected RecordingEmailSender emails;

    @Autowired
    protected DeclaredAvailability availability;

    @Autowired
    protected TransactionTemplate transaction;

    protected String admin;

    @BeforeEach
    void prepareTrainers() throws Exception {
        emails.reset();
        availability.declared.clear();
        admin = admin();
    }

    /** Hội viên có gói kèm PT đang hiệu lực, bắt đầu hôm nay. */
    protected Person withTrainerPackage(String name) throws Exception {
        Person person = member(name);
        withSessions(membership(person, packageOf(30, 1_500_000, 8), "ACTIVE", TODAY, TODAY.plusDays(29)), 8);
        return person;
    }

    protected ResultActions assign(Person person, long trainerId) throws Exception {
        return assign(TestAccounts.json(Map.of("memberId", person.memberId(), "trainerId", trainerId)));
    }

    protected ResultActions assign(String body) throws Exception {
        return mockMvc.perform(post("/api/admin/assignments").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions lock(long trainerId) throws Exception {
        return mockMvc.perform(post("/api/admin/trainers/{id}/lock", trainerId).header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\": \"Nghỉ việc\"}"));
    }

    protected ResultActions unlock(long trainerId) throws Exception {
        return mockMvc.perform(
                post("/api/admin/trainers/{id}/unlock", trainerId).header("Authorization", admin));
    }

    protected ResultActions fetch(String path, String bearer) throws Exception {
        return mockMvc.perform(get(path).header("Authorization", bearer));
    }

    protected int activeAssignments() {
        return jdbc.queryForObject("SELECT count(*) FROM trainer_assignment WHERE status = 'ACTIVE'", Integer.class);
    }

    protected void awaitBlocked(int count) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (jdbc.queryForObject("SELECT count(*) FROM pg_locks WHERE NOT granted", Integer.class) < count) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Chưa đủ " + count + " yêu cầu chờ khóa");
            }
            Thread.onSpinWait();
        }
    }

    /** Đóng vai module {@code plan}, để đặt ngày rảnh mà không cần hồ sơ tập. */
    public static class DeclaredAvailability implements TrainingAvailability {

        public final Map<Long, Preference> declared = new ConcurrentHashMap<>();

        @Override
        public Map<Long, Preference> find(Collection<Long> memberIds) {
            return declared;
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Configuration {

        @Bean
        @Primary
        DeclaredAvailability declaredAvailability() {
            return new DeclaredAvailability();
        }
    }
}
