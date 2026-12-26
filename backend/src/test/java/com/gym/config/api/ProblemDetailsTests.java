package com.gym.config.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.jayway.jsonpath.JsonPath;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Không nạp Spring Security: phân quyền kiểm tra ở {@code EndpointAuthorizationTests}. */
@WebMvcTest(
        controllers = ProblemDetailsTests.SampleController.class,
        excludeAutoConfiguration = {ServletWebSecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class})
@Import(ProblemDetailsTests.SampleController.class)
@ExtendWith(OutputCaptureExtension.class)
class ProblemDetailsTests {

    private static final String SECRET = "bi-mat-noi-bo";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void duLieuSaiTra400KemTungTruong() throws Exception {
        expectProblem(postJson("{\"name\": \"\", \"date\": \"2026-12-26\"}"), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.title").value(ErrorCode.VALIDATION_FAILED.message()))
                .andExpect(jsonPath("$.fieldErrors.length()").value(1))
                .andExpect(jsonPath("$.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Hãy nhập tên"));
    }

    @Test
    void jsonSaiKieuChiRaTruongSai() throws Exception {
        expectProblem(postJson("{\"name\": \"A\", \"date\": \"" + SECRET + "\"}"), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("date"));
    }

    @Test
    void jsonHongTra400() throws Exception {
        expectProblem(postJson("{\"name\": " + SECRET), 400, "VALIDATION_FAILED");
    }

    @Test
    void thamSoSaiTra400() throws Exception {
        expectProblem(get("/mau/tham-so"), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
        expectProblem(get("/mau/tham-so?size=" + SECRET), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"));
        expectProblem(get("/mau/tham-so?size=0"), 400, "VALIDATION_FAILED")
                .andExpect(jsonPath("$.fieldErrors[0].field").value("size"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Tối thiểu 1"));
    }

    @Test
    void khongTimThayTra404() throws Exception {
        expectProblem(get("/khong-co"), 404, "NOT_FOUND");
        expectProblem(get("/mau/loi/not-found"), 404, "NOT_FOUND")
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void loiHttpKhongCoMaRiengDungMaGanNhat() throws Exception {
        expectProblem(get("/mau"), 404, "NOT_FOUND");
        expectProblem(post("/mau").contentType(MediaType.TEXT_PLAIN).content("x"), 400, "VALIDATION_FAILED");
        expectProblem(get("/mau/loi/ok").accept(MediaType.APPLICATION_PDF), 400, "VALIDATION_FAILED");
        expectProblem(get("/mau/loi/too-large"), 422, "FILE_INVALID");
    }

    @Test
    void loiNghiepVuGiuMaChiTietVaMeta() throws Exception {
        expectProblem(get("/mau/loi/business"), 409, "SLOT_TAKEN")
                .andExpect(jsonPath("$.detail").value("Chi tiết"))
                .andExpect(jsonPath("$.meta.slot").value(3));
    }

    @Test
    void loiBatNgoTra500KhongLoThongTinNoiBo(CapturedOutput output) throws Exception {
        String body = expectProblem(get("/mau/loi/unexpected"), 500, "INTERNAL_ERROR")
                .andExpect(jsonPath("$.title").value(ErrorCode.INTERNAL_ERROR.message()))
                .andExpect(jsonPath("$.detail").doesNotExist())
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("IllegalStateException", "com.gym");
        // Người vận hành dùng traceId trong phản hồi để tìm ra nguyên nhân trong log.
        String traceId = JsonPath.read(body, "$.traceId");
        assertThat(output.getOut().lines().filter(line -> line.contains("[" + traceId + "]")))
                .anyMatch(line -> line.contains("ERROR") && line.contains("INTERNAL_ERROR"));
        assertThat(output).contains(SECRET);
    }

    @Test
    void moiYeuCauMotTraceId() throws Exception {
        assertThat(traceId()).isNotEqualTo(traceId());
    }

    private String traceId() throws Exception {
        return JsonPath.read(
                mockMvc.perform(get("/khong-co")).andReturn().getResponse().getContentAsString(), "$.traceId");
    }

    private static MockHttpServletRequestBuilder postJson(String json) {
        return post("/mau").contentType(MediaType.APPLICATION_JSON).content(json);
    }

    private ResultActions expectProblem(MockHttpServletRequestBuilder request, int status, String code)
            throws Exception {
        ResultActions result = mockMvc.perform(request)
                .andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("urn:gym:error:" + code))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.traceId").value(matchesPattern("[0-9a-f]{32}")));
        assertThat(result.andReturn().getResponse().getContentAsString()).doesNotContain(SECRET);
        return result;
    }

    record SampleRequest(@NotBlank(message = "Hãy nhập tên") String name, LocalDate date) {
    }

    @RestController
    static class SampleController {

        @PostMapping("/mau")
        void create(@Valid @RequestBody SampleRequest request) {
        }

        @GetMapping("/mau/tham-so")
        void param(@RequestParam @Min(value = 1, message = "Tối thiểu 1") int size) {
        }

        @GetMapping("/mau/loi/{kind}")
        Map<String, String> fail(@PathVariable String kind) {
            switch (kind) {
                case "not-found" -> throw new BusinessException(ErrorCode.NOT_FOUND);
                case "business" ->
                    throw new BusinessException(ErrorCode.SLOT_TAKEN, "Chi tiết", Map.of("slot", 3));
                case "too-large" -> throw new MaxUploadSizeExceededException(1);
                case "unexpected" -> throw new IllegalStateException(SECRET);
                default -> {
                    return Map.of("kind", kind);
                }
            }
        }
    }
}
