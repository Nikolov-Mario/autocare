package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Make;

import java.util.Map;

/**
 * Make names are unique ignoring upper/lower case: with "BMW" in the catalog, "bmw" is refused.
 * The message names the existing make as it is written in the catalog.
 */
public class MakeAlreadyExistsException extends ConflictException {

    public MakeAlreadyExistsException(Make existing) {
        super("MAKE_ALREADY_EXISTS", "Марката „%s“ веќе постои.".formatted(existing.getName()),
                Map.of("makeId", existing.getId(), "name", existing.getName()), "name");
    }
}
