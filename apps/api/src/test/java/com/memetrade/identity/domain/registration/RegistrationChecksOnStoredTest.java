package com.memetrade.identity.domain.registration;

import static org.assertj.core.api.Assertions.assertThat;

import com.memetrade.identity.domain.registration.RegistrationChecks.Result;
import com.memetrade.testsupport.TestCpfs;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * 261229-cadastro-usuario U6, Step 4, written before the code (BR1.2, BR1.4, BR2.2, BR3.2, BR3.3; NFR11.1): the checks
 * of a change made by the person and of a correction made by an administrator, over what is stored.
 */
class RegistrationChecksOnStoredTest {

    private static final String NAME = "Pessoa de Teste";
    private static final String EMAIL = "pessoa@example.test";
    private static final LocalDate BIRTH = LocalDate.parse("1990-05-17");

    /** 23:30 of the 30th in São Paulo, already the 31st in UTC: "today" is the day of São Paulo. */
    private final RegistrationChecks checks =
            new RegistrationChecks(Clock.fixed(Instant.parse("2026-12-31T02:30:00Z"), ZoneOffset.UTC));

    /**
     * Every combination of the CPF: who asks, whether one is stored, the new country and what was typed. "ok" means
     * accepted; "new" means accepted with the CPF sent; "error" means a problem on the field of the CPF and no other.
     */
    @ParameterizedTest
    @CsvSource(textBlock = """
            person, stored, BR, none,  ok
            person, stored, BR, right, error
            person, stored, BR, wrong, error
            person, stored, PT, none,  ok
            person, stored, PT, right, error
            person, none,   BR, none,  error
            person, none,   BR, wrong, error
            person, none,   BR, right, new
            person, none,   PT, none,  ok
            person, none,   PT, right, error
            admin,  stored, BR, none,  ok
            admin,  stored, BR, right, new
            admin,  stored, BR, wrong, error
            admin,  stored, PT, none,  ok
            admin,  stored, PT, right, new
            admin,  none,   BR, none,  error
            admin,  none,   BR, right, new
            admin,  none,   PT, none,  ok
            admin,  none,   PT, right, error
            """)
    void theCpfFollowsWhoAsksWhatIsStoredAndTheCountry(
            String who, String storedCpf, String country, String typed, String expected) {
        String cpf =
                switch (typed) {
                    case "right" -> TestCpfs.punctuated(2);
                    case "wrong" -> "123";
                    default -> "  ";
                };

        Result result = check(who, stored("stored".equals(storedCpf)), NAME, EMAIL, country, "1990-05-17", cpf);

        if ("error".equals(expected)) {
            assertThat(result).isInstanceOfSatisfying(Result.Invalid.class, invalid -> assertThat(invalid.fields())
                    .extracting(FieldProblem::field)
                    .containsExactly("cpf"));
        } else {
            assertThat(result).isInstanceOfSatisfying(Result.Valid.class, valid -> assertThat(
                            valid.registration().cpf())
                    .isEqualTo("new".equals(expected) ? Cpf.parse(TestCpfs.number(2)) : Optional.empty()));
        }
    }

    @Test
    void everyWrongFieldComesAtOnceAndNoMessageHasAValue() {
        Result change = checks.checkChange(new RegistrationInput("Só", "sem-arroba", "ZZ", null, "987"), stored(true));
        Result correction =
                checks.checkCorrection(new RegistrationInput("Só", "sem-arroba", "ZZ", "ontem", "987"), stored(true));

        assertThat(fields(change)).containsExactly("fullName", "email", "country", "cpf");
        assertThat(fields(correction)).containsExactly("fullName", "email", "country", "birthDate", "cpf");
        assertThat(((Result.Invalid) correction).fields().toString())
                .doesNotContain("Só", "sem-arroba", "ZZ", "ontem", "987");
    }

    /** BR1.2: the birth date is not part of the change, and the age is not checked again. */
    @Test
    void theChangeKeepsTheStoredBirthDateWithoutCheckingTheAge() {
        StoredRegistration young = stored(true, LocalDate.parse("2015-01-01"));

        Result result = checks.checkChange(new RegistrationInput(NAME, EMAIL, "PT", null, null), young);

        assertThat(result).isInstanceOfSatisfying(Result.Valid.class, valid -> assertThat(
                        valid.registration().birthDate())
                .isEqualTo("2015-01-01"));
    }

