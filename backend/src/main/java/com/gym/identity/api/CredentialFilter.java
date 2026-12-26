package com.gym.identity.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Xác định người gọi từ thông tin trong header. Thiếu hoặc sai thì để yêu cầu đi tiếp như chưa đăng nhập: endpoint công
 * khai vẫn dùng được, endpoint cần quyền bị {@link EndpointAuthorization} chặn.
 */
class CredentialFilter extends OncePerRequestFilter {

    private final Function<HttpServletRequest, Optional<Authentication>> authenticator;

    CredentialFilter(Function<HttpServletRequest, Optional<Authentication>> authenticator) {
        this.authenticator = authenticator;
    }

    static Authentication authenticated(Object principal, Collection<String> permissions) {
        List<SimpleGrantedAuthority> authorities = permissions.stream().map(SimpleGrantedAuthority::new).toList();
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, authorities);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        authenticator.apply(request).ifPresent(authentication -> {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);
        });
        chain.doFilter(request, response);
    }
}
