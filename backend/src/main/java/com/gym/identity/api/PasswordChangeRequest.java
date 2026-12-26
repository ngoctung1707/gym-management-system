package com.gym.identity.api;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotNull;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@PasswordChangeRequest.Different
record PasswordChangeRequest(
        @NotNull(message = "Bắt buộc") String currentPassword,
        @NotNull(message = "Bắt buộc") @NewPassword String newPassword) {

    @Override
    public String toString() {
        return "PasswordChangeRequest[]";
    }

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = DifferentValidator.class)
    @interface Different {

        String message() default "Mật khẩu mới phải khác mật khẩu hiện tại";

        Class<?>[] groups() default {};

        Class<? extends Payload>[] payload() default {};
    }

    static class DifferentValidator implements ConstraintValidator<Different, PasswordChangeRequest> {

        @Override
        public boolean isValid(PasswordChangeRequest request, ConstraintValidatorContext context) {
            if (request.newPassword() == null || !request.newPassword().equals(request.currentPassword())) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("newPassword")
                    .addConstraintViolation();
            return false;
        }
    }
}
