package mk.ukim.finki.autocare.model.validation;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * The VIN rule. A VIN is optional. If entered, it has exactly 17 Latin letters and digits, without I, O and Q,
 * which a VIN never uses because they look like 1 and 0: for example "WVWZZZ1KZFW123456". Spaces typed inside
 * it are removed and it's stored in upper case; an empty VIN is stored as {@code NULL}, so any number of vehicles
 * can have none, while an entered VIN is unique.
 */
public final class VinRules {

    static final String INVALID =
            "Бројот на шасија има точно 17 латински букви и цифри, без I, O и Q, на пр. WVWZZZ1KZFW123456.";

    private static final Pattern SPACES = Pattern.compile("[\\s\\u00A0]+");
    private static final Pattern ALLOWED = Pattern.compile("[A-HJ-NPR-Za-hj-npr-z0-9]{17}");

    private VinRules() {
    }

    /** What is wrong with the VIN, in Macedonian, or {@code null} when it follows the rule or is empty. */
    public static String problem(String vin) {
        String compact = compact(vin);
        if (compact.isEmpty()) {
            return null;
        }
        return ALLOWED.matcher(compact).matches() ? null : INVALID;
    }

    /**
     * The form a VIN is stored in: "wvw zzz 1kz fw123456" → "WVWZZZ1KZFW123456", and an empty one as {@code null}.
     *
     * @throws IllegalArgumentException when the VIN doesn't follow the rule; check {@link #problem} first
     */
    public static String normalize(String vin) {
        if (problem(vin) != null) {
            throw new IllegalArgumentException("Not a valid VIN: " + vin);
        }
        String compact = compact(vin);
        return compact.isEmpty() ? null : compact.toUpperCase(Locale.ROOT);
    }

    private static String compact(String vin) {
        return vin == null ? "" : SPACES.matcher(vin).replaceAll("");
    }
}
