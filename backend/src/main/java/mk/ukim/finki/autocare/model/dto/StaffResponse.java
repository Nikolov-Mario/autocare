package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.User;

/**
 * Someone who does or did work in the shop, a mechanic or the admin, as the service history's mechanic filter shows
 * them.
 *
 * @param active {@code false}: deactivated, which the filter marks
 */
public record StaffResponse(
        Long id,
        String name,
        boolean active
) {
    public static StaffResponse from(User user) {
        return new StaffResponse(user.getId(), user.getName(), user.isActive());
    }
}
