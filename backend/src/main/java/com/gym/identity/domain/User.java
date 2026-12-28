package com.gym.identity.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "app_user")
public class User {

    /** Tác giả của dữ liệu khởi tạo (V3). Không bao giờ đăng nhập được, dù trạng thái và mật khẩu là gì. */
    public static final String SYSTEM_EMAIL = "system@gym.local";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id")
    private Role role;

    private String fullName;
    private String email;
    private String phone;
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private UserStatus status;

    private boolean mustChangePassword;
    private Instant lastLoginAt;
    private Instant createdAt;
    private Instant updatedAt;

    protected User() {
    }

    /** Admin đầu tiên, tạo từ biến môi trường: phải đổi mật khẩu ở lần đăng nhập đầu. */
    public static User firstAdmin(Role role, String fullName, String email, String passwordHash, Instant now) {
        User user = new User();
        user.role = role;
        user.fullName = fullName;
        user.email = email;
        user.passwordHash = passwordHash;
        user.status = UserStatus.ACTIVE;
        user.mustChangePassword = true;
        user.createdAt = now;
        user.updatedAt = now;
        return user;
    }

    /** Member tự đăng ký trên ứng dụng, chưa đăng nhập được cho tới khi xác thực email. */
    public static User selfRegistered(
            Role role, String fullName, String email, String phone, String passwordHash, Instant now) {
        User user = new User();
        user.role = role;
        user.fullName = fullName;
        user.email = email;
        user.phone = phone;
        user.passwordHash = passwordHash;
        user.status = UserStatus.PENDING_VERIFICATION;
        user.createdAt = now;
        user.updatedAt = now;
        return user;
    }

    /** Huấn luyện viên do Admin tạo: mật khẩu tạm gửi qua email, phải đổi ở lần đăng nhập đầu. */
    public static User trainer(
            Role role, String fullName, String email, String phone, String passwordHash, Instant now) {
        User user = new User();
        user.role = role;
        user.fullName = fullName;
        user.email = email;
        user.phone = phone;
        user.passwordHash = passwordHash;
        user.status = UserStatus.ACTIVE;
        user.mustChangePassword = true;
        user.createdAt = now;
        user.updatedAt = now;
        return user;
    }

    public boolean canLogin() {
        return status == UserStatus.ACTIVE && hasUsablePassword();
    }

    /** Hội viên 16–17 tuổi không có mật khẩu (BR-49). */
    public boolean hasUsablePassword() {
        return passwordHash != null && !SYSTEM_EMAIL.equalsIgnoreCase(email);
    }

    public void verifyEmail(Instant now) {
        if (status != UserStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("Tài khoản không chờ xác thực");
        }
        status = UserStatus.ACTIVE;
        updatedAt = now;
    }

    public void recordLogin(Instant now) {
        lastLoginAt = now;
    }

    public void changePassword(String newPasswordHash, Instant now) {
        passwordHash = newPasswordHash;
        mustChangePassword = false;
        updatedAt = now;
    }

    /** Mật khẩu do hệ thống đặt, chủ tài khoản phải đổi ở lần đăng nhập kế tiếp. */
    public void resetPassword(String temporaryPasswordHash, Instant now) {
        passwordHash = temporaryPasswordHash;
        mustChangePassword = true;
        updatedAt = now;
    }

    public void updateDetails(String newFullName, String newEmail, String newPhone, Instant now) {
        fullName = newFullName;
        email = newEmail;
        phone = newPhone;
        updatedAt = now;
    }

    /** Trả {@code false} khi đã khóa từ trước. */
    public boolean lock(Instant now) {
        return move(UserStatus.ACTIVE, UserStatus.LOCKED, now);
    }

    /** Trả {@code false} khi không bị khóa. */
    public boolean unlock(Instant now) {
        return move(UserStatus.LOCKED, UserStatus.ACTIVE, now);
    }

    private boolean move(UserStatus from, UserStatus to, Instant now) {
        if (status == to) {
            return false;
        }
        if (status != from) {
            throw new IllegalStateException("Tài khoản đang ở trạng thái " + status);
        }
        status = to;
        updatedAt = now;
        return true;
    }

    public Long id() {
        return id;
    }

    public Role role() {
        return role;
    }

    public String fullName() {
        return fullName;
    }

    public String email() {
        return email;
    }

    public String phone() {
        return phone;
    }

    public String passwordHash() {
        return passwordHash;
    }

    public UserStatus status() {
        return status;
    }

    public boolean mustChangePassword() {
        return mustChangePassword;
    }
}
