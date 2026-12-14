package mk.ukim.finki.autocare.service;

import mk.ukim.finki.autocare.model.dto.AdminResetResult;
import mk.ukim.finki.autocare.model.dto.RecoveryQuestionsDto;
import mk.ukim.finki.autocare.model.dto.RecoveryQuestionsResponse;
import mk.ukim.finki.autocare.model.dto.RecoveryResetDto;

/**
 * "Forgot password?" for the admin: answer both security questions, then set a new password.
 * After 5 wrong attempts, recovery is locked for 15 minutes. Mechanics are told to ask the admin.
 * As a last resort, whoever runs the system can reset the admin from the command line.
 */
public interface PasswordRecoveryService {

    /** The admin's two questions; for any other username, the same "ask the admin" refusal. */
    RecoveryQuestionsResponse findQuestions(RecoveryQuestionsDto dto);

    /** Checks both answers and, when both are right, sets the new password. */
    void reset(RecoveryResetDto dto);

    /**
     * The command-line reset: gives the admin a random temporary password that follows the password rule,
     * clears the recovery lock and removes the security questions, so the admin picks new ones at the next login.
     */
    AdminResetResult resetAdmin();
}
