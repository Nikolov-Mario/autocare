package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A VIN that follows {@link VinRules}, or none: an empty value is accepted, because the VIN is optional.
 * Lower case and spaces are accepted here; the service stores the compact upper-case form.
 */
@Documented
@Constraint(validatedBy = VinValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidVin {

    String message() default "Бројот на шасија не ги исполнува правилата.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
