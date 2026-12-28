package com.gym;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.gym.config.RealTime;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget.CodeUnitAccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaConstructor;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import jakarta.persistence.Entity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Date;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.modulith.core.ApplicationModules;

/** Ranh giới module (01 mục 5) và phân lớp trong module (01 mục 6). */
class ModuleBoundaryTests {

    private static final List<String> MODULES = List.of(
            "config", "identity", "profile", "membership", "payment", "checkin", "body", "exercise",
            "appointment", "plan", "chat", "notification", "report", "landing", "job");

    private static final ApplicationModules APPLICATION = ApplicationModules.of(GymApplication.class);

    private static final JavaClasses CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("com.gym");

    /** Lớp mẫu vi phạm trong mã kiểm thử, chỉ để chứng minh quy tắc bắt được lỗi. */
    private static final JavaClasses VIOLATIONS = new ClassFileImporter().importPackages("com.gymtest");

    /** Ngoài danh sách này, mọi lớp dùng {@code Clock}. Thêm lớp mới phải có lý do ghi ở {@link RealTime}. */
    private static final Set<String> REAL_TIME_USERS = Set.of(
            "com.gym.config.application.ClockConfiguration",
            "com.gym.identity.application.AccessTokenService",
            "com.gym.identity.application.LoginLimiter",
            "com.gym.identity.application.OtpService",
            "com.gym.identity.application.SessionService",
            "com.gym.payment.application.PaymentReconciler",
            "com.gym.payment.infrastructure.VnpayGatewayAdapter");

    /** Gồm cả tham chiếu phương thức như {@code Instant::now}. */
    private static final ArchRule TIME_ONLY_FROM_CLOCK = noClasses()
            .that().doNotBelongToAnyOf(RealTime.class)
            .should().accessTargetWhere(DescribedPredicate.describe(
                    "đọc giờ hệ thống mà không qua Clock", ModuleBoundaryTests::readsSystemTime));

    private static final ArchRule REAL_TIME_ONLY_WHERE_LISTED = noClasses()
            .that().doNotBelongToAnyOf(RealTime.class)
            .and(DescribedPredicate.describe(
                    "không có trong danh sách được dùng RealTime", type -> !REAL_TIME_USERS.contains(type.getName())))
            .should().dependOnClassesThat().areAssignableTo(RealTime.class);

    private static final ArchRule API_DOES_NOT_USE_ENTITY = noClasses()
            .that().resideInAPackage("..api..")
            .should().dependOnClassesThat().areAnnotatedWith(Entity.class);

    @Test
    void duMuoiLamModuleVaBonLop() {
        assertThat(APPLICATION.stream().map(module -> module.getIdentifier().toString()))
                .containsExactlyInAnyOrderElementsOf(MODULES);
        for (String module : MODULES) {
            for (String layer : List.of("api", "application", "domain", "infrastructure")) {
                assertThat(Path.of("src/main/java/com/gym", module, layer)).satisfies(Files::isDirectory);
            }
        }
    }

    /** Không vòng, chỉ gọi module được khai báo, chỉ dùng lớp ở gói gốc của module khác. */
    @Test
    void moduleChiGoiNhauTheoSoDo() {
        APPLICATION.verify();
    }

