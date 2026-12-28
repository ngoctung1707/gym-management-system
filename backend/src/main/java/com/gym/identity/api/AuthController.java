package com.gym.identity.api;

import com.gym.config.BusinessException;
import com.gym.config.EndpointPermission;
import com.gym.config.ErrorCode;
import com.gym.identity.CurrentUser;
import com.gym.identity.application.AuthService;
import com.gym.identity.application.RegistrationService;
import com.gym.identity.application.Session;
import com.gym.identity.application.SessionService;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Refresh token đi bằng đúng một đường: cookie {@code HttpOnly} với web, nội dung JSON với mobile. Mã chạy trên trang web
 * không có cách nào đọc được refresh token của web.
 */
@RestController
@RequestMapping("/api/auth")
class AuthController {

    static final String REFRESH_COOKIE = "refresh_token";
    static final String CLIENT_TYPE = "X-Client-Type";

    private final AuthService auth;
    private final SessionService sessions;
    private final RegistrationService registrations;

    AuthController(AuthService auth, SessionService sessions, RegistrationService registrations) {
        this.auth = auth;
        this.sessions = sessions;
        this.registrations = registrations;
    }

    @PostMapping("/register")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<OtpSentResponse> registerMember(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.accepted().body(OtpSentResponse.of(registrations.register(request.toRegistration())));
    }

    @PostMapping("/register/verify")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<AuthSessionResponse> verifyRegistration(
            @Valid @RequestBody OtpVerifyRequest request,
            @RequestHeader(name = CLIENT_TYPE, required = false) String clientType) {
        Session session = registrations.verify(request.email(), request.code(), request.deviceName());
        return isMobile(clientType) ? inBody(session) : inCookie(session);
    }

    /** Mới gửi lại mã đăng ký. T2-12 thêm mã đặt lại mật khẩu cho tài khoản đang hoạt động. */
    @PostMapping("/otp/resend")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<OtpSentResponse> resendOtp(@Valid @RequestBody OtpResendRequest request) {
        return ResponseEntity.accepted().body(OtpSentResponse.of(registrations.resend(request.email())));
    }

    @PostMapping("/login")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<AuthSessionResponse> login(
            @Valid @RequestBody LoginRequest request,
            @RequestHeader(name = CLIENT_TYPE, required = false) String clientType) {
        Session session = auth.login(request.identifier(), request.password(), request.deviceName());
        return isMobile(clientType) ? inBody(session) : inCookie(session);
    }

    /** Trả token mới theo đúng đường token cũ đã đến, không xét {@value #CLIENT_TYPE}. Khi lỗi không đụng tới cookie. */
    @PostMapping("/refresh")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<AuthSessionResponse> refreshSession(
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookie,
            @Valid @RequestBody(required = false) RefreshRequest request) {
        boolean fromCookie = cookie != null && !cookie.isBlank();
        if (fromCookie && request != null) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_FAILED, "Chỉ gửi refresh token bằng cookie hoặc trong nội dung, không gửi cả hai", null);
        }
        if (!fromCookie && request == null) {
            throw new BusinessException(ErrorCode.SESSION_EXPIRED);
        }
        Session session = sessions.refresh(fromCookie ? cookie : request.refreshToken())
                .orElseThrow(() -> new BusinessException(ErrorCode.SESSION_EXPIRED));
        return fromCookie ? inCookie(session) : inBody(session);
    }

    /** Phiên cần đóng lấy từ access token. {@code LogoutRequest.deviceToken} do T2-03 xử lý. */
    @PostMapping("/logout")
    @EndpointPermission(value = EndpointPermission.AUTH, allowedWithTemporaryPassword = true)
    ResponseEntity<Void> logout(@AuthenticationPrincipal CurrentUser current) {
        sessions.close(current);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO))
                .build();
    }

    /** Có cookie phiên, kể cả rỗng, là web: header {@value #CLIENT_TYPE} do mã trên trang tự thêm không có tác dụng. */
    @PostMapping("/password/change")
    @EndpointPermission(value = EndpointPermission.AUTH, allowedWithTemporaryPassword = true)
    ResponseEntity<AuthSessionResponse> changePassword(
            @AuthenticationPrincipal CurrentUser current,
            @Valid @RequestBody PasswordChangeRequest request,
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookie,
            @RequestHeader(name = CLIENT_TYPE, required = false) String clientType) {
        Session session = auth.changePassword(current, request.currentPassword(), request.newPassword());
        return cookie == null && isMobile(clientType) ? inBody(session) : inCookie(session);
    }

    private static boolean isMobile(String clientType) {
        return "mobile".equalsIgnoreCase(clientType);
    }

    private static ResponseEntity<AuthSessionResponse> inBody(Session session) {
        return ResponseEntity.ok(AuthSessionResponse.withRefreshToken(session));
    }

    private static ResponseEntity<AuthSessionResponse> inCookie(Session session) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(), Session.REFRESH_TOKEN_LIFETIME))
                .body(AuthSessionResponse.withoutRefreshToken(session));
    }

    private static String refreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Lax")
                .path("/api/auth")
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
