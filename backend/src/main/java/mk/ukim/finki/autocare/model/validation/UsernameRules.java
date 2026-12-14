package mk.ukim.finki.autocare.model.validation;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The username rule: 3 to 30 characters, Latin letters, digits, dot, underscore and dash.
 * Usernames are stored in lower case, so "Ana.M" becomes "ana.m", and the login ignores case.
 */
public final class UsernameRules {

    static final String EMPTY = "Внесете корисничко име.";
    static final String INVALID =
            "Корисничкото име има 3 до 30 знаци: латинични букви, цифри, точка, долна црта или цртичка, без празни места.";

    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9._-]{3,30}");

    private UsernameRules() {
    }

    /** What is wrong with the username, in Macedonian, or {@code null} when it follows the rule. */
    public static String problem(String username) {
        if (username == null || username.isBlank()) {
            return EMPTY;
        }
        return ALLOWED.matcher(username.strip()).matches() ? null : INVALID;
    }

    /** The form a username is stored and looked up in: without surrounding spaces, in lower case. */
    public static String normalize(String username) {
        return username == null ? null : username.strip().toLowerCase(Locale.ROOT);
    }
}
