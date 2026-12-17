package mk.ukim.finki.autocare.model.validation;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The VIN rule: optional; if entered, exactly 17 Latin letters and digits without I, O and Q. Spaces typed
 * inside it are removed and it's stored in upper case; an empty VIN is stored as empty.
 */
class VinRulesTest {

    private static final String VIN = "WVWZZZ1KZFW123456";

    private record VehicleForm(@ValidVin String vin) {
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void seventeenLettersAndDigits_isAccepted() {
        assertThat(VinRules.problem(VIN)).isNull();
        assertThat(VinRules.normalize(VIN)).isEqualTo(VIN);
    }

    @Test
    void lowerCase_isStoredInUpperCase() {
        assertThat(VinRules.normalize("wvwzzz1kzfw123456")).isEqualTo(VIN);
    }

    @Test
    void spacesTypedInside_areRemoved() {
        assertThat(VinRules.problem("WVW ZZZ 1KZ FW123456")).isNull();
        assertThat(VinRules.normalize(" wvw zzz 1kz fw123456 ")).isEqualTo(VIN);
    }

    @Test
    void theLettersIOAndQ_areRefused_inEitherCase() {
        for (String letter : new String[]{"I", "O", "Q", "i", "o", "q"}) {
            assertThat(VinRules.problem("WVWZZZ1KZFW12345" + letter)).as(letter).isEqualTo(VinRules.INVALID);
        }
    }

    @Test
    void sixteenOrEighteenCharacters_isRefused() {
        assertThat(VinRules.problem(VIN.substring(1))).isEqualTo(VinRules.INVALID);
        assertThat(VinRules.problem(VIN + "7")).isEqualTo(VinRules.INVALID);
    }

    @Test
    void aDash_isRefused_becauseOnlySpacesAreRemoved() {
        assertThat(VinRules.problem("WVWZZZ1KZ-W123456")).isEqualTo(VinRules.INVALID);
        assertThat(VinRules.problem("WVWZZZ-1KZFW123456")).isEqualTo(VinRules.INVALID);
    }

    @Test
    void cyrillicLetters_areRefused() {
        assertThat(VinRules.problem("WVWZZZ1KZFW12345А")).isEqualTo(VinRules.INVALID);
    }

    @Test
    void emptyOrMissing_isAccepted_andStoredAsEmpty() {
        for (String empty : new String[]{null, "", "   "}) {
            assertThat(VinRules.problem(empty)).isNull();
            assertThat(VinRules.normalize(empty)).isNull();
        }
    }

    @Test
    void theRefusal_showsTheExpectedForm() {
        assertThat(VinRules.INVALID).contains("17", "I, O и Q", VIN);
    }

    @Test
    void normalize_ofARefusedVin_throws() {
        assertThatThrownBy(() -> VinRules.normalize("WVWZZZ1KZFW12345O")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void annotation_reportsTheSameMessage() {
        assertThat(this.validator.validate(new VehicleForm("WVWZZZ1KZFW12345O")))
                .singleElement()
                .satisfies(violation -> assertThat(violation.getMessage()).isEqualTo(VinRules.INVALID));
        assertThat(this.validator.validate(new VehicleForm(""))).isEmpty();
        assertThat(this.validator.validate(new VehicleForm(null))).isEmpty();
    }
}
