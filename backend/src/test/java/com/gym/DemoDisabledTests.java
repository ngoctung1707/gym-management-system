package com.gym;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Clock;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Cấu hình thường: không có đường nào đổi được giờ. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class DemoDisabledTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Test
    void baEndpointDemoTra404() throws Exception {
        assertNotFound(get("/api/demo/clock"));
        assertNotFound(put("/api/demo/clock").content("{\"now\": \"2030-01-01T00:30:00+07:00\"}"));
        assertNotFound(post("/api/demo/jobs/closeDay/run").content("{\"businessDate\": \"2030-01-01\"}"));
    }

    /** Đồng hồ của JDK, không phải bản chỉnh được. */
    @Test
    void clockLaGioThat() {
        assertThat(context.getBeansOfType(Clock.class).values())
                .containsExactly(Clock.system(ZoneId.of("Asia/Ho_Chi_Minh")));
    }

    private void assertNotFound(MockHttpServletRequestBuilder request) throws Exception {
        mockMvc.perform(request.contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType("application/problem+json"))
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
