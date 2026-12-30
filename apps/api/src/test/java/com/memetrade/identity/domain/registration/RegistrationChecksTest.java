package com.memetrade.identity.domain.registration;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.registration.RegistrationChecks.Result;
import com.memetrade.shared.email.EmailAddress;
import com.memetrade.testsupport.MutableClock;
import com.memetrade.testsupport.TestCpfs;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * 261229-cadastro-usuario U1, Step 5, written before the code (BR1.1 to BR1.6, BR2.1, BR2.2, BR3.4; US2.1 to US2.3): the
 * fields, the age and the e-mail of the invitation, without Spring and without a database.
 */
class RegistrationChecksTest {

    private static final String EMAIL = "pessoa@example.test";
    private static final Optional<EmailAddress> INVITE = EmailAddress.parse(EMAIL);

    private final MutableClock clock = new MutableClock();
    private final RegistrationChecks checks = new RegistrationChecks(clock);

    @BeforeEach
    void noonInSaoPaulo() {
        clock.set(Instant.parse("2026-12-29T15:00:00Z"));
    }

    @Test
    void acceptsAPersonOfBrazilAndKeepsTheValuesNormalised() {
        Result result = checks.check(
                new RegistrationInput(
                        "  Pessoa de Teste  ", " Pessoa@Example.TEST ", "BR", "1990-05-17", TestCpfs.punctuated(1)),
                INVITE);

        assertThat(result).isInstanceOfSatisfying(Result.Valid.class, valid -> {
            CheckedRegistration person = valid.registration();
            assertThat(person.fullName()).isEqualTo("Pessoa de Teste");
            assertThat(person.email().value()).isEqualTo(EMAIL);
            assertThat(person.country()).isEqualTo("BR");
            assertThat(person.birthDate()).isEqualTo(LocalDate.parse("1990-05-17"));
            assertThat(person.cpf()).isEqualTo(Cpf.parse(TestCpfs.number(1)));
        });
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void acceptsAPersonOfAnotherCountryWithoutACpf(String cpf) {
        assertThat(checks.check(new RegistrationInput("Pessoa de Teste", EMAIL, "PT", "1990-05-17", cpf), INVITE))
                .isInstanceOfSatisfying(
                        Result.Valid.class,
                        valid -> assertThat(valid.registration().cpf()).isEmpty());
    }

    @Test
    void returnsEveryErrorAtOnceInTheOrderOfTheScreen() {
        assertThat(fields(new RegistrationInput("Pessoa", "not an e-mail", "BR", "2026-02-30", "123")))
                .containsExactly("fullName", "email", "birthDate", "cpf");
        assertThat(fields(new RegistrationInput(null, null, null, null, null)))
                .containsExactly("fullName", "email", "country", "birthDate");
        assertThat(fields(new RegistrationInput("", "", "", "", "")))
                .containsExactly("fullName", "email", "country", "birthDate");
        assertThat(fields(new RegistrationInput(null, null, "BR", null, null)))
                .containsExactly("fullName", "email", "birthDate", "cpf");
    }

    /** BR1.1, BR3.4: a message says how to correct and never repeats what the person typed. */
    @Test
    void theMessagesNeverRepeatTheValues() {
        RegistrationInput input = new RegistrationInput("Xyzzy", "xyzzy-mail", "QQ", "1899-13-45", "98765");
        assertThat(checks.check(input, INVITE))
                .isInstanceOfSatisfying(Result.Invalid.class, invalid -> assertThat(invalid.fields())
                        .allSatisfy(field -> assertThat(field.message())
                                .isNotBlank()
                                .doesNotContain("Xyzzy", "xyzzy", "QQ", "1899", "98765")));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Pessoa Teste",
                "José D'Ávila-Souza",
                "Мария Тестова",
                "田 中",
                "Pessoa\u00a0Teste",
                "Pessoa  de   Teste",
                "A B"
            })
    void acceptsNamesOfTwoWordsInAnyAlphabet(String name) {
        assertThat(fields(person(name, "1990-01-01"))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "Pessoa",
                "Pessoa 123",
                "Pessoa -",
                "12 34",
                "Pessoa\tTeste",
                "Pessoa de\nTeste",
                "Pessoa de\u200bTeste Um",
                "Pessoa de\u2028Teste",
                "Pessoa de \ud800Teste",
                "Pessoa de \ue000Teste",
                "Pessoa de \u0378Teste"
            })
    void refusesNamesOfOneWordOrWithForbiddenCharacters(String name) {
        assertThat(fields(person(name, "1990-01-01"))).containsExactly("fullName");
    }

