package mk.ukim.finki.autocare.model.dto;

import mk.ukim.finki.autocare.model.User;
import mk.ukim.finki.autocare.model.enumerations.Role;

/**
 * The logged-in user, as login and {@code GET /api/auth/me} return it.
 *
 * @param securityQuestionsRequired true for the admin until both recovery questions are set; the app then shows
 *                                  only the setup screen, and every other API call answers 403
 */
public record CurrentUserResponse(
        Long id,
        String username,
        String name,
        Role role,
        boolean securityQuestionsRequired
) {

    public static CurrentUserResponse from(User user) {
        return new CurrentUserResponse(user.getId(), user.getUsername(), user.getName(), user.getRole(),
                securityQuestionsRequired(user));
    }

    public static boolean securityQuestionsRequired(User user) {
        return user.isAdmin() && !user.hasSecurityQuestions();
    }
}
