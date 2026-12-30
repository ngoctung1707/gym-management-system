package com.gym.job.infrastructure;

import com.gym.config.SecretToken;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Random;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dữ liệu trình diễn (07 mục 8), chỉ có ở cấu hình {@code demo}. Mọi ngày tính theo ngày chạy lần đầu; đã có dữ liệu
 * thì bỏ qua.
 *
 * <p>Ngoại lệ được duyệt cho riêng lớp này: ghi thẳng bằng SQL vào bảng của nhiều module, không qua {@code <Module>Api}
 * và entity (quy tắc 1, 4 trong CLAUDE.md), vì đây là lịch sử có sẵn chứ không phải thao tác nghiệp vụ. Dữ liệu do
 * thuật toán sinh ra (đánh giá thể trạng, kế hoạch, buổi tập, nhật ký tập) không tạo ở đây mà qua service thật, xem
 * {@link DemoBodyMetricSeeder}.
 */
@Component
@Profile("demo")
@Order(0)
class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    /** Có tài khoản này nghĩa là đã tạo xong, vì tất cả nằm trong một transaction. */
    private static final String MARKER_EMAIL = "minh@example.com";

    private static final String ONE_MONTH = "Gói 1 tháng";
    private static final String THREE_MONTHS = "Gói 3 tháng";
    private static final String THREE_MONTHS_WITH_TRAINER = "Gói 3 tháng + 8 buổi PT";
    private static final String SIX_MONTHS = "Gói 6 tháng";

    private static final int RANDOM_MEMBERS = 40;
    private static final long RANDOM_SEED = 20261226;

    /** Giờ đông khách xuất hiện nhiều lần. */
    private static final int[] CHECK_IN_HOURS = {6, 6, 7, 8, 10, 15, 17, 17, 18, 18, 18, 19, 19, 20};

    private static final String[] FAMILY_NAMES = {
        "Nguyễn", "Trần", "Lê", "Phạm", "Hoàng", "Phan", "Vũ", "Đặng", "Bùi", "Đỗ", "Hồ", "Dương"};
    private static final String[] MALE_NAMES = {
        "Văn Hùng", "Đức Anh", "Minh Tuấn", "Quốc Bảo", "Hoàng Long", "Thành Đạt", "Gia Huy", "Hữu Phước",
        "Trung Kiên", "Nhật Quang"};
    private static final String[] FEMALE_NAMES = {
        "Thị Hương", "Ngọc Ánh", "Thanh Trúc", "Mỹ Linh", "Bảo Ngọc", "Phương Thảo", "Khánh Vy", "Thùy Dung",
        "Hồng Nhung", "Kim Chi"};

    private final JdbcTemplate jdbc;
    private final Clock clock;
    private final String password;

    DemoDataSeeder(JdbcTemplate jdbc, Clock clock, @Value("${gym.demo.password}") String password) {
        this.jdbc = jdbc;
        this.clock = clock;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (password.isEmpty()) {
            log.warn("Không tạo dữ liệu demo: đặt DEMO_PASSWORD trong .env rồi khởi động lại");
            return;
        }
        if (jdbc.queryForObject("SELECT count(*) FROM app_user WHERE email = ?", Integer.class, MARKER_EMAIL) > 0) {
            return;
        }
        // Cùng giới hạn với PasswordPolicy của identity: BCrypt bỏ qua phần sau byte thứ 72.
        if (password.codePointCount(0, password.length()) < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("DEMO_PASSWORD trong .env phải từ 8 ký tự và không quá 72 byte");
        }
        new Seeding(LocalDate.now(clock), new BCryptPasswordEncoder().encode(password)).run();
        log.info("Đã tạo dữ liệu demo theo ngày {}", LocalDate.now(clock));
    }

    /** Một lần tạo dữ liệu. */
    private final class Seeding {

        private final LocalDate today;
        private final String passwordHash;
        private final long systemUserId = id("SELECT id FROM app_user WHERE email = 'system@gym.local'");
        private int memberNo;
        private int paymentNo;

        Seeding(LocalDate today, String passwordHash) {
            this.today = today;
            this.passwordHash = passwordHash;
        }

        void run() {
            long minh = trainer("Nguyễn Quang Minh", MARKER_EMAIL, "0900000001",
                    "Tăng cơ, giảm mỡ", "Huấn luyện viên cá nhân, theo sát người mới bắt đầu.", 6);
            long lan = trainer("Trần Ngọc Lan", "lan@example.com", "0900000002",
                    "Phục hồi, dẻo dai", "Huấn luyện viên cá nhân, chú trọng kỹ thuật và phục hồi.", 4);
            for (int day = 1; day <= 6; day++) {
                availability(minh, day, "06:00", "10:00");
                availability(minh, day, "16:00", "20:00");
            }
            for (int day = 1; day <= 5; day++) {
                availability(lan, day, "08:00", "12:00");
            }
            availability(lan, 6, "15:00", "21:00");

            namedMembers(minh);
            for (int i = 0; i < RANDOM_MEMBERS; i++) {
                randomMember(i);
            }
            pendingExercise("lan@example.com");
            jdbc.update("""
                    INSERT INTO promotion(code, discount_type, discount_value, min_duration_days, starts_on, ends_on,
                                          usage_limit)
                    VALUES ('DEMO10', 'PERCENT', 10, 90, ?, ?, 100)""", today.minusDays(7), today.plusDays(60));
        }

        private void namedMembers(long minh) {
            LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

            LocalDate haStart = monday.minusWeeks(3);
            long ha = adult("Nguyễn Thu Hà", "ha@example.com", "FEMALE", 28, haStart);
            Membership haPackage = membership(ha, THREE_MONTHS_WITH_TRAINER, haStart, null, "VNPAY");
            jdbc.update("UPDATE pt_session_balance SET used = 2 WHERE membership_id = ?", haPackage.id());
            assign(ha, minh, haPackage);
            checkInOn(ha, haPackage, Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY));

            long an = adult("Phạm An", "an@example.com", "MALE", 34, today.minusDays(3));
            Membership anPackage =
                    membership(an, THREE_MONTHS_WITH_TRAINER, today.minusDays(3), null, "VNPAY");
            assign(an, minh, anPackage);
            checkIn(an, anPackage, today.minusDays(2), LocalTime.of(18, 5));

            // Bốn buổi mỗi tuần, luôn có hôm nay.
            LocalDate khangStart = monday.minusWeeks(3);
            long khang = adult("Võ Khang", "khang@example.com", "MALE", 25, khangStart);
            Membership khangPackage = membership(khang, THREE_MONTHS, khangStart, null, "VNPAY");
            DayOfWeek day = today.getDayOfWeek();
            checkInOn(khang, khangPackage, Set.of(day, day.plus(1), day.plus(3), day.plus(4)));

            // Đủ 15 ngày mở cửa tính đến hết hôm qua.
            LocalDate namStart = today.minusDays(45);
            long nam = adult("Lê Nam", "nam@example.com", "MALE", 31, namStart);
            Membership namPackage = membership(nam, THREE_MONTHS_WITH_TRAINER, namStart, null, "CASH");
            assign(nam, minh, namPackage);
            for (int daysAgo = 44; daysAgo >= 16; daysAgo -= 4) {
                checkIn(nam, namPackage, today.minusDays(daysAgo), LocalTime.of(19, 10));
            }

            LocalDate maiStart = today.minusDays(24);
            long mai = adult("Đỗ Mai", "mai@example.com", "FEMALE", 26, maiStart);
            checkInOn(mai, membership(mai, ONE_MONTH, maiStart, null, "BANK_TRANSFER"),
                    Set.of(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY));

            LocalDate binhStart = today.minusDays(30);
            long binh = adult("Ngô Bình", "binh@example.com", "MALE", 40, binhStart);
            checkInOn(binh, membership(binh, ONE_MONTH, binhStart, null, "CASH"),
                    Set.of(DayOfWeek.MONDAY, DayOfWeek.THURSDAY));

            LocalDate khoaStart = today.minusDays(10);
            long khoa = minor("Bùi Khoa", today.minusYears(17).minusMonths(4), khoaStart);
            checkInOn(khoa, membership(khoa, THREE_MONTHS, khoaStart, null, "CASH"),
                    Set.of(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY));
        }

        /** Hạt giống cố định: cùng ngày chạy thì luôn ra cùng dữ liệu, trừ {@code qr_secret}. */
        private void randomMember(int index) {
            Random random = new Random(RANDOM_SEED + index);
            boolean male = random.nextBoolean();
            String name = pick(FAMILY_NAMES, random) + " " + pick(male ? MALE_NAMES : FEMALE_NAMES, random);
            LocalDate start = today.minusDays(5 + random.nextInt(85));
            long member = adult(name, "hoivien%02d@example.com".formatted(index + 1), male ? "MALE" : "FEMALE",
                    18 + random.nextInt(35), start);
            double checkInRate = 0.2 + random.nextDouble() * 0.4;

            Membership previous = null;
            while (start.isBefore(today)) {
                String packageName = pick(new String[] {ONE_MONTH, ONE_MONTH, THREE_MONTHS, SIX_MONTHS}, random);
                String method = pick(new String[] {"VNPAY", "VNPAY", "CASH", "BANK_TRANSFER"}, random);
                Membership current =
                        membership(member, packageName, start, previous == null ? null : previous.id(), method);
                for (LocalDate date = start; isPastDayOf(current, date); date = date.plusDays(1)) {
                    if (random.nextDouble() < checkInRate) {
                        int hour = CHECK_IN_HOURS[random.nextInt(CHECK_IN_HOURS.length)];
                        checkIn(member, current, date, LocalTime.of(hour, random.nextInt(60)));
                    }
                }
                if (random.nextInt(10) < 3) {
                    return;
                }
                previous = current;
                start = current.end().plusDays(1);
            }
        }

        private long trainer(
                String name, String email, String phone, String specialties, String bio, int experienceYears) {
            long user = user("TRAINER", name, email, phone, "ACTIVE", at(today.minusDays(180), LocalTime.of(9, 0)));
            return id("""
                    INSERT INTO trainer(user_id, bio, specialties, experience_years)
                    VALUES (?, ?, ?, ?) RETURNING id""", user, bio, specialties, experienceYears);
        }

        private void availability(long trainer, int dayOfWeek, String from, String to) {
            jdbc.update("""
                    INSERT INTO trainer_schedule(trainer_id, day_of_week, start_time, end_time)
                    VALUES (?, ?, ?, ?)""", trainer, dayOfWeek, LocalTime.parse(from), LocalTime.parse(to));
        }

        private long adult(String name, String email, String gender, int age, LocalDate joinedOn) {
            OffsetDateTime joinedAt = at(joinedOn, LocalTime.of(8, 30));
            String phone = "09000001%02d".formatted(memberNo + 1);
            long user = user("MEMBER", name, email, phone, "ACTIVE", joinedAt);
            return id("""
                    INSERT INTO member(user_id, member_code, gender, date_of_birth, qr_secret, created_at)
                    VALUES (?, ?, ?, ?, ?, ?) RETURNING id""",
                    user, nextMemberCode(), gender, today.minusYears(age).minusDays(40 + memberNo),
                    SecretToken.generate(), joinedAt);
        }

        /** Hội viên 16–17 tuổi: quầy đăng ký, không đăng nhập, người giám hộ đồng ý (BR-49). */
        private long minor(String name, LocalDate dateOfBirth, LocalDate joinedOn) {
            OffsetDateTime joinedAt = at(joinedOn, LocalTime.of(8, 30));
            long user = user("MEMBER", name, null, null, "NO_LOGIN", joinedAt);
            long member = id("""
                    INSERT INTO member(user_id, member_code, gender, date_of_birth, guardian_name, guardian_phone,
                                       guardian_relation, qr_secret, created_by_id, created_at)
                    VALUES (?, ?, 'MALE', ?, 'Bùi Văn Thành', '0900000199', 'Bố', ?, ?, ?) RETURNING id""",
                    user, nextMemberCode(), dateOfBirth, SecretToken.generate(), systemUserId, joinedAt);
            jdbc.update("""
                    INSERT INTO consent_record(member_id, type, granted_by, doc_version, granted_at)
                    VALUES (?, 'GUARDIAN', 'GUARDIAN', 'demo', ?)""", member, joinedAt);
            return member;
        }

        /** Khác dạng mã của hội viên thật để không bao giờ trùng. */
        private String nextMemberCode() {
            memberNo++;
            return "HVD%03d".formatted(memberNo);
        }

        private long user(
                String role, String name, String email, String phone, String status, OffsetDateTime createdAt) {
            return id("""
                    INSERT INTO app_user(role_id, full_name, email, phone, password_hash, status, created_at, updated_at)
                    SELECT id, ?, ?, ?, ?, ?, ?, ? FROM role WHERE code = ? RETURNING id""",
                    name, email, phone, status.equals("NO_LOGIN") ? null : passwordHash, status, createdAt, createdAt,
                    role);
        }

        /** Gói đã thanh toán đủ, bắt đầu từ {@code start}; quá ngày cuối thì {@code EXPIRED}. */
        private Membership membership(
                long member, String packageName, LocalDate start, Long previousId, String paymentMethod) {
            boolean atCounter = !paymentMethod.equals("VNPAY");
            OffsetDateTime createdAt = at(start, LocalTime.of(8, 45));
            OffsetDateTime paidAt = at(start, LocalTime.of(8, 50));
            Membership membership = jdbc.queryForObject("""
                    INSERT INTO membership(member_id, package_id, previous_id, status, price, start_date, end_date,
                                           activated_at, created_by_id, created_at)
                    SELECT ?, p.id, ?, CASE WHEN d.end_date < ? THEN 'EXPIRED' ELSE 'ACTIVE' END, p.price,
                           d.start_date, d.end_date, ?, ?, ?
                    FROM membership_package p
                    CROSS JOIN LATERAL (SELECT ?::date AS start_date, ?::date + p.duration_days - 1 AS end_date) d
                    WHERE p.name = ?
                    RETURNING id, start_date, end_date""",
                    (row, n) -> new Membership(
                            row.getLong("id"),
                            row.getObject("start_date", LocalDate.class),
                            row.getObject("end_date", LocalDate.class)),
                    member, previousId, today, paidAt, atCounter ? systemUserId : null, createdAt, start, start,
                    packageName);
            paymentNo++;
            jdbc.update("""
                    INSERT INTO payment(membership_id, transaction_ref, method, status, amount, gateway_transaction_no,
                                        recorded_by_id, paid_at, created_at)
                    SELECT id, ?, ?, 'SUCCESS', price, ?, ?, ?, ? FROM membership WHERE id = ?""",
                    "DEMO%04d".formatted(paymentNo), paymentMethod,
                    atCounter ? null : "DEMO%04d".formatted(paymentNo), atCounter ? systemUserId : null,
                    paidAt, createdAt, membership.id());
            jdbc.update("""
                    INSERT INTO pt_session_balance(membership_id, total)
                    SELECT m.id, p.pt_session_count FROM membership m JOIN membership_package p ON p.id = m.package_id
                    WHERE m.id = ? AND p.pt_session_count > 0""", membership.id());
            return membership;
        }

        private void assign(long member, long trainer, Membership membership) {
            jdbc.update("""
                    INSERT INTO trainer_assignment(member_id, trainer_id, membership_id, status, start_date, end_date,
                                                   assigned_by_id, created_at)
                    VALUES (?, ?, ?, 'ACTIVE', ?, ?, ?, ?)""",
                    member, trainer, membership.id(), membership.start(), membership.end(), systemUserId,
                    at(membership.start(), LocalTime.of(9, 0)));
        }

        /** Vào các thứ đã chọn, từ ngày bắt đầu gói tới hết hôm qua. */
        private void checkInOn(long member, Membership membership, Set<DayOfWeek> days) {
            for (LocalDate date = membership.start(); isPastDayOf(membership, date); date = date.plusDays(1)) {
                if (days.contains(date.getDayOfWeek())) {
                    checkIn(member, membership, date, LocalTime.of(18, date.getDayOfMonth()));
                }
            }
        }

        private boolean isPastDayOf(Membership membership, LocalDate date) {
            return date.isBefore(today) && !date.isAfter(membership.end());
        }

        private void checkIn(long member, Membership membership, LocalDate date, LocalTime time) {
            jdbc.update("""
                    INSERT INTO check_in(member_id, membership_id, method, checked_in_at, business_date)
                    VALUES (?, ?, 'FACE', ?, ?)""", member, membership.id(), at(date, time), date);
        }

        private void pendingExercise(String authorEmail) {
            OffsetDateTime submittedAt = at(today.minusDays(1), LocalTime.of(14, 0));
            long exercise = id("""
                    INSERT INTO exercise(name, name_vi, category, mechanic, difficulty, impact_level, measurement_type,
                                         per_side, instructions, status, created_by_id, submitted_at, created_at,
                                         updated_at)
                    SELECT 'Landmine Press', 'Đẩy thanh đòn một đầu cố định', 'STRENGTH', 'COMPOUND', 'INTERMEDIATE',
                           'LOW', 'REPS', true,
                           'Cố định một đầu thanh đòn, nắm đầu còn lại ngang vai. Siết bụng, đẩy thanh lên phía trước '
                           || 'tới khi tay gần thẳng rồi hạ chậm về vai.',
                           'PENDING_REVIEW', id, ?, ?, ? FROM app_user WHERE email = ? RETURNING id""",
                    submittedAt, submittedAt, submittedAt, authorEmail);
            jdbc.update("""
                    INSERT INTO exercise_muscle_group(exercise_id, muscle_group_id, role)
                    SELECT ?, id, CASE WHEN code = 'SHOULDERS' THEN 'PRIMARY' ELSE 'SECONDARY' END
                    FROM muscle_group WHERE code IN ('SHOULDERS', 'CHEST', 'TRICEPS')""", exercise);
            jdbc.update("INSERT INTO exercise_contraindication(exercise_id, body_region) VALUES (?, 'SHOULDER')",
                    exercise);
            jdbc.update("""
                    INSERT INTO exercise_equipment(exercise_id, equipment_id)
                    SELECT ?, id FROM equipment WHERE name = 'Thanh đòn và tạ đĩa'""", exercise);
        }

        private OffsetDateTime at(LocalDate date, LocalTime time) {
            return date.atTime(time).atZone(clock.getZone()).toOffsetDateTime();
        }

        private long id(String sql, Object... args) {
            return jdbc.queryForObject(sql, Long.class, args);
        }
    }

    private static String pick(String[] values, Random random) {
        return values[random.nextInt(values.length)];
    }

    private record Membership(long id, LocalDate start, LocalDate end) {
    }
}
