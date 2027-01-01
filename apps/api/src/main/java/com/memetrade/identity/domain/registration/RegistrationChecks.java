package com.memetrade.identity.domain.registration;

import com.memetrade.shared.email.EmailAddress;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Month;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The checks of a registration that need nobody else: the fields, the age and the e-mail of the invitation
 * (261229-cadastro-usuario BR1.1 to BR1.6, BR2.1, BR2.2). It has no repository, so it cannot tell whether a CPF already
 * has an account (BR2.6, SD-7). The check before the signature and the creation use this same class (BR4.2), and so do
 * the change by the person and the correction by an administrator (U6).
 */
public class RegistrationChecks {

    public static final int MINIMUM_AGE = 18;
    public static final int MAXIMUM_AGE = 120;
    public static final int MAX_NAME_LENGTH = 120;

    /** "Today" is the day of São Paulo, whatever the country of the person (BR1.5, BR2.1). */
    public static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private static final Pattern DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");

    /** The answer of the checks; the objects never show a value of the person. */
    public sealed interface Result {

        /** Every check accepted. */
        record Valid(CheckedRegistration registration) implements Result {}

        /** Every field refused at once, in the order of the screen (BR1.1). */
        record Invalid(List<FieldProblem> fields) implements Result {
            public Invalid {
                fields = List.copyOf(fields);
            }
        }

        /** The person is not 18 yet (BR2.1). */
        record Underage() implements Result {}

        /** The e-mail is not the one of the invitation (BR2.2); the answer never says which one it is. */
        record EmailMismatch() implements Result {}
    }

    private final Clock clock;

