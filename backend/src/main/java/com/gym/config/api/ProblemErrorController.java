package com.gym.config.api;

import com.gym.config.EndpointPermission;
import com.gym.config.ErrorCode;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.webmvc.error.ErrorController;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Lỗi phát sinh ngoài Spring MVC (bộ lọc, Tomcat) cũng trả đúng mẫu Problem Details. */
@RestController
class ProblemErrorController implements ErrorController {

    @RequestMapping("/error")
    @EndpointPermission(EndpointPermission.PUBLIC)
    ResponseEntity<Object> error(HttpServletRequest request) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        ErrorCode code = status instanceof Integer value
                ? ApiExceptionHandler.codeOf(HttpStatusCode.valueOf(value))
                : ErrorCode.NOT_FOUND;
        return ProblemResponse.of(code, null, TraceIdFilter.of(request), null, null);
    }
}
