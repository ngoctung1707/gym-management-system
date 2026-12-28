package com.gym.config;

import java.util.Map;

/** Lỗi nghiệp vụ có mã trong {@link ErrorCode}. {@code detail} và {@code meta} được trả nguyên cho client. */
public class BusinessException extends RuntimeException {

    private final ErrorCode code;
    private final String detail;
    private final transient Map<String, Object> meta;
    private final transient Map<String, String> fieldErrors;

    public BusinessException(ErrorCode code) {
        this(code, null, null);
    }

    public BusinessException(ErrorCode code, String detail, Map<String, Object> meta) {
        this(code, detail, meta, null);
    }

    private BusinessException(
            ErrorCode code, String detail, Map<String, Object> meta, Map<String, String> fieldErrors) {
        super(code + (detail == null ? "" : ": " + detail));
        this.code = code;
        this.detail = detail;
        this.meta = meta;
        this.fieldErrors = fieldErrors;
    }

    /** Dữ liệu gửi lên sai ở một ô, nhưng phải tới service mới biết. */
    public static BusinessException invalidField(String field, String message) {
        return new BusinessException(ErrorCode.VALIDATION_FAILED, null, null, Map.of(field, message));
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

    /** Tên trường và thông báo, {@code null} nếu lỗi không thuộc ô nào. */
    public Map<String, String> fieldErrors() {
        return fieldErrors;
    }
}
