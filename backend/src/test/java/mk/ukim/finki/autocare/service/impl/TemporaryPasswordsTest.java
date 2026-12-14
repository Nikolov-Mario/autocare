package mk.ukim.finki.autocare.service.impl;

import mk.ukim.finki.autocare.model.validation.PasswordRules;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TemporaryPasswordsTest {

    @Test
    void everyPassword_followsTheRule_hasNoLookAlikes_andIsDifferent() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            String password = TemporaryPasswords.generate();
            assertThat(password).hasSize(12).doesNotContainPattern("[0O1lI]");
            assertThat(PasswordRules.isValid(password)).isTrue();
            seen.add(password);
        }
        assertThat(seen).hasSize(500);
    }
}
