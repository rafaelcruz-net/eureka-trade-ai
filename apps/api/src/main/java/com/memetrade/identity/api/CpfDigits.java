package com.memetrade.identity.api;

/**
 * Whether a text has the digits of a CPF (261229-cadastro-usuario U6, SD-5), for a module that must refuse one inside a
 * free text. The rule of the check digits stays in the identity module, in one copy.
 */
@FunctionalInterface
public interface CpfDigits {

    /** @param text 11 digits, with or without dots and hyphen */
    boolean isCpf(String text);
}
