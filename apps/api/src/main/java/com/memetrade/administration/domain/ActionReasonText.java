package com.memetrade.administration.domain;

import com.memetrade.identity.api.CpfDigits;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Why an administrator did something to an account (261229-cadastro-usuario U6, BR3.5, SD-5). It stays readable in the
 * database, so a CPF inside it is refused; who writes it is told so. The standard text never shows it.
 */
public final class ActionReasonText {

    private static final int MAX_LENGTH = 500;

    /** 11 digits, together or with one dot, hyphen, slash or space between the groups, and no digit next to them. */
    private static final Pattern MAY_BE_A_CPF =
            Pattern.compile("(?<![0-9])[0-9]{3}[./ -]?[0-9]{3}[./ -]?[0-9]{3}[./ -]?[0-9]{2}(?![0-9])");

    /** Outcome of {@link #check}. */
    public sealed interface Check {

        record Right(ActionReasonText reason) implements Check {}

        /** @param message what is wrong, never with a part of the text */
        record Wrong(String message) implements Check {}
    }

    private final String text;

    private ActionReasonText(String text) {
        this.text = text;
    }

    /** Takes the spaces around off, measures and looks for a CPF. */
    public static Check check(String raw, CpfDigits cpfs) {
        String text = raw == null ? "" : raw.strip();
        int length = text.codePointCount(0, text.length());
        if (length == 0 || length > MAX_LENGTH || hasControlCharacter(text)) {
            return new Check.Wrong("must have 1 to " + MAX_LENGTH + " characters");
        }
        if (hasCpf(text, cpfs)) {
            return new Check.Wrong("must not have a CPF, because it stays readable");
        }
        return new Check.Right(new ActionReasonText(text));
    }

    private static boolean hasCpf(String text, CpfDigits cpfs) {
        Matcher candidates = MAY_BE_A_CPF.matcher(text);
        for (int from = 0; candidates.find(from); from = candidates.start() + 1) {
            if (cpfs.isCpf(candidates.group().replaceAll("[^0-9]", ""))) {
                return true;
            }
        }
        return false;
    }

    /** Only the ends of line and the tab are part of a text; the database refuses a null character. */
    private static boolean hasControlCharacter(String text) {
        return text.chars()
                .anyMatch(character -> Character.isISOControl(character)
                        && character != '\n'
                        && character != '\r'
                        && character != '\t');
    }

    /** The reason, only to be stored. */
    public String text() {
        return text;
    }

    /** Never the reason. */
    @Override
    public String toString() {
        return "ActionReasonText[hidden]";
    }
}
