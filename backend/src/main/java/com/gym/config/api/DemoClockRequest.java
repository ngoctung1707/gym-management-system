package com.gym.config.api;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.DateTimeException;
import java.time.OffsetDateTime;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.annotation.JsonDeserialize;

/** {@code now} là {@code null} hoặc vắng mặt: về giờ thật. */
record DemoClockRequest(@JsonDeserialize(using = StrictDateTime.class) @SupportedYear OffsetDateTime now) {

    /** Chỉ nhận chuỗi ISO 8601 có múi giờ. Mặc định Jackson nhận cả số và coi chuỗi rỗng là {@code null}. */
    static class StrictDateTime extends ValueDeserializer<OffsetDateTime> {

        @Override
        public OffsetDateTime deserialize(JsonParser parser, DeserializationContext context) {
            if (!parser.hasToken(JsonToken.VALUE_STRING)) {
                return (OffsetDateTime) context.handleUnexpectedToken(OffsetDateTime.class, parser);
            }
            String text = parser.getString();
            try {
                return OffsetDateTime.parse(text);
            } catch (DateTimeException e) {
                return (OffsetDateTime) context.handleWeirdStringValue(
                        OffsetDateTime.class, text, "không phải ngày giờ ISO 8601 có múi giờ");
            }
        }
    }

    /** Năm quá xa làm tràn {@code Instant} hoặc cột {@code timestamptz}, mọi nơi đọc giờ đều hỏng theo. */
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = SupportedYearValidator.class)
    @interface SupportedYear {

        String message() default "Năm phải từ 2000 đến 2100";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    static class SupportedYearValidator implements ConstraintValidator<SupportedYear, OffsetDateTime> {

        @Override
        public boolean isValid(OffsetDateTime value, ConstraintValidatorContext context) {
            return value == null || (value.getYear() >= 2000 && value.getYear() <= 2100);
        }
    }
}
