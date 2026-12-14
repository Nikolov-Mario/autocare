package mk.ukim.finki.autocare.service.impl;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

/**
 * How security answers are stored and compared. An answer is normalised first: surrounding spaces removed,
 * runs of spaces made one, and lower-cased, so "  Скопје " and "скопје" are the same answer.
 * <p>
 * The normalised answer is then hashed with SHA-256 and the result with BCrypt. The first step keeps long
 * Cyrillic answers whole, since BCrypt only reads the first 72 bytes (36 Cyrillic letters).
 */
final class SecurityAnswers {

    private SecurityAnswers() {
    }

    static String normalize(String answer) {
        return answer.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    static String hash(PasswordEncoder passwordEncoder, String answer) {
        return passwordEncoder.encode(digest(answer));
    }

    static boolean matches(PasswordEncoder passwordEncoder, String answer, String hash) {
        return answer != null && hash != null && passwordEncoder.matches(digest(answer), hash);
    }

    private static String digest(String answer) {
        try {
            byte[] sha256 = MessageDigest.getInstance("SHA-256")
                    .digest(normalize(answer).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(sha256);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", e);
        }
    }
}
