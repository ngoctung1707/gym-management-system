package com.gym.identity.api;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.identity.KioskKeyVerifier;
import com.gym.identity.api.EndpointAuthorization.PasswordChangeRequired;
import com.gym.identity.application.SessionService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Hai nhóm endpoint tách biệt: {@code /api/kiosk/**} chỉ nhận khóa thiết bị, phần còn lại chỉ nhận access token.
 *
 * <p>Không cần chống CSRF: access token nằm trong header, còn cookie refresh token là {@code SameSite=Lax} nên trang khác
 * không gửi kèm được. Không cấu hình CORS: web gọi qua Next.js cùng tên miền (01 mục 4).
 */
@Configuration(proxyBeanMethods = false)
class SecurityConfiguration {

    private static final String KIOSK_KEY = "X-Kiosk-Key";
    private static final String KIOSK_PERMISSION = "kiosk:checkin";
    private static final String BEARER = "Bearer ";

    private final EndpointAuthorization authorization;
    private final HandlerExceptionResolver errors;

    SecurityConfiguration(
            @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlers,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) {
        this.authorization = new EndpointAuthorization(handlers);
        this.errors = errors;
    }

    @Bean
    @Order(1)
    SecurityFilterChain kioskSecurity(HttpSecurity http, KioskKeyVerifier kiosks) throws Exception {
        http.securityMatcher("/api/kiosk/**");
        return build(http, ErrorCode.KIOSK_KEY_INVALID, request -> Optional.ofNullable(request.getHeader(KIOSK_KEY))
                .flatMap(kiosks::verify)
                .map(kiosk -> CredentialFilter.authenticated(kiosk, List.of(KIOSK_PERMISSION))));
    }

    @Bean
    @Order(2)
    SecurityFilterChain userSecurity(HttpSecurity http, SessionService sessions) throws Exception {
        return build(http, ErrorCode.UNAUTHENTICATED, request -> bearerToken(request)
                .flatMap(sessions::authenticate)
                .map(caller -> CredentialFilter.authenticated(caller.user(), caller.permissions())));
    }

    private SecurityFilterChain build(
            HttpSecurity http,
            ErrorCode unauthenticated,
            Function<HttpServletRequest, Optional<Authentication>> authenticator) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new CredentialFilter(authenticator), AuthorizationFilter.class)
                .authorizeHttpRequests(requests -> requests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().access(authorization))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) -> errors.resolveException(
                                request, response, null, new BusinessException(unauthenticated)))
                        .accessDeniedHandler((request, response, ex) -> errors.resolveException(
                                request, response, null, new BusinessException(codeOf(ex)))))
                .build();
    }

    private static ErrorCode codeOf(RuntimeException ex) {
        return ex instanceof AuthorizationDeniedException denied
                        && denied.getAuthorizationResult() instanceof PasswordChangeRequired
                ? ErrorCode.PASSWORD_CHANGE_REQUIRED
                : ErrorCode.FORBIDDEN;
    }

    private static Optional<String> bearerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        return header != null && header.regionMatches(true, 0, BEARER, 0, BEARER.length())
                ? Optional.of(header.substring(BEARER.length()).strip())
                : Optional.empty();
    }
}
