package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class WrongCurrentPasswordException extends BadRequestException {

    public WrongCurrentPasswordException() {
        super("CURRENT_PASSWORD_WRONG", "Тековната лозинка не е точна.", Map.of(), "currentPassword");
    }
}