    /** BR3.2: 18 on the day, in São Paulo, and only when the birth date changes. */
    @ParameterizedTest
    @CsvSource({"2008-12-30,true", "2008-12-31,false", "2015-01-01,true"})
    void theCorrectionChecksTheAgeOnlyOfANewBirthDate(LocalDate birthDate, boolean accepted) {
        // The third one is a child whose stored date did not change: the other fields can still be corrected.
        LocalDate stored = birthDate.getYear() == 2015 ? birthDate : BIRTH;

        Result result = checks.checkCorrection(
                new RegistrationInput(NAME, EMAIL, "PT", birthDate.toString(), null), stored(true, stored));

        assertThat(result).isInstanceOf(accepted ? Result.Valid.class : Result.Underage.class);
    }

    @Test
    void theFieldsAreCheckedBeforeTheAge() {
        assertThat(fields(checks.checkCorrection(
                        new RegistrationInput("Só", EMAIL, "PT", "2015-01-01", null), stored(true))))
                .containsExactly("fullName");
    }

    /** BR2.2, BR2.3: only what really changed, in the order of the contract, after the values are normalised. */
    @Test
    void theDifferenceNamesOnlyWhatChanged() {
        StoredRegistration stored = stored(true);

        assertThat(difference(stored, "  " + NAME + " ", " PESSOA@example.TEST", "BR", BIRTH, Optional.empty()))
                .isEmpty();
        assertThat(difference(stored, NAME, EMAIL, "BR", BIRTH, Optional.of(protectedCpf("same-mark"))))
                .as("the CPF is compared by its mark")
                .isEmpty();
        assertThat(difference(
                        stored,
                        "Outra Pessoa",
                        "outra@example.test",
                        "PT",
                        LocalDate.parse("1991-01-01"),
                        Optional.of(protectedCpf("another-mark"))))
                .containsExactly("fullName", "email", "country", "birthDate", "cpf");
        assertThat(difference(stored(false), NAME, EMAIL, "BR", BIRTH, Optional.of(protectedCpf("same-mark"))))
                .containsExactly("country", "cpf");
    }

    @Test
    void theStoredRegistrationNeverShowAValue() {
        assertThat(stored(true).toString()).doesNotContain(NAME, EMAIL, "1990", "same-mark");
    }

    private List<String> difference(
            StoredRegistration stored,
            String name,
            String email,
            String country,
            LocalDate birthDate,
            Optional<ProtectedCpf> cpf) {
        CheckedRegistration checked = ((Result.Valid) checks.checkCorrection(
                        new RegistrationInput(name, email, country, birthDate.toString(), null), stored(true)))
                .registration();
        return stored.differencesTo(checked, cpf);
    }

    private Result check(
            String who,
            StoredRegistration stored,
            String name,
            String email,
            String country,
            String birthDate,
            String cpf) {
        return "admin".equals(who)
                ? checks.checkCorrection(new RegistrationInput(name, email, country, birthDate, cpf), stored)
                : checks.checkChange(new RegistrationInput(name, email, country, null, cpf), stored);
    }

    private static List<String> fields(Result result) {
        return ((Result.Invalid) result)
                .fields().stream().map(FieldProblem::field).toList();
    }

    private static StoredRegistration stored(boolean cpf) {
        return stored(cpf, BIRTH);
    }

    private static StoredRegistration stored(boolean cpf, LocalDate birthDate) {
        Instant then = Instant.parse("2026-01-01T00:00:00Z");
        return new StoredRegistration(
                UUID.randomUUID(),
                UUID.randomUUID(),
                NAME,
                EMAIL,
                cpf ? "BR" : "PT",
                birthDate,
                cpf ? Optional.of(protectedCpf("same-mark")) : Optional.empty(),
                3,
                then,
                then);
    }

    private static ProtectedCpf protectedCpf(String mark) {
        return new ProtectedCpf(new byte[] {1}, 1, mark);
    }
}
