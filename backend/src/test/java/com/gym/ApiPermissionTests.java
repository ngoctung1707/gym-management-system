package com.gym;

import static org.assertj.core.api.Assertions.assertThat;

import com.gym.config.EndpointPermission;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.Yaml;

/** Mọi endpoint đang có khai báo đúng {@code x-permission} của docs/04-api.yaml. Bật {@code demo} để có đủ endpoint. */
@SpringBootTest
@ActiveProfiles("demo")
@Import(TestcontainersConfiguration.class)
class ApiPermissionTests {

    @Autowired
    private RequestMappingHandlerMapping requestMappingHandlerMapping;

    @Test
    void quyenCuaMoiEndpointKhopTaiLieu() throws Exception {
        Map<String, String> actual = new TreeMap<>();
        Map<String, String> expected = new TreeMap<>();
        Map<String, Map<String, Map<String, Object>>> paths = paths();

        requestMappingHandlerMapping.getHandlerMethods().forEach((mapping, handler) -> {
            EndpointPermission permission = handler.getMethodAnnotation(EndpointPermission.class);
            for (String path : mapping.getPatternValues()) {
                if (path.equals("/error")) {
                    continue;
                }
                assertThat(path).startsWith("/api/");
                assertThat(mapping.getMethodsCondition().getMethods()).as(path).isNotEmpty();
                mapping.getMethodsCondition().getMethods().forEach(method -> {
                    String endpoint = method + " " + path;
                    actual.put(endpoint, permission == null ? "chưa khai báo" : permission.value());
                    Map<String, Object> operation = paths
                            .getOrDefault(path.substring("/api".length()), Map.of())
                            .getOrDefault(method.name().toLowerCase(), Map.of());
                    expected.put(endpoint, (String) operation.getOrDefault("x-permission", "không có trong tài liệu"));
                });
            }
        });

        assertThat(actual).isEqualTo(expected).hasSizeGreaterThanOrEqualTo(9);
        // Không cần đăng nhập, chỉ dựa vào chữ ký: thêm endpoint vào nhóm này phải sửa cả ở đây.
        assertThat(actual.entrySet().stream()
                        .filter(entry -> entry.getValue().equals(EndpointPermission.GATEWAY))
                        .map(Map.Entry::getKey))
                .containsExactly("GET /api/payments/vnpay/ipn");
    }

    private static Map<String, Map<String, Map<String, Object>>> paths() throws Exception {
        try (var reader = Files.newBufferedReader(Path.of("../docs/04-api.yaml"))) {
            Map<String, Map<String, Map<String, Map<String, Object>>>> api = new Yaml().load(reader);
            return api.get("paths");
        }
    }
}
