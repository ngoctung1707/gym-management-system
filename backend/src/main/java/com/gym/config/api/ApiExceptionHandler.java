package com.gym.config.api;

import com.gym.config.BusinessException;
import com.gym.config.ErrorCode;
import com.gym.config.api.ProblemResponse.FieldError;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;

/** Đổi mọi ngoại lệ thành {@link ProblemResponse}. Không đưa thông điệp của ngoại lệ kỹ thuật ra ngoài. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);
    private static final String REQUIRED = "Bắt buộc";
    private static final String MALFORMED = "Giá trị không đúng định dạng";

    @ExceptionHandler(BusinessException.class)
    ResponseEntity<Object> handleBusiness(BusinessException ex, HttpServletRequest request) {
        List<FieldError> fieldErrors = ex.fieldErrors() == null ? null : ex.fieldErrors().entrySet().stream()
                .map(error -> new FieldError(error.getKey(), error.getValue()))
                .toList();
        return respond(ex.code(), ex.detail(), fieldErrors, ex.meta(), ex, request);
    }

    /** Lỗi phân quyền phát sinh trong controller, service. Phần kiểm tra ở bộ lọc cũng đi qua lớp này. */
    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<Object> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        return respond(ErrorCode.FORBIDDEN, null, null, null, ex, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<Object> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        return respond(ErrorCode.UNAUTHENTICATED, null, null, null, ex, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Object> handleConstraint(DataIntegrityViolationException ex, HttpServletRequest request) {
        return respond(ConstraintErrors.codeOf(ex), null, null, null, ex, request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Object> handleUnexpected(Exception ex, HttpServletRequest request) {
        return respond(ErrorCode.INTERNAL_ERROR, null, null, null, ex, request);
    }

    /** Mọi ngoại lệ của Spring MVC đi qua đây. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ErrorCode code = codeOf(status);
        List<FieldError> fieldErrors = code == ErrorCode.VALIDATION_FAILED ? fieldErrorsOf(ex) : null;
        return respond(code, null, fieldErrors, null, ex, ((ServletWebRequest) request).getRequest());
    }

    /** 04-api.yaml không có mã riêng cho 405, 406, 413, 415 nên dùng mã gần nhất. */
    static ErrorCode codeOf(HttpStatusCode status) {
        return switch (status.value()) {
            case 401 -> ErrorCode.UNAUTHENTICATED;
            case 403 -> ErrorCode.FORBIDDEN;
            case 404, 405 -> ErrorCode.NOT_FOUND;
            case 413 -> ErrorCode.FILE_INVALID;
            default -> status.is4xxClientError() ? ErrorCode.VALIDATION_FAILED : ErrorCode.INTERNAL_ERROR;
        };
    }

    private static ResponseEntity<Object> respond(
            ErrorCode code,
            String detail,
            List<FieldError> fieldErrors,
            Map<String, Object> meta,
            Exception ex,
            HttpServletRequest request) {
        if (code == ErrorCode.INTERNAL_ERROR) {
            log.error("{} {} -> {}", request.getMethod(), request.getRequestURI(), code, ex);
        } else {
            // Không ghi thông điệp ngoại lệ: có thể chứa dữ liệu người dùng vừa gửi.
            log.info("{} {} -> {} {}", request.getMethod(), request.getRequestURI(), code.status(), code);
        }
        return ProblemResponse.of(code, detail, TraceIdFilter.of(request), fieldErrors, meta);
    }

    private static List<FieldError> fieldErrorsOf(Exception ex) {
        List<FieldError> errors = switch (ex) {
            case MethodArgumentNotValidException e -> fromBinding(e.getBindingResult());
            case HandlerMethodValidationException e -> e.getParameterValidationResults().stream()
                    .flatMap(result -> fromParameter(result).stream())
                    .toList();
            case MissingServletRequestParameterException e -> List.of(new FieldError(e.getParameterName(), REQUIRED));
            case MissingServletRequestPartException e -> List.of(new FieldError(e.getRequestPartName(), REQUIRED));
            case MethodArgumentTypeMismatchException e -> List.of(new FieldError(e.getName(), MALFORMED));
            case HttpMessageNotReadableException e -> fromJson(e);
            default -> List.of();
        };
        return errors.isEmpty() ? null : errors;
    }

    private static List<FieldError> fromBinding(BindingResult result) {
        return result.getAllErrors().stream().map(ApiExceptionHandler::fromObjectError).toList();
    }

    private static FieldError fromObjectError(ObjectError error) {
        String field = error instanceof org.springframework.validation.FieldError f
                ? f.getField()
                : error.getObjectName();
        return new FieldError(field, error.getDefaultMessage());
    }

    private static List<FieldError> fromParameter(ParameterValidationResult result) {
        if (result instanceof ParameterErrors errors) {
            return errors.getAllErrors().stream().map(ApiExceptionHandler::fromObjectError).toList();
        }
        String name = result.getMethodParameter().getParameterName();
        return result.getResolvableErrors().stream()
                .map(error -> new FieldError(name, error.getDefaultMessage()))
                .toList();
    }

    /** JSON đúng cú pháp nhưng một trường sai kiểu, sai enum, sai ngày: chỉ ra trường đó. */
    private static List<FieldError> fromJson(HttpMessageNotReadableException ex) {
        if (!(ex.getCause() instanceof JacksonException cause) || cause.getPath().isEmpty()) {
            return List.of();
        }
        String field = cause.getPath().stream()
                .map(ref -> ref.getPropertyName() == null ? "[" + ref.getIndex() + "]" : "." + ref.getPropertyName())
                .collect(Collectors.joining());
        return List.of(new FieldError(field.startsWith(".") ? field.substring(1) : field, MALFORMED));
    }
}
