package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;

/** A user as the API shows it: never the password hash or anything about recovery. */
public record UserResponse(
        Long id,
        String username,
        String name,
        Role role,
        boolean active
) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getUsername(), user.getName(), user.getRole(), user.isActive());
    }
}
