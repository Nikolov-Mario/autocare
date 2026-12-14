package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.validation.PasswordRules;

import java.security.SecureRandom;

/**
 * Random passwords for the command-line admin reset: 12 Latin letters and digits, with at least one of each,
 * so they follow the password rule. Letters and digits that look alike (0 and O, 1, l and I) are left out,
 * since the password is read off a screen and typed by hand.
 */
final class TemporaryPasswords {

    private static final String LETTERS = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final String ALL = LETTERS + DIGITS;
    private static final int LENGTH = 12;

    private static final SecureRandom RANDOM = new SecureRandom();

    private TemporaryPasswords() {
    }

    static String generate() {
        String password;
        do {
            StringBuilder out = new StringBuilder(LENGTH);
            for (int i = 0; i < LENGTH; i++) {
                out.append(ALL.charAt(RANDOM.nextInt(ALL.length())));
            }
            password = out.toString();
        } while (!PasswordRules.isValid(password));
        return password;
    }
}
