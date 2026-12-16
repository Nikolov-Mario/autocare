package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Checks {@link ValidPlate}. */
public class PlateValidator implements ConstraintValidator<ValidPlate, String> {

    @Override
    public boolean isValid(String plate, ConstraintValidatorContext context) {
        String problem = PlateRules.problem(plate);
        if (problem == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(problem).addConstraintViolation();
        return false;
    }
}
