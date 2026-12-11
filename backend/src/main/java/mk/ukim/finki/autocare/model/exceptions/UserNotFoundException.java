package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class UserNotFoundException extends NotFoundException {

    public UserNotFoundException(Long id) {
        super("USER_NOT_FOUND", "Корисникот не е пронајден.", Map.of("userId", id));
    }
}
