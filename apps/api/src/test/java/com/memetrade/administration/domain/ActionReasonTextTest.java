package com.memetrade.administration.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.registration.Cpf;
import com.memetrade.testsupport.TestCpfs;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** 261229-cadastro-usuario U6, Step 6, written before the code (BR3.5, NFR2.4, SD-5): the reason of an administrator. */
class ActionReasonTextTest {

    private static final String DIGITS = TestCpfs.number(8101);

    @Test
    void theSpacesAroundAreNotPartOfTheReason() {
        assertThat(reason("  the person asked by e-mail \n").text()).isEqualTo("the person asked by e-mail");
        assertThat(reason("x").text()).isEqualTo("x");
    }

    /** 500 characters as the database counts them, so an emoji is one. */
    @Test
    void itHasAtMostFiveHundredCharacters() {
        assertThat(check("é".repeat(499) + "\uD83D\uDE00")).isInstanceOf(ActionReasonText.Check.Right.class);
        assertThat(check(" " + "a".repeat(500) + " ")).isInstanceOf(ActionReasonText.Check.Right.class);
        assertThat(check("a".repeat(501))).isInstanceOf(ActionReasonText.Check.Wrong.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\n\t ", "a\u0000b"})
    void withoutAnythingToReadItIsWrong(String raw) {
        assertThat(check(raw)).isInstanceOf(ActionReasonText.Check.Wrong.class);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"%s", "%s.%s.%s-%s", "%s-%s-%s-%s", "%s/%s/%s/%s", "%s %s %s %s", "%s.%s %s/%s", "%s%s%s-%s"})
    void aCpfInAnyUsualFormIsRefused(String form) {
        String cpf = form.equals("%s")
                ? DIGITS
                : form.formatted(
                        DIGITS.substring(0, 3), DIGITS.substring(3, 6), DIGITS.substring(6, 9), DIGITS.substring(9));

        for (String text :
                new String[] {cpf, "the right one is " + cpf + ", as asked", "cpf:" + cpf + ".", "111 " + cpf}) {
            assertThat(check(text))
                    .as(form)
                    .isInstanceOfSatisfying(ActionReasonText.Check.Wrong.class, wrong -> assertThat(wrong.message())
                            .doesNotContain(DIGITS.substring(0, 3)));
        }
    }

    @Test
    void aNumberThatIsNotACpfIsPartOfTheReason() {
        String wrongDigit = DIGITS.substring(0, 10) + (char) ('0' + (DIGITS.charAt(10) - '0' + 1) % 10);
        for (String text : new String[] {
            "protocol " + wrongDigit,
            "protocol 1" + DIGITS,
            "protocol " + DIGITS + "9",
            "11111111111",
            "call 11 91234-5678 on 2026-12-31",
            "case 12345"
        }) {
            assertThat(check(text)).as(text).isInstanceOf(ActionReasonText.Check.Right.class);
        }
    }

    @Test
    void itsStandardTextHidesIt() {
        assertThat(reason("the person asked").toString()).doesNotContain("person");
        assertThat(check("the person asked").toString()).doesNotContain("person");
    }

    private static ActionReasonText reason(String raw) {
        return ((ActionReasonText.Check.Right) check(raw)).reason();
    }

    private static ActionReasonText.Check check(String raw) {
        return ActionReasonText.check(raw, digits -> Cpf.parse(digits).isPresent());
    }
}
