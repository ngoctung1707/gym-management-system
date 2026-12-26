package com.gym.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

class ErrorCodeTests {

    @Test
    void khopXErrorCodesTrongTaiLieuApi() throws Exception {
        Map<String, Object> api;
        try (var reader = Files.newBufferedReader(Path.of("../docs/04-api.yaml"))) {
            api = new Yaml().load(reader);
        }
        Map<String, Map<String, Object>> code = Arrays.stream(ErrorCode.values())
                .collect(Collectors.toMap(Enum::name, c -> Map.of("status", c.status(), "message", c.message())));

        assertThat(code).isEqualTo(api.get("x-error-codes"));
    }

    @Test
    void loiChuyenTrangThaiChiNhanMa409() {
        assertThat(new IllegalStateTransitionException(ErrorCode.APPOINTMENT_STATE_CHANGED).code())
                .isEqualTo(ErrorCode.APPOINTMENT_STATE_CHANGED);
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new IllegalStateTransitionException(ErrorCode.NOT_FOUND));
    }
}
