package com.gym.exercise.api;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;

/**
 * Đường nhận video 100 MB. Giới hạn tệp thuộc về servlet, còn servlet chính phải giữ mọi tệp trong bộ nhớ và chặn ở 8 MB
 * vì ảnh khuôn mặt không được chạm đĩa ({@code spring.servlet.multipart}).
 *
 * <p>Servlet này chỉ nhận đúng một đường dẫn, dùng chung controller, bộ lọc bảo mật và mẫu lỗi với servlet chính.
 */
@Configuration(proxyBeanMethods = false)
class ExerciseMediaServletConfiguration {

    static final String PATH = "/api/exercise-media";

    private static final long MEGABYTE = 1024L * 1024L;

    @Bean
    ServletRegistrationBean<DispatcherServlet> exerciseMediaServlet(WebApplicationContext context) {
        ServletRegistrationBean<DispatcherServlet> registration =
                new ServletRegistrationBean<>(new DispatcherServlet(context), PATH);
        registration.setName("exerciseMediaServlet");
        // Tệp tạm nằm trong thư mục làm việc của Tomcat và bị xóa khi xong yêu cầu. Thêm 1 MB cho phần bao ngoài.
        registration.setMultipartConfig(new MultipartConfigElement("", 100 * MEGABYTE, 101 * MEGABYTE, 0));
        return registration;
    }
}
