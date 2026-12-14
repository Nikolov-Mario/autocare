package mk.ukim.finki.autocare.model.validation;

import java.lang.Character.UnicodeScript;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The one password rule, used wherever a password is set: by the admin for a mechanic,
 * when users change their own, and in admin recovery.
 * <ul>
 *   <li>at least 8 characters</li>
 *   <li>at least one letter, Latin or Cyrillic</li>
 *   <li>at least one digit</li>
 *   <li>at most 72 bytes, the most BCrypt can hash: about 72 Latin or 36 Cyrillic characters</li>
 * </ul>
 */
public final class PasswordRules {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    static final String EMPTY = "Внесете лозинка.";
    static final String TOO_LONG = "Лозинката е предолга: дозволени се најмногу 72 латинични или 36 кирилични знаци.";

    private PasswordRules() {
    }

    /** What is wrong with the password, in Macedonian, or {@code null} when it follows the rule. */
    public static String problem(String password) {
        if (password == null || password.isEmpty()) {
            return EMPTY;
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return TOO_LONG;
        }

        List<String> missing = new ArrayList<>();
        if (password.codePointCount(0, password.length()) < MIN_LENGTH) {
            missing.add("најмалку " + MIN_LENGTH + " знаци");
        }
        if (password.codePoints().noneMatch(PasswordRules::isLatinOrCyrillicLetter)) {
            missing.add("барем една буква");
        }
        if (password.codePoints().noneMatch(PasswordRules::isDigit)) {
            missing.add("барем една цифра");
        }
        return missing.isEmpty() ? null : "Лозинката мора да има " + joinWithAnd(missing) + ".";
    }

    public static boolean isValid(String password) {
        return problem(password) == null;
    }

    private static boolean isLatinOrCyrillicLetter(int codePoint) {
        if (!Character.isLetter(codePoint)) {
            return false;
        }
        UnicodeScript script = UnicodeScript.of(codePoint);
        return script == UnicodeScript.LATIN || script == UnicodeScript.CYRILLIC;
    }

    private static boolean isDigit(int codePoint) {
        return codePoint >= '0' && codePoint <= '9';
    }

    /** "a", "a и b", "a, b и c" */
    private static String joinWithAnd(List<String> parts) {
        if (parts.size() == 1) {
            return parts.getFirst();
        }
        return String.join(", ", parts.subList(0, parts.size() - 1)) + " и " + parts.getLast();
    }
}
