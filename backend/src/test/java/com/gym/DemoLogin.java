package com.gym;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/** Đăng nhập bằng mật khẩu tùy ý, trả mã HTTP. */
public final class DemoLogin {

    private DemoLogin() {
    }

    public static int status(MockMvc mockMvc, String identifier, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TestAccounts.json(Map.of("identifier", identifier, "password", password))))
                .andReturn().getResponse().getStatus();
    }
}
