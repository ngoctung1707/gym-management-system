package com.gym;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Bỏ người dùng mặc định của Spring Security: hệ thống tự quản lý tài khoản. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class GymApplication {

    public static void main(String[] args) {
        SpringApplication.run(GymApplication.class, args);
    }
}
