package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A username that follows {@link UsernameRules}. An empty value is refused too, so no {@code @NotBlank} is needed.
 * Upper-case letters are accepted here; the service stores the username in lower case.
 */
@Documented
@Constraint(validatedBy = UsernameValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidUsername {

    String message() default "Корисничкото име не ги исполнува правилата.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