    @ParameterizedTest(name = "{0} không phụ thuộc {1}")
    @CsvSource({
        "domain, api", "domain, application", "domain, infrastructure",
        "application, api", "application, infrastructure",
        "infrastructure, api", "infrastructure, application",
        "api, infrastructure"
    })
    void lopPhuThuocMotChieu(String from, String to) {
        noClasses()
                .that().resideInAPackage("com.gym.*." + from + "..")
                .should().dependOnClassesThat().resideInAPackage("com.gym.*." + to + "..")
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    /** Ngoại lệ duy nhất: interface repository kế thừa Spring Data. */
    @Test
    void domainKhongDungSpring() {
        DescribedPredicate<JavaClass> spring = resideInAPackage("org.springframework..");
        DescribedPredicate<JavaClass> springData =
                resideInAnyPackage("org.springframework.data..", "org.springframework.lang..");
        DescribedPredicate<JavaClass> repository = simpleNameEndingWith("Repository");

        noClasses()
                .that(resideInAPackage("com.gym.*.domain..").and(DescribedPredicate.not(repository)))
                .should().dependOnClassesThat(spring)
                .allowEmptyShould(true)
                .check(CLASSES);
        noClasses()
                .that(resideInAPackage("com.gym.*.domain..").and(repository))
                .should().dependOnClassesThat(spring.and(DescribedPredicate.not(springData)))
                .allowEmptyShould(true)
                .check(CLASSES);
    }

    @Test
    void chiLayGioQuaClock() {
        TIME_ONLY_FROM_CLOCK.check(CLASSES);
    }

    @Test
    void batDuocMoiCachLayGioKhongQuaClock() {
        assertThat(violationsOf(TIME_ONLY_FROM_CLOCK))
                .hasSize(7)
                .anyMatch(line -> line.contains("SystemTimeUser.systemClock()"))
                .anyMatch(line -> line.contains("SystemTimeUser.noArgument()"))
                .anyMatch(line -> line.contains("SystemTimeUser.zoneOnly()"))
                .anyMatch(line -> line.contains("SystemTimeUser.methodReference()"))
                .anyMatch(line -> line.contains("SystemTimeUser.newDate()"))
                .anyMatch(line -> line.contains("SystemTimeUser.newDateReference()"))
                .anyMatch(line -> line.contains("SystemTimeUser.currentTimeMillis()"));
    }

    @Test
    void chiLopTrongDanhSachDungGioThat() {
        REAL_TIME_ONLY_WHERE_LISTED.check(CLASSES);
        assertThat(REAL_TIME_USERS).allMatch(CLASSES::contain);
    }

    @Test
    void batDuocLopNgoaiDanhSachDungGioThat() {
        assertThat(violationsOf(REAL_TIME_ONLY_WHERE_LISTED))
                .anyMatch(line -> line.contains("RealTimeUser.now("));
    }

    @Test
    void apiKhongDungEntity() {
        API_DOES_NOT_USE_ENTITY.check(CLASSES);
    }

    @Test
    void batDuocApiTraEntity() {
        assertThat(violationsOf(API_DOES_NOT_USE_ENTITY))
                .anyMatch(line -> line.contains("EntityLeakController.one()"))
                .anyMatch(line -> line.contains("EntityLeakController.many()"));
    }

    private static List<String> violationsOf(ArchRule rule) {
        return rule.evaluate(VIOLATIONS).getFailureReport().getDetails();
    }

    private static boolean readsSystemTime(JavaAccess<?> access) {
        if (!(access.getTarget() instanceof CodeUnitAccessTarget target)) {
            return false;
        }
        JavaClass owner = target.getOwner();
        List<JavaClass> parameters = target.getRawParameterTypes();
        boolean nowWithoutClock = owner.getPackageName().startsWith("java.time")
                && target.getName().equals("now")
                && parameters.stream().noneMatch(type -> type.isEquivalentTo(Clock.class));
        boolean newDate = owner.isEquivalentTo(Date.class)
                && target.getName().equals(JavaConstructor.CONSTRUCTOR_NAME)
                && parameters.isEmpty();
        boolean currentTimeMillis = owner.isEquivalentTo(System.class) && target.getName().equals("currentTimeMillis");
        // Clock.system…, Clock.tick… tạo đồng hồ của máy; Clock.fixed, Clock.offset thì không.
        boolean systemClock = owner.isEquivalentTo(Clock.class)
                && (target.getName().startsWith("system") || target.getName().startsWith("tick"));
        return nowWithoutClock || newDate || currentTimeMillis || systemClock;
    }
}