    public RegistrationChecks(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Fields, then age, then e-mail, stopping at the first refusal.
     *
     * @param inviteEmail normalised e-mail of the invitation; empty when there is none to compare
     */
    public Result check(RegistrationInput input, Optional<EmailAddress> inviteEmail) {
        LocalDate today = today();
        Fields fields = new Fields();
        String fullName = fields.fullName(input);
        Optional<EmailAddress> email = fields.email(input);
        boolean knownCountry = fields.country(input);
        Optional<LocalDate> birthDate = fields.birthDate(birthDate(input.birthDate(), today));
        Optional<Cpf> cpf = fields.firstCpf(input, knownCountry);
        if (fields.wrong()) {
            return fields.invalid();
        }

        if (eighteenthBirthday(birthDate.get()).isAfter(today)) {
            return new Result.Underage();
        }
        if (inviteEmail.isPresent() && !inviteEmail.equals(email)) {
            return new Result.EmailMismatch();
        }
        return new Result.Valid(new CheckedRegistration(fullName, email.get(), input.country(), birthDate.get(), cpf));
    }

    /**
     * U6 (BR1.2, BR1.4): the name, the e-mail and the country, by the person, over what is stored. The birth date is not
     * part of the change, so the age is not checked again. A CPF is taken only when there is none and the person now
     * lives in Brazil.
     *
     * @return only {@link Result.Valid}, with the stored birth date and the CPF that was sent, or {@link Result.Invalid}
     */
    public Result checkChange(RegistrationInput input, StoredRegistration stored) {
        Fields fields = new Fields();
        String fullName = fields.fullName(input);
        Optional<EmailAddress> email = fields.email(input);
        boolean knownCountry = fields.country(input);
        Optional<Cpf> cpf = stored.cpf().isPresent() ? fields.noOtherCpf(input) : fields.firstCpf(input, knownCountry);
        return fields.wrong()
                ? fields.invalid()
                : new Result.Valid(
                        new CheckedRegistration(fullName, email.get(), input.country(), stored.birthDate(), cpf));
    }

    /**
     * U6 (BR3.2, BR3.3): every field, by an administrator, over what is stored. The age is checked only when the birth
     * date changes. A blank CPF keeps the stored one, and one that is sent replaces it wherever the person lives.
     *
     * @return {@link Result.Valid} with the CPF that was sent, {@link Result.Invalid} or {@link Result.Underage}
     */
    public Result checkCorrection(RegistrationInput input, StoredRegistration stored) {
        LocalDate today = today();
        boolean sameBirthDate = stored.birthDate().toString().equals(input.birthDate());
        Fields fields = new Fields();
        String fullName = fields.fullName(input);
        Optional<EmailAddress> email = fields.email(input);
        boolean knownCountry = fields.country(input);
        Optional<LocalDate> birthDate =
                fields.birthDate(sameBirthDate ? Optional.of(stored.birthDate()) : birthDate(input.birthDate(), today));
        Optional<Cpf> cpf = stored.cpf().isPresent() ? fields.anotherCpf(input) : fields.firstCpf(input, knownCountry);
        if (fields.wrong()) {
            return fields.invalid();
        }
        if (!sameBirthDate && eighteenthBirthday(birthDate.get()).isAfter(today)) {
            return new Result.Underage();
        }
        return new Result.Valid(new CheckedRegistration(fullName, email.get(), input.country(), birthDate.get(), cpf));
    }

    private LocalDate today() {
        return LocalDate.ofInstant(clock.instant(), ZONE);
    }

    /** The one copy of the rules of each field; what is wrong is kept in the order it is asked, the one of the screen. */
    private static final class Fields {

        private final List<FieldProblem> problems = new ArrayList<>();

        String fullName(RegistrationInput input) {
            String fullName = trimSpaces(input.fullName());
            if (!isFullName(fullName)) {
                wrong(
                        "fullName",
                        "must have the first and the last name, with at most " + MAX_NAME_LENGTH + " characters");
            }
            return fullName;
        }

        Optional<EmailAddress> email(RegistrationInput input) {
            Optional<EmailAddress> email = EmailAddress.parse(input.email());
            if (email.isEmpty()) {
                wrong("email", "must be a valid e-mail address");
            }
            return email;
        }

        /** @return whether the country is one of the list */
        boolean country(RegistrationInput input) {
            boolean known = CountryCodes.contains(input.country());
            if (!known) {
                wrong("country", "must be a country of the list");
            }
            return known;
        }

        Optional<LocalDate> birthDate(Optional<LocalDate> birthDate) {
            if (birthDate.isEmpty()) {
                wrong("birthDate", "must be a real day, year-month-day, not in the future");
            }
            return birthDate;
        }

        /** Nobody stored one yet: required in Brazil and refused elsewhere (BR1.6; BR1.4 and BR3.3 of the U6). */
        Optional<Cpf> firstCpf(RegistrationInput input, boolean knownCountry) {
            if (CountryCodes.BRAZIL.equals(input.country())) {
                return rightCpf(input);
            }
            if (knownCountry && !trimSpaces(input.cpf()).isEmpty()) {
                wrong("cpf", "is only for people who live in Brazil; leave it out");
            }
            return Optional.empty();
        }

        /** One is stored and the person does not change it (BR1.2 of the U6). */
        Optional<Cpf> noOtherCpf(RegistrationInput input) {
            if (!trimSpaces(input.cpf()).isEmpty()) {
                wrong("cpf", "cannot be changed here; leave it out and ask for a correction");
            }
            return Optional.empty();
        }

        /** One is stored and the administrator may replace it (BR3.3 of the U6). */
        Optional<Cpf> anotherCpf(RegistrationInput input) {
            return trimSpaces(input.cpf()).isEmpty() ? Optional.empty() : rightCpf(input);
        }

        private Optional<Cpf> rightCpf(RegistrationInput input) {
            Optional<Cpf> cpf = Cpf.parse(input.cpf());
            if (cpf.isEmpty()) {
                wrong("cpf", "must have the 11 digits of a valid CPF");
            }
            return cpf;
        }

        private void wrong(String field, String message) {
            problems.add(new FieldProblem(field, message));
        }

        boolean wrong() {
            return !problems.isEmpty();
        }

        Result.Invalid invalid() {
            return new Result.Invalid(problems);
        }
    }

    /** U6 (BR4.2): the age on the day of today in São Paulo; a birthday of the 29th of February counts as below. */
    public static int ageToday(LocalDate birthDate, Clock clock) {
        return Period.between(birthDate, LocalDate.ofInstant(clock.instant(), ZONE))
                .getYears();
    }

    /** Whoever was born on the 29th of February turns 18 on the 1st of March of a year without that day (BR2.1). */
    private static LocalDate eighteenthBirthday(LocalDate birthDate) {
        LocalDate birthday = birthDate.plusYears(MINIMUM_AGE);
        boolean leapDay = birthDate.getMonth() == Month.FEBRUARY && birthDate.getDayOfMonth() == 29;
        return leapDay && birthday.getDayOfMonth() != 29 ? birthday.plusDays(1) : birthday;
    }

    private static Optional<LocalDate> birthDate(String raw, LocalDate today) {
        if (raw == null || !DATE.matcher(raw).matches()) {
            return Optional.empty();
        }
        LocalDate date;
        try {
            date = LocalDate.parse(raw);
        } catch (DateTimeParseException notADay) {
            // A day outside the calendar, like the 30th of February: refused by the field, never with the value.
            return Optional.empty();
        }
        boolean accepted = !date.isAfter(today) && !date.isBefore(today.minusYears(MAXIMUM_AGE));
        return accepted ? Optional.of(date) : Optional.empty();
    }

    /** Two words or more, each with a letter of any alphabet, and no character that hides or breaks the text (BR1.2). */
    private static boolean isFullName(String name) {
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            return false;
        }
        int words = 0;
        boolean letterInWord = false;
        for (int codePoint : name.codePoints().toArray()) {
            if (isForbidden(codePoint)) {
                return false;
            }
            if (isSpace(codePoint)) {
                words += letterInWord ? 1 : 0;
                letterInWord = false;
            } else if (Character.isLetter(codePoint)) {
                letterInWord = true;
            }
        }
        return words + (letterInWord ? 1 : 0) >= 2;
    }

    /** The Unicode categories Cc, Cf, Zl, Zp, Cs, Co and Cn. */
    private static boolean isForbidden(int codePoint) {
        return switch (Character.getType(codePoint)) {
            case Character.CONTROL,
                    Character.FORMAT,
                    Character.LINE_SEPARATOR,
                    Character.PARAGRAPH_SEPARATOR,
                    Character.SURROGATE,
                    Character.PRIVATE_USE,
                    Character.UNASSIGNED -> true;
            default -> false;
        };
    }

    /** The Unicode category Zs, the same of the function of the app. */
    private static boolean isSpace(int codePoint) {
        return Character.getType(codePoint) == Character.SPACE_SEPARATOR;
    }

    private static String trimSpaces(String raw) {
        if (raw == null) {
            return "";
        }
        int start = 0;
        int end = raw.length();
        while (start < end && isSpace(raw.charAt(start))) {
            start++;
        }
        while (end > start && isSpace(raw.charAt(end - 1))) {
            end--;
        }
        return raw.substring(start, end);
    }
}
