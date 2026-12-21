package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.User;

import java.util.Map;

/** A deactivated user can't be assigned new work. Shown under the mechanic field. */
public class MechanicInactiveException extends ConflictException {

    public MechanicInactiveException(User mechanic) {
        super("MECHANIC_INACTIVE", "Механичарот %s е деактивиран. Изберете друг механичар."
                        .formatted(mechanic.getName()),
                Map.of("userId", mechanic.getId(), "name", mechanic.getName()), "mechanicId");
    }
}
