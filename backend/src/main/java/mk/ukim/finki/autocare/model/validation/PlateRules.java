package mk.ukim.finki.autocare.model.validation;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The plate rule: Latin letters, digits, spaces and dashes, at most 15 characters, with at least one letter or
 * digit. The layout isn't checked, so foreign plates such as "M-AB 1234" work. Cyrillic letters are refused,
 * so "СК 1234 АБ" typed on a Cyrillic keyboard can't become a second copy of "SK 1234 AB".
 * <p>
 * A plate is stored in upper case, with spaces at the ends removed and runs of spaces made one; dashes are kept:
 * "sk  1234-ab" is stored as "SK 1234-AB". Plates are compared by their key, the plate without spaces and dashes
 * ("SK1234AB"), so "SK 1234 AB" and "sk-1234-ab" are the same plate.
 */
public final class PlateRules {

    static final int MAX_LENGTH = 15;

    static final String EMPTY = "Внесете регистарска табличка.";
    static final String INVALID =
            "Табличката може да има само латински букви, цифри, празни места и цртички, на пр. SK 1234 AB.";
    static final String TOO_LONG = "Табличката може да има најмногу " + MAX_LENGTH + " знаци.";

    private static final Pattern SPACES = Pattern.compile("[\\s\\u00A0]+");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\u00A0-]");
    private static final Pattern ALLOWED = Pattern.compile("[A-Za-z0-9 -]*[A-Za-z0-9][A-Za-z0-9 -]*");

    private PlateRules() {
    }

    /** What is wrong with the plate, in Macedonian, or {@code null} when it follows the rule. */
    public static String problem(String plate) {
        if (plate == null || tidy(plate).isEmpty()) {
            return EMPTY;
        }
        String tidied = tidy(plate);
        if (!ALLOWED.matcher(tidied).matches()) {
            return INVALID;
        }
        return tidied.length() > MAX_LENGTH ? TOO_LONG : null;
    }

    /**
     * The form a plate is stored in: "sk  1234-ab" → "SK 1234-AB".
     *
     * @throws IllegalArgumentException when the plate doesn't follow the rule; check {@link #problem} first
     */
    public static String normalize(String plate) {
        if (problem(plate) != null) {
            throw new IllegalArgumentException("Not a valid plate: " + plate);
        }
        return tidy(plate).toUpperCase(Locale.ROOT);
    }

    /** The key plates are compared by: the stored plate without spaces and dashes, "SK 1234-AB" → "SK1234AB". */
    public static String key(String normalizedPlate) {
        return SEPARATORS.matcher(normalizedPlate).replaceAll("");
    }

    /**
     * What a search text looks for in the plate keys: the text in upper case, without spaces and dashes.
     * "sk 1234-a" → "SK1234A". Any other character is kept, so a name finds no plate.
     */
    public static String searchKey(String text) {
        return text == null ? "" : SEPARATORS.matcher(text).replaceAll("").toUpperCase(Locale.ROOT);
    }

    /** "  sk  1234-ab " → "sk 1234-ab" */
    private static String tidy(String plate) {
        return SPACES.matcher(plate).replaceAll(" ").strip();
    }
}
