package com.gym.config.api;

import com.gym.config.TraceId;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/** Gắn {@code traceId} cho mỗi yêu cầu: có trong mọi dòng log của yêu cầu và trong phản hồi lỗi. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class TraceIdFilter extends OncePerRequestFilter {

    private static final String ATTRIBUTE = TraceIdFilter.class.getName() + ".traceId";

    static String of(HttpServletRequest request) {
        return (String) request.getAttribute(ATTRIBUTE);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (of(request) == null) {
            request.setAttribute(ATTRIBUTE, TraceId.generate());
        }
        try (TraceId.Scope ignored = TraceId.open(of(request))) {
            chain.doFilter(request, response);
        }
    }

    /** Lượt chuyển sang /error dùng lại traceId của yêu cầu gốc. */
    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    @Override
    protected boolean shouldNotFilterAsyncDispatch() {
        return false;
    }
}
