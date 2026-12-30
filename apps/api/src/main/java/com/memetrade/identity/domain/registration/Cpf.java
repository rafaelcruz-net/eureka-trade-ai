package com.memetrade.identity.domain.registration;

import java.util.Optional;

/**
 * A CPF with 11 digits and right check digits (261229-cadastro-usuario BR1.6, SD-3). Nothing is looked up outside the
 * system. The standard text is the mask; the digits leave only through {@link #revealForProtection()}, which only the
 * vault of the CPF calls (ArchUnit).
 */
public final class Cpf {

    private static final int LENGTH = 11;

    private final String digits;

    private Cpf(String digits) {
        this.digits = digits;
    }

    /** The CPF without dots, hyphen and spaces, or empty when it is not one. */
    public static Optional<Cpf> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        StringBuilder digits = new StringBuilder(LENGTH);
        for (int i = 0; i < raw.length(); i++) {
            char character = raw.charAt(i);
            if (character == '.' || character == '-' || character == ' ') {
                continue;
            }
            if (character < '0' || character > '9' || digits.length() == LENGTH) {
                return Optional.empty();
            }
            digits.append(character);
        }
        String value = digits.toString();
        return isValid(value) ? Optional.of(new Cpf(value)) : Optional.empty();
    }

    /** The 11 digits, only for the encryption, the fingerprint and the mask of the vault. */
    public String revealForProtection() {
        return digits;
    }

    /** {@code ***.123.456-**}: only the six digits of the middle (BR3.3). */
    public String masked() {
        return "***." + digits.substring(3, 6) + "." + digits.substring(6, 9) + "-**";
    }

    private static boolean isValid(String digits) {
        if (digits.length() != LENGTH || digits.chars().allMatch(digit -> digit == digits.charAt(0))) {
            return false;
        }
        return checkDigit(digits, 9) == digits.charAt(9) && checkDigit(digits, 10) == digits.charAt(10);
    }

    /** The check digit of the first {@code count} digits. */
    private static char checkDigit(String digits, int count) {
        int sum = 0;
        for (int i = 0; i < count; i++) {
            sum += (digits.charAt(i) - '0') * (count + 1 - i);
        }
        int rest = sum % LENGTH;
        return (char) ('0' + (rest < 2 ? 0 : LENGTH - rest));
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Cpf cpf && cpf.digits.equals(digits);
    }

    @Override
    public int hashCode() {
        return digits.hashCode();
    }

    @Override
    public String toString() {
        return masked();
    }
}
