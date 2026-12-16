package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class MakeNotFoundException extends NotFoundException {

    public MakeNotFoundException(Long id) {
        super("MAKE_NOT_FOUND", "Марката не е пронајдена.", Map.of("makeId", id));
    }
}
