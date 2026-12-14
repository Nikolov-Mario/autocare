package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A new password that follows {@link PasswordRules}. Put it on every request field that sets a password.
 * An empty value is refused too, so no {@code @NotBlank} is needed. The error message says what is missing,
 * for example "Лозинката мора да има најмалку 8 знаци и барем една цифра."
 */
@Documented
@Constraint(validatedBy = PasswordValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPassword {

    String message() default "Лозинката не ги исполнува правилата.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
