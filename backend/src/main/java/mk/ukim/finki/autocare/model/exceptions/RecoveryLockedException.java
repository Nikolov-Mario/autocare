package mk.ukim.finki.autocare.model.exceptions;

import java.time.Instant;
import java.util.Map;

/** After 5 wrong attempts recovery is locked for 15 minutes; even correct answers are refused until then. */
public class RecoveryLockedException extends ForbiddenException {

    /**
     * @param lockedUntil     when the lock ends
     * @param lockedUntilTime the same moment as shop time, for example "14:35"
     */
    public RecoveryLockedException(Instant lockedUntil, String lockedUntilTime) {
        super("RECOVERY_LOCKED",
                "Премногу погрешни обиди. Обновувањето на лозинката е заклучено до %s.".formatted(lockedUntilTime),
                Map.of("lockedUntil", lockedUntil.toString()));
    }
}
