package com.gym.config;

import java.util.Map;

/** Lỗi nghiệp vụ có mã trong {@link ErrorCode}. {@code detail} và {@code meta} được trả nguyên cho client. */
public class BusinessException extends RuntimeException {

    private final ErrorCode code;
    private final String detail;
    private final transient Map<String, Object> meta;

    public BusinessException(ErrorCode code) {
        this(code, null, null);
    }

    public BusinessException(ErrorCode code, String detail, Map<String, Object> meta) {
        super(code + (detail == null ? "" : ": " + detail));
        this.code = code;
        this.detail = detail;
        this.meta = meta;
    }

    public ErrorCode code() {
        return code;
    }

    public String detail() {
        return detail;
    }

    public Map<String, Object> meta() {
        return meta;
    }
}
