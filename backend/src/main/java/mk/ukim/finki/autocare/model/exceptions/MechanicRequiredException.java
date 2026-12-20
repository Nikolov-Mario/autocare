package mk.ukim.finki.autocare.model.exceptions;

/**
 * A work order can't be completed until someone is assigned to it, so service history always says who did the
 * work. Shown under the mechanic field.
 */
public class MechanicRequiredException extends ConflictException {

    public MechanicRequiredException() {
        super("MECHANIC_REQUIRED", "Доделете механичар пред да го завршите налогот.", null, "mechanicId");
    }
}
