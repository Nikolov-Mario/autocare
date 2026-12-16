package mk.ukim.finki.autocare.model.validation;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The phone rule. Spaces, dashes, slashes, dots and brackets are ignored.
 * <ul>
 *   <li>A local number is 0 and 8 digits ("070 123 456", "070/123-456", "02 3123 456"), or +389 and 8 digits
 *       ("+389 70 123 456"). Both are stored as +389 and the 8 digits: "+38970123456".</li>
 *   <li>A foreign number is "+" and 7 to 15 digits in all, stored without separators:
 *       "+49 30 1234567" becomes "+49301234567".</li>
 * </ul>
 * Anything else is refused, for example "0038970123456" (00 instead of +), "70123456" (missing 0),
 * "+389 070 123 456" (0 after +389), letters, or a number without "+" that isn't local.
 * The duplicate check and the customers search both use the stored form.
 */
public final class PhoneRules {

    static final String EMPTY = "Внесете телефонски број.";
    static final String INVALID =
            "Внесете број како 070 123 456 или +389 70 123 456. Странски број почнува со +, на пр. +49 30 1234567.";

    private static final String COUNTRY_CODE = "+389";

    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\u00A0\\-/.()]");
    private static final Pattern LOCAL = Pattern.compile("0(\\d{8})");
    private static final Pattern MACEDONIAN = Pattern.compile("\\+389\\d{8}");
    private static final Pattern FOREIGN = Pattern.compile("\\+\\d{7,15}");
    private static final Pattern DIGITS = Pattern.compile("\\+?\\d+");

    private PhoneRules() {
    }

    /** What is wrong with the phone, in Macedonian, or {@code null} when it follows the rule. */
    public static String problem(String phone) {
        if (phone == null || phone.isBlank()) {
            return EMPTY;
        }
        return tryNormalize(phone) == null ? INVALID : null;
    }

    /**
     * The form a phone is stored and compared in: "070 123 456" → "+38970123456".
     *
     * @throws IllegalArgumentException when the phone doesn't follow the rule; check {@link #problem} first
     */
    public static String normalize(String phone) {
        String normalized = phone == null ? null : tryNormalize(phone);
        if (normalized == null) {
            throw new IllegalArgumentException("Not a valid phone number: " + phone);
        }
        return normalized;
    }

    /**
     * What a search text looks for in the stored phones, read like the form, or {@code null} when the text
     * isn't digits. A leading 0 becomes +389: "070123" → "+38970123", and "+389 70 12" → "+3897012".
     * Digits without a leading 0 or "+" are looked for anywhere in the number: "123 456" → "123456".
     */
    public static String searchText(String text) {
        if (text == null) {
            return null;
        }
        String compact = compact(text);
        if (!DIGITS.matcher(compact).matches()) {
            return null;
        }
        return compact.startsWith("0") ? COUNTRY_CODE + compact.substring(1) : compact;
    }

    private static String tryNormalize(String phone) {
        String compact = compact(phone);
        Matcher local = LOCAL.matcher(compact);
        if (local.matches()) {
            return COUNTRY_CODE + local.group(1);
        }
        if (compact.startsWith(COUNTRY_CODE)) {
            return MACEDONIAN.matcher(compact).matches() ? compact : null;
        }
        return FOREIGN.matcher(compact).matches() ? compact : null;
    }

    /** "+389 (70) 123-456" → "+38970123456" */
    private static String compact(String phone) {
        return SEPARATORS.matcher(phone).replaceAll("");
    }
}
