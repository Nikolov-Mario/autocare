package mk.ukim.finki.autocare.model.exceptions;

/**
 * The admin's password isn't reset from the users list. The admin changes it in My profile,
 * which asks for the current password, or recovers it from the login page.
 */
public class AdminPasswordResetNotAllowedException extends ForbiddenException {

    public AdminPasswordResetNotAllowedException() {
        super("ADMIN_PASSWORD_RESET_NOT_ALLOWED", "Администраторот ја менува својата лозинка во Мој профил.");
    }
}
