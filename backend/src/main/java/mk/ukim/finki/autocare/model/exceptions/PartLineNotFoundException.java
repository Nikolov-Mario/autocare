package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

/** The form names a saved part that this work order doesn't have. */
public class PartLineNotFoundException extends NotFoundException {

    public PartLineNotFoundException(Long id) {
        super("PART_LINE_NOT_FOUND", "Делот не е пронајден на овој налог.", Map.of("partLineId", id));
    }
}
