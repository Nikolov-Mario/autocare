package mk.ukim.finki.autocare.model.exceptions;

/**
 * Recovery is for the admin only. A mechanic's username and one that doesn't exist get this same answer,
 * so the page never shows which usernames exist.
 */
public class RecoveryAskAdminException extends ForbiddenException {

    public RecoveryAskAdminException() {
        super("RECOVERY_ASK_ADMIN", "Обновување со безбедносни прашања има само за администраторот. "
                + "Обратете се кај администраторот да ви постави нова лозинка.");
    }
}