    @Test
    void aNameHasAtMost120Units() {
        assertThat(fields(person("Pessoa " + "a".repeat(113), "1990-01-01"))).isEmpty();
        assertThat(fields(person("Pessoa " + "a".repeat(114), "1990-01-01"))).containsExactly("fullName");
        // The spaces of the ends do not count.
        assertThat(fields(person("  Pessoa " + "a".repeat(113) + "  ", "1990-01-01")))
                .isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"br", "XX", "Brasil", "UK", " BR"})
    void anInvalidCountryIsTheOnlyErrorEvenWithAWrongCpf(String country) {
        assertThat(fields(new RegistrationInput("Pessoa de Teste", EMAIL, country, "1990-01-01", "123")))
                .containsExactly("country");
    }

    @Test
    void theCpfIsRequiredInBrazilAndRefusedElsewhere() {
        assertThat(fields(new RegistrationInput("Pessoa de Teste", EMAIL, "BR", "1990-01-01", null)))
                .containsExactly("cpf");
        assertThat(fields(new RegistrationInput("Pessoa de Teste", EMAIL, "BR", "1990-01-01", "11111111111")))
                .containsExactly("cpf");
        assertThat(fields(new RegistrationInput("Pessoa de Teste", EMAIL, "PT", "1990-01-01", TestCpfs.number(1))))
                .containsExactly("cpf");
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "2026-02-29",
                "2026-13-01",
                "2026-00-10",
                "01/01/1990",
                "1990-1-1",
                "19900101",
                "+1990-01-01",
                " 1990-01-01",
                "1990-01-01T00:00:00Z",
                "2026-12-30",
                "1906-12-28"
            })
    void refusesDatesThatDoNotExistAreInTheFutureOrTooOld(String date) {
        assertThat(fields(person("Pessoa de Teste", date))).containsExactly("birthDate");
    }

    @Test
    void theSameDay120YearsAgoIsAccepted() {
        assertThat(fields(person("Pessoa de Teste", "1906-12-29"))).isEmpty();
    }

    /** BR1.5, BR2.1: today is the day of São Paulo, three hours behind UTC. */
    @Test
    void theDayIsTheOneOfSaoPaulo() {
        // 01:00 UTC of the 30th is still the 29th in São Paulo.
        clock.set(Instant.parse("2026-12-30T01:00:00Z"));
        assertThat(fields(person("Pessoa de Teste", "2026-12-30"))).containsExactly("birthDate");
        assertThat(checks.check(person("Pessoa de Teste", "2008-12-30"), INVITE))
                .isInstanceOf(Result.Underage.class);

        clock.set(Instant.parse("2026-12-30T03:00:00Z"));
        assertThat(checks.check(person("Pessoa de Teste", "2008-12-30"), INVITE))
                .isInstanceOf(Result.Valid.class);
    }

    @Test
    void whoTurns18TodayPassesAndTomorrowDoesNot() {
        assertThat(checks.check(person("Pessoa de Teste", "2008-12-29"), INVITE))
                .isInstanceOf(Result.Valid.class);
        assertThat(checks.check(person("Pessoa de Teste", "2008-12-30"), INVITE))
                .isInstanceOf(Result.Underage.class);
        assertThat(checks.check(person("Pessoa de Teste", "2026-12-29"), INVITE))
                .isInstanceOf(Result.Underage.class);
    }

    @ParameterizedTest
    @CsvSource({"2026-02-28T15:00:00Z,false", "2026-03-01T15:00:00Z,true"})
    void whoWasBornOnTheTwentyNinthOfFebruaryTurns18OnTheFirstOfMarch(Instant now, boolean adult) {
        clock.set(now);
        assertThat(checks.check(person("Pessoa de Teste", "2008-02-29"), INVITE))
                .isInstanceOf(adult ? Result.Valid.class : Result.Underage.class);
    }

    /** BR2.2: compared after normalising; the age comes first and the fields before both. */
    @Test
    void theEmailMustBeTheOneOfTheInvitation() {
        Optional<EmailAddress> other = EmailAddress.parse("convite@example.test");
        assertThat(checks.check(person("Pessoa de Teste", "1990-01-01"), other))
                .isInstanceOf(Result.EmailMismatch.class);
        assertThat(checks.check(person("Pessoa de Teste", "2010-01-01"), other)).isInstanceOf(Result.Underage.class);
        assertThat(checks.check(person("Pessoa", "2010-01-01"), other)).isInstanceOf(Result.Invalid.class);
        // Without an e-mail to compare, only the fields and the age count.
        assertThat(checks.check(person("Pessoa de Teste", "1990-01-01"), Optional.empty()))
                .isInstanceOf(Result.Valid.class);
    }

    /** BR3.4, NFR2.1: every object with a value of the person hides it in its standard text. */
    @Test
    void noObjectShowsAValueInItsStandardText() {
        RegistrationInput input =
                new RegistrationInput("Pessoa de Teste", EMAIL, "BR", "1990-05-17", TestCpfs.number(3));
        Result valid = checks.check(input, INVITE);
        CheckedRegistration person = ((Result.Valid) valid).registration();
        ProtectedCpf stored = new ProtectedCpf(new byte[] {1, 2, 3}, 1, "fingerprint-of-the-cpf");

        for (Object object : List.of(input, valid, person, person.cpf().orElseThrow(), person.email(), stored)) {
            assertThat(object.toString())
                    .as(object.getClass().getSimpleName())
                    .doesNotContain("Pessoa", EMAIL, "1990", TestCpfs.number(3), "fingerprint-of", "[1, 2, 3]");
        }
    }

    private static RegistrationInput person(String name, String birthDate) {
        return new RegistrationInput(name, EMAIL, "PT", birthDate, null);
    }

    private List<String> fields(RegistrationInput input) {
        return checks.check(input, INVITE) instanceof Result.Invalid invalid
                ? invalid.fields().stream().map(FieldProblem::field).toList()
                : List.of();
    }
}
