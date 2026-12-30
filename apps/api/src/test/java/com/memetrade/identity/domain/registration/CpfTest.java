package com.memetrade.identity.domain.registration;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.testsupport.TestCpfs;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** 261229-cadastro-usuario U1, Step 5, written before the code (BR1.6, BR3.3, BR3.4): the digits of a CPF. */
class CpfTest {

    @Test
    void acceptsTheElevenDigitsWithOrWithoutPunctuationAndSpaces() {
        String digits = TestCpfs.number(1);

        assertThat(Cpf.parse(digits)).isPresent();
        assertThat(Cpf.parse(TestCpfs.punctuated(1))).isEqualTo(Cpf.parse(digits));
        assertThat(Cpf.parse("  " + TestCpfs.punctuated(1) + " ")).isEqualTo(Cpf.parse(digits));
        assertThat(Cpf.parse(digits).orElseThrow().revealForProtection()).isEqualTo(digits);
    }

    /** Worked examples of the check digits, on numbers invented to explain the rule. */
    @Test
    void theCheckDigitsFollowTheRuleOfTheTaxAuthority() {
        // 111.444.777: sum 162, rest 8, first digit 3; sum 204, rest 6, second digit 5.
        assertThat(Cpf.parse("11144477735")).isPresent();
        assertThat(Cpf.parse("11144477734")).isEmpty();
        assertThat(Cpf.parse("11144477725")).isEmpty();
        // A rest below 2 gives the digit 0: 000.000.001 has sum 2, rest 2, digit 9; then sum 21, rest 10, digit 1.
        assertThat(Cpf.parse("00000000191")).isPresent();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "00000000000",
                "11111111111",
                "22222222222",
                "33333333333",
                "44444444444",
                "55555555555",
                "66666666666",
                "77777777777",
                "88888888888",
                "99999999999",
                "999.999.999-99"
            })
    void refusesTheTenNumbersWithEqualDigitsEvenWithRightCheckDigits(String repeated) {
        assertThat(Cpf.parse(repeated)).isEmpty();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(
            strings = {
                "",
                "   ",
                "1114447773",
                "111444777355",
                "111/444/777-35",
                "1114447773a",
                "\u0661\u0661\u0661\u0664\u0664\u0664\u0667\u0667\u0667\u0663\u0665",
                "111\u00a0444\u00a0777\u00a035"
            })
    void refusesAnythingThatIsNotElevenDigitsFromZeroToNine(String wrong) {
        assertThat(Cpf.parse(wrong)).isEmpty();
    }

    @Test
    void theStandardTextIsTheMask() {
        assertThat(Cpf.parse("11144477735").orElseThrow().toString()).isEqualTo("***.444.777-**");
        assertThat(Cpf.parse("11144477735").orElseThrow())
                .hasSameHashCodeAs(Cpf.parse("111.444.777-35").orElseThrow())
                .isNotEqualTo("11144477735");
    }

    /** BR8.2: the test helper gives valid, distinct and repeatable numbers. */
    @Test
    void theTestHelperGivesValidDistinctAndRepeatableNumbers() {
        Set<String> seen = new HashSet<>();
        for (int n = 0; n < 2_000; n++) {
            String cpf = TestCpfs.number(n);
            assertThat(Cpf.parse(cpf)).as("number %d", n).isPresent();
            assertThat(seen.add(cpf)).isTrue();
        }
        assertThat(TestCpfs.number(7)).isEqualTo(TestCpfs.number(7));
    }
}
