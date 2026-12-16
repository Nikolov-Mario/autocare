package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A phone that follows {@link PhoneRules}. An empty value is refused too, so no {@code @NotBlank} is needed.
 * Separators are accepted here; the service stores the normalised form, for example "+38970123456".
 */
@Documented
@Constraint(validatedBy = PhoneValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPhone {

    String message() default "Телефонскиот број не ги исполнува правилата.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
