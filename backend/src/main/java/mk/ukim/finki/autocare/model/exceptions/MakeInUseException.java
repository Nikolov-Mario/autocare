package mk.ukim.finki.autocare.model.exceptions;

import mk.ukim.finki.autocare.model.Make;

import java.util.Map;

/** A make that any vehicle uses, a deactivated one included, can be renamed but not deleted. */
public class MakeInUseException extends ConflictException {

    public MakeInUseException(Make make, long vehicleCount) {
        super("MAKE_IN_USE", "Марката „%s“ не може да се избрише: %s.".formatted(make.getName(), usedBy(vehicleCount)),
                Map.of("makeId", make.getId(), "vehicleCount", vehicleCount));
    }

    /** "ја користи едно возило", "ја користат 12 возила" */
    private static String usedBy(long vehicleCount) {
        return vehicleCount == 1 ? "ја користи едно возило" : "ја користат %d возила".formatted(vehicleCount);
    }
}
