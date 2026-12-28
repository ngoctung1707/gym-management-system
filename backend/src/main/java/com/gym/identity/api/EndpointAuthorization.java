package com.gym.identity.api;

import com.gym.config.EndpointPermission;
import com.gym.identity.CurrentUser;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.function.Supplier;
import org.springframework.http.server.RequestPath;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.authorization.AuthorizationResult;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.ServletRequestPathUtils;

/** Đối chiếu quyền của người gọi với {@link EndpointPermission} của đúng phương thức controller sẽ chạy. */
class EndpointAuthorization implements AuthorizationManager<RequestAuthorizationContext> {

    private static final AuthorizationResult GRANTED = new AuthorizationDecision(true);
    private static final AuthorizationResult DENIED = new AuthorizationDecision(false);

    private final RequestMappingHandlerMapping handlers;

    EndpointAuthorization(RequestMappingHandlerMapping handlers) {
        this.handlers = handlers;
    }

    @Override
    public AuthorizationResult authorize(
            Supplier<? extends Authentication> authentication, RequestAuthorizationContext context) {
        Optional<HandlerMethod> handler = findHandler(context.getRequest());
        if (handler.isEmpty()) {
            return GRANTED;
        }
        EndpointPermission permission = handler.get().getMethodAnnotation(EndpointPermission.class);
        if (permission == null) {
            return DENIED;
        }
        if (permission.value().equals(EndpointPermission.PUBLIC)
                || permission.value().equals(EndpointPermission.GATEWAY)) {
            return GRANTED;
        }
        Authentication caller = authentication.get();
        if (caller == null || caller instanceof AnonymousAuthenticationToken || !caller.isAuthenticated()) {
            return DENIED;
        }
        if (caller.getPrincipal() instanceof CurrentUser user
                && user.mustChangePassword()
                && !permission.allowedWithTemporaryPassword()) {
            return new PasswordChangeRequired();
        }
        boolean allowed = permission.value().equals(EndpointPermission.AUTH)
                ? caller.getPrincipal() instanceof CurrentUser
                : caller.getAuthorities().stream().anyMatch(a -> permission.value().equals(a.getAuthority()));
        return allowed ? GRANTED : DENIED;
    }

    /**
     * Trống khi không có controller nào nhận: để yêu cầu đi tiếp, Spring MVC trả 404, 405, 415 đúng mẫu. Nhờ vậy endpoint
     * không tồn tại, như {@code /demo/**} ở cấu hình thường, trả 404 chứ không trả 401.
     */
    private Optional<HandlerMethod> findHandler(HttpServletRequest request) {
        Object parsedPath = request.getAttribute(ServletRequestPathUtils.PATH_ATTRIBUTE);
        ServletRequestPathUtils.parseAndCache(request);
        try {
            HandlerExecutionChain chain = handlers.getHandler(request);
            return chain != null && chain.getHandler() instanceof HandlerMethod method
                    ? Optional.of(method)
                    : Optional.empty();
        } catch (ServletException e) {
            // Đường dẫn có nhưng sai phương thức hoặc kiểu nội dung: Spring MVC báo đúng lỗi này.
            return Optional.empty();
        } catch (Exception e) {
            throw new IllegalStateException("Không xác định được controller của yêu cầu", e);
        } finally {
            ServletRequestPathUtils.setParsedRequestPath((RequestPath) parsedPath, request);
        }
    }

    static final class PasswordChangeRequired extends AuthorizationDecision {

        PasswordChangeRequired() {
            super(false);
        }
    }
}
