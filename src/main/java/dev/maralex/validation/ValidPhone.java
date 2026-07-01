package dev.maralex.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = PhoneValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPhone {

    String message() default "Неверный формат номера телефона. Пример: +79991234567";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}