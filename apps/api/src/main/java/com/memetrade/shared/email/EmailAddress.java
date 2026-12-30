package com.memetrade.shared.email;

import java.util.Locale;
import java.util.Optional;

/**
 * An e-mail already normalised and checked: the only rule of e-mail of the api, used by the waitlist
 * (261221-site-comercial BR1.1, BR1.2, SD-4) and by the registration of a person (261229-cadastro-usuario BR1.3, C7).
 * The browser of the site has the same function; both read the same table of cases in their tests
 * ({@code waitlist/email-cases.json}).
 *
 * <ul>
 *   <li>normalising cuts only the common space (U+0020) of the two ends and writes the text in lower case;
 *   <li>the size, 1 to 254 UTF-16 units, is checked after normalising;
 *   <li>there is one "@", with something before it, and a domain with at least one dot and no empty part;
 *   <li>no space of any kind and no control, format, surrogate, private or unassigned character.
 * </ul>
 *
 * The value is personal data: it never appears in {@link #toString()}, so it never reaches a log by accident.
 */
public final class EmailAddress {

    public static final int MAX_LENGTH = 254;

    private final String value;

    private EmailAddress(String value) {
        this.value = value;
    }

    /** The normalised e-mail, or empty when the text is not one; the reason never carries the text. */
    public static Optional<EmailAddress> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = trimSpaces(raw).toLowerCase(Locale.ROOT);
        return isValid(normalized) ? Optional.of(new EmailAddress(normalized)) : Optional.empty();
    }

    public String value() {
        return value;
    }

    private static String trimSpaces(String raw) {
        int start = 0;
        int end = raw.length();
        while (start < end && raw.charAt(start) == ' ') {
            start++;
        }
        while (end > start && raw.charAt(end - 1) == ' ') {
            end--;
        }
        return raw.substring(start, end);
    }

    private static boolean isValid(String email) {
        if (email.isEmpty() || email.length() > MAX_LENGTH) {
            return false;
        }
        int at = email.indexOf('@');
        if (at < 1 || at != email.lastIndexOf('@')) {
            return false;
        }
        String domain = email.substring(at + 1);
        if (domain.indexOf('.') < 0 || domain.startsWith(".") || domain.endsWith(".") || domain.contains("..")) {
            return false;
        }
        return email.codePoints().noneMatch(EmailAddress::isForbidden);
    }

    /** The Unicode categories Cc, Cf, Zs, Zl, Zp, Cs, Co and Cn. */
    private static boolean isForbidden(int codePoint) {
        return switch (Character.getType(codePoint)) {
            case Character.CONTROL,
                    Character.FORMAT,
                    Character.SPACE_SEPARATOR,
                    Character.LINE_SEPARATOR,
                    Character.PARAGRAPH_SEPARATOR,
                    Character.SURROGATE,
                    Character.PRIVATE_USE,
                    Character.UNASSIGNED -> true;
            default -> false;
        };
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof EmailAddress email && email.value.equals(value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return "EmailAddress[hidden]";
    }
}
