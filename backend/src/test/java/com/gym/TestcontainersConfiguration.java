package com.gym;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.yaml.snakeyaml.Yaml;

/** PostgreSQL thật cho kiểm thử, dùng đúng ảnh khai báo trong docker-compose.yml. Cần Docker đang chạy. */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    /** Dùng chung cho mọi context của một lượt kiểm thử; Testcontainers tự xóa khi JVM kết thúc. */
    private static final PostgreSQLContainer POSTGRES = new SharedPostgres();

    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }

    /** Spring Boot dừng container khi một context đóng ({@code @DirtiesContext}), làm mất CSDL của context khác. */
    private static final class SharedPostgres extends PostgreSQLContainer {

        SharedPostgres() {
            super(DockerImageName.parse(composeImage()).asCompatibleSubstituteFor("postgres"));
        }

        @Override
        public void stop() {
            // Cố ý bỏ trống.
        }
    }

    static String composeImage() {
        try (var reader = Files.newBufferedReader(Path.of("../docker-compose.yml"))) {
            Map<String, Map<String, Map<String, Object>>> compose = new Yaml().load(reader);
            return (String) compose.get("services").get("postgres").get("image");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
