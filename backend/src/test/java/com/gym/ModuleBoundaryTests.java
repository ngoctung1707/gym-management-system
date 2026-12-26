package com.gym;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static org.assertj.core.api.Assertions.assertThat;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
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
}
