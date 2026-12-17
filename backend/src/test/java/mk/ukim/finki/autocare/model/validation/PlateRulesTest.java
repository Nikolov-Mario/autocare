package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The plate rule: Latin letters, digits, spaces and dashes, at most 15 characters, with at least one letter or
 * digit. Stored in upper case with runs of spaces made one, dashes kept; compared without spaces and dashes.
 */
class PlateRulesTest {

    private record VehicleForm(@ValidPlate String plate) {
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void sameLettersAndDigits_withSpacesOrDashes_areTheSamePlate() {
        String spaced = PlateRules.key(PlateRules.normalize("SK 1234 AB"));
        String dashed = PlateRules.key(PlateRules.normalize("sk-1234-ab"));

        assertThat(spaced).isEqualTo("SK1234AB");
        assertThat(dashed).isEqualTo(spaced);
    }

    @Test
    void normalize_upperCases_makesRunsOfSpacesOne_andKeepsTheDashes() {
        assertThat(PlateRules.normalize("sk  1234-ab")).isEqualTo("SK 1234-AB");
        assertThat(PlateRules.normalize("  sk 1234 ab  ")).isEqualTo("SK 1234 AB");
    }

    @Test
    void foreignPlate_isAccepted_becauseTheLayoutIsNotChecked() {
        assertThat(PlateRules.problem("M-AB 1234")).isNull();
        assertThat(PlateRules.normalize("m-ja 4521")).isEqualTo("M-JA 4521");
    }

    @Test
    void cyrillicLetters_areRefused() {
        assertThat(PlateRules.problem("СК 1234 АБ")).isEqualTo(PlateRules.INVALID);
        assertThat(PlateRules.problem("SK 1234 АБ")).isEqualTo(PlateRules.INVALID);
    }

    @Test
    void otherCharacters_areRefused() {
        assertThat(PlateRules.problem("SK.1234")).isEqualTo(PlateRules.INVALID);
        assertThat(PlateRules.problem("SK/1234")).isEqualTo(PlateRules.INVALID);
        assertThat(PlateRules.problem("SK_1234")).isEqualTo(PlateRules.INVALID);
    }

    @Test
    void fifteenCharacters_isAccepted_andSixteenIsRefused() {
        assertThat(PlateRules.problem("SK 1234 ABCDEFG")).isNull();
        assertThat(PlateRules.problem("SK 1234 ABCDEFGH")).isEqualTo("Табличката може да има најмногу 15 знаци.");
    }

    @Test
    void theLimit_countsThePlateOnceRunsOfSpacesAreMadeOne() {
        assertThat(PlateRules.problem("  SK   1234    ABCDEFG  ")).isNull();
    }

    @Test
    void dashesAndSpacesOnly_areRefused() {
        assertThat(PlateRules.problem("- -")).isEqualTo(PlateRules.INVALID);
        assertThat(PlateRules.problem("---")).isEqualTo(PlateRules.INVALID);
    }

    @Test
    void emptyOrMissing_isRefused_withItsOwnMessage() {
        assertThat(PlateRules.problem(null)).isEqualTo("Внесете регистарска табличка.");
        assertThat(PlateRules.problem("")).isEqualTo("Внесете регистарска табличка.");
        assertThat(PlateRules.problem("   ")).isEqualTo("Внесете регистарска табличка.");
    }

    @Test
    void theRefusal_showsTheExpectedForm() {
        assertThat(PlateRules.INVALID).contains("латински", "SK 1234 AB");
    }

    @Test
    void normalize_ofARefusedPlate_throws() {
        assertThatThrownBy(() -> PlateRules.normalize("СК 1234 АБ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void searchKey_upperCasesAndDropsSpacesAndDashes() {
        assertThat(PlateRules.searchKey("sk 1234-a")).isEqualTo("SK1234A");
        assertThat(PlateRules.searchKey("1234-ab")).isEqualTo("1234AB");
    }

    @Test
    void searchKey_ofNothingButSpacesAndDashes_isEmpty() {
        assertThat(PlateRules.searchKey(null)).isEmpty();
        assertThat(PlateRules.searchKey("")).isEmpty();
        assertThat(PlateRules.searchKey(" - - ")).isEmpty();
    }

    @Test
    void searchKey_keepsEveryOtherCharacter_soCyrillicStaysCyrillic() {
        assertThat(PlateRules.searchKey("SK.1234")).isEqualTo("SK.1234");
        assertThat(PlateRules.searchKey("5%_!")).isEqualTo("5%_!");
        assertThat(PlateRules.searchKey("ск1234")).isEqualTo("СК1234");
    }

    @Test
    void annotation_reportsTheSameMessage() {
        assertThat(this.validator.validate(new VehicleForm("СК 1234 АБ")))
                .singleElement()
                .satisfies(violation -> assertThat(violation.getMessage()).isEqualTo(PlateRules.INVALID));
        assertThat(this.validator.validate(new VehicleForm("sk  1234-ab"))).isEmpty();
    }
}
