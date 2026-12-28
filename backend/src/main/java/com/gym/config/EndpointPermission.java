package com.gym.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Quyền để gọi một endpoint, đúng giá trị {@code x-permission} trong docs/04-api.yaml. Được kiểm tra trước khi đọc nội
 * dung yêu cầu. Endpoint không khai báo thì không ai gọi được.
 *
 * <p>Đây mới là lớp thứ nhất: service vẫn phải kiểm tra quyền sở hữu dữ liệu.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface EndpointPermission {

    /** Không cần đăng nhập. */
    String PUBLIC = "public";

    /** Đăng nhập là đủ. */
    String AUTH = "auth";

    /** VNPay gọi vào: không cần đăng nhập, controller phải tự kiểm chữ ký trước khi tin dữ liệu gửi kèm. */
    String GATEWAY = "gateway";

    /** {@link #PUBLIC}, {@link #AUTH}, {@link #GATEWAY}, {@code kiosk:checkin} hoặc mã trong bảng {@code permission}. */
    String value();

    /** Gọi được khi tài khoản còn dùng mật khẩu tạm. */
    boolean allowedWithTemporaryPassword() default false;
}
