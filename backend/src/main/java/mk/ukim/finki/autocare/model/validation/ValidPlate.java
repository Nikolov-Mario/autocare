package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A plate that follows {@link PlateRules}. An empty value is refused too, so no {@code @NotBlank} is needed.
 * Lower case and extra spaces are accepted here; the service stores the tidied form, for example "SK 1234-AB".
 */
@Documented
@Constraint(validatedBy = PlateValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidPlate {

    String message() default "Табличката не ги исполнува правилата.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
