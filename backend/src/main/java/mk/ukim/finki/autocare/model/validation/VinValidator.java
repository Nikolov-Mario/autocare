package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Checks {@link ValidVin}. */
public class VinValidator implements ConstraintValidator<ValidVin, String> {

    @Override
    public boolean isValid(String vin, ConstraintValidatorContext context) {
        String problem = VinRules.problem(vin);
        if (problem == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(problem).addConstraintViolation();
        return false;
    }
}
