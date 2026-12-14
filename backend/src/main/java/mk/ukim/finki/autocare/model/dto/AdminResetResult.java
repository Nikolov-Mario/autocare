package mk.ukim.finki.autocare.model.dto;

/**
 * What the command-line admin reset prints, once.
 *
 * @param username          the admin's username, which may have been changed since setup
 * @param temporaryPassword the new password, shown only this once
 */
public record AdminResetResult(
        String username,
        String temporaryPassword
) {
}
