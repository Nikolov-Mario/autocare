package mk.ukim.finki.autocare.model.exceptions;

/** The one admin account can never be deactivated: that would lock everyone out. */
public class AdminCannotBeDeactivatedException extends ConflictException {

    public AdminCannotBeDeactivatedException() {
        super("ADMIN_CANNOT_BE_DEACTIVATED", "Администраторот не може да се деактивира.");
    }
}
