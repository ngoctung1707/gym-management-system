package com.gym.job.api;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotNull;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;

record RunJobRequest(@NotNull(message = "Bắt buộc") @SupportedYear LocalDate businessDate) {

    /** Cùng khoảng với giờ giả lập ({@code setDemoClock}). */
    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = SupportedYearValidator.class)
    @interface SupportedYear {

        String message() default "Năm phải từ 2000 đến 2100";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    static class SupportedYearValidator implements ConstraintValidator<SupportedYear, LocalDate> {

        @Override
        public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
            return value == null || (value.getYear() >= 2000 && value.getYear() <= 2100);
        }
    }
}
