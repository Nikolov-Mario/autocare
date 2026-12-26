package mk.ukim.finki.autocare.service.impl;

/** The LIKE patterns the lists are searched with. {@code !} is the escape character, so the queries have to name it. */
final class LikePatterns {

    static final char ESCAPE = '!';

    private LikePatterns() {
    }

    /** Finds the text anywhere, with {@code %} and {@code _} matched as typed: "50%" → "%50!%%". */
    static String contains(String text) {
        String escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
