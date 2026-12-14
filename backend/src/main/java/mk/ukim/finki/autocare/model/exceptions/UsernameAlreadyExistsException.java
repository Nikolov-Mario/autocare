package mk.ukim.finki.autocare.model.exceptions;

import java.util.Map;

public class UsernameAlreadyExistsException extends ConflictException {

    public UsernameAlreadyExistsException(String username) {
        super("USERNAME_ALREADY_EXISTS", "Корисничкото име „%s“ е веќе зафатено.".formatted(username),
                Map.of("username", username), "username");
    }
}
