package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The phone rule: a local number is 0 and 8 digits or +389 and 8 digits, stored as +389 and the 8 digits;
 * a foreign number is "+" and 7 to 15 digits, stored without separators. Anything else is refused.
 */
class PhoneRulesTest {

    private record CustomerForm(@ValidPhone String phone) {
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void localNumber_isStoredWithPlus389() {
        assertThat(PhoneRules.problem("070 123 456")).isNull();
        assertThat(PhoneRules.normalize("070 123 456")).isEqualTo("+38970123456");
        assertThat(PhoneRules.normalize("070123456")).isEqualTo("+38970123456");
    }

    @Test
    void localNumber_withSlashesDashesDotsOrBrackets_isAccepted() {
        assertThat(PhoneRules.normalize("070/123-456")).isEqualTo("+38970123456");
        assertThat(PhoneRules.normalize("070.123.456")).isEqualTo("+38970123456");
        assertThat(PhoneRules.normalize("(070) 123 456")).isEqualTo("+38970123456");
    }

    @Test
    void landline_isStoredWithPlus389() {
        assertThat(PhoneRules.normalize("02 3123 456")).isEqualTo("+38923123456");
        assertThat(PhoneRules.normalize("031 123 456")).isEqualTo("+38931123456");
    }

    @Test
    void plus389AndEightDigits_isStoredWithoutSeparators() {
        assertThat(PhoneRules.problem("+389 70 123 456")).isNull();
        assertThat(PhoneRules.normalize("+389 70 123 456")).isEqualTo("+38970123456");
    }

    @Test
    void foreignNumber_keepsItsPlus_andLosesItsSeparators() {
        assertThat(PhoneRules.normalize("+49 30 1234567")).isEqualTo("+49301234567");
        assertThat(PhoneRules.normalize("+4915123456789")).isEqualTo("+4915123456789");
    }

    @Test
    void foreignNumber_of7To15Digits_isAccepted() {
        assertThat(PhoneRules.normalize("+1234567")).isEqualTo("+1234567");
        assertThat(PhoneRules.normalize("+123456789012345")).isEqualTo("+123456789012345");
    }

    @Test
    void foreignNumber_under7OrOver15Digits_isRefused() {
        assertThat(PhoneRules.problem("+123456")).isEqualTo(PhoneRules.INVALID);
        assertThat(PhoneRules.problem("+1234567890123456")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void foreignNumberWithoutPlus_isRefused() {
        assertThat(PhoneRules.problem("49 30 1234567")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void doubleZeroInsteadOfPlus_isRefused() {
        assertThat(PhoneRules.problem("0038970123456")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void localNumberWithoutItsLeadingZero_isRefused() {
        assertThat(PhoneRules.problem("70123456")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void zeroAfterPlus389_isRefused() {
        assertThat(PhoneRules.problem("+389 070 123 456")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void localNumberWithTooFewOrTooManyDigits_isRefused() {
        assertThat(PhoneRules.problem("070 123 45")).isEqualTo(PhoneRules.INVALID);
        assertThat(PhoneRules.problem("070 123 4567")).isEqualTo(PhoneRules.INVALID);
        assertThat(PhoneRules.problem("+389 70 123 45")).isEqualTo(PhoneRules.INVALID);
        assertThat(PhoneRules.problem("+389 70 123 4567")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void letters_areRefused() {
        assertThat(PhoneRules.problem("070 ABC 456")).isEqualTo(PhoneRules.INVALID);
        assertThat(PhoneRules.problem("070 123 456 доцна")).isEqualTo(PhoneRules.INVALID);
    }

    @Test
    void emptyOrMissing_isRefused_withItsOwnMessage() {
        assertThat(PhoneRules.problem(null)).isEqualTo("Внесете телефонски број.");
        assertThat(PhoneRules.problem("")).isEqualTo("Внесете телефонски број.");
        assertThat(PhoneRules.problem("   ")).isEqualTo("Внесете телефонски број.");
    }

    @Test
    void theRefusal_showsTheExpectedForms() {
        assertThat(PhoneRules.INVALID).contains("070 123 456", "+389 70 123 456", "+49 30 1234567");
    }

    @Test
    void normalize_ofARefusedPhone_throws() {
        assertThatThrownBy(() -> PhoneRules.normalize("0038970123456")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PhoneRules.normalize(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void searchText_readsALeadingZeroAsPlus389() {
        assertThat(PhoneRules.searchText("070123")).isEqualTo("+38970123");
        assertThat(PhoneRules.searchText("070-123")).isEqualTo("+38970123");
    }

    @Test
    void searchText_keepsAPlusAndDropsTheSeparators() {
        assertThat(PhoneRules.searchText("+389 70 12")).isEqualTo("+3897012");
    }

    @Test
    void searchText_ofDigitsWithoutALeadingZeroOrPlus_looksAnywhereInTheNumber() {
        assertThat(PhoneRules.searchText("123 456")).isEqualTo("123456");
    }

    @Test
    void searchText_withLetters_isNotAPhoneSearch() {
        assertThat(PhoneRules.searchText("Ана")).isNull();
        assertThat(PhoneRules.searchText("Ана 070")).isNull();
        assertThat(PhoneRules.searchText("")).isNull();
        assertThat(PhoneRules.searchText(null)).isNull();
    }

    @Test
    void annotation_reportsTheSameMessage() {
        assertThat(this.validator.validate(new CustomerForm("0038970123456")))
                .singleElement()
                .satisfies(violation -> assertThat(violation.getMessage()).isEqualTo(PhoneRules.INVALID));
        assertThat(this.validator.validate(new CustomerForm(" ")))
                .singleElement()
                .satisfies(violation -> assertThat(violation.getMessage()).isEqualTo("Внесете телефонски број."));
        assertThat(this.validator.validate(new CustomerForm("070/123-456"))).isEmpty();
    }
}
