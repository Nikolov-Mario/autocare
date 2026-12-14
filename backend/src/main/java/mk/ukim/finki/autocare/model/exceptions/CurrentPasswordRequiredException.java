package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

/** Changing security questions that are already set asks for the current password first. */
public class CurrentPasswordRequiredException extends BadRequestException {

    public CurrentPasswordRequiredException() {
        super("CURRENT_PASSWORD_REQUIRED", "Внесете ја тековната лозинка.", Map.of(), "currentPassword");
    }
}
