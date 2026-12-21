package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.User;

/** Someone who does the work on a work order, a mechanic or the admin, as the work order and the picker show them. */
public record MechanicResponse(
        Long id,
        String name
) {
    public static MechanicResponse from(User user) {
        return new MechanicResponse(user.getId(), user.getName());
    }
}
