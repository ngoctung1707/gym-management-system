package com.gym.config.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gym.config.ErrorCode;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

/** Schema {@code Problem} trong docs/04-api.yaml. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record ProblemResponse(
        String type,
        String title,
        int status,
        String code,
        String detail,
        String traceId,
        List<FieldError> fieldErrors,
        Map<String, Object> meta) {

    record FieldError(String field, String message) {
    }

    static ResponseEntity<Object> of(
            ErrorCode code, String detail, String traceId, List<FieldError> fieldErrors, Map<String, Object> meta) {
        ProblemResponse body = new ProblemResponse(
                "urn:gym:error:" + code.name(),
                code.message(),
                code.status(),
                code.name(),
                detail,
                traceId,
                fieldErrors,
                meta);
        return ResponseEntity.status(code.status())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(body);
    }
}
