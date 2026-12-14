package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The password rule: at least 8 characters, a Latin or Cyrillic letter and a digit, at most 72 bytes.
 */
class PasswordRulesTest {

    private record PasswordForm(@ValidPassword String password) {
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void latinLettersAndADigit_isAccepted() {
        assertThat(PasswordRules.problem("ana12345")).isNull();
    }

    @Test
    void cyrillicLettersAndADigit_isAccepted() {
        assertThat(PasswordRules.problem("лозинка1")).isNull();
    }

    @Test
    void tooShort_isRefused_sayingWhatIsMissing() {
        assertThat(PasswordRules.problem("abc"))
                .isEqualTo("Лозинката мора да има најмалку 8 знаци и барем една цифра.");
        assertThat(PasswordRules.problem("abc1234")).isEqualTo("Лозинката мора да има најмалку 8 знаци.");
    }

    @Test
    void withoutADigit_isRefused() {
        assertThat(PasswordRules.problem("abcdefgh")).isEqualTo("Лозинката мора да има барем една цифра.");
    }

    @Test
    void withoutALetter_isRefused() {
        assertThat(PasswordRules.problem("12345678")).isEqualTo("Лозинката мора да има барем една буква.");
    }

    @Test
    void lettersFromOtherScripts_doNotCountAsALetter() {
        assertThat(PasswordRules.problem("αβγδε123")).isEqualTo("Лозинката мора да има барем една буква.");
    }

    @Test
    void emptyOrMissing_isRefused() {
        assertThat(PasswordRules.problem("")).isEqualTo("Внесете лозинка.");
        assertThat(PasswordRules.problem(null)).isEqualTo("Внесете лозинка.");
    }

    @Test
    void allThreeMissing_listsAllThree() {
        assertThat(PasswordRules.problem("!?"))
                .isEqualTo("Лозинката мора да има најмалку 8 знаци, барем една буква и барем една цифра.");
    }

    @Test
    void exactly72Bytes_isAccepted_andOneMoreIsRefused() {
        String latin72 = "a1" + "b".repeat(70);
        assertThat(PasswordRules.problem(latin72)).isNull();
        assertThat(PasswordRules.problem(latin72 + "c")).isEqualTo(PasswordRules.TOO_LONG);
    }

    @Test
    void cyrillicCharactersTakeTwoBytes_soOnly36Fit() {
        String cyrillic36 = "1" + "ж".repeat(35);
        assertThat(PasswordRules.problem(cyrillic36)).isNull();
        assertThat(PasswordRules.problem(cyrillic36 + "ж")).isEqualTo(PasswordRules.TOO_LONG);
    }

    @Test
    void annotation_reportsTheSameMessage() {
        assertThat(this.validator.validate(new PasswordForm("abcdefgh")))
                .singleElement()
                .satisfies(violation -> assertThat(violation.getMessage())
                        .isEqualTo("Лозинката мора да има барем една цифра."));
        assertThat(this.validator.validate(new PasswordForm("abcdefg1"))).isEmpty();
    }
}
