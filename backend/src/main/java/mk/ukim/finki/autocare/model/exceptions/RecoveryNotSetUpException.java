package mk.ukim.finki.autocare.model.exceptions;

/** The admin hasn't chosen security questions yet, so there is nothing to answer. */
public class RecoveryNotSetUpException extends ForbiddenException {

    public RecoveryNotSetUpException() {
        super("RECOVERY_NOT_SET_UP", "Безбедносните прашања не се поставени, па лозинката не може да се обнови тука. "
                + "Лицето што го одржува системот може да ја ресетира со командата опишана во упатството.");
    }
}
